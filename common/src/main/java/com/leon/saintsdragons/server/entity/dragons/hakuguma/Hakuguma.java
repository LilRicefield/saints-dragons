package com.leon.saintsdragons.server.entity.dragons.hakuguma;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModBlocks;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.profiles.HakugumaBrain;
import com.leon.saintsdragons.server.ai.navigation.PathNavigateGround;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.base.DragonGender;
import com.leon.saintsdragons.server.entity.base.RideableGroundDragon;
import com.leon.saintsdragons.server.entity.component.DragonBannerInventory;
import com.leon.saintsdragons.server.entity.component.DragonRegrowingPart;
import com.leon.saintsdragons.server.entity.component.DragonRoostComponent;
import com.leon.saintsdragons.server.entity.controller.hakuguma.HakugumaRiderController;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaInteractionHandler;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaSoundProfile;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaTamingHandler;
import com.leon.saintsdragons.server.entity.dragons.util.DragonBreedingRules;
import com.leon.saintsdragons.server.entity.interfaces.DragonChestCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSaddleCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.server.entity.part.HakugumaCollisionState;
import com.leon.saintsdragons.server.entity.part.MultipartDragon;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import com.leon.saintsdragons.server.loot.DragonLootTables;
import com.leon.saintsdragons.server.menu.DragonInventoryMenu;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.version.ItemData;
import com.mojang.serialization.Dynamic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Hakuguma extends RideableGroundDragon implements DragonSaddleCarrier, DragonBannerCarrier, DragonChestCarrier, MultipartDragon {
    private static final HakugumaBrain BRAIN = new HakugumaBrain();
    private static final ResourceKey<Structure> ROOST_STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, SaintsDragonsCommon.rl("hakuguma_roost"));
    private static final EntityDataAccessor<Long> ICE_BREATH_START =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.LONG);
    public static final EntityDataAccessor<Boolean> DATA_TAMING_STUNNED =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FEEDING_COOLDOWN =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_DRAGON_BANNER =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.ITEM_STACK);
    private final DragonBannerInventory bannerInventory = new DragonBannerInventory(this, DATA_DRAGON_BANNER, "HakugumaBanner");
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_CHEST =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.BOOLEAN);
    private static final int CHEST_SLOTS = 15;
    private static final Map<String, VocalEntry> VOCAL_ENTRIES = new VocalEntryBuilder()
            .add("grumble1", AnimationHelper.VOCAL_CONTROLLER, "animation.hakuguma.grumble1",
                    () -> ModSounds.HAKUGUMA_GRUMBLE_1.get(), 1.0F, 0.95F, 0.1F, false, false, true)
            .add("hakuguma_die", AnimationHelper.INTERACTION_CONTROLLER, "animation.hakuguma.die",
                    () -> ModSounds.HAKUGUMA_DIE.get(), 1.5F, 1.0F, 0.0F, false, true, true)
            .build();
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final HakugumaAnimationHandler animationHandler = new HakugumaAnimationHandler(this);
    private final HakugumaCollisionState collisionState = new HakugumaCollisionState(this);
    private final HakugumaRiderController riderController = new HakugumaRiderController(this);
    private final HakugumaInteractionHandler interactionHandler = new HakugumaInteractionHandler(this);
    private final HakugumaTamingHandler tamingController = new HakugumaTamingHandler(this);
    private final DragonRegrowingPart tuft = new DragonRegrowingPart(this, "HakugumaTuftRegrowthTicks",
            DragonRegrowingPart::isShears, ModItems.HAKUGUMA_TUFT, () -> HakugumaStatProfile.Harvesting.TUFT_COUNT,
            SoundEvents.SHEEP_SHEAR, grown -> {});
    private final SimpleContainer chestInventory = new SimpleContainer(CHEST_SLOTS);
    private final DragonRoostComponent roostComponent = new DragonRoostComponent(this, ROOST_STRUCTURE,
            HakugumaStatProfile.Roost.PROFILE, HakugumaStatProfile.Roost.SLEEP_SETTLE_TICKS);

    public Hakuguma(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setMaxUpStep(HakugumaStatProfile.Entity.MAX_UP_STEP);
        setPathfindingMalus(BlockPathTypes.POWDER_SNOW, 0.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_POWDER_SNOW, 0.0F);
        seedAmbientSoundTimer(HakugumaStatProfile.Animation.MIN_AMBIENT_DELAY,
                HakugumaStatProfile.Animation.MAX_AMBIENT_DELAY, 80);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DRAGON_BANNER, ItemStack.EMPTY);
        entityData.define(ICE_BREATH_START, -1L);
        entityData.define(DATA_TAMING_STUNNED, false);
        entityData.define(DATA_FEEDING_COOLDOWN, 0);
        entityData.define(DATA_SADDLED, false);
        entityData.define(DATA_HAS_CHEST, false);
    }

    public void setIceBreathActive(boolean active) {
        if (level().isClientSide) return;
        setAccelerating(false);
        setRunning(false);
        setLastRiderForward(0.0F);
        setLastRiderStrafe(0.0F);
        setGroundMoveStateFromRider(0);
        if (active) setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        entityData.set(ICE_BREATH_START, active ? level().getGameTime() : -1L);
    }

    public float getIceBreathElapsedTicks(float partialTick) {
        long start = entityData.get(ICE_BREATH_START);
        return start < 0L ? -1.0F : (float) (level().getGameTime() - start) + partialTick;
    }

    @Override
    public DragonElementalDamage.Profile getElementalDamageProfile() {
        return HakugumaStatProfile.IceBreath.DAMAGE_PROFILE;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HakugumaStatProfile.Entity.MAX_HEALTH)
                .add(Attributes.ARMOR, HakugumaStatProfile.Entity.ARMOR)
                .add(Attributes.MOVEMENT_SPEED, HakugumaStatProfile.Entity.GROUND_WALK_SPEED)
                .add(Attributes.ATTACK_DAMAGE, HakugumaStatProfile.Entity.ATTRIBUTE_ATTACK_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, HakugumaStatProfile.Entity.ATTRIBUTE_FOLLOW_RANGE);
    }

    @Override
    public void applyConfiguredAttributes() {
        if (level().isClientSide) return;
        DragonAttributeConfig config = getConfiguredDragonAttributes();
        applyConfiguredHealthAndArmor(config, config.maxHealth() * HakugumaStatProfile.Entity.BABY_HEALTH_MULTIPLIER,
                HakugumaStatProfile.Entity.BABY_ARMOR);
        applyConfiguredGroundSpeeds(config,
                HakugumaStatProfile.Entity.GROUND_WALK_SPEED, HakugumaStatProfile.Entity.GROUND_RUN_SPEED);
        clampHealthToMax();
    }

    @Override
    public void ageBoundaryReached() {
        super.ageBoundaryReached();
        applyConfiguredAttributes();
        refreshDimensions();
    }

    @Override
    public @NotNull SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                 @NotNull MobSpawnType reason, @Nullable SpawnGroupData data,
                                                 @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        roostComponent.initializeHomeFromSpawn(level, reason);
        if (reason == MobSpawnType.STRUCTURE) {
            setGender(DragonGender.FEMALE);
            if (random.nextFloat() < HakugumaStatProfile.Spawn.ROOST_FAMILY_CHANCE) {
                scheduleFamilyBabies(HakugumaStatProfile.Spawn.ROOST_FAMILY_BABIES);
            }
        } else if (DragonSpawnRules.isNaturalWildSpawn(reason)) {
            setGender(DragonGender.MALE);
        }
        applyConfiguredAttributes();
        setHealth(getMaxHealth());
        return result;
    }

    public static boolean canSpawnHere(EntityType<? extends Hakuguma> type, LevelAccessor level,
                                       MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return DragonSpawnRules.canSpawnHere(BiomeSpawnConfig.HAKUGUMA, type, level, spawnType, pos, random);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new PathNavigateGround(this, level);
    }

    @Override
    protected Brain.Provider<Hakuguma> brainProvider() {
        return BRAIN.brainProvider();
    }

    @Override
    public DragonSoundProfile getSoundProfile() {
        return HakugumaSoundProfile.INSTANCE;
    }

    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return DragonBrain.makeBrain(BRAIN, dynamic);
    }

    @Override
    protected void customServerAiStep() {
        if (isTame() && isVehicle() && !hasSaddle()) ejectPassengers();
        DragonBrain.tick(BRAIN, this);
        super.customServerAiStep();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || player.isSpectator()) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = interactionHandler.handleInteraction(player, hand);
        return result != InteractionResult.PASS ? result : super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            tamingController.tickServer();
            tickFeedingCooldown();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDying()) {
            return false;
        }
        if (tamingController.tryEnterHoldStateFromDamage(source, amount)) {
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModTags.Items.HAKUGUMA_FOODS);
    }

    @Override
    public boolean huntsOnLandOnly() {
        return true;
    }

    @Override
    public boolean isAdditionalPassiveHuntAbility(DragonAbilityType<?, ?> abilityType) {
        return abilityType == ModAbilities.HAKUGUMA_CLAW_COMBO;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        if (victim.getType() == EntityType.POLAR_BEAR) {
            feedHunger(getHungerFeedingAmount(true));
        }
        return super.killedEntity(level, victim);
    }

    @Override
    public boolean isWildAggressionEnabled() {
        return !isTame() && !isBaby()
                && getConfiguredExtraBoolean("aggressive_wild", HakugumaStatProfile.Entity.AGGRESSIVE_WILD);
    }

    @Override
    public boolean isTamingStunned() {
        return !isBaby() && entityData.get(DATA_TAMING_STUNNED);
    }

    public boolean isReadyForTamingFeed() {
        return tamingController.isReadyForTamingFeed();
    }

    public boolean isBelowTamingThreshold() {
        return getHealth() <= getTamingThreshold();
    }

    public float getTamingThreshold() {
        double configured = getConfiguredExtra("taming_stun_health", HakugumaStatProfile.Entity.TAMING_STUN_HEALTH);
        return (float) Mth.clamp(configured, 0.0D, getMaxHealth());
    }

    public void enterTamingStun() {
        tamingController.enterStun();
    }

    public void setTamingRecoveryTarget(float targetHealth) {
        tamingController.setRecoveryTarget(targetHealth);
    }

    public void clearTamingRecovery() {
        tamingController.clearRecovery();
    }

    public void incrementTamingFailures() {
        tamingController.incrementFailures();
    }

    public void resetTamingFailures() {
        tamingController.resetFailures();
    }

    public boolean canFeed() {
        return entityData.get(DATA_FEEDING_COOLDOWN) <= 0;
    }

    public void setFeedingCooldown(int ticks) {
        entityData.set(DATA_FEEDING_COOLDOWN, Math.max(0, ticks));
    }

    public void startEating() {
        playEatingFeedback();
        setFeedingCooldown(HakugumaStatProfile.Animation.EAT_TICKS);
    }

    private void tickFeedingCooldown() {
        int cooldown = entityData.get(DATA_FEEDING_COOLDOWN);
        if (cooldown > 0) {
            entityData.set(DATA_FEEDING_COOLDOWN, cooldown - 1);
        }
    }

    public boolean canBeBound() {
        return !isSleeping() && !isDying();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FeedingCooldownTicks", Math.max(0, entityData.get(DATA_FEEDING_COOLDOWN)));
        tamingController.save(tag);
        tuft.save(tag);
        tag.putBoolean("HakugumaSaddled", hasSaddle());
        tag.putBoolean("HakugumaHasChest", hasAttachedChest());
        if (hasAttachedChest()) {
            tag.put("HakugumaChestItems", ItemData.saveContainer(chestInventory, level().registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!level().isClientSide) {
            roostComponent.restoreMemories();
        }
        setFeedingCooldown(tag.getInt("FeedingCooldownTicks"));
        tamingController.load(tag);
        tuft.load(tag);
        boolean restoredChest = tag.getBoolean("HakugumaHasChest");
        setSaddle(restoredChest || tag.getBoolean("HakugumaSaddled"));
        setAttachedChest(restoredChest);
        if (restoredChest && tag.contains("HakugumaChestItems", Tag.TAG_LIST)) {
            ItemData.loadContainer(chestInventory, tag.getList("HakugumaChestItems", Tag.TAG_COMPOUND), level().registryAccess());
        }
    }

    public InteractionResult shearTuft(Player player, InteractionHand hand) {
        return tuft.harvest(player, hand);
    }

    public boolean hasTuft() {
        return tuft.isGrown();
    }

    @Override
    public int getMossRegrowthPercent() {
        return tuft.regrowthPercent();
    }

    @Override
    public Map<String, VocalEntry> getVocalEntries() {
        return VOCAL_ENTRIES;
    }

    @Override
    protected DragonAbilityType<?, ?> getHurtAbilityType() {
        return ModAbilities.HAKUGUMA_HURT;
    }

    @Override
    public int getHurtAnimationDurationTicks() {
        return HakugumaStatProfile.Animation.HURT_TICKS;
    }

    @Override
    protected DragonAbilityType<?, ?> getDeathAbilityType() {
        return ModAbilities.HAKUGUMA_DIE;
    }

    @Override
    public int getDeathAnimationDurationTicks() {
        return HakugumaStatProfile.Animation.DEATH_TICKS;
    }

    @Override
    public List<DragonSeatDefinition> getRiderSeats() {
        return riderController.getRiderSeats();
    }

    @Override
    public Vec3 getRiddenInput(Player player, Vec3 motion) {
        return areRiderControlsLocked() ? Vec3.ZERO : riderController.getRiddenInput(player);
    }

    @Override
    public float getRiddenSpeed(Player player) {
        return riderController.getRiddenSpeed();
    }

    @Override
    protected void tickRidden(Player player, Vec3 motion) {
        if (tickIncapacitatedRider(player)) return;
        if (areRiderControlsLocked()) {
            player.fallDistance = 0.0F;
            return;
        }
        super.tickRidden(player, motion);
        riderController.tickRidden(player);
    }

    @Override
    public void travel(Vec3 motion) {
        if (isMovementInputRestricted() || isInSitTransition()) {
            travelWithoutMovementInput();
        } else if (getControllingPassenger() instanceof Player rider) {
            travelStandardRiddenGround(getRiddenInput(rider, motion), getRiddenSpeed(rider));
        } else {
            super.travel(motion);
        }
    }

    @Override
    protected boolean usesGroundRiderSwim() {
        return true;
    }

    @Override
    protected double getRiderWaterSwimSpeed() {
        return HakugumaStatProfile.RiderController.SWIM_SPEED;
    }

    @Override
    protected double getRiderWaterSwimIdleSink() {
        return HakugumaStatProfile.RiderController.SWIM_IDLE_SINK;
    }

    @Override
    protected double getRiderJumpStrength() {
        return HakugumaStatProfile.RiderController.JUMP_STRENGTH;
    }

    @Override
    protected double getRiderJumpForwardBoost() {
        return HakugumaStatProfile.RiderController.JUMP_FORWARD_BOOST;
    }

    @Override
    protected boolean usesGroundJumpLandingAnimation() {
        return true;
    }

    @Override
    protected void triggerGroundJumpAnimation() {
        if (isAbilityActive(ModAbilities.HAKUGUMA_CLAW_COMBO) || isAbilityActive(ModAbilities.HAKUGUMA_ICE_BREATH)) {
            forceEndActiveAbility();
        }
        animationHandler.triggerJumpAnimation();
    }

    @Override
    protected void triggerGroundJumpLandedAnimation() {
        animationHandler.triggerJumpLandedAnimation();
    }

    @Override
    public float maxSitTicks() {
        return HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
    }

    @Override
    public boolean supportsSleep() {
        return true;
    }

    @Override
    public boolean isSleepSuppressed() {
        return super.isSleepSuppressed() || getTarget() != null || isVehicle() || isInWaterOrBubble() || isTamingStunned();
    }

    @Override
    public DragonSleepPreferences getSleepPreferences() {
        return DragonSleepPreferences.DIURNAL();
    }

    @Override
    public boolean canSleepNow() {
        return !DragonSleepPreferences.isNaturalDay(level()) && roostComponent.canSleepAtRoost();
    }

    @Override
    public boolean wantsToReturnToSleepSite() {
        return roostComponent.wantsToReturnToSleepSite();
    }

    public boolean hasRoostTerritory() {
        return roostComponent.hasTerritory();
    }

    @Override
    public boolean canFollowShotTo(Vec3 position) {
        return super.canFollowShotTo(position) && (!hasRoostTerritory() || isWithinRoostTerritory(position));
    }

    public boolean isWithinRoostWanderArea(Vec3 position) {
        return roostComponent.isWithinWanderArea(position);
    }

    public boolean isWithinRoostTerritory(Vec3 position) {
        return roostComponent.isWithinTerritory(position);
    }

    public boolean isInsideRoostStructure(Vec3 position) {
        return roostComponent.isInsideStructure(position);
    }

    public boolean isOutsideRoostTerritory() {
        return roostComponent.isOutsideTerritory();
    }

    public boolean shouldSuspendRoostWandering() {
        return roostComponent.shouldSuspendWandering();
    }

    @Override
    protected boolean useSleepSitDownTimer() {
        return true;
    }

    @Override
    protected boolean requireSeatedBeforeFallAsleep() {
        return true;
    }

    @Override
    protected boolean sleepForceSitDownOnEnter() {
        return true;
    }

    @Override
    protected int getSleepSitDownDuration() {
        return HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
    }

    @Override
    protected int getSleepSitUpDuration() {
        return HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
    }

    @Override
    protected int getSleepFallAsleepDuration() {
        return HakugumaStatProfile.Animation.FALL_ASLEEP_TICKS;
    }

    @Override
    protected int getSleepWakeUpDuration() {
        return HakugumaStatProfile.Animation.WAKE_UP_TICKS;
    }

    @Override
    protected int getSleepExitSuppressionTicks() {
        return 0;
    }

    @Override
    protected int getSleepWakeUpSuppressionTicks() {
        return 0;
    }

    @Override
    protected boolean isAlreadySeatedForSleep() {
        return isOrderedToSit() || isTame() && getCommand() == 1 || getSitProgress() >= maxSitTicks();
    }

    @Override
    protected boolean shouldStaySeatedAfterWake(int sleepCommandSnapshot) {
        return isTame() && sleepCommandSnapshot == 1;
    }

    @Override
    protected void onSleepFreezeTick() {
        super.onSleepFreezeTick();
        if (!isSleepingExiting()) {
            setOrderedToSit(true);
        }
    }

    @Override
    protected void onSleepSitDownAnimation() {
        animationHandler.triggerSitDownAnimation();
        setOrderedToSit(true);
    }

    @Override
    protected void onSleepFallAsleepAnimation() {
        animationHandler.triggerFallAsleepAnimation();
    }

    @Override
    protected void onSleepWakeUpAnimation() {
        animationHandler.triggerWakeUpAnimation();
        setOrderedToSit(true);
    }

    @Override
    protected void onSleepSitUpAnimation() {
        animationHandler.triggerSitUpAnimation();
        setOrderedToSit(false);
    }

    @Override
    protected void onSleepExitStarted() {
        setOrderedToSit(true);
    }

    @Override
    protected void onSleepExitSeated() {
        setOrderedToSit(true);
        setSitProgress(Math.max(getSitProgress(), maxSitTicks()));
        setGroundMoveStateFromAI(0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && !isDying()) {
            int sitTicks = HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
            tickSitTransition(sitTicks, sitTicks,
                    animationHandler::triggerSitDownAnimation, animationHandler::triggerSitUpAnimation);
            tickAnimationStates();
            tuft.tick();
            roostComponent.tick();
            spawnPendingFamilyBabies(ModEntities.HAKUGUMA.get(), Hakuguma::applyConfiguredAttributes);
            tickAmbientGrumble();
        }
    }

    private void tickAmbientGrumble() {
        if (isBaby() || getTarget() != null || getActiveAbility() != null || isTamingStunned()
                || isSleeping() || isSleepTransitioning() || isInSitTransition() || areRiderControlsLocked()) {
            return;
        }
        tickAmbientVocalSounds(HakugumaStatProfile.Animation.MIN_AMBIENT_DELAY,
                HakugumaStatProfile.Animation.MAX_AMBIENT_DELAY, () -> "grumble1");
    }

    @Override
    public HakugumaCollisionState getCollisionState() {
        return collisionState;
    }

    @Override
    protected boolean updatesModelPoseOnServer() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        animationHandler.registerControllers(controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public DragonAbilityType<?, ?> getPrimaryAttackAbility() {
        return ModAbilities.HAKUGUMA_CLAW_COMBO;
    }

    @Override
    public RiderAbilityBinding getAttackRiderAbility() {
        return new RiderAbilityBinding(ModAbilities.HAKUGUMA_CLAW_COMBO.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    public RiderAbilityBinding getSecondaryRiderAbility() {
        return new RiderAbilityBinding(ModAbilities.HAKUGUMA_ICE_BREATH.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    protected boolean supportsRiderAction(DragonRiderAction action) {
        return action == DragonRiderAction.ABILITY_USE || action == DragonRiderAction.OPEN_INVENTORY
                || super.supportsRiderAction(action);
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        return (!isTame() || hasSaddle()) && super.canAddPassenger(passenger);
    }

    @Override
    public DragonBannerInventory getDragonBannerInventory() {
        return bannerInventory;
    }

    @Override
    public boolean hasSaddle() {
        return entityData.get(DATA_SADDLED);
    }

    @Override
    public void setSaddle(boolean saddled) {
        if (!saddled && hasAttachedChest()) return;
        entityData.set(DATA_SADDLED, saddled);
        if (!saddled && isVehicle()) ejectPassengers();
    }

    @Override
    public boolean hasAttachedChest() {
        return entityData.get(DATA_HAS_CHEST);
    }

    @Override
    public void setAttachedChest(boolean value) {
        if (value && !hasSaddle()) return;
        entityData.set(DATA_HAS_CHEST, value);
        if (!value) chestInventory.clearContent();
    }

    @Override
    public Container getAttachedChestInventory() {
        return chestInventory;
    }

    @Override
    public void removeAttachedChestAndDropContents() {
        if (level().isClientSide || !hasAttachedChest()) return;
        for (int slot = 0; slot < chestInventory.getContainerSize(); slot++) {
            ItemStack stack = chestInventory.getItem(slot);
            if (!stack.isEmpty()) {
                spawnAtLocation(stack.copy());
                chestInventory.setItem(slot, ItemStack.EMPTY);
            }
        }
        setAttachedChest(false);
        playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
    }

    @Override
    public void openEquipmentInventory(ServerPlayer player) {
        if (!isAlive() || player.distanceToSqr(this) > 64.0D) return;
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, ignored) -> new DragonInventoryMenu(containerId, playerInventory, this),
                getDisplayName()));
    }

    @Override
    protected void onRiderOpenInventory(Player player) {
        if (player instanceof ServerPlayer serverPlayer) openEquipmentInventory(serverPlayer);
    }

    @Override
    protected boolean isRidingAbilityAllowed(DragonAbilityType<?, ?> abilityType) {
        return abilityType == ModAbilities.HAKUGUMA_CLAW_COMBO || abilityType == ModAbilities.HAKUGUMA_ICE_BREATH;
    }

    @Override
    public void useRidingAbility(String abilityName) {
        if (ModAbilities.HAKUGUMA_CLAW_COMBO.getName().equals(abilityName)) {
            if (!level().isClientSide && canUseResolvedRidingAbility(ModAbilities.HAKUGUMA_CLAW_COMBO)) {
                riderController.attack();
            }
        } else {
            super.useRidingAbility(abilityName);
        }
    }

    public boolean canUseGroundAttack() {
        return !areRiderControlsLocked() && canMaintainGroundAttack();
    }

    public boolean canMaintainGroundAttack() {
        if (!isAlive() || isDying() || isBaby() || isIncapacitated() || isOrderedToSit() || isInSitTransition()
                || !isGroundedForAi() || isInWaterOrBubble() || isInLava()) {
            return false;
        }
        Player rider = getRidingPlayer();
        if (rider != null) {
            return rider.isAlive() && !rider.isSpectator() && canBeControlledBy(rider);
        }
        return !isVehicle();
    }

    @Override
    public boolean areRiderControlsLocked() {
        return super.areRiderControlsLocked() || entityData.get(ICE_BREATH_START) >= 0L;
    }

    @Override
    protected boolean isRiderInputLocked(Player player) {
        return areRiderControlsLocked();
    }

    @Override
    public boolean isValidBreedingLocation(BlockPos pos) {
        return DragonBreedingRules.isColdOverworld(level(), pos);
    }

    @Override
    public boolean canBreed() {
        return isTame() && !isBaby() && getHealth() >= getMaxHealth() && isInLove() && canBreedHere();
    }

    @Override
    protected void dropAdditionalDeathLootAfterBase(@NotNull DamageSource source) {
        if (!level().isClientSide && isFemale()) {
            DragonLootTables.dropEntityLoot(this, DragonLootTables.HAKUGUMA_FEMALE_DEATH, source);
        }
    }

    @Override
    protected Supplier<? extends Block> getEggBlock() {
        return ModBlocks.HAKUGUMA_EGG;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return createBreedOffspring(level, mate, ModEntities.HAKUGUMA.get(), Hakuguma::applyConfiguredAttributes);
    }
}
