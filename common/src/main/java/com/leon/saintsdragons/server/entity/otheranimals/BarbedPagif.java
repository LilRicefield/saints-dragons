package com.leon.saintsdragons.server.entity.otheranimals;

import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.navigation.FishSwimMoveControl;
import com.leon.saintsdragons.server.entity.component.SwimPose;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.TickingGeoEntity;
import com.leon.saintsdragons.util.animation.chimera.ChimeraLocomotionController;
import com.leon.saintsdragons.util.version.ItemData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.Pufferfish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

public class BarbedPagif extends AbstractSchoolingFish implements TickingGeoEntity {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(BarbedPagif.class, EntityDataSerializers.INT);
    private static final String VARIANT_KEY = "PagifVariant";
    private static final String NEXT_HUNT_KEY = "NextHunt";
    private static final long FED_TICKS = 2400L;
    private static final int MAX_NEARBY = 4;
    private static final double NEARBY_RADIUS = 64.0D;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("barbed_pagif.animation.idle");
    private static final RawAnimation MOVE = RawAnimation.begin().thenLoop("barbed_pagif.animation.move");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final SwimPose swimPose = new SwimPose();
    private PagifAttackGoal combat;
    private long nextHunt;

    public BarbedPagif(EntityType<? extends AbstractSchoolingFish> type, Level level) {
        super(type, level);
        moveControl = new FishSwimMoveControl(this, 0.12D, 12.0F);
        lookControl = new SmoothSwimmingLookControl(this, 15);
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    public static boolean canSpawnHere(EntityType<BarbedPagif> type, LevelAccessor level, MobSpawnType reason,
                                       BlockPos pos, RandomSource random) {
        return WaterAnimal.checkSurfaceWaterAnimalSpawnRules(type, level, reason, pos, random)
                && (reason != MobSpawnType.NATURAL || !isCrowded(level, pos));
    }

    private static boolean isCrowded(LevelAccessor level, BlockPos pos) {
        return level.getEntitiesOfClass(BarbedPagif.class, new AABB(pos).inflate(NEARBY_RADIUS),
                fish -> !fish.fromBucket()).size() >= MAX_NEARBY;
    }

    @Override
    protected void registerGoals() {
        // Skip AbstractFish's panic and player avoidance. Only an attacker can provoke a Pagif.
        combat = new PagifAttackGoal(this);
        goalSelector.addGoal(0, new TemptGoal(this, 1.25, Ingredient.of(Items.PUFFERFISH), false) {
            @Override
            public boolean canUse() {
                return isInWater() && (getTarget() == null || isPrey(getTarget())) && super.canUse();
            }
        });
        goalSelector.addGoal(1, combat);
        FollowFlockLeaderGoal school = new FollowFlockLeaderGoal(this);
        school.setFlags(EnumSet.of(Goal.Flag.MOVE));
        goalSelector.addGoal(2, school);
        goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0, 30) {
            @Override
            public boolean canUse() {
                return isInWater() && canRandomSwim() && super.canUse();
            }
        });
        targetSelector.addGoal(0, new HurtByTargetGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, AbstractFish.class, 10, true, false,
                this::canHunt));
    }

    boolean canHunt(LivingEntity target) {
        return level().getGameTime() >= nextHunt && target.isInWater() && isPrey(target);
    }

    static boolean isPrey(LivingEntity target) {
        return target instanceof Cod || target instanceof Pufferfish;
    }

    @Override
    public boolean killedEntity(@NotNull ServerLevel level, @NotNull LivingEntity victim) {
        if (!isPrey(victim)) return super.killedEntity(level, victim);
        nextHunt = level.getGameTime() + FED_TICKS;
        return false;
    }

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide && !combat.attacking()) {
            triggerAnim("action", "hurt");
        }
        return hurt;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                        @NotNull MobSpawnType reason, @Nullable SpawnGroupData group,
                                        @Nullable CompoundTag tag) {
        boolean warm = level.getBiome(blockPosition()).is(ModTags.Biomes.BARBED_PAGIF_WARM);
        entityData.set(VARIANT, warm ? 1 + random.nextInt(2) : 0);
        return super.finalizeSpawn(level, difficulty, reason, group, tag);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(VARIANT_KEY, getVariant());
        tag.putLong(NEXT_HUNT_KEY, nextHunt);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadVariant(tag);
        nextHunt = tag.getLong(NEXT_HUNT_KEY);
    }

    @Override
    public @NotNull ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.BUCKET_OF_PAGIF.get());
    }

    @Override
    public void saveToBucketTag(@NotNull ItemStack stack) {
        super.saveToBucketTag(stack);
        ItemData.edit(stack, tag -> tag.putInt(VARIANT_KEY, getVariant()));
    }

    @Override
    public void loadFromBucketTag(@NotNull CompoundTag tag) {
        super.loadFromBucketTag(tag);
        loadVariant(tag);
    }

    private void loadVariant(CompoundTag tag) {
        if (tag.contains(VARIANT_KEY)) entityData.set(VARIANT, Mth.clamp(tag.getInt(VARIANT_KEY), 0, 2));
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(isOnFire() || getRemainingFireTicks() > 0 ? ModItems.COOKED_PAGIF.get() : ModItems.RAW_PAGIF.get());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() && getTarget() == null ? ModSounds.BARBED_PAGIF_IDLE.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.BARBED_PAGIF_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.BARBED_PAGIF_DIE.get();
    }

    @Override
    protected @NotNull SoundEvent getFlopSound() {
        return SoundEvents.SALMON_FLOP;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) swimPose.tick(this);
    }

    public SwimPose swimPose() {
        return swimPose;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        // The tail extends four blocks from the pivot, well outside the swimming hitbox.
        return super.getBoundingBoxForCulling().inflate(4.0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new ChimeraLocomotionController<>(this, 4, this::movementPredicate, 1));
        var action = new EntityAnimationController<>(this, "action", 0, state -> PlayState.STOP);
        // The authored bite holds its last frame and wrangle loops. Each strike plays only once.
        for (String name : new String[]{"bite", "wrangle", "hurt"}) {
            action.triggerableAnim(name, RawAnimation.begin().then("barbed_pagif.animation." + name, Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    private PlayState movementPredicate(AnimationState<BarbedPagif> state) {
        RawAnimation selected = swimPose.speed() > 0.02F ? MOVE : IDLE;
        if (state.getController() instanceof ChimeraLocomotionController<?> chimera) {
            selected = chimera.selectGait(selected, IDLE, MOVE, MOVE);
        }
        return state.setAndContinue(selected);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
