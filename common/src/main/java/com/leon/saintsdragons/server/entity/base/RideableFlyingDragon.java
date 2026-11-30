package com.leon.saintsdragons.server.entity.base;

import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatDecisionSupport;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.ai.navigation.DragonNavigationModeController;
import com.leon.saintsdragons.server.ai.navigation.PathNavigateGround;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncFlightController;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncFlightMoveControl;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncFlyingPathNavigation;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.controller.DragonRiderControllerHelper;
import com.leon.saintsdragons.server.entity.interfaces.DragonFlightCapable;
import com.leon.saintsdragons.server.entity.interfaces.DragonMovementCapability;
import com.leon.saintsdragons.server.entity.part.DragonPartProvider;
import com.leon.saintsdragons.server.flight.DragonBarrelRollHelper;
import com.leon.saintsdragons.server.flight.DragonFallRecovery;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonFlightVisuals;
import com.leon.saintsdragons.server.flight.DragonGroundedAerialRecovery;
import com.leon.saintsdragons.server.flight.DragonRiderFlight;
import com.leon.saintsdragons.server.flight.DragonRiderFlightController;
import com.leon.saintsdragons.server.flight.DragonTakeoff;
import com.leon.saintsdragons.server.entity.effect.DragonWaterSplashEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;

public abstract class RideableFlyingDragon extends RideableDragonBase implements FlyingAnimal, DragonFlightCapable {
    private static final EntityDataAccessor<Float> DATA_DIVE_POSE_TARGET =
            SynchedEntityData.defineId(RideableFlyingDragon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_RIDER_DIVE_MOMENTUM =
            SynchedEntityData.defineId(RideableFlyingDragon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_EFFORT =
            SynchedEntityData.defineId(RideableFlyingDragon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WINGBEAT_PHASE =
            SynchedEntityData.defineId(RideableFlyingDragon.class, EntityDataSerializers.FLOAT);
    protected static final double RIDER_GLIDE_ALTITUDE_THRESHOLD = 40.0D;
    protected static final double RIDER_GLIDE_ALTITUDE_EXIT = 30.0D;
    protected static final double RIDER_LOW_ALTITUDE_GLIDE_THRESHOLD = 6.0D;
    public static final double LANDING_BLEND_ALTITUDE = 8.0D;
    protected static final double RIDER_WATER_SURFACE_LEVEL = 62.0D;
    protected static final double RIDER_WATER_SURFACE_TOLERANCE = 2.0D;
    protected static final int RIDER_WATER_SCAN_RADIUS = 2;
    protected static final int RIDER_WATER_SCAN_DEPTH = 8;
    protected static final int DEFAULT_GROUNDED_AERIAL_RECOVERY_TICKS = 8;
    protected static final double DEFAULT_GROUNDED_AERIAL_RECOVERY_UPWARD_TOLERANCE = 0.05D;
    protected static final float DEFAULT_BARREL_ROLL_INPUT_SPEED = 0.275F;
    private static final double DUST_PARTICLE_VIEW_DISTANCE = 128.0D;
    private static final double NEAR_GROUND_DUST_SCAN_DISTANCE = 10.0D;
    private static final int NEAR_GROUND_DUST_INTERVAL = 2;
    private static final int NEAR_WATER_SPLASH_INTERVAL = 2;
    private static final int RIDER_DIVE_POSE_HOLD_TICKS = 3;
    private static final int RIDER_WATER_FLIGHT_MIN_TICKS = 55;
    private static final int RIDER_WATER_FLIGHT_MAX_TICKS = 100;
    private static final double RIDER_WATER_FLIGHT_HANDOFF_SPEED = 0.12D;
    private static final double RIDER_WATER_FLIGHT_HORIZONTAL_DRAG = 0.96D;
    private static final double RIDER_WATER_FLIGHT_VERTICAL_DRAG = 0.92D;
    private static final double RIDER_WATER_FLIGHT_SPEED_BLEED = 0.965D;
    protected static final DragonBarrelRollHelper.Config DEFAULT_BARREL_ROLL_CONFIG =
            new DragonBarrelRollHelper.Config(
                    0.88F,
                    0.30F,
                    0.04F,
                    0.005F,
                    Mth.HALF_PI
            );

    private final DragonFlightStateEvaluator.State flightModeState = new DragonFlightStateEvaluator.State();
    private final DragonFlightStateEvaluator.AnimationState flightAnimationState = new DragonFlightStateEvaluator.AnimationState();
    private final DragonFlightVisuals.DivePoseState divePoseState = new DragonFlightVisuals.DivePoseState();
    private final DragonFlightEffort flightEffort = new DragonFlightEffort();
    private final DragonFlightBlend flightBlend = new DragonFlightBlend();
    protected final DragonFlightVisuals.State flightVisualState = new DragonFlightVisuals.State();
    public int timeFlying;
    private long cruiseAfterCombatUntil;
    protected int airTicks;
    public int groundTicks;
    private Vec3 lastFlightAnimationPosition;
    private Vec3 lastDivePosePosition;
    private int lastDivePoseMovementTick;
    private final DragonCombatAim combatAim = new DragonCombatAim(this);
    private DragonCombatDecisionSupport combatDecisionSupport;
    protected final PathNavigateGround groundNav;
    protected final FlyingPathNavigation airNav;
    protected final AsyncFlightController asyncAirController;
    protected final AsyncFlightMoveControl asyncAirMoveControl;
    protected final MoveControl groundMoveControl;
    protected final DragonNavigationModeController navigationModeController;
    protected final DragonTakeoff takeoffComponent;
    protected final DragonRiderFlight riderFlightComponent;
    private int groundedAerialRecoveryTicks = 0;
    private int riderTakeoffTicks = 0;
    private int landedRecoveryTicks = 0;
    private float accumulatedRoll = 0.0F;
    private int riderLandingBlendTicks = 0;
    private int riderDiveBoostHoldTicks = 0;
    private int riderWaterFlightTransitionTicks = 0;
    private int riderWaterFlightTransitionUpdatedTick = -1;
    private double riderWaterFlightSpeedBudget = 0.0D;
    private Vec3 lastRiderFlightVelocityBeforeWater = Vec3.ZERO;
    private Vec3 lastRiderWaterFlightDampedVelocity = Vec3.ZERO;
    private double lastRiderFlightThrottleBeforeWater = 0.0D;
    private Vec3 lastRiderFlightSamplePosition = Vec3.ZERO;
    private boolean hasLastRiderFlightSamplePosition = false;
    private boolean wasRiderInWaterLastTick = false;
    private boolean riderDiving = false;
    private boolean restoringFlightState;
    private int nearGroundDustCooldown = 0;
    private int nearWaterSplashCooldown = 0;
    private boolean wasAerialForDustAtTickStart = false;
    private boolean aiWaterBreachTakeoff = false;
    private float prevSmoothedRoll = 0.0F;
    private float smoothedRoll = 0.0F;

    public DragonCombatAim getCombatAim() {
        return combatAim;
    }

    public @Nullable DragonCombatDecisionSupport getCombatDecisionSupport() {
        return combatDecisionSupport;
    }

    public DragonCombatDecisionSupport enableCombatDecisionSupport() {
        if (combatDecisionSupport == null) combatDecisionSupport = new DragonCombatDecisionSupport(this);
        return combatDecisionSupport;
    }

    protected EntityDataAccessor<Boolean> getFlyingDataAccessor() {
        return DATA_FLYING;
    }

    protected EntityDataAccessor<Boolean> getTakeoffDataAccessor() {
        return DATA_TAKEOFF;
    }

    protected EntityDataAccessor<Boolean> getHoveringDataAccessor() {
        return DATA_HOVERING;
    }

    protected EntityDataAccessor<Boolean> getLandingDataAccessor() {
        return DATA_LANDING;
    }

    protected int getFlightAnimationTransitionTicks() {
        return 1;
    }

    protected RideableFlyingDragon(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.asyncAirController = new AsyncFlightController(this);
        this.asyncAirMoveControl = new AsyncFlightMoveControl(this, this.asyncAirController);
        this.groundNav = createGroundNavigation(level);
        this.groundMoveControl = createGroundMoveControl();
        this.airNav = createAirNavigation(level, this.asyncAirController);
        configureAirNavigation(this.airNav);
        this.navigationModeController = new DragonNavigationModeController(
                new DragonNavigationModeController.Host() {
                    @Override
                    public void setActiveNavigation(PathNavigation navigation) {
                        RideableFlyingDragon.this.navigation = navigation;
                    }

                    @Override
                    public void setActiveMoveControl(MoveControl moveControl) {
                        RideableFlyingDragon.this.moveControl = moveControl;
                    }

                    @Override
                    public void afterSwitchToGround() {
                        RideableFlyingDragon.this.afterSwitchToGroundNavigation();
                    }
                },
                this.groundNav,
                this.airNav,
                this.groundMoveControl,
                this.asyncAirMoveControl
        );
        this.navigation = this.groundNav;
        this.moveControl = this.groundMoveControl;
        this.takeoffComponent = createTakeoffComponent();
        this.riderFlightComponent = createRiderFlightComponent();
    }

    @Override
    public final boolean isFlying() {
        return isDragonFlying();
    }

    public int getRiderDiveBoostHoldTicks() {
        return riderDiveBoostHoldTicks;
    }

    public boolean isHoldingRiderDiveMomentum() {
        if (level().isClientSide && !isControlledByLocalInstance()) {
            return this.entityData.get(DATA_RIDER_DIVE_MOMENTUM);
        }
        return riderDiveBoostHoldTicks > 0;
    }

    public void setRiderDiveBoostHoldTicks(int ticks) {
        riderDiveBoostHoldTicks = Math.max(0, ticks);
        if (!level().isClientSide) {
            this.entityData.set(DATA_RIDER_DIVE_MOMENTUM, riderDiveBoostHoldTicks > 0);
        }
    }

    public void tickRiderDiveBoostHold() {
        if (riderDiveBoostHoldTicks > 0) {
            setRiderDiveBoostHoldTicks(riderDiveBoostHoldTicks - 1);
        }
    }

    public void clearRiderDiveBoostHold() {
        setRiderDiveBoostHoldTicks(0);
    }

    public void updateRiderDivingState(Player rider, boolean diving, double diveIntensity) {
        boolean wasDiving = riderDiving;
        riderDiving = diving;
        if (wasDiving && !diving) {
            onRiderDiveExited(rider, diveIntensity);
        }
    }

    public boolean isRiderDiving() {
        return riderDiving;
    }

    protected void onRiderDiveExited(Player rider, double diveIntensity) {
    }

    private void updateServerRiderDiveInput(Player player, float forward, boolean locked) {
        if (level().isClientSide || locked || !isFlying()) {
            updateRiderDivingState(player, false, 0.0D);
            return;
        }
        float pitchRadians = DragonRiderControllerHelper.resolveRiderPitchRadians(
                this,
                player,
                getRiderKeyPitchDegrees()
        );
        double diveIntensity = DragonRiderFlightController.diveIntensity(pitchRadians);
        boolean diving = forward > 0.01F && diveIntensity > 0.0D;
        if (diving) {
            setRiderDiveBoostHoldTicks(DragonRiderFlightController.DIVE_EXIT_BOOST_HOLD_TICKS);
        }
        updateRiderDivingState(player, diving, diveIntensity);
    }

    @Override
    public void resetRiderFlightThrottle() {
        super.resetRiderFlightThrottle();
        clearRiderDiveBoostHold();
        riderDiving = false;
    }

    @Override
    public EnumSet<DragonMovementCapability> movementCapabilities() {
        return EnumSet.of(DragonMovementCapability.WALK, DragonMovementCapability.FLY);
    }

    @Override
    public boolean canRiderShiftDismount() {
        if (!super.canRiderShiftDismount()) {
            return false;
        }
        boolean groundedAndStable = onGround()
                && !isFlying()
                && !isTakeoff()
                && !isLanding()
                && !isHovering();
        return isInWaterOrBubble() || isInLava() || groundedAndStable;
    }

    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level level) {
        return new PathNavigateGround(this, level);
    }

    protected PathNavigateGround createGroundNavigation(Level level) {
        return new PathNavigateGround(this, level);
    }

    protected MoveControl createGroundMoveControl() {
        return new MoveControl(this);
    }

    @Override
    protected void applyRiderMovementInput(Player player, float forward, float strafe, boolean locked) {
        super.applyRiderMovementInput(player, forward, strafe, locked);
        updateServerRiderDiveInput(player, forward, locked);
    }

    protected FlyingPathNavigation createAirNavigation(Level level, AsyncFlightController controller) {
        return new AsyncFlyingPathNavigation(this, level, controller) {
            @Override
            public boolean isStableDestination(@NotNull BlockPos pos) {
                return !this.level.getBlockState(pos.below()).isAir();
            }
        };
    }

    protected void configureAirNavigation(FlyingPathNavigation navigation) {
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        navigation.setCanPassDoors(false);
    }

    protected void afterSwitchToGroundNavigation() {
        if (onGround()) {
            setDeltaMovement(Vec3.ZERO);
            hasImpulse = false;
        } else {
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.x * 0.25D, motion.y, motion.z * 0.25D);
        }
    }

    public void switchToAirNavigation() {
        this.navigationModeController.switchToAir();
    }

    public void switchToGroundNavigation() {
        this.navigationModeController.switchToGround();
    }

    private DragonTakeoff createTakeoffComponent() {
        return new DragonTakeoff(new DragonTakeoff.Host() {
            @Override
            public Level level() { return RideableFlyingDragon.this.level(); }

            @Override
            public boolean isFlying() { return RideableFlyingDragon.this.isFlying(); }

            @Override
            public void setFlying(boolean value) { RideableFlyingDragon.this.setFlying(value); }

            @Override
            public void setTakeoff(boolean value) { RideableFlyingDragon.this.setTakeoff(value); }

            @Override
            public void setHovering(boolean value) { RideableFlyingDragon.this.setHovering(value); }

            @Override
            public void setLanding(boolean value) { RideableFlyingDragon.this.setLanding(value); }

            @Override
            public void switchToAirNavigation() { RideableFlyingDragon.this.switchToAirNavigation(); }

            @Override
            public Vec3 getDeltaMovement() { return RideableFlyingDragon.this.getDeltaMovement(); }

            @Override
            public void setDeltaMovement(Vec3 movement) { RideableFlyingDragon.this.setDeltaMovement(movement); }

            @Override
            public void markImpulse() { RideableFlyingDragon.this.hasImpulse = true; }

            @Override
            public void onTakeoffStarted() { RideableFlyingDragon.this.onTakeoffStarted(); }

            @Override
            public void onTakeoffEnded() { RideableFlyingDragon.this.onTakeoffEnded(); }

            @Override
            public int getTakeoffLiftDelayTicks() { return RideableFlyingDragon.this.getTakeoffLiftDelayTicks(); }
        });
    }

    private DragonRiderFlight createRiderFlightComponent() {
        return new DragonRiderFlight(new DragonRiderFlight.Host() {
            @Override
            public Entity asEntity() { return RideableFlyingDragon.this; }

            @Override
            public Level level() { return RideableFlyingDragon.this.level(); }

            @Override
            public AABB getBoundingBox() { return RideableFlyingDragon.this.getBoundingBox(); }

            @Override
            public boolean isVehicle() { return RideableFlyingDragon.this.isVehicle(); }

            @Override
            public boolean isFlying() { return RideableFlyingDragon.this.isFlying(); }

            @Override
            public boolean isTakeoff() { return RideableFlyingDragon.this.isTakeoff(); }

            @Override
            public boolean isGoingUp() { return RideableFlyingDragon.this.isGoingUp(); }

            @Override
            public boolean isUnderWater() { return RideableFlyingDragon.this.isUnderWater(); }

            @Override
            public boolean isInWaterOrBubble() { return RideableFlyingDragon.this.isInWaterOrBubble(); }

            @Override
            public boolean isInLava() { return RideableFlyingDragon.this.isInLava(); }

            @Override
            public boolean isTame() { return RideableFlyingDragon.this.isTame(); }

            @Override
            public boolean hasControllingRider() { return RideableFlyingDragon.this.getControllingPassenger() instanceof Player; }

            @Override
            public boolean canTakeoff() { return RideableFlyingDragon.this.canTakeoff(); }

            @Override
            public void setFlying(boolean value) { RideableFlyingDragon.this.setFlying(value); }

            @Override
            public void setHovering(boolean value) { RideableFlyingDragon.this.setHovering(value); }

            @Override
            public void setLanding(boolean value) { RideableFlyingDragon.this.setLanding(value); }

            @Override
            public void switchToAirNavigation() { RideableFlyingDragon.this.switchToAirNavigation(); }

            @Override
            public void setGoingUp(boolean value) { RideableFlyingDragon.this.setGoingUp(value); }

            @Override
            public void setGoingDown(boolean value) { RideableFlyingDragon.this.setGoingDown(value); }

            @Override
            public void stopNavigation() { RideableFlyingDragon.this.getNavigation().stop(); }

            @Override
            public void startTakeoffSequence(double minUpwardVelocity, int animationTicks) {
                RideableFlyingDragon.this.startTakeoffSequence(minUpwardVelocity, animationTicks);
            }

            @Override
            public void startWaterBreachTakeoffSequence(double minUpwardVelocity, int animationTicks) {
                RideableFlyingDragon.this.startRiderWaterBreachTakeoffSequence(minUpwardVelocity, animationTicks);
            }

            @Override
            public Vec3 getDeltaMovement() { return RideableFlyingDragon.this.getDeltaMovement(); }

            @Override
            public void setDeltaMovement(Vec3 movement) { RideableFlyingDragon.this.setDeltaMovement(movement); }

            @Override
            public void markImpulse() { RideableFlyingDragon.this.hasImpulse = true; }

            @Override
            public long getGameTime() { return RideableFlyingDragon.this.level().getGameTime(); }

            @Override
            public long getLastLandingGameTime() { return RideableFlyingDragon.this.getLastLandingGameTime(); }

            @Override
            public boolean isTakeoffLocked() { return RideableFlyingDragon.this.isRiderTakeoffLocked(); }

            @Override
            public void onManualTakeoffStart() { RideableFlyingDragon.this.onManualRiderTakeoffStart(); }

            @Override
            public void setRiderTakeoffTicks(int ticks) { RideableFlyingDragon.this.setRiderTakeoffTicks(ticks); }
        }, getRiderFlightConfig());
    }

    protected DragonRiderFlight.Config getRiderFlightConfig() {
        return new DragonRiderFlight.Config(true, 0, 0.55D, 0, 0.45D, 0);
    }

    protected long getLastLandingGameTime() {
        return Long.MIN_VALUE;
    }

    protected boolean isRiderTakeoffLocked() {
        return false;
    }

    protected void onManualRiderTakeoffStart() {
    }

    public void startTakeoffSequence(double minUpwardVelocity, int animationTicks) {
        if (isMovementInputRestricted()) return;
        if (!canStartTakeoffSequence()) {
            return;
        }
        takeoffComponent.startTakeoff(animationTicks, minUpwardVelocity);
    }

    protected boolean canStartTakeoffSequence() {
        return canTakeoff();
    }

    public void startRiderWaterBreachTakeoffSequence(double minUpwardVelocity, int animationTicks) {
        if (isMovementInputRestricted()) return;
        if (!canStartRiderWaterBreachTakeoffSequence()) {
            return;
        }
        takeoffComponent.startTakeoff(animationTicks, minUpwardVelocity);
    }

    public void startAiWaterBreachTakeoffSequence(double minUpwardVelocity, int animationTicks) {
        if (isMovementInputRestricted()) return;
        if (!canStartAiWaterBreachTakeoffSequence()) {
            return;
        }
        this.aiWaterBreachTakeoff = true;
        this.setGoingUp(true);
        this.setGoingDown(false);
        takeoffComponent.startTakeoff(animationTicks, minUpwardVelocity);
    }

    public boolean canStartAiWaterBreachTakeoffSequence() {
        return !isBaby()
                && isAlive()
                && canFly()
                && !isVehicle()
                && !isFlying()
                && !isTakeoff()
                && !takeoffComponent.isActive()
                && !isPassenger()
                && getActiveAbility() == null
                && (isInWaterOrBubble() || isInLava());
    }

    protected boolean isAiWaterBreachTakeoffActive() {
        return this.aiWaterBreachTakeoff && this.takeoffComponent.isActive()
                && !isVehicle() && !isPassenger();
    }

    private void clearAiWaterBreachTakeoff() {
        if (!this.aiWaterBreachTakeoff) return;
        this.aiWaterBreachTakeoff = false;
        if (!isVehicle() && !isPassenger()) setGoingUp(false);
    }

    protected boolean canStartRiderWaterBreachTakeoffSequence() {
        return !isBaby()
                && isAlive()
                && isTame()
                && isVehicle()
                && !isFlying()
                && !isRiderTakeoffLocked()
                && (isInWaterOrBubble() || isInLava())
                && !isUnderWater()
                && isGoingUp()
                && hasRiderBreachTakeoffClearance()
                && !isRiderWaterBreachTakeoffBlocked();
    }

    protected boolean isRiderWaterBreachTakeoffBlocked() {
        return false;
    }

    protected void startRiderFallRecoveryTakeoffSequence(double minUpwardVelocity, int animationTicks) {
        if (isMovementInputRestricted()) return;
        if (!canRecoverRiderTakeoffFromFall()) {
            return;
        }
        takeoffComponent.startTakeoff(animationTicks, minUpwardVelocity);
    }

    protected void onTakeoffStarted() {
    }

    protected void onTakeoffEnded() {
    }

    @Override
    protected boolean isDragonFlying() {
        return this.entityData.get(getFlyingDataAccessor());
    }

    @Override
    public boolean isTakeoff() {
        return this.entityData.get(getTakeoffDataAccessor());
    }

    @Override
    public boolean isHovering() {
        return this.entityData.get(getHoveringDataAccessor());
    }

    @Override
    public boolean isLanding() {
        return this.entityData.get(getLandingDataAccessor());
    }

    @Override
    public void setFlying(boolean flying) {
        if (flying && usesGravityWhenMovementRestricted() && isMovementInputRestricted()) return;
        boolean requestedFlying = normalizeFlyingStateRequest(flying);
        if (!canApplyFlyingState(requestedFlying)) {
            return;
        }
        boolean wasFlying = isFlying();
        if (requestedFlying == wasFlying && !shouldReapplyUnchangedFlyingState(requestedFlying)) {
            return;
        }
        if (requestedFlying && !wasFlying && !restoringFlightState && shouldRedirectFlyingStartToTakeoff()) {
            startTakeoffSequence(getRedirectedFlyingTakeoffVelocity(), getRedirectedFlyingTakeoffTicks());
            return;
        }

        this.entityData.set(getFlyingDataAccessor(), requestedFlying);
        afterFlyingDataSet(wasFlying, requestedFlying);

        if (wasFlying == requestedFlying && !shouldReapplyUnchangedFlyingState(requestedFlying)) {
            return;
        }
        if (wasFlying != requestedFlying || shouldReapplyUnchangedFlyingState(requestedFlying)) {
            onFlyingStateChanged(wasFlying, requestedFlying);
        }
    }

    protected boolean normalizeFlyingStateRequest(boolean flying) {
        return flying;
    }

    protected boolean canApplyFlyingState(boolean flying) {
        return true;
    }

    protected boolean shouldRedirectFlyingStartToTakeoff() {
        return !isTakeoff() && onGround();
    }

    protected double getRedirectedFlyingTakeoffVelocity() {
        return 0.12D;
    }

    protected int getRedirectedFlyingTakeoffTicks() {
        return 20;
    }

    protected boolean shouldReapplyUnchangedFlyingState(boolean flying) {
        return false;
    }

    protected void afterFlyingDataSet(boolean wasFlying, boolean flying) {
    }

    protected void onFlyingStateChanged(boolean wasFlying, boolean flying) {
        if (wasFlying != flying) {
            setAccelerating(false);
        }
        if (flying) {
            onFlyingStarted();
        } else {
            onFlyingStopped();
        }
    }

    protected void onFlyingStarted() {
        switchToAirNavigation();
        setRunning(false);
    }

    protected void onFlyingStopped() {
        clearAiWaterBreachTakeoff();
        takeoffComponent.clear();
        if (!isLanding()) {
            switchToGroundNavigation();
        }
    }

    @Override
    protected DragonLocomotionMode resolveLocomotionMode() {
        if (isInWaterOrBubble() || isInLava()) {
            return DragonLocomotionMode.WATER;
        }
        if (isAerial()) {
            return DragonLocomotionMode.AIR;
        }
        return DragonLocomotionMode.GROUND;
    }

    @Override
    protected void onExitLocomotionMode(DragonLocomotionMode previousMode, DragonLocomotionMode nextMode) {
        super.onExitLocomotionMode(previousMode, nextMode);
        if (previousMode == DragonLocomotionMode.AIR && nextMode != DragonLocomotionMode.AIR) {
            if (!level().isClientSide
                    && nextMode == DragonLocomotionMode.WATER
                    && !isVehicle()) {
                completeAiWaterHandoff();
            } else {
                this.asyncAirController.clearAllWaypoints();
            }
        }
    }

    public void completeAiWaterHandoff() {
        if (level().isClientSide || isVehicle() || isAiWaterBreachTakeoffActive()) {
            return;
        }
        this.asyncAirController.clearAllWaypoints();
        forceClearAerialStateForRiderWaterHandoff();
    }

    @Override
    protected void onEnterLocomotionMode(DragonLocomotionMode mode, DragonLocomotionMode previousMode) {
        super.onEnterLocomotionMode(mode, previousMode);
        if (mode == DragonLocomotionMode.WATER) {
            this.asyncAirController.clearAllWaypoints();
            this.getNavigation().stop();
        }
    }

    protected void clearAerialStateFlags() {
        setFlying(false);
        setTakeoff(false);
        setLanding(false);
        setHovering(false);
    }

    @Override
    protected void onMovementInputRestricted() {
        super.onMovementInputRestricted();
        if (usesGravityWhenMovementRestricted() && !level().isClientSide && isAerial()) {
            clearAerialStateAndUseGroundNavigation();
        }
    }

    public void clearAerialStateForInterrupt() {
        clearAerialStateFlags();
        clearTakeoffState();
    }

    protected void clearAerialStateAndUseGroundNavigation() {
        clearAerialStateForInterrupt();
        switchToGroundNavigation();
    }

    protected void forceClearAerialStateForRiderWaterHandoff() {
        clearAerialStateAndUseGroundNavigation();
        if (isFlying()) {
            boolean wasFlying = true;
            this.entityData.set(getFlyingDataAccessor(), false);
            afterFlyingDataSet(wasFlying, false);
            onFlyingStateChanged(wasFlying, false);
        }
        resetRiderFlightThrottle();
        setNoGravity(false);
    }

    @Override
    public void setTakeoff(boolean takeoff) {
        boolean requestedTakeoff = normalizeTakeoffStateRequest(takeoff);
        boolean wasTakeoff = isTakeoff();
        this.entityData.set(getTakeoffDataAccessor(), requestedTakeoff);
        if (requestedTakeoff && !wasTakeoff) {
            clearRiderDiveBoostHold();
        }
        if (!requestedTakeoff && takeoffComponent.isActive()) {
            takeoffComponent.clear();
            return;
        }
        if (shouldRunTakeoffStateStarted(wasTakeoff, requestedTakeoff) && !level().isClientSide) {
            if (shouldSpawnFlightDustEffects()) {
                spawnGroundDustBurst(48, 0.65D);
            }
            onTakeoffStateStarted();
        }
    }

    protected boolean normalizeTakeoffStateRequest(boolean takeoff) {
        return takeoff;
    }

    protected boolean shouldRunTakeoffStateStarted(boolean wasTakeoff, boolean takeoff) {
        return takeoff && !wasTakeoff;
    }

    protected void onTakeoffStateStarted() {
    }

    protected boolean shouldSpawnFlightDustEffects() {
        return true;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DIVE_POSE_TARGET, 0.0F);
        this.entityData.define(DATA_RIDER_DIVE_MOMENTUM, false);
        this.entityData.define(DATA_FLIGHT_EFFORT, 0.0F);
        this.entityData.define(DATA_WINGBEAT_PHASE, 0.0F);
    }

    @Override
    public final void tick() {
        beforeFlightTick();
        wasAerialForDustAtTickStart = isAerial();
        super.tick();
        tickDivePose();
        tickRiderWaterFlightEntrySampling();
        tickServerRiderDiveInput();
        tickRiderDiveBoostHoldState();
        tickNearGroundFlightDust();
        tickNearWaterFlightSplash();
        tickFlightAnimationEffort();
        tickFlightBlend();
        tickFlightLifecycle();
        afterFlightTick();
        if (this instanceof DragonPartProvider parts) {
            parts.updateDragonParts();
        }
    }

    protected void beforeFlightTick() {
    }

    protected void afterFlightTick() {
    }

    /**
     * Default lifecycle for a simple flier. Species with interleaved ability updates can override
     * this hook and use the same stages at their existing points in the tick.
     */
    protected void tickFlightLifecycle() {
        tickRiderControlLock();
        tickFlightOrientation();
        if (!level().isClientSide) {
            tickFlightTakeoff();
            tickFlightGroundContact();
            tickFlightContactCounters();
            tickFlightDuration();
            syncFlightAnimationState();
        }
        tickFlightNavigationState();
        tickAsyncFlightNavigation();
        if (!level().isClientSide) {
            tickAnimationStates();
        }
    }

    protected final void tickFlightTakeoff() {
        tickStandardTakeoffAndGroundedAerialRecovery();
        tickRiderTakeoff();
    }

    protected final void tickFlightDuration() {
        timeFlying = isFlying() ? timeFlying + 1 : 0;
    }

    protected final void tickFlightContactCounters() {
        if (isFlying()) {
            airTicks++;
            groundTicks = 0;
        } else {
            groundTicks++;
            airTicks = 0;
        }
    }

    protected final void tickFlightOrientation() {
        DragonFlightVisuals.tickBanking(getFlightVisualState(), shouldBankDuringFlight(),
                horizontalCollision, verticalCollision, getYRot(), yRotO);
        afterFlightBanking();
        if (pitchBeforeFlightRoll()) {
            tickFlightPitch();
            tickBarrelRollLogic();
        } else {
            tickBarrelRollLogic();
            tickFlightPitch();
        }
    }

    protected boolean shouldBankDuringFlight() {
        return isFlying() && !isLanding() && !isHovering();
    }

    protected void afterFlightBanking() {
    }

    protected boolean pitchBeforeFlightRoll() {
        return false;
    }

    protected void tickFlightPitch() {
        tickStandardPitchingLogic();
    }

    /** Ground contact outside a planned landing still retires the ordinary flight state. */
    protected final void tickFlightGroundContact() {
        if (level().isClientSide) return;
        boolean grounded = onGround() && !isInWater();
        if (isFlying()) {
            fallDistance = 0.0F;
            if (grounded && !isTakeoff()) {
                if (isLanding()) completeAiLanding();
                else onFlightGroundedWithoutLanding();
            }
        } else if (isLanding() && grounded) {
            completeAiLanding();
        } else if (!isLanding()) {
            onGroundedFlightIdle();
        }
    }

    protected void onFlightGroundedWithoutLanding() {
        setLanding(false);
        setFlying(false);
    }

    protected void onGroundedFlightIdle() {
    }

    protected final void tickFlightNavigationState() {
        if (isMovementInputRestricted()) restrictMovementInput();
        setNoGravity(isFlying() || isTakeoff() || isHovering() || isLanding());
        switch (getFlightNavigationPolicy()) {
            case FOLLOW_FLIGHT_STATE -> {
                if (isAerial()) switchToAirNavigation();
                else switchToGroundNavigation();
            }
            case GROUND_FALLBACK -> {
                if (!isFlying() && !isTakeoff() && !isLanding() && isUsingAirNavigation()) {
                    switchToGroundNavigation();
                }
            }
            case KEEP_CURRENT -> { }
        }
    }

    protected FlightNavigationPolicy getFlightNavigationPolicy() {
        return FlightNavigationPolicy.FOLLOW_FLIGHT_STATE;
    }

    protected enum FlightNavigationPolicy {
        FOLLOW_FLIGHT_STATE, GROUND_FALLBACK, KEEP_CURRENT
    }

    private void tickDivePose() {
        boolean aerial = isFlying() || isLanding() || isTakeoff();
        float target;
        if (!level().isClientSide) {
            target = sampleServerDivePoseTarget(aerial);
            this.entityData.set(DATA_DIVE_POSE_TARGET, target);
        } else if (isControlledByLocalInstance()) {
            target = DragonFlightVisuals.computeDivePoseTarget(aerial, getDeltaMovement());
        } else {
            target = aerial ? this.entityData.get(DATA_DIVE_POSE_TARGET) : 0.0F;
        }
        DragonFlightVisuals.tickDivePose(divePoseState, target);
    }

    private float sampleServerDivePoseTarget(boolean aerial) {
        if (!(getControllingPassenger() instanceof Player) || !aerial) {
            lastDivePosePosition = null;
            return aerial ? computeAiDivePoseTarget(getDeltaMovement()) : 0.0F;
        }
        Vec3 current = position();
        Vec3 previous = lastDivePosePosition;
        if (current.equals(previous)) {
            // Vehicle movement packets can straddle server ticks during a continuous dive.
            return tickCount - lastDivePoseMovementTick <= RIDER_DIVE_POSE_HOLD_TICKS
                    ? this.entityData.get(DATA_DIVE_POSE_TARGET) : 0.0F;
        }
        lastDivePosePosition = current;
        lastDivePoseMovementTick = tickCount;
        return previous == null ? 0.0F : DragonFlightVisuals.computeDivePoseTarget(true, current.subtract(previous));
    }

    protected float computeAiDivePoseTarget(Vec3 velocity) {
        return DragonFlightVisuals.computeDivePoseTarget(true, velocity);
    }

    private void tickServerRiderDiveInput() {
        if (level().isClientSide) {
            return;
        }
        if (getControllingPassenger() instanceof Player player) {
            updateServerRiderDiveInput(player, getLastRiderForward(), areRiderControlsLocked());
        } else if (riderDiving) {
            updateRiderDivingState(null, false, 0.0D);
        }
    }

    private void tickRiderDiveBoostHoldState() {
        if (riderDiveBoostHoldTicks <= 0) {
            return;
        }
        if (!isFlying()) {
            clearRiderDiveBoostHold();
            riderDiving = false;
            return;
        }
        tickRiderDiveBoostHold();
    }

    protected void spawnGroundDustBurst(int count, double radiusScale) {
        if (!(level() instanceof ServerLevel serverLevel) || isInWaterOrBubble() || isInLava()) {
            return;
        }

        RandomSource random = getRandom();
        double radius = Math.max(getBbWidth() * radiusScale, 1.35D);
        double y = getBoundingBox().minY + 0.08D;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = radius * (0.3D + random.nextDouble());
            double x = getX() + Math.cos(angle) * distance;
            double z = getZ() + Math.sin(angle) * distance;
            double speed = 0.28D + random.nextDouble() * 0.34D;
            double xSpeed = Math.cos(angle) * speed;
            double zSpeed = Math.sin(angle) * speed;
            double ySpeed = 0.08D + random.nextDouble() * 0.14D;
            sendNearbyDragonDustParticle(serverLevel, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }

    private void tickNearGroundFlightDust() {
        if (level().isClientSide || !shouldSpawnFlightDustEffects() || !isAerial() || isTakeoff() || isLanding() || isInWaterOrBubble() || isInLava()) {
            nearGroundDustCooldown = 0;
            return;
        }

        if (nearGroundDustCooldown > 0) {
            nearGroundDustCooldown--;
            return;
        }
        nearGroundDustCooldown = NEAR_GROUND_DUST_INTERVAL;

        Vec3 ground = findDustGroundPosition();
        if (ground == null) {
            return;
        }

        spawnNearGroundFlightDust(ground);
    }

    private void tickNearWaterFlightSplash() {
        if (level().isClientSide || !shouldSpawnFlightDustEffects() || !isAerial() || isTakeoff() || isLanding() || isInWaterOrBubble() || isInLava()) {
            nearWaterSplashCooldown = 0;
            return;
        }

        if (nearWaterSplashCooldown > 0) {
            nearWaterSplashCooldown--;
            return;
        }
        nearWaterSplashCooldown = NEAR_WATER_SPLASH_INTERVAL;

        Vec3 water = findWaterSurfacePosition();
        if (water == null) {
            return;
        }

        spawnNearWaterFlightWake(water);
    }

    private Vec3 findDustGroundPosition() {
        AABB box = getBoundingBox();
        double[] sampleX = {getX(), box.minX + 0.35D, box.maxX - 0.35D};
        double[] sampleZ = {getZ(), box.minZ + 0.35D, box.maxZ - 0.35D};
        int startY = Mth.floor(box.minY);
        int stopY = Math.max(level().getMinBuildHeight(), startY - Mth.ceil(NEAR_GROUND_DUST_SCAN_DISTANCE));

        Vec3 best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (double x : sampleX) {
            for (double z : sampleZ) {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), startY, Mth.floor(z));
                for (int y = startY; y >= stopY; y--) {
                    pos.setY(y);
                    BlockState state = level().getBlockState(pos);
                    if (!state.getFluidState().isEmpty()) {
                        return null;
                    }

                    VoxelShape shape = state.getCollisionShape(level(), pos);
                    if (shape.isEmpty()) {
                        continue;
                    }

                    double groundY = y + shape.max(Direction.Axis.Y);
                    double distance = box.minY - groundY;
                    if (distance >= -0.25D && distance < bestDistance) {
                        bestDistance = distance;
                        best = new Vec3(x, groundY, z);
                    }
                    break;
                }
            }
        }
        return best;
    }

    private Vec3 findWaterSurfacePosition() {
        AABB box = getBoundingBox();
        double[] sampleX = {getX(), box.minX + 0.35D, box.maxX - 0.35D};
        double[] sampleZ = {getZ(), box.minZ + 0.35D, box.maxZ - 0.35D};
        int startY = Mth.floor(box.minY);
        int stopY = Math.max(level().getMinBuildHeight(), startY - Mth.ceil(NEAR_GROUND_DUST_SCAN_DISTANCE));

        Vec3 best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double x : sampleX) {
            for (double z : sampleZ) {
                for (int y = startY; y >= stopY; y--) {
                    pos.set(Mth.floor(x), y, Mth.floor(z));
                    FluidState state = level().getFluidState(pos);
                    if (!state.is(FluidTags.WATER)) {
                        continue;
                    }

                    FluidState above = level().getFluidState(pos.above());
                    if (above.is(FluidTags.WATER)) {
                        continue;
                    }

                    double surfaceY = y + state.getHeight(level(), pos);
                    double distance = box.minY - surfaceY;
                    if (distance >= -0.25D && distance < bestDistance) {
                        bestDistance = distance;
                        best = new Vec3(x, surfaceY, z);
                    }
                    break;
                }
            }
        }
        return best;
    }

    private void spawnNearGroundFlightDust(Vec3 ground) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        RandomSource random = getRandom();
        Vec3 velocity = getDeltaMovement();
        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        double positionDeltaX = getX() - xo;
        double positionDeltaZ = getZ() - zo;
        if (horizontal.lengthSqr() <= 1.0E-5D && positionDeltaX * positionDeltaX + positionDeltaZ * positionDeltaZ > 1.0E-5D) {
            horizontal = new Vec3(positionDeltaX, 0.0D, positionDeltaZ);
        }
        Vec3 drift = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize().scale(-0.08D) : Vec3.ZERO;
        double radius = Math.max(getBbWidth() * 0.42D, 0.9D);

        for (int i = 0; i < 9; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = radius * random.nextDouble();
            double x = ground.x + Math.cos(angle) * distance;
            double z = ground.z + Math.sin(angle) * distance;
            double xSpeed = drift.x + Math.cos(angle) * (0.04D + random.nextDouble() * 0.07D);
            double zSpeed = drift.z + Math.sin(angle) * (0.04D + random.nextDouble() * 0.07D);
            double ySpeed = 0.03D + random.nextDouble() * 0.06D;
            sendNearbyDragonDustParticle(serverLevel, x, ground.y + 0.08D, z, xSpeed, ySpeed, zSpeed);
        }
    }

    private void spawnNearWaterFlightWake(Vec3 water) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        RandomSource random = getRandom();
        Vec3 velocity = getDeltaMovement();
        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        double positionDeltaX = getX() - xo;
        double positionDeltaZ = getZ() - zo;
        if (horizontal.lengthSqr() <= 1.0E-5D && positionDeltaX * positionDeltaX + positionDeltaZ * positionDeltaZ > 1.0E-5D) {
            horizontal = new Vec3(positionDeltaX, 0.0D, positionDeltaZ);
        }
        Vec3 direction = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : getLookAngle();
        direction = new Vec3(direction.x, 0.0D, direction.z);
        if (direction.lengthSqr() <= 1.0E-5D) {
            direction = Vec3.directionFromRotation(0.0F, getYRot());
        }
        direction = direction.normalize();
        Vec3 right = new Vec3(-direction.z, 0.0D, direction.x);
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        double radius = Math.max(getBbWidth() * 0.35D, 0.85D);
        int count = Math.max(1, Math.min(3, Mth.ceil(getBbWidth() * 0.45D)));

        for (int i = 0; i < count; i++) {
            double lateral = (random.nextDouble() - 0.5D) * radius * 2.0D;
            double trailing = -random.nextDouble() * Math.max(getBbWidth() * 0.65D, 1.2D);
            Vec3 pos = water.add(right.scale(lateral)).add(direction.scale(trailing));
            float scale = (float) Math.max(1.1D, getBbWidth() * (0.45D + random.nextDouble() * 0.18D));
            serverLevel.addFreshEntity(new DragonWaterSplashEntity(serverLevel, pos.add(0.0D, 0.025D, 0.0D), yaw, scale));
        }
    }

    private void sendNearbyDragonDustParticle(ServerLevel serverLevel, double x, double y, double z,
                                              double xSpeed, double ySpeed, double zSpeed) {
        double maxDistanceSqr = DUST_PARTICLE_VIEW_DISTANCE * DUST_PARTICLE_VIEW_DISTANCE;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(x, y, z) <= maxDistanceSqr || player.distanceToSqr(this) <= maxDistanceSqr) {
                serverLevel.sendParticles(player, ModParticles.DRAGON_DUST.get(), true,
                        x, y, z, 0, xSpeed, ySpeed, zSpeed, 1.0D);
            }
        }
    }

    @Override
    public void setHovering(boolean hovering) {
        this.entityData.set(getHoveringDataAccessor(), normalizeHoveringStateRequest(hovering));
    }

    protected boolean normalizeHoveringStateRequest(boolean hovering) {
        return hovering;
    }

    @Override
    public void setLanding(boolean landing) {
        if (!canApplyLandingState(landing)) {
            return;
        }
        this.entityData.set(getLandingDataAccessor(), landing);
        onLandingDataSet(landing);
    }

    protected boolean canApplyLandingState(boolean landing) {
        return !(landing && onGround() && !isFlying() && !isTakeoff());
    }

    protected void onLandingDataSet(boolean landing) {
        if (landing) {
            setHovering(false);
            setTakeoff(false);
        }
    }

    @Override
    protected void afterPrepareForMounting() {
        super.afterPrepareForMounting();
        setLanding(false);
        getNavigation().stop();
    }

    protected int getTakeoffLiftDelayTicks() {
        return 0;
    }

    protected void tickStandardTakeoffAndGroundedAerialRecovery() {
        if (!level().isClientSide && !isVehicle() && !isPassenger() && isTakeoff() && !onGround()
                && !getAIMovement().flightSpace().takeoffHeadroomClear(1.5D)) {
            // A short takeoff lift must not keep pushing into a nearby cave ceiling.
            takeoffComponent.clear();
            setDeltaMovement(getDeltaMovement().x, Math.min(0.0D, getDeltaMovement().y), getDeltaMovement().z);
        }
        takeoffComponent.tick();
        if (!takeoffComponent.isActive()) clearAiWaterBreachTakeoff();
        tickStandardLandedRecovery();
        if (completeLandingOnGroundContact()) {
            groundedAerialRecoveryTicks = 0;
            return;
        }
        groundedAerialRecoveryTicks = shouldSkipGroundedAerialRecovery()
                ? 0
                : DragonGroundedAerialRecovery.tick(
                        level(),
                        onGround(),
                        isInWaterOrBubble(),
                        isInLava(),
                        isTakeoff(),
                        isFlying(),
                        isHovering(),
                        isLanding(),
                        shouldIgnoreGroundedTakeoffRecovery(),
                        getDeltaMovement(),
                        groundedAerialRecoveryTicks,
                        getGroundedAerialRecoveryGraceTicks(),
                        getGroundedAerialRecoveryUpwardVelocityTolerance(),
                        this::completeGroundedAerialRecoveryLanding
                );
    }

    protected boolean completeLandingOnGroundContact() {
        if (level().isClientSide || !isLanding() || !onGround()) {
            return false;
        }
        completeAiLanding();
        return true;
    }

    @Override
    public final void completeAiLanding() {
        if (level().isClientSide || !isAerial()) {
            return;
        }
        completeGroundedAerialRecoveryLanding();
    }

    protected void completeGroundedAerialRecoveryLanding() {
        markLandedNow();
    }

    protected boolean shouldSkipGroundedAerialRecovery() {
        return false;
    }

    protected void startStandardLandedRecovery(int ticks) {
        if (level().isClientSide) {
            return;
        }
        landedRecoveryTicks = Math.max(0, ticks);
        holdStandardLandedRecoveryMovement();
    }

    protected boolean isStandardLandedRecoveryActive() {
        return landedRecoveryTicks > 0
                && !isFlying()
                && !isTakeoff()
                && !isLanding()
                && !isHovering();
    }

    public final boolean isAiLandingRecoveryActive() {
        return !isVehicle() && isStandardLandedRecoveryActive();
    }

    public final void keepCruisingAfterCombat(int ticks) {
        cruiseAfterCombatUntil = level().getGameTime() + ticks;
    }

    public final boolean isKeepingCruiseAfterCombat() {
        return level().getGameTime() < cruiseAfterCombatUntil;
    }

    protected int clampGroundMoveStateForLandedRecovery(int state) {
        return isStandardLandedRecoveryActive() ? 0 : state;
    }

    protected void tickStandardLandedRecovery() {
        if (level().isClientSide || landedRecoveryTicks <= 0) {
            return;
        }
        if (!isStandardLandedRecoveryActive()) {
            landedRecoveryTicks = 0;
            onStandardLandedRecoveryFinished();
            return;
        }

        holdStandardLandedRecoveryMovement();
        landedRecoveryTicks--;
        if (landedRecoveryTicks <= 0) {
            onStandardLandedRecoveryFinished();
        }
    }

    protected void onStandardLandedRecoveryFinished() {
    }

    private void holdStandardLandedRecoveryMovement() {
        if (level().isClientSide) {
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        super.setGroundMoveStateFromAI(0);
    }

    @Override
    public void setGroundMoveStateFromAI(int state) {
        super.setGroundMoveStateFromAI(clampGroundMoveStateForLandedRecovery(state));
    }

    protected boolean shouldIgnoreGroundedTakeoffRecovery() {
        return false;
    }

    protected int getGroundedAerialRecoveryGraceTicks() {
        return DEFAULT_GROUNDED_AERIAL_RECOVERY_TICKS;
    }

    protected double getGroundedAerialRecoveryUpwardVelocityTolerance() {
        return DEFAULT_GROUNDED_AERIAL_RECOVERY_UPWARD_TOLERANCE;
    }

    public boolean isFallingForAnimation() {
        return DragonFallRecovery.isFallingForAnimation(
                isVehicle(),
                isFlying(),
                isTakeoff(),
                isLanding(),
                isHovering(),
                onGround(),
                isInWaterOrBubble(),
                isInLava(),
                this.fallDistance,
                getDeltaMovement()
        );
    }

    protected boolean isUsingAirNavigation() {
        return this.navigationModeController.isUsingAirNavigation();
    }

    public boolean isFlightControllerStuck() {
        if (!isUsingAirNavigation()) {
            return false;
        }
        AsyncFlightController.PathState state = this.asyncAirController.getState();
        return state == AsyncFlightController.PathState.STUCK
                || state == AsyncFlightController.PathState.FAILED;
    }

    public boolean isFlightControllerRetrying() {
        return isUsingAirNavigation()
                && this.asyncAirController.getState() == AsyncFlightController.PathState.STUCK;
    }

    public boolean isFlightControllerFailed() {
        return isUsingAirNavigation()
                && this.asyncAirController.hasFailed();
    }

    protected void tickAsyncFlightNavigation() {
        if (!level().isClientSide
                && isUsingAirNavigation()
                && (isFlying() || isTakeoff() || isLanding())
                && !isVehicle()) {
            this.asyncAirController.serverTick();
        }
    }

    protected void tickAsyncFlightNavigation(boolean blockedByDirectAirCombat) {
        if (!blockedByDirectAirCombat) {
            tickAsyncFlightNavigation();
        }
    }

    @Override
    protected void applyRiderVerticalInput(Player player, boolean goingUp, boolean goingDown, boolean locked) {
        if (isInWater() || isInWaterOrBubble() || isInLava()) {
            setGoingUp(goingUp);
            setGoingDown(goingDown);
            return;
        }

        if (locked) {
            setGoingUp(false);
            setGoingDown(false);
            return;
        }

        boolean canRecover = canRecoverRiderTakeoffFromFall();
        if (goingUp && canRecover) {
            setGoingUp(true);
            setGoingDown(false);
            startRiderFallRecoveryTakeoffSequence(getRiderFallRecoveryTakeoffVelocity(), getRiderFallRecoveryTakeoffAnimationTicks());
            return;
        }

        if (isFlying() || canRecover) {
            setGoingUp(goingUp);
            setGoingDown(goingDown);
        } else {
            setGoingUp(false);
            setGoingDown(false);
        }
    }

    @Override
    protected void onRiderTakeoffRequest(Player player) {
        if (canRecoverRiderTakeoffFromFall()) {
            setGoingUp(true);
            setGoingDown(false);
            startRiderFallRecoveryTakeoffSequence(getRiderFallRecoveryTakeoffVelocity(), getRiderFallRecoveryTakeoffAnimationTicks());
            return;
        }
        if (!isFlying()) {
            beforeStandardRiderTakeoff(player);
            requestRiderTakeoff();
        }
    }

    public void tryRiderTakeoff(Player player) {
        onRiderTakeoffRequest(player);
    }

    protected boolean canRecoverRiderTakeoffFromFall() {
        return DragonFallRecovery.canRecoverTakeoffFromFall(
                isTame(),
                isVehicle(),
                isAlive(),
                isBaby(),
                isFlying(),
                isTakeoff(),
                isLanding(),
                isHovering(),
                onGround(),
                isInWaterOrBubble(),
                isInLava(),
                isRiderFallRecoveryBlocked(),
                this.fallDistance,
                getDeltaMovement()
        );
    }

    protected boolean isRiderFallRecoveryBlocked() {
        return false;
    }

    protected double getRiderFallRecoveryTakeoffVelocity() {
        return 0.11D;
    }

    protected int getRiderFallRecoveryTakeoffAnimationTicks() {
        return 20;
    }

    protected void beforeStandardRiderTakeoff(Player player) {
    }

    protected void requestRiderTakeoff() {
        riderFlightComponent.requestRiderTakeoff();
    }

    protected boolean tryAutoBreachRiderTakeoff() {
        return riderFlightComponent.tryAutoBreachTakeoff();
    }

    protected boolean hasRiderBreachTakeoffClearance() {
        return riderFlightComponent.hasBreachTakeoffClearance();
    }

    protected boolean shouldClearRiderFlightStateInWater() {
        // Travel also calls this for unmounted dragons. A timed AI breach still owns the lift
        // while its body intersects water; ordinary water entry resumes after takeoff ends.
        if (isAiWaterBreachTakeoffActive()) return false;
        if (isRiderWaterFlightTransitionActive()) {
            if (isTakeoff() || riderTakeoffTicks > 0) {
                return false;
            }
            return isRiderWaterFlightReadyForSwimHandoff();
        }
        return riderFlightComponent.shouldClearFlightStateInWater(this.riderTakeoffTicks);
    }

    protected boolean clearRiderFlightStateInWaterIfNeeded() {
        if (level().isClientSide || (!isInWaterOrBubble() && !isInLava())) {
            return false;
        }
        if (!shouldClearRiderFlightStateInWater()) {
            return false;
        }
        resetRiderWaterFlightTransition();
        forceClearAerialStateForRiderWaterHandoff();
        clearRiderWaterFlightEntryCache();
        onRiderFlightStateClearedInWater();
        return true;
    }

    protected void onRiderFlightStateClearedInWater() {
    }

    protected boolean shouldUseRiderFlightMovementInWater() {
        return isRiderWaterFlightTransitionActive() && !isRiderWaterFlightReadyForSwimHandoff();
    }

    protected boolean isRiderWaterFlightTransitionActive() {
        return (isInWaterOrBubble() || isInLava())
                && isVehicle()
                && isFlying()
                && !isTakeoff()
                && riderTakeoffTicks <= 0;
    }

    protected boolean isRiderWaterFlightReadyForSwimHandoff() {
        if (!isRiderWaterFlightTransitionActive()) {
            return false;
        }
        if (riderWaterFlightTransitionTicks >= RIDER_WATER_FLIGHT_MAX_TICKS) {
            return true;
        }
        return riderWaterFlightTransitionTicks >= RIDER_WATER_FLIGHT_MIN_TICKS
                && Math.max(riderWaterFlightSpeedBudget, sampleRiderMovementVelocity(getDeltaMovement()).length()) <= RIDER_WATER_FLIGHT_HANDOFF_SPEED;
    }

    public Vec3 applyRiderWaterFlightTransition(Vec3 velocity) {
        if (!isRiderWaterFlightTransitionActive()) {
            resetRiderWaterFlightTransition();
            cacheRiderFlightVelocityBeforeWater(velocity);
            return velocity;
        }
        if (riderWaterFlightTransitionUpdatedTick == tickCount) {
            return lastRiderWaterFlightDampedVelocity.lengthSqr() > 1.0E-5D ? lastRiderWaterFlightDampedVelocity : velocity;
        }

        if (riderWaterFlightTransitionTicks == 0) {
            velocity = sampleRiderMovementVelocity(velocity);
            double computedSpeed = velocity.length();
            double cachedSpeed = lastRiderFlightVelocityBeforeWater.length();
            if (cachedSpeed > computedSpeed) {
                velocity = lastRiderFlightVelocityBeforeWater;
            }
            riderWaterFlightSpeedBudget = Math.max(
                    Math.max(velocity.length(), getRiderFlightThrottle()),
                    lastRiderFlightThrottleBeforeWater
            );
        } else {
            velocity = lastRiderWaterFlightDampedVelocity.lengthSqr() > 1.0E-5D
                    ? lastRiderWaterFlightDampedVelocity
                    : sampleRiderMovementVelocity(velocity);
        }
        riderWaterFlightTransitionTicks++;
        double progress = Mth.clamp((double) riderWaterFlightTransitionTicks / RIDER_WATER_FLIGHT_MAX_TICKS, 0.0D, 1.0D);
        double horizontalDrag = Mth.lerp(progress, 0.99D, RIDER_WATER_FLIGHT_HORIZONTAL_DRAG);
        double verticalDrag = Mth.lerp(progress, 0.97D, RIDER_WATER_FLIGHT_VERTICAL_DRAG);
        Vec3 damped = velocity.multiply(horizontalDrag, verticalDrag, horizontalDrag);

        riderWaterFlightSpeedBudget *= Mth.lerp(progress, 0.98D, RIDER_WATER_FLIGHT_SPEED_BLEED);
        double throttleCap = Math.max(RIDER_WATER_FLIGHT_HANDOFF_SPEED * 0.5D, riderWaterFlightSpeedBudget);
        double dampedSpeed = damped.length();
        if (dampedSpeed > throttleCap && dampedSpeed > 1.0E-5D) {
            damped = damped.scale(throttleCap / dampedSpeed);
        }
        if (wantsRiderWaterFlightLift()) {
            double lift = Math.max(getRedirectedFlyingTakeoffVelocity() * 2.5D, getRiderWaterSwimAscendImpulse() * 4.0D);
            damped = new Vec3(damped.x, Math.max(damped.y, lift), damped.z);
        }
        setRiderFlightThrottle(Math.min(damped.length(), throttleCap));
        clearRiderDiveBoostHold();
        riderWaterFlightTransitionUpdatedTick = tickCount;
        lastRiderWaterFlightDampedVelocity = damped;
        return damped;
    }

    private boolean wantsRiderWaterFlightLift() {
        if (isGoingUp()) {
            return true;
        }
        if (!(getControllingPassenger() instanceof Player player) || getLastRiderForward() <= 0.01F) {
            return false;
        }
        float pitchRadians = DragonRiderControllerHelper.resolveRiderPitchRadians(this, player, getRiderKeyPitchDegrees());
        return pitchRadians < -Math.toRadians(10.0D);
    }

    protected Vec3 tickRiderWaterFlightTransitionFromLandingBlend() {
        Vec3 damped = applyRiderWaterFlightTransition(sampleRiderMovementVelocity(getDeltaMovement()));
        setDeltaMovement(damped);
        return damped;
    }

    protected void resetRiderWaterFlightTransition() {
        riderWaterFlightTransitionTicks = 0;
        riderWaterFlightTransitionUpdatedTick = -1;
        riderWaterFlightSpeedBudget = 0.0D;
        lastRiderWaterFlightDampedVelocity = Vec3.ZERO;
    }

    private void cacheRiderFlightVelocityBeforeWater(Vec3 velocity) {
        if (level().isClientSide || !isVehicle() || !isFlying() || isInWaterOrBubble() || isInLava()) {
            return;
        }
        lastRiderFlightVelocityBeforeWater = velocity;
        lastRiderFlightThrottleBeforeWater = getRiderFlightThrottle();
    }

    private void tickRiderWaterFlightEntrySampling() {
        if (level().isClientSide) {
            return;
        }

        boolean inWaterOrLava = isInWaterOrBubble() || isInLava();
        Vec3 currentPosition = position();
        Vec3 tickMovement = Vec3.ZERO;
        if (hasLastRiderFlightSamplePosition) {
            tickMovement = currentPosition.subtract(lastRiderFlightSamplePosition);
        }

        if (!inWaterOrLava && wasRiderInWaterLastTick) {
            resetRiderWaterFlightTransition();
            clearRiderWaterFlightEntryCache();
        }

        if (isVehicle() && isFlying()) {
            if (inWaterOrLava && !wasRiderInWaterLastTick) {
                resetRiderWaterFlightTransition();
                lastRiderFlightVelocityBeforeWater = sampleRiderMovementVelocity(tickMovement);
                lastRiderFlightThrottleBeforeWater = Math.max(getRiderFlightThrottle(), lastRiderFlightVelocityBeforeWater.length());
            } else if (!inWaterOrLava) {
                cacheRiderFlightVelocityBeforeWater(sampleRiderMovementVelocity(tickMovement));
            }
        }

        wasRiderInWaterLastTick = inWaterOrLava;
        lastRiderFlightSamplePosition = currentPosition;
        hasLastRiderFlightSamplePosition = true;
    }

    private void clearRiderWaterFlightEntryCache() {
        lastRiderFlightVelocityBeforeWater = Vec3.ZERO;
        lastRiderFlightThrottleBeforeWater = 0.0D;
    }

    private Vec3 sampleRiderMovementVelocity(Vec3 preferredVelocity) {
        if (preferredVelocity.lengthSqr() > 1.0E-5D) {
            return preferredVelocity;
        }
        Vec3 currentVelocity = getDeltaMovement();
        if (currentVelocity.lengthSqr() > 1.0E-5D) {
            return currentVelocity;
        }
        Vec3 positionDelta = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        return positionDelta.lengthSqr() > 1.0E-5D ? positionDelta : preferredVelocity;
    }

    protected void handleRiderWaterSwimming(Vec3 input) {
        resetRiderWaterFlightTransition();
        Vec3 velocity = getDeltaMovement();
        double swimSpeed = getRiderWaterSwimSpeed();
        if (isAccelerating()) {
            swimSpeed *= getRiderWaterSwimAccelerationMultiplier();
        }

        Vec3 desired = getRiderWaterSwimVector(input, swimSpeed);
        Vec3 blended = velocity.add(desired.subtract(velocity).scale(getRiderWaterSwimBlend()));
        blended = blended.multiply(getRiderWaterSwimHorizontalDrag(), getRiderWaterSwimVerticalDrag(), getRiderWaterSwimHorizontalDrag());

        boolean breachingTakeoff = shouldPreserveRiderWaterBreachLift();
        double dy = blended.y;
        if (isGoingUp()) {
            dy = breachingTakeoff
                    ? Math.max(velocity.y, dy + getRiderWaterSwimAscendImpulse())
                    : Math.min(swimSpeed * getRiderWaterSwimAscendCapFactor(), dy + getRiderWaterSwimAscendImpulse());
        } else if (isGoingDown()) {
            dy = Math.max(-swimSpeed * getRiderWaterSwimDescendCapFactor(), dy - getRiderWaterSwimDescendImpulse());
        } else {
            dy -= getRiderWaterSwimIdleSink();
        }

        Vec3 movement = new Vec3(blended.x, dy, blended.z);
        setDeltaMovement(movement);
        move(MoverType.SELF, getDeltaMovement());
        tryAutoBreachRiderTakeoff();
    }

    protected Vec3 getRiderWaterSwimVector(Vec3 input, double swimSpeed) {
        double strafe = input.x;
        double forward = input.z;
        float yawRad = getYRot() * Mth.DEG_TO_RAD;
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);
        double worldX = strafe * cos - forward * sin;
        double worldZ = forward * cos + strafe * sin;
        double scale = getRiderWaterSwimDirectionScale() * swimSpeed;
        return new Vec3(worldX * scale, 0.0D, worldZ * scale);
    }

    protected boolean shouldPreserveRiderWaterBreachLift() {
        return (isFlying() || isTakeoff()) && isGoingUp();
    }

    protected double getRiderWaterSwimSpeed() {
        return 0.4D;
    }

    protected double getRiderWaterSwimAccelerationMultiplier() {
        return 1.3D;
    }

    protected double getRiderWaterSwimDirectionScale() {
        return 0.6D;
    }

    protected double getRiderWaterSwimBlend() {
        return 0.15D;
    }

    protected double getRiderWaterSwimHorizontalDrag() {
        return 0.88D;
    }

    protected double getRiderWaterSwimVerticalDrag() {
        return 0.92D;
    }

    protected double getRiderWaterSwimAscendImpulse() {
        return 0.08D;
    }

    protected double getRiderWaterSwimAscendCapFactor() {
        return 0.6D;
    }

    protected double getRiderWaterSwimDescendImpulse() {
        return 0.12D;
    }

    protected double getRiderWaterSwimDescendCapFactor() {
        return 0.8D;
    }

    protected double getRiderWaterSwimIdleSink() {
        return 0.03D;
    }

    protected void tickRiderTakeoff() {
        if (!level().isClientSide && riderTakeoffTicks > 0 && !isDying()) {
            riderTakeoffTicks--;
        }
    }

    public int getRiderTakeoffTicks() {
        return riderTakeoffTicks;
    }

    public void setRiderTakeoffTicks(int ticks) {
        this.riderTakeoffTicks = Math.max(0, ticks);
    }

    public void moveAiFlightTo(@Nullable Vec3 target, double speed) {
        if (target != null) {
            getNavigation().moveTo(target.x, target.y, target.z, speed);
        }
    }

    public void pathAiFlightTo(@Nullable Vec3 target, double speed) {
        if (target == null) {
            return;
        }
        if (!isUsingAirNavigation()) {
            switchToAirNavigation();
        }
        this.asyncAirController.setWaypoint(target, speed);
    }

    public void requestAiFlight(DragonFlightRequest request) {
        if (!isUsingAirNavigation()) switchToAirNavigation();
        this.asyncAirController.requestFlight(request);
    }

    public void pathAiGroundTransitionTo(@Nullable Vec3 target, double speed) {
        if (target == null) {
            return;
        }
        if (!isUsingAirNavigation()) {
            switchToAirNavigation();
        }
        this.asyncAirController.setGroundTransitionWaypoint(target, speed);
    }

    public void trackAiFlightTarget(@Nullable Vec3 target, double speed) {
        if (target == null) {
            return;
        }
        if (isUsingAirNavigation()) {
            this.asyncAirController.trackMovingWaypoint(target, speed);
            return;
        }
        moveAiFlightTo(target, speed);
    }

    public void clearAiFlightTarget() {
        this.asyncAirController.clearAllWaypoints();
    }

    public boolean isAiFlightPathing() {
        AsyncFlightController.PathState state = this.asyncAirController.getState();
        return state == AsyncFlightController.PathState.CALCULATING
                || state == AsyncFlightController.PathState.FOLLOWING
                || state == AsyncFlightController.PathState.STUCK;
    }

    public boolean isAiFlightDone() {
        return this.asyncAirController.isIdle();
    }

    public AsyncFlightController.DebugSnapshot getAiFlightDebugSnapshot() {
        return this.asyncAirController.getDebugSnapshot();
    }

    public @Nullable Vec3 findStandardAiFlightTarget(double maxTurnDegrees, double minRange, double extraRange,
                                                     double maxHeightAboveGround, boolean widerSearch) {
        return getAIMovement().flightSpace().findCruiseTarget(maxTurnDegrees, minRange, extraRange,
                maxHeightAboveGround, widerSearch || horizontalCollision || isFlightControllerStuck());
    }

    public boolean isValidStandardFlightTarget(@Nullable Vec3 target) {
        return target != null && getAIMovement().flightSpace().fits(target);
    }

    public boolean hasStandardTakeoffClearance(int checkHeight) {
        return getAIMovement().flightSpace().canTakeoff(Math.min(checkHeight, 3.0D));
    }

    public boolean isOverStandardFlightDanger() {
        BlockPos dragonPos = blockPosition();
        boolean foundSolid = false;
        boolean nearFluid = false;

        for (int i = 1; i <= 25; i++) {
            BlockPos checkPos = dragonPos.below(i);
            BlockState state = level().getBlockState(checkPos);
            if (!state.getCollisionShape(level(), checkPos).isEmpty()
                    || state.isFaceSturdy(level(), checkPos, Direction.UP)) {
                foundSolid = true;
                break;
            }

            if (i <= 10 && !level().getFluidState(checkPos).isEmpty()) {
                nearFluid = true;
            }
        }

        return nearFluid || (!foundSolid && dragonPos.getY() < level().getMinBuildHeight() + 20);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RiderTakeoffTicks", riderTakeoffTicks);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.riderTakeoffTicks = 0;
        tickFlightNavigationState();
        if (isAerial()) {
            fallDistance = 0.0F;
        }
    }

    @Override
    protected void applyLoadedFlightState(boolean flying, boolean takeoff, boolean hovering, boolean landing) {
        restoringFlightState = true;
        try {
            setFlying(flying);
            setTakeoff(takeoff);
            setHovering(hovering);
            setLanding(landing);
        } finally {
            restoringFlightState = false;
        }
    }

    @Override
    public void markLandedNow() {
        boolean wasAirborne = isFlying() || isTakeoff() || isLanding() || isHovering() || wasAerialForDustAtTickStart;
        clearAerialStateFlags();
        afterStandardLandingStateReset();
        clearTakeoffState();
        resetRiderTakeoffTicksAfterLanding();
        resetTimeFlyingAfterLanding();
        resetRiderFlightThrottle();

        if (!level().isClientSide) {
            if (wasAirborne && shouldSpawnFlightDustEffects()) {
                spawnGroundDustBurst(56, 0.78D);
            }
            onStandardServerLanding();
            switchToGroundNavigationAfterLanding();
            setNoGravity(false);
        }
    }

    protected final void completeTouchdownLanding(LandingSource source) {
        beforeTouchdownLanding(source);
        markLandedNow();
        afterTouchdownLanding(source);
    }

    protected void beforeTouchdownLanding(LandingSource source) {
    }

    protected void afterTouchdownLanding(LandingSource source) {
    }

    protected void afterStandardLandingStateReset() {
    }

    protected void clearTakeoffState() {
        takeoffComponent.clear();
    }

    protected void resetRiderTakeoffTicksAfterLanding() {
        this.riderTakeoffTicks = 0;
    }

    protected void resetTimeFlyingAfterLanding() {
    }

    protected void onStandardServerLanding() {
    }

    protected void switchToGroundNavigationAfterLanding() {
        this.asyncAirController.clearAllWaypoints();
        switchToGroundNavigation();
    }

    protected enum LandingSource {
        AI,
        RIDER
    }

    @Override
    public boolean canTakeoff() {
        return !isBaby();
    }

    @Override
    public int getFlightMode() {
        return evaluateStandardFlightMode(false);
    }

    /** Return a species profile to opt into effort-driven flight and the shared pose mixer. */
    public @Nullable DragonFlightAnimationProfile getFlightAnimationProfile() {
        return null;
    }

    protected boolean usesFlightEffortAnimation() {
        return getFlightAnimationProfile() != null && (isFlying() || isHovering()) && !isTakeoff()
                && !isLanding() && !isRiderLandingBlendActive();
    }

    public boolean isFlightBlendActive() {
        if (!usesFlightEffortAnimation() || isBaby() || isDying()) return false;
        int mode = getFlightMode();
        return mode == DragonFlightStateEvaluator.MODE_GLIDE || mode == DragonFlightStateEvaluator.MODE_FLAP
                || mode == DragonFlightStateEvaluator.MODE_SPRINT_FLAP || mode == DragonFlightStateEvaluator.MODE_FLY_IDLE
                || mode == DragonFlightStateEvaluator.MODE_HOVER;
    }

    protected boolean shouldSuppressPoweredFlightBlend() {
        return false;
    }

    public float getFlightAnimationEffort() {
        return this.entityData.get(DATA_FLIGHT_EFFORT);
    }

    public DragonFlightBlend getFlightBlend() {
        return flightBlend;
    }

    /** Fold the wings only as the glide pose gains authority over flapping or idle. */
    public float getFlightAnimationDivePose(float partialTick) {
        float dive = getDivePose(partialTick);
        return isFlightBlendActive() ? dive * flightBlend.glide(partialTick) : dive;
    }

    private void tickFlightBlend() {
        DragonFlightAnimationProfile profile = getFlightAnimationProfile();
        if (profile == null) return;
        if (!isAerial() || isDeadOrDying()) {
            flightBlend.reset();
            if (!level().isClientSide) this.entityData.set(DATA_WINGBEAT_PHASE, 0.0F);
            return;
        }
        boolean active = isFlightBlendActive();
        boolean diving = getDivePose(1.0F) >= profile.divePosePriorityThreshold();
        // Use the existing synced rider inputs directly, without waiting for a flight-mode handoff.
        boolean idleRequested = active && !diving && (getControllingPassenger() instanceof Player
                ? !hasRiderFlightMovementInput()
                : isHovering() || getFlightMode() == DragonFlightStateEvaluator.MODE_FLY_IDLE
                        || getFlightMode() == DragonFlightStateEvaluator.MODE_HOVER);
        boolean powered = active && !idleRequested && !shouldSuppressPoweredFlightBlend()
                && !diving;
        flightBlend.tick(getFlightAnimationEffort(), powered, idleRequested,
                level().isClientSide ? this.entityData.get(DATA_WINGBEAT_PHASE) : Float.NaN, profile.blend());
        if (!level().isClientSide && tickCount % 5 == 0) {
            this.entityData.set(DATA_WINGBEAT_PHASE, flightBlend.syncedPhase());
        }
    }

    private boolean hasRiderFlightMovementInput() {
        return !areRiderControlsLocked() && (Math.abs(getLastRiderForward()) > 0.01F
                || Math.abs(getLastRiderStrafe()) > 0.01F || isGoingUp() || isGoingDown());
    }

    private void tickFlightAnimationEffort() {
        DragonFlightAnimationProfile profile = getFlightAnimationProfile();
        if (level().isClientSide || profile == null) return;
        Vec3 currentPosition = position();
        // Vehicle packets move ridden dragons without preserving their server-side velocity.
        Vec3 motion = lastFlightAnimationPosition == null ? Vec3.ZERO : currentPosition.subtract(lastFlightAnimationPosition);
        lastFlightAnimationPosition = currentPosition;
        if (!usesFlightEffortAnimation()) {
            flightEffort.reset();
        } else {
            boolean ridden = getControllingPassenger() instanceof Player;
            boolean sprintRequested = ridden ? isAccelerating() : asyncAirController.isSprinting();
            double cruiseSpeed = getFlightSpeed() * (ridden ? profile.speeds().riderCruise() : profile.speeds().aiCruise());
            double requestedSpeed = ridden
                    ? (hasRiderFlightMovementInput() ? getFlightSpeed() * (sprintRequested
                            ? profile.speeds().riderSprint() : profile.speeds().riderCruise()) : 0.0D)
                    : asyncAirController.getRequestedFlightSpeed();
            if (motion.lengthSqr() > Math.pow(Math.max(8.0D, cruiseSpeed * 8.0D), 2.0D)) motion = Vec3.ZERO;
            flightEffort.tick(motion, cruiseSpeed, requestedSpeed, ridden, sprintRequested,
                    isHoldingRiderDiveMomentum(), getDivePose(1.0F) >= profile.divePosePriorityThreshold(),
                    getRandom(), profile.effort());
        }
        this.entityData.set(DATA_FLIGHT_EFFORT, Math.round(flightEffort.effort() * 100.0F) / 100.0F);
    }

    protected void syncFlightAnimationState() {
        if (level().isClientSide) {
            return;
        }
        int groundState = this.entityData.get(getGroundMoveStateAccessor());
        int flightMode = getFlightMode();
        if (this.entityData.get(getFlightModeAccessor()) != flightMode) {
            this.entityData.set(getFlightModeAccessor(), flightMode);
            this.syncAnimState(groundState, flightMode);
        }
    }

    protected int evaluateStandardFlightMode(boolean forceSurfaceGlide) {
        if (usesFlightEffortAnimation()) {
            if (isHovering()) return DragonFlightStateEvaluator.MODE_HOVER;
            return level().isClientSide ? getSyncedFlightMode() : flightEffort.mode();
        }
        double altitudeAboveTerrain = getHeightmapAltitudeAboveTerrain();
        DragonFlightStateEvaluator.FlightInput input = new DragonFlightStateEvaluator.FlightInput(
                isFlying(),
                shouldPlayTakeoffForFlightMode(),
                isHovering(),
                isLanding(),
                isRiddenByOwner(),
                isGoingUp(),
                isGoingDown(),
                isAccelerating() || this.asyncAirController.isSprinting(),
                isRiddenByOwner() && (forceSurfaceGlide || shouldForceSurfaceGlide(altitudeAboveTerrain)),
                getX(),
                getY(),
                getZ(),
                this.yo,
                altitudeAboveTerrain,
                RIDER_GLIDE_ALTITUDE_THRESHOLD,
                RIDER_GLIDE_ALTITUDE_EXIT,
                getDeltaMovement()
        );
        return DragonFlightStateEvaluator.evaluateSyncedMode(flightModeState, input);
    }

    protected void primeRiderFlightIdleMode() {
        DragonFlightStateEvaluator.primeRiderIdle(flightModeState, getX(), getY(), getZ());
    }

    protected DragonFlightStateEvaluator.VisualState evaluateVisualFlightState(float partialTick, float flightPitchRadians) {
        if (usesFlightEffortAnimation()) {
            if (getDivePose(partialTick) >= getFlightAnimationProfile().divePosePriorityThreshold()) {
                return DragonFlightStateEvaluator.VisualState.GLIDE_DOWN;
            }
            return switch (getSyncedFlightMode()) {
                case DragonFlightStateEvaluator.MODE_GLIDE -> DragonFlightStateEvaluator.VisualState.GLIDE;
                case DragonFlightStateEvaluator.MODE_SPRINT_FLAP -> DragonFlightStateEvaluator.VisualState.SPRINT_FLAP;
                case DragonFlightStateEvaluator.MODE_FLY_IDLE, DragonFlightStateEvaluator.MODE_HOVER -> DragonFlightStateEvaluator.VisualState.FLY_IDLE;
                default -> DragonFlightStateEvaluator.VisualState.FLAP;
            };
        }
        return DragonFlightStateEvaluator.evaluateAnimationVisualState(
                flightAnimationState,
                tickCount,
                getSyncedFlightMode(),
                isVehicle(),
                flightPitchRadians,
                getDeltaMovement(),
                isLanding(),
                getAltitudeAboveTerrain(),
                LANDING_BLEND_ALTITUDE,
                isRiderLandingBlendActive()
        );
    }

    public DragonFlightStateEvaluator.VisualState evaluateMotionFlightState(float flightPitchRadians) {
        return DragonFlightStateEvaluator.evaluateVisualState(flightAnimationState, tickCount,
                getSyncedFlightMode(), isVehicle(), flightPitchRadians, getDeltaMovement());
    }

    public String getFlightSteeringDebugSummary() {
        return this.asyncAirController.getSteeringDebugSummary()
                + ",waterBreach=" + isAiWaterBreachTakeoffActive()
                + ",takeoffTicks=" + this.takeoffComponent.getTicksRemaining();
    }

    protected void tickStandardPitchingLogic() {
        tickPitchingLandingBlendTimer();

        DragonFlightVisuals.State state = getFlightVisualState();
        EntityDataAccessor<Float> pitchAccessor = getFlightPitchAccessor();
        if (state == null || pitchAccessor == null) {
            return;
        }

        DragonFlightVisuals.beginPitchTick(state);
        if (level().isClientSide) {
            state.flightPitchRad = this.entityData.get(pitchAccessor);
            return;
        }

        if (shouldResetStandardPitch()) {
            DragonFlightVisuals.resetPitch(state);
            this.entityData.set(pitchAccessor, state.flightPitchRad);
            return;
        }

        Vec3 velocity = getDeltaMovement();
        float targetPitchRad;
        boolean riddenPitch = false;
        boolean verticalKeyPitch = false;
        boolean slowRiderPitch = false;

        if (this.isVehicle() && this.getControllingPassenger() instanceof Player player) {
            riddenPitch = true;
            boolean useKeyPitch = isRiderPitchKeyMode();
            verticalKeyPitch = isGoingUp() != isGoingDown();

            float riderForward = this.entityData.get(DATA_RIDER_FORWARD);
            float riderStrafe = this.entityData.get(DATA_RIDER_STRAFE);
            boolean hasMovementInput = Math.abs(riderForward) > 0.01f || Math.abs(riderStrafe) > 0.01f;
            boolean verticalKeyPitchRelease = state.verticalKeyPitchSmoothing
                    && !verticalKeyPitch
                    && !useKeyPitch;
            slowRiderPitch = verticalKeyPitch || verticalKeyPitchRelease;
            float rawRiderPitchRad = DragonRiderControllerHelper.resolveRiderFlightVisualPitchRadians(
                    this,
                    player,
                    getRiderKeyPitchDegrees(),
                    hasMovementInput
            );

            if (rawRiderPitchRad != 0.0F || useKeyPitch || hasMovementInput || verticalKeyPitch || verticalKeyPitchRelease) {
                targetPitchRad = slowRiderPitch
                        ? DragonFlightVisuals.smoothRiderVerticalKeyPitchInput(state, rawRiderPitchRad)
                        : DragonFlightVisuals.smoothRiderPitchInput(state, rawRiderPitchRad);
            } else {
                DragonFlightVisuals.clearRiderPitchInput(state);
                targetPitchRad = 0f;
            }

            if (wantsRiderLandingPitch(player, useKeyPitch) && isNearStandardPitchLandingBlendTerrain()) {
                float landingPitchRad = (float) -Math.toRadians(35.0f);
                targetPitchRad = landingPitchRad;
            }
        } else {
            targetPitchRad = computeAiFlightPitchTarget(velocity);
            if (isLanding() && shouldApplyStandardAiLandingPitch()) {
                float landingPitchRad = (float) -Math.toRadians(getStandardAiLandingPitchDegrees());
                targetPitchRad = Math.min(targetPitchRad, landingPitchRad);
            }
        }

        state.flightPitchRad = riddenPitch
                ? (slowRiderPitch
                        ? DragonFlightVisuals.approachRiderVerticalKeyPitch(state.flightPitchRad, targetPitchRad)
                        : DragonFlightVisuals.approachRiderPitch(state.flightPitchRad, targetPitchRad))
                : DragonFlightVisuals.approachAiPitch(state.flightPitchRad, targetPitchRad);
        state.verticalKeyPitchSmoothing = verticalKeyPitch
                || (riddenPitch
                        && state.verticalKeyPitchSmoothing
                        && !this.isGoingUp()
                        && !this.isGoingDown()
                        && Math.abs(state.flightPitchRad - targetPitchRad) > 0.01F);
        this.entityData.set(pitchAccessor, state.flightPitchRad);

        if (this.isVehicle() && this.getControllingPassenger() instanceof Player player) {
            if (wantsRiderLandingPitch(player, isRiderPitchKeyMode()) && isNearStandardPitchLandingBlendTerrain()) {
                triggerPitchingLandingBlend();
            }
        }
    }

    protected float computeAiFlightPitchTarget(Vec3 velocity) {
        return DragonFlightVisuals.computeAiPitchTarget(velocity);
    }

    protected DragonFlightVisuals.State getFlightVisualState() {
        return flightVisualState;
    }

    protected EntityDataAccessor<Float> getFlightPitchAccessor() {
        return null;
    }

    protected EntityDataAccessor<Float> getAccumulatedRollAccessor() {
        return null;
    }

    protected void tickPitchingLandingBlendTimer() {
    }

    protected void triggerPitchingLandingBlend() {
    }

    public boolean isRiderPitchKeyMode() {
        return false;
    }

    protected float getRiderKeyPitchDegrees() {
        return 25.0F;
    }

    protected boolean shouldResetStandardPitch() {
        boolean inWater = this.isInWater() || this.isInWaterOrBubble() || this.isInLava();
        return inWater
                || areRiderControlsLocked()
                || (!isFlying() && !(allowsStandardPitchWhileLanding() && isLanding()))
                || (isHovering() && shouldResetStandardPitchInHover())
                || shouldResetStandardPitchForSit()
                || isStandardPitchActionBlocked();
    }

    protected boolean allowsStandardPitchWhileLanding() {
        return true;
    }

    protected boolean shouldResetStandardPitchInHover() {
        return false;
    }

    protected boolean shouldResetStandardPitchForSit() {
        return isOrderedToSit();
    }

    protected boolean isStandardPitchActionBlocked() {
        return false;
    }

    protected boolean shouldApplyStandardAiLandingPitch() {
        return true;
    }

    protected float getStandardAiLandingPitchDegrees() {
        return 18.0F;
    }

    private boolean wantsRiderLandingPitch(Player player, boolean useKeyPitch) {
        return isGoingDown() || (!useKeyPitch && player.getXRot() > 30.0f);
    }

    private boolean isNearStandardPitchLandingBlendTerrain() {
        double altitude = getAltitudeAboveTerrain();
        return altitude != Double.POSITIVE_INFINITY && altitude >= -0.25D && altitude <= LANDING_BLEND_ALTITUDE;
    }

    protected void tickBarrelRollLogic() {
        float currentRoll = getAccumulatedRoll();
        boolean serverSide = !level().isClientSide;
        boolean ridden = isVehicle() && getControllingPassenger() != null;
        boolean barrelRollEnabled = level().isClientSide || SaintsDragonsConfig.BARREL_ROLL_ENABLED.get();
        boolean canBarrelRoll = barrelRollEnabled && ridden && canUseBarrelRoll();

        if (serverSide && canBarrelRoll && isBarrelRollInputActive()) {
            currentRoll += this.entityData.get(DATA_RIDER_STRAFE) * getBarrelRollInputSpeed();
        }

        DragonBarrelRollHelper.Output output = DragonBarrelRollHelper.tick(
                currentRoll,
                smoothedRoll,
                new DragonBarrelRollHelper.Input(
                        isBarrelRollRiddenForHelper(ridden, canBarrelRoll),
                        shouldForceBarrelRollUpright(),
                        isLanding(),
                        serverSide && canBarrelRoll && isActivelyBarrelRolling(),
                        shouldEaseAirAutoAlign(),
                        isBarrelRollLandingBlendActive(),
                        LANDING_BLEND_ALTITUDE,
                        getBarrelRollAltitudeAboveTerrain()
                ),
                getBarrelRollConfig()
        );

        setAccumulatedRoll(output.accumulatedRoll());
        prevSmoothedRoll = output.prevSmoothedRoll();
        smoothedRoll = output.smoothedRoll();
    }

    public float getAccumulatedRoll() {
        EntityDataAccessor<Float> rollAccessor = getAccumulatedRollAccessor();
        if (rollAccessor != null) {
            return this.entityData.get(rollAccessor);
        }
        return accumulatedRoll;
    }

    public void setAccumulatedRoll(float radians) {
        EntityDataAccessor<Float> rollAccessor = getAccumulatedRollAccessor();
        if (rollAccessor != null) {
            this.entityData.set(rollAccessor, radians);
            return;
        }
        accumulatedRoll = radians;
    }

    public void addAccumulatedRoll(float radians) {
        setAccumulatedRoll(getAccumulatedRoll() + radians);
    }

    public float getSmoothedRoll(float partialTick) {
        return Mth.lerp(partialTick, prevSmoothedRoll, smoothedRoll);
    }

    public float getBankAngleDegrees(float partialTick) {
        DragonFlightVisuals.State state = getFlightVisualState();
        if (state == null) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, state.prevBankAngle, state.bankAngle);
    }

    public float getFlightPitchRadians(float partialTick) {
        DragonFlightVisuals.State state = getFlightVisualState();
        if (state == null) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, state.prevFlightPitchRad, state.flightPitchRad);
    }

    public float getDivePose(float partialTick) {
        return DragonFlightVisuals.getDivePose(divePoseState, partialTick);
    }

    protected float getBarrelRollInputSpeed() {
        return DEFAULT_BARREL_ROLL_INPUT_SPEED;
    }

    protected DragonBarrelRollHelper.Config getBarrelRollConfig() {
        return DEFAULT_BARREL_ROLL_CONFIG;
    }

    protected boolean canUseBarrelRoll() {
        return !isInWaterOrBubble();
    }

    protected boolean shouldForceBarrelRollUpright() {
        return onGround() || isInWaterOrBubble();
    }

    protected boolean isBarrelRollRiddenForHelper(boolean ridden, boolean canBarrelRoll) {
        return ridden;
    }

    protected boolean shouldEaseAirAutoAlign() {
        if (!isFlying() || areRiderControlsLocked()) {
            return false;
        }

        if (Math.abs(this.entityData.get(DATA_RIDER_STRAFE)) > 0.05F) {
            return false;
        }

        return true;
    }

    protected boolean isActivelyBarrelRolling() {
        return isBarrelRollInputActive();
    }

    protected boolean isBarrelRollInputActive() {
        return this.entityData.get(DATA_RIDER_FORWARD) > 0.1F
                && Math.abs(this.entityData.get(DATA_RIDER_STRAFE)) > 0.1F;
    }

    protected boolean isBarrelRollLandingBlendActive() {
        return isRiderLandingBlendActive();
    }

    protected double getBarrelRollAltitudeAboveTerrain() {
        return getAltitudeAboveTerrain();
    }

    protected boolean shouldPlayTakeoffForFlightMode() {
        return isTakeoff();
    }

    protected boolean shouldForceSurfaceGlide(double altitudeAboveTerrain) {
        return altitudeAboveTerrain <= RIDER_LOW_ALTITUDE_GLIDE_THRESHOLD || isNearWaterSurface();
    }

    protected boolean isNearWaterSurface() {
        if (level() == null) {
            return false;
        }

        double dragonY = getY();
        if (dragonY > RIDER_WATER_SURFACE_LEVEL + RIDER_WATER_SURFACE_TOLERANCE) {
            return false;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int baseX = Mth.floor(getX());
        int baseY = Mth.floor(dragonY);
        int baseZ = Mth.floor(getZ());

        for (int dx = -RIDER_WATER_SCAN_RADIUS; dx <= RIDER_WATER_SCAN_RADIUS; dx++) {
            for (int dz = -RIDER_WATER_SCAN_RADIUS; dz <= RIDER_WATER_SCAN_RADIUS; dz++) {
                for (int dy = 0; dy <= RIDER_WATER_SCAN_DEPTH; dy++) {
                    cursor.set(baseX + dx, baseY - dy, baseZ + dz);
                    if (!level().hasChunkAt(cursor)) {
                        continue;
                    }
                    BlockState state = level().getBlockState(cursor);
                    if (!state.getFluidState().isEmpty()) {
                        double surfaceY = cursor.getY() + 1.0D;
                        if (Math.abs(dragonY - surfaceY) <= RIDER_WATER_SURFACE_TOLERANCE) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    protected double getHeightmapAltitudeAboveTerrain() {
        return getY() - level().getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(getX()),
                Mth.floor(getZ())
        );
    }

    protected double getAltitudeAboveTerrain() {
        return getAltitudeAboveCollisionTerrain(24, true);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
        this.fallDistance = 0.0F;
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof LivingEntity living) {
                living.fallDistance = 0.0F;
            }
        }
        return false;
    }

    protected boolean isRiderLandingBlendActive() {
        return riderLandingBlendTicks > 0;
    }

    protected boolean hasRiderLandingBlendTicks() {
        return riderLandingBlendTicks > 0;
    }

    protected void clearRiderLandingBlendTicks() {
        riderLandingBlendTicks = 0;
    }

    protected void triggerRiderLandingBlendTicks(int durationTicks) {
        riderLandingBlendTicks = Math.max(0, durationTicks);
    }

    protected boolean decrementRiderLandingBlendTicks(BooleanSupplier syncedBlendStillActive) {
        if (riderLandingBlendTicks <= 0) {
            return false;
        }
        riderLandingBlendTicks--;
        return riderLandingBlendTicks == 0 && syncedBlendStillActive.getAsBoolean();
    }

    protected void tickStandardRiderLandingBlend(RiderLandingBlendHooks hooks) {
        if (hooks.skipGenericLandingHandling()) {
            consumeRiderTouchdownFromAir(hooks.waterTouchdownVelocity());
            return;
        }

        trackRiderAirborneForLanding();

        if (isInWaterOrBubble() || isInLava()) {
            clearRiderLandingBlendTicks();
            consumeRiderTouchdownFromAir(hooks.waterTouchdownVelocity());
            if (!level().isClientSide) {
                hooks.clearLandingBlendSync();
                if (shouldUseRiderFlightMovementInWater()) {
                    tickRiderWaterFlightTransitionFromLandingBlend();
                }
                if (isInFlightState() && hooks.shouldClearFlightStateInWater() && shouldClearRiderFlightStateInWater()) {
                    resetRiderWaterFlightTransition();
                    hooks.onWaterFlightCleared();
                    forceClearAerialStateForRiderWaterHandoff();
                    clearRiderWaterFlightEntryCache();
                }
            }
            return;
        }

        if (!isVehicle() || !isFlying() || onGround()) {
            boolean wasLandingBlend = isFlying() && hasRiderLandingBlendTicks() && hooks.isLandingBlendSynced();
            boolean touchdownFromFlight = consumeRiderTouchdownFromAir(hooks.touchdownVelocity());
            boolean completedLanding = hooks.isCompletedLanding();
            clearRiderLandingBlendTicks();
            if (!level().isClientSide) {
                hooks.clearLandingBlendSync();
                if ((wasLandingBlend || touchdownFromFlight || completedLanding) && onGround() && isVehicle()) {
                    hooks.onRiderLanded();
                }
            }
            return;
        }

        if (hooks.shouldStartLandingBlend()) {
            hooks.startLandingBlend();
            return;
        }

        if (!level().isClientSide && decrementRiderLandingBlendTicks(hooks::isLandingBlendSynced)) {
            hooks.clearLandingBlendSync();
        }
    }

    protected boolean isInFlightState() {
        return isAerial();
    }

    protected interface RiderLandingBlendHooks {
        default boolean skipGenericLandingHandling() {
            return false;
        }

        default double waterTouchdownVelocity() {
            return 1.0D;
        }

        default double touchdownVelocity() {
            return 0.15D;
        }

        default boolean shouldClearFlightStateInWater() {
            return true;
        }

        default void onWaterFlightCleared() {
        }

        default boolean isLandingBlendSynced() {
            return false;
        }

        default void clearLandingBlendSync() {
        }

        default boolean isCompletedLanding() {
            return false;
        }

        default boolean shouldStartLandingBlend() {
            return false;
        }

        default void startLandingBlend() {
        }

        void onRiderLanded();
    }
}
