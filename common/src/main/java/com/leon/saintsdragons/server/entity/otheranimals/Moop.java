package com.leon.saintsdragons.server.entity.otheranimals;

import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.ai.navigation.FishSwimMoveControl;
import com.leon.saintsdragons.server.entity.component.SwimPose;
import com.leon.saintsdragons.util.animation.TickingGeoEntity;
import com.leon.saintsdragons.util.animation.chimera.ChimeraLocomotionController;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Moop extends AbstractFish implements TickingGeoEntity {
    private static final EntityDataAccessor<Boolean> FLEEING =
            SynchedEntityData.defineId(Moop.class, EntityDataSerializers.BOOLEAN);
    private static final int FAST_STROKES_PER_LOOP = 2;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.moop.idle");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.moop.swim");
    private static final RawAnimation SWIM_FAST = RawAnimation.begin().thenLoop("animation.moop.swim_fast");
    private static final RawAnimation ON_LAND = RawAnimation.begin().thenLoop("animation.moop.on_land");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final SwimPose swimPose = new SwimPose();

    public Moop(EntityType<? extends AbstractFish> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FishSwimMoveControl(this, 0.11D, 14.0F);
        this.lookControl = new SmoothSwimmingLookControl(this, 15);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FLEEING, false);
    }

    void setFleeing(boolean fleeing) {
        entityData.set(FLEEING, fleeing);
    }

    boolean isFleeing() {
        return entityData.get(FLEEING);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) swimPose.tick(this);
    }

    public SwimPose swimPose() {
        return swimPose;
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.8D);
    }

    public static boolean canSpawnHere(EntityType<Moop> type,
                                       LevelAccessor level,
                                       MobSpawnType spawnType,
                                       BlockPos pos,
                                       RandomSource random) {
        return WaterAnimal.checkSurfaceWaterAnimalSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new MoopFleePlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.65D));
        this.goalSelector.addGoal(2, new MoopSwimGoal(this));
    }

    @Override
    protected @NotNull SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }

    @Override
    public @NotNull ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.BUCKET_OF_MOOP.get());
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource damageSource, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(damageSource, looting, recentlyHit);
        this.spawnAtLocation(this.isOnFire() || this.getRemainingFireTicks() > 0
                ? ModItems.COOKED_MOOP.get()
                : ModItems.RAW_MOOP.get());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new ChimeraLocomotionController<>(this, 4, this::movementPredicate, FAST_STROKES_PER_LOOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private PlayState movementPredicate(AnimationState<Moop> state) {
        if (!isInWaterOrBubble()) {
            return state.setAndContinue(ON_LAND);
        }

        float speed = swimPose.speed();
        RawAnimation selected = speed > 0.02F ? SWIM : IDLE;
        // Start the burst as soon as the server picks an escape, even before velocity catches up.
        if (isFleeing() || speed > 0.115F) selected = SWIM_FAST;
        if (state.getController() instanceof ChimeraLocomotionController<?> chimera) {
            selected = chimera.selectGait(selected, IDLE, SWIM, SWIM_FAST);
        }
        return state.setAndContinue(selected);
    }
}
