package com.leon.saintsdragons.server.entity.base;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import com.leon.saintsdragons.server.ai.navigation.GroundLedgeJump;
import com.leon.saintsdragons.server.ai.navigation.async.VoxelAabbSweeper;
import com.leon.saintsdragons.server.entity.component.DragonMotionMath;
import com.leon.saintsdragons.server.entity.part.DragonPartProvider;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class RideableGroundDragon extends RideableDragonBase {
    private static final EntityDataAccessor<Float> DATA_CONFIGURED_JUMP_STRENGTH =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CONFIGURED_JUMP_FORWARD_BOOST =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.FLOAT);
    private static final int MIN_JUMP_AIRBORNE_TICKS = 2;
    private static final int MAX_JUMP_LAUNCH_WAIT_TICKS = 8;
    private static final int MAX_AI_JUMP_TICKS = 40;
    private static final int AI_JUMP_LAUNCH_GRACE_TICKS = 3;
    private static final EntityDataAccessor<Boolean> DATA_RIDER_GROUND_JUMPING =
            SynchedEntityData.defineId(RideableGroundDragon.class, EntityDataSerializers.BOOLEAN);
    private boolean riderJumpRequested;
    private boolean riderJumpLeftGround = false;
    private int riderJumpAnimationTicks = 0;
    private int riderJumpAnimationHoldTicks = 0;
    private boolean trackingJumpLanding = false;
    private int jumpTrackingLaunchWaitTicks = 0;
    private int jumpTrackingAirborneTicks = 0;
    private boolean jumpTrackingForAi;
    private Vec3 aiJumpDirection = Vec3.ZERO;
    private Vec3 aiJumpStart = Vec3.ZERO;
    private double aiJumpDistance;
    private int aiJumpTicks;
    private boolean aiJumpLeftGround;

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
            tickGroundJumpState();
        }
        if (this instanceof DragonPartProvider parts) {
            parts.updateDragonParts();
        }
    }

    private void tickGroundJumpState() {
        if (isInWaterOrBubble()) {
            aiJumpTicks = 0;
            stopRiderGroundJumpAnimation();
            if (trackingJumpLanding) {
                finishGroundJumpLandingTracking(false);
            }
            return;
        }

        tickRiderGroundJumpAnimationState();
        if (trackingJumpLanding) {
            tickGroundJumpLandingAnimation();
        }
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && aiJumpTicks > 0) {
            tickAiGroundJump();
        }
        super.aiStep();
    }

    public boolean isAiGroundJumping() {
        return aiJumpTicks > 0;
    }

    public boolean tryAiGroundJump(Vec3 toward) {
        if (level().isClientSide || isAiGroundJumping() || !canStartAiGroundJump()) {
            return false;
        }
        double launch = getGroundJumpLaunchVelocity();
        GroundLedgeJump.Ledge ledge = GroundLedgeJump.find(getBoundingBox(), toward, maxUpStep(),
                GroundLedgeJump.apexHeight(launch, getGroundGravity(), getGroundVerticalDrag()),
                (box, movement) -> VoxelAabbSweeper.isClear(level(), this, box, movement),
                this::highestJumpableTop);
        if (ledge == null) {
            return false;
        }
        Vec3 direction = ledge.direction();
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        getNavigation().stop();
        aiJumpDirection = direction;
        aiJumpStart = position();
        aiJumpDistance = ledge.distance();
        aiJumpTicks = MAX_AI_JUMP_TICKS;
        aiJumpLeftGround = false;
        double push = getGroundJumpForwardBoost();
        setDeltaMovement(direction.x * push, launch, direction.z * push);
        hasImpulse = true;
        fallDistance = 0.0F;
        jumpTrackingForAi = true;
        beginGroundJumpLandingTracking();
        return true;
    }

    private boolean canStartAiGroundJump() {
        return isAlive() && !isBaby() && !isVehicle() && !isPassenger() && isGroundedForRiderJump()
                && !isInWaterOrBubble() && !isMovementInputRestricted() && canGroundDragonJump();
    }

    private void tickAiGroundJump() {
        int elapsed = MAX_AI_JUMP_TICKS - aiJumpTicks;
        aiJumpTicks--;
        if (!isAlive() || isVehicle() || isPassenger() || isInWaterOrBubble() || isMovementInputRestricted()) {
            aiJumpTicks = 0;
            return;
        }
        if (isGroundedForRiderJump()) {
            if (aiJumpLeftGround || elapsed >= AI_JUMP_LAUNCH_GRACE_TICKS) {
                aiJumpTicks = 0;
                return;
            }
        } else {
            aiJumpLeftGround = true;
        }
        double remaining = aiJumpDistance - position().subtract(aiJumpStart).horizontalDistance();
        double push = remaining > 0.0D ? Math.min(getGroundJumpForwardBoost(), remaining) : 0.0D;
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(aiJumpDirection.x * push, motion.y, aiJumpDirection.z * push);
    }

    private double highestJumpableTop(AABB column) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(column.minX); x <= Mth.floor(column.maxX - 1.0E-7D); x++) {
            for (int y = Mth.floor(column.minY); y <= Mth.floor(column.maxY - 1.0E-7D); y++) {
                for (int z = Mth.floor(column.minZ); z <= Mth.floor(column.maxZ - 1.0E-7D); z++) {
                    BlockState state = level().getBlockState(cursor.set(x, y, z));
                    if (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES)) {
                        return Double.POSITIVE_INFINITY;
                    }
                }
            }
        }
        double top = Double.NEGATIVE_INFINITY;
        for (VoxelShape shape : level().getBlockCollisions(this, column)) {
            for (AABB box : shape.toAabbs()) {
                if (box.maxY > column.minY + 1.0E-5D && box.minY < column.maxY) {
                    top = Math.max(top, box.maxY);
                }
            }
        }
        return top;
    }

    public double getGroundJumpLaunchVelocity() {
        float configured = entityData.get(DATA_CONFIGURED_JUMP_STRENGTH);
        double strength = configured >= 0.0F ? configured : getRiderJumpStrength();
        return strength * getBlockJumpFactor() + getJumpBoostPower();
    }

    public double getGroundJumpForwardBoost() {
        float configured = entityData.get(DATA_CONFIGURED_JUMP_FORWARD_BOOST);
        return configured >= 0.0F ? configured : getRiderJumpForwardBoost();
    }

    @Override
    public boolean canTakeoff() {
        return false;
    }

    @Override
    protected void applyRiderVerticalInput(Player player, boolean goingUp, boolean goingDown, boolean locked) {
        if (usesGroundRiderSwim()) {
            super.applyRiderVerticalInput(player, goingUp, goingDown, locked);
            return;
        }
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
        jumpTrackingForAi = false;
        beginGroundJumpLandingTracking();
    }

    private void beginGroundJumpLandingTracking() {
        if (usesGroundJumpLandingAnimation()) {
            trackingJumpLanding = true;
            jumpTrackingLaunchWaitTicks = 0;
            jumpTrackingAirborneTicks = 0;
            triggerGroundJumpAnimation();
        }
    }

    private void tickGroundJumpLandingAnimation() {
        if (!isAlive() || !isVehicle() && !jumpTrackingForAi) {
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
        jumpTrackingForAi = false;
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
        stopTriggeredAnimation(AnimationHelper.MOVEMENT_CONTROLLER, "jump");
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
        if (!this.isVehicle()) {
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
        if (usesGroundRiderSwim() && isInWaterOrBubble()) {
            if (getNavigation().getPath() != null) {
                getNavigation().stop();
            }
            handleRiderWaterSwimming(areRiderControlsLocked() ? Vec3.ZERO : riderInput);
            return;
        }
        if (areRiderControlsLocked()) {
            setDeltaMovement(DragonMotionMath.stopInPlace(getDeltaMovement(), !isNoGravity()));
            travelGroundMovement(Vec3.ZERO, 0.0F);
            return;
        }
        if (getNavigation().getPath() != null) {
            getNavigation().stop();
        }
        if (!usesGroundRiderSwim()) {
            setGoingUp(false);
            setGoingDown(false);
        }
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
            vertical = getGroundJumpLaunchVelocity();
            if (input.z > 0.0D) {
                float yaw = getYRot() * Mth.DEG_TO_RAD;
                double boost = getGroundJumpForwardBoost();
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
