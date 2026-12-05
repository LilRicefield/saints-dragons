package com.leon.saintsdragons.server.entity.dragons.hakuguma;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.item.CreativeDragonToolItem;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.profiles.HakugumaBrain;
import com.leon.saintsdragons.server.ai.navigation.PathNavigateGround;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.base.RideableGroundDragon;
import com.leon.saintsdragons.server.entity.controller.hakuguma.HakugumaRiderController;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaSoundProfile;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public final class Hakuguma extends RideableGroundDragon {
    private static final HakugumaBrain BRAIN = new HakugumaBrain();
    private static final EntityDataAccessor<Long> ICE_BREATH_START =
            SynchedEntityData.defineId(Hakuguma.class, EntityDataSerializers.LONG);
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final HakugumaAnimationHandler animationHandler = new HakugumaAnimationHandler(this);
    private final HakugumaRiderController riderController = new HakugumaRiderController(this);

    public Hakuguma(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ICE_BREATH_START, -1L);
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
        applyConfiguredHealthAndArmor(config, config.maxHealth(), config.armor());
        applyConfiguredGroundSpeeds(config,
                HakugumaStatProfile.Entity.GROUND_WALK_SPEED, HakugumaStatProfile.Entity.GROUND_RUN_SPEED);
        clampHealthToMax();
    }

    @Override
    public @NotNull SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                 @NotNull MobSpawnType reason, @Nullable SpawnGroupData data,
                                                 @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        applyConfiguredAttributes();
        setHealth(getMaxHealth());
        return result;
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
        DragonBrain.tick(BRAIN, this);
        super.customServerAiStep();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult toolResult = CreativeDragonToolItem.tryHandle(this, player, hand);
        if (toolResult != InteractionResult.PASS) return toolResult;

        if (!isAlive() || isDying() || player.isSpectator() || !isTame() || !isOwnedBy(player)
                || hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        awardDragonEncounterAdvancement(player);
        boolean client = level().isClientSide;
        if (canOwnerCommand(player)) {
            if (!client && !isVehicle()) {
                int command = getNextCommand();
                getAIMovement().stopAndClearAllMovement();
                setCommand(command);
                player.displayClientMessage(Component.translatable("entity.saintsdragons.all.command_" + command, getName()), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isVehicle() || player.isPassenger() || !canOwnerMount(player)) {
            return InteractionResult.sidedSuccess(client);
        }
        if (!client) {
            prepareForMounting();
            if (!player.startRiding(this)) return InteractionResult.FAIL;
        }
        return InteractionResult.sidedSuccess(client);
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
    protected void stopGroundJumpAnimation() {
        animationHandler.stopJumpAnimation();
    }

    @Override
    public float maxSitTicks() {
        return HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && !isDying()) {
            int sitTicks = HakugumaStatProfile.Animation.SIT_TRANSITION_TICKS;
            tickSitTransition(sitTicks, sitTicks,
                    animationHandler::triggerSitDownAnimation, animationHandler::triggerSitUpAnimation);
            tickAnimationStates();
        }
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
        return action == DragonRiderAction.ABILITY_USE || super.supportsRiderAction(action);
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

    public boolean canUseGroundRiderAttack() {
        return !areRiderControlsLocked() && canMaintainGroundRiderAttack();
    }

    public boolean canMaintainGroundRiderAttack() {
        Player rider = getRidingPlayer();
        return rider != null && rider.isAlive() && !rider.isSpectator() && canBeControlledBy(rider)
                && isAlive() && !isDying() && !isBaby() && !isIncapacitated()
                && !isOrderedToSit() && !isInSitTransition()
                && isGroundedForAi() && !isInWaterOrBubble() && !isInLava();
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
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return null;
    }
}
