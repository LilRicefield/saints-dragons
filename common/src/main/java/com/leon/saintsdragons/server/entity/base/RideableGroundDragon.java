package com.leon.saintsdragons.server.entity.base;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class RideableGroundDragon extends RideableDragonBase {
    private static final EntityDataAccessor<Float> DATA_CONFIGURED_JUMP_STRENGTH =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CONFIGURED_JUMP_FORWARD_BOOST =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.FLOAT);
    private static final int MIN_JUMP_AIRBORNE_TICKS = 2;
    private static final int MAX_JUMP_LAUNCH_WAIT_TICKS = 8;
    private static final EntityDataAccessor<Boolean> DATA_RIDER_GROUND_JUMPING =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.BOOLEAN);
    private boolean riderJumpRequested;
    private boolean riderJumpLeftGround = false;
    private int riderJumpAnimationTicks = 0;
    private int riderJumpAnimationHoldTicks = 0;
    private boolean trackingJumpLanding = false;
    private int jumpTrackingLaunchWaitTicks = 0;
    private int jumpTrackingAirborneTicks = 0;

    protected RideableGroundDragon(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_RIDER_GROUND_JUMPING, false);
        this.entityData.define(DATA_CONFIGURED_JUMP_STRENGTH, -1.0F);
        this.entityData.define(DATA_CONFIGURED_JUMP_FORWARD_BOOST, -1.0F);
    }

    @Override
    protected void applyConfiguredGroundSpeeds(DragonAttributeConfig config, double defaultWalkSpeed, double defaultRunSpeed) {
        super.applyConfiguredGroundSpeeds(config, defaultWalkSpeed, defaultRunSpeed);
        if (!level().isClientSide) {
            entityData.set(DATA_CONFIGURED_JUMP_STRENGTH, (float) Mth.clamp(
                    config.extraDouble(DragonAttributeConfig.JUMP_STRENGTH, -1.0D), -1.0D, DragonAttributeConfig.MAX_JUMP_STRENGTH));
            entityData.set(DATA_CONFIGURED_JUMP_FORWARD_BOOST, (float) Mth.clamp(
                    config.extraDouble(DragonAttributeConfig.JUMP_FORWARD_BOOST, -1.0D), -1.0D,
                    DragonAttributeConfig.MAX_JUMP_FORWARD_BOOST));
        }
    }

    @Override
    public void tick() {
        super.tick();
        // A press applies only to this movement tick, even if control or travel mode changed.
        riderJumpRequested = false;
        if (!level().isClientSide) {
            tickRiderGroundJumpAnimationState();
            if (trackingJumpLanding) {
                tickGroundJumpLandingAnimation();
            }
        }
    }

    @Override
    public boolean canTakeoff() {
        return false;
    }

    @Override
    protected void applyRiderVerticalInput(Player player, boolean goingUp, boolean goingDown, boolean locked) {
        setGoingUp(false);
        setGoingDown(false);
    }

    @Override
    protected boolean supportsRiderAction(DragonRiderAction action) {
        return switch (action) {
            case GROUND_JUMP -> true;
            case TAKEOFF_REQUEST -> false;
            default -> super.supportsRiderAction(action);
        };
    }

    @Override
    protected boolean handleCustomRiderAction(ServerPlayer player, DragonRiderAction action,
                                              String abilityName, boolean locked) {
        if (action == DragonRiderAction.GROUND_JUMP) {
            if (!locked) tryRiderGroundJump(player);
            return true;
        }
        return super.handleCustomRiderAction(player, action, abilityName, locked);
    }

    public boolean tryRiderGroundJump(Player rider) {
        if (getControllingPassenger() != rider || !canBeControlledBy(rider) || !canStartRiderGroundJump()) {
            return false;
        }
        // Vanilla simulates a ridden vehicle on the rider's client. The server tracks its landing from vehicle movement.
        if (level().isClientSide) {
            riderJumpRequested = true;
        } else {
            onGroundDragonJumped();
        }
        fallDistance = 0.0F;
        return true;
    }

    private boolean canStartRiderGroundJump() {
        return isAlive() && !isBaby() && isGroundedForRiderJump() && !isInWaterOrBubble()
                && !areRiderControlsLocked() && canGroundDragonJump();
    }

    protected boolean isGroundedForRiderJump() {
        return onGround() || verticalCollisionBelow;
    }

    protected boolean canGroundDragonJump() {
        return true;
    }

    private void onGroundDragonJumped() {
        updateRiderGroundMoveState(getLastRiderForward(), getLastRiderStrafe());
        riderJumpLeftGround = false;
        riderJumpAnimationTicks = 0;
        riderJumpAnimationHoldTicks = 0;
        this.entityData.set(DATA_RIDER_GROUND_JUMPING, true);
        if (usesGroundJumpLandingAnimation()) {
            trackingJumpLanding = true;
            jumpTrackingLaunchWaitTicks = 0;
            jumpTrackingAirborneTicks = 0;
            triggerGroundJumpAnimation();
        }
    }

    private void tickGroundJumpLandingAnimation() {
        if (!isAlive() || !isVehicle() || isInWaterOrBubble()) {
            finishGroundJumpLandingTracking(false);
            return;
        }

        boolean grounded = isGroundedForRiderJump();
        if (!grounded) {
            jumpTrackingAirborneTicks++;
            return;
        }

        if (jumpTrackingAirborneTicks >= MIN_JUMP_AIRBORNE_TICKS) {
            finishGroundJumpLandingTracking(true);
        } else if (jumpTrackingAirborneTicks > 0 || ++jumpTrackingLaunchWaitTicks > MAX_JUMP_LAUNCH_WAIT_TICKS) {
            finishGroundJumpLandingTracking(false);
        }
    }

    private void finishGroundJumpLandingTracking(boolean landed) {
        trackingJumpLanding = false;
        jumpTrackingLaunchWaitTicks = 0;
        jumpTrackingAirborneTicks = 0;
        if (landed) {
            triggerGroundJumpLandedAnimation();
        } else {
            stopGroundJumpAnimation();
        }
    }

    protected boolean usesGroundJumpLandingAnimation() {
        return false;
    }

    protected void triggerGroundJumpAnimation() {
    }

    protected void triggerGroundJumpLandedAnimation() {
    }

    protected void stopGroundJumpAnimation() {
    }

    public boolean isRiddenGroundJumpAirborne() {
        return this.entityData.get(DATA_RIDER_GROUND_JUMPING)
                && isVehicle()
                && getControllingPassenger() instanceof Player
                && !isInWaterOrBubble()
                && !onGround()
                && !verticalCollisionBelow
                && (getDeltaMovement().y > 0.0D || riderJumpAnimationHoldTicks > 0);
    }

    private void tickRiderGroundJumpAnimationState() {
        if (!this.entityData.get(DATA_RIDER_GROUND_JUMPING)) {
            riderJumpLeftGround = false;
            riderJumpAnimationTicks = 0;
            return;
        }

        riderJumpAnimationTicks++;
        if (this.isInWaterOrBubble() || !this.isVehicle()) {
            stopRiderGroundJumpAnimation();
            return;
        }

        if (!this.onGround() && !this.verticalCollisionBelow) {
            riderJumpLeftGround = true;
            if (this.getDeltaMovement().y <= 0.0D) {
                if (riderJumpAnimationHoldTicks <= 0) {
                    riderJumpAnimationHoldTicks = getRiderGroundJumpAnimationFallHoldTicks();
                }
                if (riderJumpAnimationHoldTicks-- <= 0) {
                    stopRiderGroundJumpAnimation();
                }
            }
            return;
        }

        if (riderJumpLeftGround || riderJumpAnimationTicks > 8) {
            stopRiderGroundJumpAnimation();
        }
    }

    private void stopRiderGroundJumpAnimation() {
        this.entityData.set(DATA_RIDER_GROUND_JUMPING, false);
        riderJumpLeftGround = false;
        riderJumpAnimationTicks = 0;
        riderJumpAnimationHoldTicks = 0;
    }

    protected int getRiderGroundJumpAnimationFallHoldTicks() {
        return 0;
    }

    protected abstract double getRiderJumpStrength();

    protected abstract double getRiderJumpForwardBoost();

    protected void travelStandardRiddenGround(Vec3 riderInput, float riddenSpeed) {
        if (areRiderControlsLocked()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (getNavigation().getPath() != null) {
            getNavigation().stop();
        }
        setGoingUp(false);
        setGoingDown(false);
        travelGroundMovement(riderInput, riddenSpeed);
    }

    @Override
    public double getGroundCruisingSpeed(boolean running) {
        return getGroundSpeed(running) * getGroundForwardInput() * getGroundVelocityMultiplier();
    }

    @Override
    protected void travelGroundMovement(Vec3 inputVector, float speed) {
        setSpeed(speed);

        Vec3 input = normalizeGroundInput(inputVector);
        double vertical = getDeltaMovement().y;
        double horizontalScale = speed * getGroundVelocityMultiplier();
        Vec3 desiredHorizontal = input.lengthSqr() > 1.0E-7D
                ? input.yRot(-getYRot() * Mth.DEG_TO_RAD).scale(horizontalScale)
                : Vec3.ZERO;

        if (riderJumpRequested && isControlledByLocalInstance() && getControllingPassenger() instanceof Player
                && canStartRiderGroundJump()) {
            riderJumpRequested = false;
            float configuredStrength = entityData.get(DATA_CONFIGURED_JUMP_STRENGTH);
            double strength = configuredStrength >= 0.0F ? configuredStrength : getRiderJumpStrength();
            vertical = strength * getBlockJumpFactor() + getJumpBoostPower();
            if (input.z > 0.0D) {
                float yaw = getYRot() * Mth.DEG_TO_RAD;
                float configuredBoost = entityData.get(DATA_CONFIGURED_JUMP_FORWARD_BOOST);
                double boost = configuredBoost >= 0.0F ? configuredBoost : getRiderJumpForwardBoost();
                desiredHorizontal = desiredHorizontal.add(-Mth.sin(yaw) * boost, 0.0D, Mth.cos(yaw) * boost);
            }
            hasImpulse = true;
        }
        setDeltaMovement(desiredHorizontal.x, vertical, desiredHorizontal.z);
        move(MoverType.SELF, getDeltaMovement());

        Vec3 moved = getDeltaMovement();
        float friction = onGround() ? getGroundFriction() : getGroundAirFriction();
        double nextY = moved.y;
        if (!isNoGravity()) {
            nextY -= getGroundGravity();
        }
        setDeltaMovement(moved.x * friction, nextY * getGroundVerticalDrag(), moved.z * friction);
        calculateEntityAnimation(false);
    }

    private Vec3 normalizeGroundInput(Vec3 riderInput) {
        double x = Mth.clamp(riderInput.x, -1.0D, 1.0D);
        double z = Mth.clamp(riderInput.z, -1.0D, 1.0D);
        Vec3 input = new Vec3(x, 0.0D, z);
        return input.lengthSqr() > 1.0D ? input.normalize() : input;
    }

    protected double getGroundVelocityMultiplier() {
        return 2.15D;
    }

    protected float getGroundFriction() {
        return 0.82F;
    }

    protected float getGroundAirFriction() {
        return 0.91F;
    }

    protected double getGroundGravity() {
        return 0.08D;
    }

    protected double getGroundVerticalDrag() {
        return 0.98D;
    }

}
