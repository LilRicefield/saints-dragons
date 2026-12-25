package com.leon.saintsdragons.server.entity.base;


import com.leon.saintsdragons.common.registry.AbilityRegistry;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.navigation.DragonAIMovementController;
import com.leon.saintsdragons.server.ai.navigation.BankClimb;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundMoveControl;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import com.leon.saintsdragons.server.flight.DragonRiderSeat;
import com.leon.saintsdragons.server.entity.controller.GroundDragonRiderControllerHelper;
import java.util.List;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import com.leon.saintsdragons.common.network.MessageDragonRideInput;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.core.animation.AnimationController;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public abstract class RideableDragonBase extends DragonEntity {
    private static final Logger LOGGER = LoggerFactory.getLogger(RideableDragonBase.class);
    private static final int MAX_PERSISTED_FLIGHT_MODE = 5;
    private static final int RIDER_YAW_UNITS_PER_DEGREE = 64;
    private static final double RIDER_MOVE_TOLERANCE = 2.5D;
    private final Set<String> warnedMissingActions = new HashSet<>();
    private Vec3[] clientSeatPositions;
    private int[] clientSeatTicks;
    protected final Map<String, Vec3> clientLocatorCache = new ConcurrentHashMap<>();
    private final Map<String, Integer> clientLocatorTicks = new ConcurrentHashMap<>();
    private static final EntityDataAccessor<Integer> DATA_MELEE_MODE =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RIDER_LOCKED =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RIDER_FLEX_LOOK_LOCKED =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_TAKEOFF =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_HOVERING =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_LANDING =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> DATA_GROUND_MOVE_STATE =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_FLIGHT_MODE =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Float> DATA_RIDER_FORWARD =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_RIDER_STRAFE =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_GOING_UP =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_GOING_DOWN =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_ACCELERATING =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_CONFIGURED_GROUND_RUN_SPEED =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_RIDDEN_YAW =
            SynchedEntityData.defineId(RideableDragonBase.class, EntityDataSerializers.INT);

    private int riderControlLockTicks = 0;
    private int riderFlexCooldownTicks = 0;
    private int riderFlexLookLockTicks = 0;
    private boolean wasVehicleLastTick = false;
    private float groundLean;
    private float prevGroundLean;
    private boolean riderWasAirborneForLanding = false;
    private int riderAirborneTicksForLanding = 0;
    private double riderFlightThrottle = 0.0D;
    private final DragonAIMovementController aiMovement = new DragonAIMovementController(this);
    private final BankClimb.Tracker bankClimb = new BankClimb.Tracker();
    protected final MoveControl groundMoveControl;

    protected RideableDragonBase(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.groundMoveControl = createGroundMoveControl();
        this.moveControl = this.groundMoveControl;
    }

    protected MoveControl createGroundMoveControl() {
        return new DragonGroundMoveControl(this);
    }

    protected double getBaseGroundSpeed(boolean running) {
        float runSpeed = entityData.get(DATA_CONFIGURED_GROUND_RUN_SPEED);
        if (running && runSpeed >= 0.0F) return runSpeed;
        return getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
    }

    protected void applyConfiguredGroundSpeeds(DragonAttributeConfig config, double defaultWalkSpeed, double defaultRunSpeed) {
        setAttributeBase(Attributes.MOVEMENT_SPEED,
                config.groundWalkSpeed(defaultWalkSpeed));
        if (!level().isClientSide) {
            entityData.set(DATA_CONFIGURED_GROUND_RUN_SPEED,
                    (float) config.groundRunSpeed(defaultRunSpeed));
        }
    }

    public float getGroundSpeed(boolean running) {
        double walkSpeed = getBaseGroundSpeed(false);
        double attributeScale = walkSpeed > 0.0D ? getAttributeValue(Attributes.MOVEMENT_SPEED) / walkSpeed : 0.0D;
        return (float) (getBaseGroundSpeed(running) * attributeScale);
    }

    public double getGroundNavigationSpeed(boolean running) {
        double attributeSpeed = getAttributeValue(Attributes.MOVEMENT_SPEED);
        return attributeSpeed > 0.0D ? getGroundSpeed(running) / attributeSpeed : 0.0D;
    }

    public double getGroundForwardInput() {
        return 0.9D;
    }

    public double getGroundCruisingSpeed(boolean running) {
        double friction = Mth.clamp(level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction(), 0.05D, 0.99D);
        double acceleration = 0.21600002D / (friction * friction * friction);
        return getGroundSpeed(running) * getGroundForwardInput() * acceleration / (1.0D - friction * 0.91D);
    }

    protected boolean usesSharedGroundTravel() {
        return true;
    }

    public final boolean isFollowingAiGroundPath() {
        return !level().isClientSide && !isVehicle() && !isPassenger() && !isAerial()
                && !isInWaterOrBubble() && !isInLava() && !isOrderedToSit() && !isSleepLocked()
                && !areRiderControlsLocked() && usesSharedGroundTravel()
                && aiMovement.isFollowingGroundPath();
    }

    @Override
    public void travel(Vec3 input) {
        if (isFollowingAiGroundPath() && input.horizontalDistanceSqr() > 1.0E-7D) {
            double turnScale = moveControl instanceof DragonGroundMoveControl control ? control.forwardScale() : 1.0D;
            Vec3 horizontal = new Vec3(input.x, 0.0D, input.z).normalize().scale(getGroundForwardInput() * turnScale);
            travelGroundMovement(new Vec3(horizontal.x, input.y, horizontal.z), getGroundSpeed(isRunning()));
            return;
        }
        super.travel(input);
    }

    protected void travelGroundMovement(Vec3 input, float speed) {
        setSpeed(speed);
        super.travel(input);
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        double lift = type == MoverType.SELF ? climbLift(movement) : 0.0D;
        if (lift <= 0.0D) {
            super.move(type, movement);
            return;
        }
        super.move(type, new Vec3(movement.x, lift, movement.z));
        Vec3 settled = getDeltaMovement();
        setDeltaMovement(settled.x, 0.0D, settled.z);
    }

    public static double riderMoveToleranceSqr(Entity vehicle, double vanillaToleranceSqr) {
        return vehicle instanceof RideableDragonBase
                ? Math.max(vanillaToleranceSqr, RIDER_MOVE_TOLERANCE * RIDER_MOVE_TOLERANCE)
                : vanillaToleranceSqr;
    }

    public static boolean blocksRiderMelee(Player player) {
        return player.getVehicle() instanceof RideableDragonBase dragon
                && dragon.isTame() && !dragon.isBaby() && !dragon.areRiderControlsLocked()
                && dragon.getControllingPassenger() == player
                && dragon.getPrimaryAttackAbility() != null;
    }

    protected double movementClimbReach() {
        return 0.0D;
    }

    protected boolean floatsUnderwater() {
        return false;
    }

    @Override
    public Vec3 getFluidFallingAdjustedMovement(double gravity, boolean falling, Vec3 motion) {
        if (floatsUnderwater() && isUnderWater() && !onGround() && !isBaby()
                && !isDying() && !isDeadOrDying() && !isIncapacitated()) {
            return motion;
        }
        return super.getFluidFallingAdjustedMovement(gravity, falling, motion);
    }

    protected boolean usesGroundRiderSwim() {
        return false;
    }

    private double climbLift(Vec3 movement) {
        bankClimb.observe(getY(), onGround());
        if (!horizontalCollision || !isControlledByLocalInstance() || isInLava() || isAerial() || isPassenger()
                || !isAlive()) {
            return 0.0D;
        }
        double step = maxUpStep();
        double reach = movementClimbReach() - bankClimb.heightAboveFloor(getY());
        if (isInWater() && (isVehicle() ? usesGroundRiderSwim() : aiMovement.wantsShoreClimb())) {
            reach = Math.max(reach, getFluidHeight(FluidTags.WATER) + step);
        }
        if (reach <= 0.0D) {
            return 0.0D;
        }
        return bankClimb.lift(level().getGameTime(), getBoundingBox(), movement, reach, step, BankClimb.space(this));
    }

    protected void handleRiderWaterSwimming(Vec3 input) {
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

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_MELEE_MODE, 0);
        this.entityData.define(DATA_RIDER_LOCKED, false);
        this.entityData.define(DATA_RIDER_FLEX_LOOK_LOCKED, false);
        this.entityData.define(DATA_FLYING, false);
        this.entityData.define(DATA_TAKEOFF, false);
        this.entityData.define(DATA_HOVERING, false);
        this.entityData.define(DATA_LANDING, false);
        this.entityData.define(DATA_GROUND_MOVE_STATE, 0);
        this.entityData.define(DATA_FLIGHT_MODE, -1);
        this.entityData.define(DATA_RIDER_FORWARD, 0.0F);
        this.entityData.define(DATA_RIDER_STRAFE, 0.0F);
        this.entityData.define(DATA_GOING_UP, false);
        this.entityData.define(DATA_GOING_DOWN, false);
        this.entityData.define(DATA_ACCELERATING, false);
        this.entityData.define(DATA_CONFIGURED_GROUND_RUN_SPEED, -1.0F);
        this.entityData.define(DATA_RIDDEN_YAW, -1);
        defineRideableDragonData();
    }

    protected void defineRideableDragonData() {
    }

    public DragonAIMovementController getAIMovement() {
        return this.aiMovement;
    }

    public void setClientSeatPosition(int index, @Nullable Vec3 position) {
        if (index < 0) return;
        if (position == null || !Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)) {
            if (clientSeatPositions != null && index < clientSeatPositions.length) clientSeatPositions[index] = null;
            return;
        }
        if (clientSeatPositions == null || index >= clientSeatPositions.length) {
            int count = getRiderSeats().size();
            if (index >= count) return;
            clientSeatPositions = new Vec3[count];
            clientSeatTicks = new int[count];
        }
        clientSeatPositions[index] = position;
        clientSeatTicks[index] = tickCount;
    }

    @Nullable
    protected Vec3 getClientSeatPosition(int index) {
        if (clientSeatPositions == null || index < 0 || index >= clientSeatPositions.length) return null;
        if (isInvisible()) clientSeatPositions[index] = null;
        return clientSeatPositions[index];
    }

    @Nullable
    protected Vec3 getFreshClientSeatPosition(int index) {
        Vec3 position = getClientSeatPosition(index);
        return position != null && tickCount - clientSeatTicks[index] <= 2 ? position : null;
    }

    public void setClientLocatorPosition(String name, Vec3 pos) {
        if (name == null || pos == null) {
            return;
        }
        if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)) {
            clearClientLocatorPosition(name);
            return;
        }
        this.clientLocatorCache.put(name, pos);
        this.clientLocatorTicks.put(name, tickCount);
    }

    public void clearClientLocatorPosition(String name) {
        this.clientLocatorCache.remove(name);
        this.clientLocatorTicks.remove(name);
    }

    public void clearClientLocatorPositions() {
        clientSeatPositions = null;
        clientSeatTicks = null;
        this.clientLocatorCache.clear();
        this.clientLocatorTicks.clear();
    }

    @Nullable
    public Vec3 getFreshClientLocatorPosition(String name, int maxAgeTicks) {
        Integer sampledAt = clientLocatorTicks.get(name);
        if (sampledAt == null || maxAgeTicks < 0 || tickCount - sampledAt > maxAgeTicks) {
            return null;
        }
        return getClientLocatorPosition(name);
    }

    public float getModelScale() {
        return 1.0F;
    }

    public List<DragonSeatDefinition> getRiderSeats() {
        return List.of();
    }

    public int getRiderSeatIndex(Entity passenger) {
        return getPassengers().indexOf(passenger);
    }

    public int getControllingSeatIndex() {
        return 0;
    }

    public boolean canOccupyRiderSeat(Entity passenger, int seatIndex) {
        return isAlive() && !isDying() && !isBaby() && passenger instanceof Player
                && seatIndex >= 0 && seatIndex < getRiderSeats().size()
                && (seatIndex != getControllingSeatIndex()
                    || canBeControlledBy((Player) passenger));
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        if (getRiderSeats().isEmpty()) {
            return super.canAddPassenger(passenger);
        }
        return canOccupyRiderSeat(passenger, getPassengers().size());
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (getRiderSeats().isEmpty()) {
            return super.getControllingPassenger();
        }
        for (Entity passenger : getPassengers()) {
            if (getRiderSeatIndex(passenger) == getControllingSeatIndex()
                    && passenger instanceof Player player && canBeControlledBy(player)) {
                return player;
            }
        }
        return null;
    }

    @Override
    public double getPassengersRidingOffset() {
        List<DragonSeatDefinition> seats = getRiderSeats();
        return seats.isEmpty() ? super.getPassengersRidingOffset() : seats.get(0).scaledOffset(getModelScale()).y;
    }

    @Override
    protected void positionRider(@NotNull Entity passenger, @NotNull Entity.MoveFunction moveFunction) {
        int seatIndex = getRiderSeatIndex(passenger);
        List<DragonSeatDefinition> seats = getRiderSeats();
        if (seatIndex < 0 || seatIndex >= seats.size()) {
            super.positionRider(passenger, moveFunction);
            return;
        }
        DragonSeatDefinition seat = seats.get(seatIndex);
        DragonRiderSeat.positionAnimatedRider(this, passenger, moveFunction, seat.scaledOffset(getModelScale()),
                level().isClientSide ? getFreshClientSeatPosition(seatIndex) : null);
    }

    @Override
    public @NotNull Vec3 getDismountLocationForPassenger(@NotNull LivingEntity passenger) {
        return getRiderSeats().isEmpty() ? super.getDismountLocationForPassenger(passenger)
                : GroundDragonRiderControllerHelper.getDismountLocationForPassenger(this, passenger);
    }

    @Override
    public Vec3 getClientLocatorPosition(String name) {
        if (name == null) {
            return null;
        }
        if (this.isInvisible()) {
            this.clientLocatorCache.remove(name);
            return null;
        }
        return this.clientLocatorCache.get(name);
    }

    public boolean canBeControlledBy(Player player) {
        if (player == null) {
            return false;
        }
        if (this.isTame()) {
            return this.isOwnedBy(player);
        }
        return player.isCreative() || player.isSpectator();
    }

    public boolean isRiddenByOwner() {
        if (!isTame() || !isVehicle()) {
            return false;
        }
        if (!(getControllingPassenger() instanceof Player player)) {
            return false;
        }
        return isOwnedBy(player);
    }

    public void handleRiderNetworkInput(ServerPlayer player, MessageDragonRideInput msg) {
        if (!getRiderSeats().isEmpty() && getControllingPassenger() != player) {
            return;
        }
        boolean locked = isRiderInputLocked(player);
        applyRiderVerticalInput(player, msg.goingUp(), msg.goingDown(), locked);
        handleRiderAction(player, msg.action(), msg.abilityName(), locked);
        // The action can lock the controls before the movement portion of this packet is applied.
        applyRiderMovementInput(player, msg.forward(), msg.strafe(), locked || isRiderInputLocked(player));
    }

    protected boolean isRiderInputLocked(Player player) {
        return false;
    }

    protected void applyRiderVerticalInput(Player player, boolean goingUp, boolean goingDown, boolean locked) {
        if (locked) {
            setGoingUp(false);
            setGoingDown(false);
            return;
        }
        setGoingUp(goingUp);
        setGoingDown(goingDown);
    }

    protected float applyInputDeadzone(float value) {
        return Math.abs(value) > 0.02f ? value : 0f;
    }

    protected void applyRiderMovementInput(Player player, float forward, float strafe, boolean locked) {
        float clampedForward = locked ? 0f : applyInputDeadzone(forward);
        float clampedStrafe = locked ? 0f : applyInputDeadzone(strafe);
        setLastRiderForward(clampedForward);
        setLastRiderStrafe(clampedStrafe);
        updateRiderGroundMoveState(clampedForward, clampedStrafe);
    }

    protected void updateRiderGroundMoveState(float forward, float strafe) {
        if (!shouldUpdateRiderGroundMoveState()) {
            return;
        }
        int moveState = getRiderGroundMoveState(forward, strafe);
        setGroundMoveStateFromRider(moveState);
        setRunning(moveState == 2);
    }

    protected boolean shouldUpdateRiderGroundMoveState() {
        return !isAerial();
    }

    protected int getRiderGroundMoveState(float forward, float strafe) {
        if (Math.abs(forward) + Math.abs(strafe) <= 0.05F) {
            return 0;
        }
        return isAccelerating() && canRiderGroundRun() ? 2 : 1;
    }

    protected boolean canRiderGroundRun() {
        return true;
    }

    public void setGroundMoveStateFromRider(int state) {
        setGroundMoveStateFromAI(state);
    }

    protected void handleRiderAction(ServerPlayer player, DragonRiderAction action, String abilityName, boolean locked) {
        if (action == null) {
            return;
        }

        if (handleCustomRiderAction(player, action, abilityName, locked)) {
            return;
        }

        if (!supportsRiderAction(action)) {
            warnMissingAction(action.name().toLowerCase());
            return;
        }
        switch (action) {
            case TAKEOFF_REQUEST -> { if (!locked) onRiderTakeoffRequest(player); }
            case ACCELERATE -> { if (!locked) onRiderAccelerationStart(player); }
            case STOP_ACCELERATE -> onRiderAccelerationStop(player);
            case ABILITY_USE -> { if (!locked) onRiderAbilityUse(player, abilityName); }
            case ABILITY_STOP -> { if (!locked) onRiderAbilityStop(player, abilityName); }
            case TOGGLE_MELEE -> { if (!locked) onRiderToggleMelee(player); }
            case FLEX -> { if (!locked) onRiderFlex(player); }
            case START_PITCH_MODE -> { if (!locked) setRiderPitchKeyMode(true); }
            case STOP_PITCH_MODE -> setRiderPitchKeyMode(false);
            case DOUBLE_TAP_A -> { if (!locked) onRiderDodge(player, true); }
            case DOUBLE_TAP_D -> { if (!locked) onRiderDodge(player, false); }
            case DOUBLE_TAP_W -> { if (!locked) onRiderDash(player); }
            case DOUBLE_TAP_S -> { if (!locked) onRiderBackwardDodge(player); }
            case OPEN_INVENTORY -> onRiderOpenInventory(player);
            default -> { }
        }
    }

    protected boolean handleCustomRiderAction(ServerPlayer player, DragonRiderAction action,
                                              String abilityName, boolean locked) {
        return false;
    }

    protected boolean supportsRiderAction(DragonRiderAction action) {
        return switch (action) {
            case TAKEOFF_REQUEST, ACCELERATE, STOP_ACCELERATE, TOGGLE_MELEE, START_PITCH_MODE, STOP_PITCH_MODE -> true;
            case ABILITY_USE, ABILITY_STOP,
                 DOUBLE_TAP_A, DOUBLE_TAP_D, DOUBLE_TAP_W, DOUBLE_TAP_S,
                 OPEN_INVENTORY -> false;
            case FLEX -> hasRiderFlex();
            default -> true;
        };
    }

    public boolean isRiderInputEnabled(DragonRiderAction action) {
        if (action == DragonRiderAction.START_PITCH_MODE || action == DragonRiderAction.STOP_PITCH_MODE) {
            return supportsRiderPitchLock() && supportsRiderAction(action);
        }
        return action != null && supportsRiderAction(action);
    }

    public boolean supportsRiderPitchLock() {
        return false;
    }

    public boolean supportsRiderWaterBreach() {
        return false;
    }

    public void onClientRiderAction(DragonRiderAction action) {
    }

    public boolean isRiderMeleeToggleHandledByAbility(@Nullable String abilityId) {
        return false;
    }

    protected record RiderFlexSpec(int controlLockTicks, int cooldownTicks) {
        public RiderFlexSpec {
        }
    }

    protected boolean hasRiderFlex() {
        return getRiderFlexSpec() != null;
    }

    @Nullable
    protected RiderFlexSpec getRiderFlexSpec() {
        return null;
    }

    protected boolean canRiderFlex(ServerPlayer player, RiderFlexSpec spec) {
        return spec != null && riderFlexCooldownTicks <= 0;
    }

    protected void onRiderFlex(ServerPlayer player) {
        RiderFlexSpec spec = getRiderFlexSpec();
        if (!canRiderFlex(player, spec)) {
            return;
        }
        if (spec.controlLockTicks() > 0) {
            lockRiderControls(spec.controlLockTicks());
            setAccelerating(false);
        }
        riderFlexLookLockTicks = Math.max(0, spec.controlLockTicks());
        entityData.set(DATA_RIDER_FLEX_LOOK_LOCKED, riderFlexLookLockTicks > 0);
        riderFlexCooldownTicks = Math.max(0, spec.cooldownTicks());
        playRiderFlex(player, spec);
    }

    protected void playRiderFlex(ServerPlayer player, RiderFlexSpec spec) {
    }

    public void setRiderPitchKeyMode(boolean enabled) {
    }

    public boolean isRiderPitchKeyMode() {
        return false;
    }

    private void warnMissingAction(String action) {
        if (warnedMissingActions.add(action)) {
            LOGGER.warn("{} does not support rider action '{}'", this, action);
        }
    }

    protected void onRiderDodge(Player player, boolean isLeft) {
        if (!supportsRiderAction(DragonRiderAction.DOUBLE_TAP_A)
                && !supportsRiderAction(DragonRiderAction.DOUBLE_TAP_D)) {
            warnMissingAction("double_tap_a/d");
        }
    }

    protected void onRiderBulldoze(Player player) {
        warnMissingAction("bulldoze");
    }

    protected void onRiderDash(Player player) {
        if (!supportsRiderAction(DragonRiderAction.DOUBLE_TAP_W)) {
            warnMissingAction("double_tap_w");
        }
    }
    protected void onRiderBackwardDodge(Player player) {
        if (!supportsRiderAction(DragonRiderAction.DOUBLE_TAP_S)) {
            warnMissingAction("double_tap_s");
        }
    }
    protected void onRiderToggleMelee(Player player) {

        if (!hasSecondaryMelee()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                    Component.translatable("saintsdragons.message.no_secondary_melee"),
                    true
                );
            }
            return;
        }

        toggleMeleeMode();
    }

    public boolean hasSecondaryMelee() {
        return true;
    }

    public boolean canTakeoff() {
        return false;
    }

    protected void onRiderTakeoffRequest(Player player) {
        if (!supportsRiderAction(DragonRiderAction.TAKEOFF_REQUEST)) {
            warnMissingAction("takeoff_request");
        }
    }

    protected void onRiderAccelerationStart(Player player) {
        setAccelerating(true);
    }

    protected void onRiderAccelerationStop(Player player) {
        setAccelerating(false);
    }

    protected void onRiderAbilityUse(Player player, String abilityName) {
        if (!supportsRiderAction(DragonRiderAction.ABILITY_USE)) {
            warnMissingAction("ability_use");
            return;
        }
        if (abilityName != null && !abilityName.isEmpty()) {
            useRidingAbility(abilityName);
        }
    }

    protected void onRiderAbilityStop(Player player, String abilityName) {
        if (!supportsRiderAction(DragonRiderAction.ABILITY_STOP)) {
            warnMissingAction("ability_stop");
            return;
        }
        if (abilityName != null && !abilityName.isEmpty()) {
            if (tryReleaseHeldRidingAbility(abilityName)) {
                return;
            }
            forceEndActiveAbility();
        }
    }

    protected boolean tryReleaseHeldRidingAbility(String abilityName) {
        return false;
    }

    public void useRidingAbility(String abilityName) {
        DragonAbilityType<?, ?> abilityType = resolveRidingAbilityType(abilityName);
        if (abilityType == null || !canUseResolvedRidingAbility(abilityType)) {
            return;
        }
        combatManager.tryUseAbility(abilityType);
    }

    @Nullable
    protected DragonAbilityType<?, ?> resolveRidingAbilityType(String abilityName) {
        if (abilityName == null || abilityName.isEmpty()) {
            return null;
        }
        return AbilityRegistry.get(abilityName);
    }

    protected boolean canUseResolvedRidingAbility(DragonAbilityType<?, ?> abilityType) {
        Entity rider = this.getControllingPassenger();
        if (!(rider instanceof LivingEntity)) {
            return false;
        }
        if (this.isTame() && rider instanceof Player player && !this.isOwnedBy(player)) {
            return false;
        }
        return isRidingAbilityAllowed(abilityType);
    }

    protected boolean isRidingAbilityAllowed(DragonAbilityType<?, ?> abilityType) {
        return true;
    }

    protected void onRiderOpenInventory(Player player) {
        if (!supportsRiderAction(DragonRiderAction.OPEN_INVENTORY)) {
            warnMissingAction("open_inventory");
        }
    }

    @Nullable
    public RiderAbilityBinding getPrimaryRiderAbility() {
        return null;
    }

    @Nullable
    public RiderAbilityBinding getSecondaryRiderAbility() {
        return null;
    }

    @Nullable
    public RiderAbilityBinding getTertiaryRiderAbility() {
        return null;
    }

    @Nullable
    public RiderAbilityBinding getAttackRiderAbility() {
        return null;
    }

    @Nullable
    public RiderDualAbilityBinding getPrimaryRiderDualAbility() {
        return null;
    }

    @Nullable
    public RiderDualAbilityBinding getSecondaryRiderDualAbility() {
        return null;
    }

    @Nullable
    public RiderDualAbilityBinding getTertiaryRiderDualAbility() {
        return null;
    }

    public int getMeleeMode() {
        return this.entityData.get(DATA_MELEE_MODE);
    }

    public void setMeleeMode(int mode) {
        this.entityData.set(DATA_MELEE_MODE, Mth.clamp(mode, 0, 1));
    }

    public void toggleMeleeMode() {
        setMeleeMode(getMeleeMode() == 0 ? 1 : 0);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveRideableData(tag);
        tag.putInt("MeleeMode", getMeleeMode());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MeleeMode")) {
            setMeleeMode(tag.getInt("MeleeMode"));
        }
        loadRideableData(tag);
    }

    public record RiderAbilityBinding(String abilityId, Activation activation) {
        public enum Activation {
            PRESS,
            HOLD
        }
    }

    public record RiderDualAbilityBinding(String tapAbilityId, RiderAbilityBinding holdAbility,
                                          int holdTicks, long holdMillis) {
        public RiderDualAbilityBinding {
            Objects.requireNonNull(tapAbilityId, "tapAbilityId");
            Objects.requireNonNull(holdAbility, "holdAbility");
            Objects.requireNonNull(holdAbility.abilityId(), "holdAbility.abilityId");
            Objects.requireNonNull(holdAbility.activation(), "holdAbility.activation");
            if (tapAbilityId.isBlank() || holdAbility.abilityId().isBlank()) {
                throw new IllegalArgumentException("Rider ability ids must not be blank");
            }
            if (holdTicks < 0 || holdMillis < 0 || (holdTicks > 0) == (holdMillis > 0)) {
                throw new IllegalArgumentException("Specify one positive hold threshold in ticks or milliseconds");
            }
        }

        public static RiderDualAbilityBinding ticks(String tapAbilityId, RiderAbilityBinding holdAbility, int ticks) {
            return new RiderDualAbilityBinding(tapAbilityId, holdAbility, ticks, 0L);
        }

        public static RiderDualAbilityBinding milliseconds(String tapAbilityId, RiderAbilityBinding holdAbility, long millis) {
            return new RiderDualAbilityBinding(tapAbilityId, holdAbility, 0, millis);
        }
    }

    protected EntityDataAccessor<Float> getRiderForwardAccessor() {
        return DATA_RIDER_FORWARD;
    }

    protected EntityDataAccessor<Float> getRiderStrafeAccessor() {
        return DATA_RIDER_STRAFE;
    }

    protected EntityDataAccessor<Integer> getGroundMoveStateAccessor() {
        return DATA_GROUND_MOVE_STATE;
    }

    protected EntityDataAccessor<Integer> getFlightModeAccessor() {
        return DATA_FLIGHT_MODE;
    }

    protected EntityDataAccessor<Boolean> getGoingUpAccessor() {
        return DATA_GOING_UP;
    }

    protected EntityDataAccessor<Boolean> getGoingDownAccessor() {
        return DATA_GOING_DOWN;
    }

    protected EntityDataAccessor<Boolean> getAcceleratingAccessor() {
        return DATA_ACCELERATING;
    }

    public void setLastRiderForward(float forward) {
        this.entityData.set(getRiderForwardAccessor(), forward);
    }

    public void setLastRiderStrafe(float strafe) {
        this.entityData.set(getRiderStrafeAccessor(), strafe);
    }

    public float getLastRiderForward() {
        return this.entityData.get(getRiderForwardAccessor());
    }

    public float getLastRiderStrafe() {
        return this.entityData.get(getRiderStrafeAccessor());
    }

    public int getGroundMoveState() {
        return this.entityData.get(getGroundMoveStateAccessor());
    }

    public void setGroundMoveStateFromAI(int state) {
        int clampedState = Mth.clamp(state, 0, 2);
        if (this.entityData.get(getGroundMoveStateAccessor()) != clampedState) {
            this.entityData.set(getGroundMoveStateAccessor(), clampedState);
            this.syncAnimState(clampedState, getFlightMode());
        }
    }

    public int getSyncedFlightMode() {
        return this.entityData.get(getFlightModeAccessor());
    }

    public int getEffectiveGroundState() {
        return this.entityData.get(getGroundMoveStateAccessor());
    }

    public boolean shouldUseRunAnimation() {
        LivingEntity target = getTarget();
        return target != null && target.isAlive();
    }

    public int getMovementState() {
        int groundState = getGroundMoveState();
        if (isAerial()) {
            return 0;
        }
        if (isVehicle() || groundState > 0) {
            return groundState;
        }
        if (getNavigation().isInProgress() && getNavigation().getPath() != null) {
            return shouldUseRunAnimation() ? 2 : 1;
        }
        return 0;
    }

    @Override
    public boolean isGoingUp() {
        return this.entityData.get(getGoingUpAccessor());
    }

    @Override
    public void setGoingUp(boolean goingUp) {
        this.entityData.set(getGoingUpAccessor(), goingUp);
    }

    @Override
    public boolean isGoingDown() {
        return this.entityData.get(getGoingDownAccessor());
    }

    @Override
    public void setGoingDown(boolean goingDown) {
        this.entityData.set(getGoingDownAccessor(), goingDown);
    }

    public boolean isAccelerating() {
        return this.entityData.get(getAcceleratingAccessor());
    }

    public void setAccelerating(boolean accelerating) {
        this.entityData.set(getAcceleratingAccessor(), accelerating);
    }

    public double getRiderFlightThrottle() {
        return riderFlightThrottle;
    }

    public void setRiderFlightThrottle(double throttle) {
        riderFlightThrottle = Math.max(0.0D, throttle);
    }

    public void resetRiderFlightThrottle() {
        riderFlightThrottle = 0.0D;
    }

    public final boolean isRiddenByRemotePlayer() {
        return level().isClientSide && getControllingPassenger() instanceof Player rider && !rider.isLocalPlayer();
    }

    public final float getRiderSteeringYaw(Player rider, float blend) {
        // The rider's vehicle packet already carries the result of this turn to the server.
        return rider.isLocalPlayer() ? Mth.rotLerp(blend, getYRot(), rider.getYRot()) : getYRot();
    }

    public final float getSyncedRiddenYaw() {
        int yaw = entityData.get(DATA_RIDDEN_YAW);
        return yaw < 0 ? getYRot() : (float) yaw / RIDER_YAW_UNITS_PER_DEGREE;
    }

    protected void copyRiderYaw(Player player) {
        if (player == null || isRiderLookLocked() || isRiddenByRemotePlayer()) {
            return;
        }

        float blendedYaw = getRiderSteeringYaw(player, 0.18F);

        this.setYRot(blendedYaw);
        this.yBodyRotO = this.yBodyRot;
        this.yBodyRot = blendedYaw;
        this.yHeadRotO = this.yHeadRot;
        this.setYHeadRot(blendedYaw);
    }

    @Override
    public void syncAnimState(int groundState, int flightMode) {
    }

    public void initializeAnimationState() {
        if (!level().isClientSide) {
            int initialGroundState = 0;
            int initialFlightMode = -1;
            if (isFlying()) {
                initialFlightMode = getFlightMode();
            }
            this.entityData.set(getGroundMoveStateAccessor(), initialGroundState);
            this.entityData.set(getFlightModeAccessor(), initialFlightMode);
            afterInitializeAnimationState();
        }
    }

    protected void afterInitializeAnimationState() {
    }

    public void resetAnimationState() {
        if (!level().isClientSide) {
            int currentGroundState = 0;
            int currentFlightMode = getFlightMode();
            this.entityData.set(getGroundMoveStateAccessor(), currentGroundState);
            this.entityData.set(getFlightModeAccessor(), currentFlightMode);
            this.syncAnimState(currentGroundState, currentFlightMode);
        }
    }

    @Override
    protected void tickRidden(@NotNull Player player, @NotNull Vec3 travelVector) {
        if (isRiderLookLocked()) {
            player.fallDistance = 0.0F;
            fallDistance = 0.0F;
            return;
        }
        super.tickRidden(player, travelVector);
    }

    @Override
    public @NotNull Vec3 getRiddenInput(@NotNull Player player, @NotNull Vec3 deltaIn) {
        Vec3 input = super.getRiddenInput(player, deltaIn);
        if (!level().isClientSide && !isFlying()) {
            float fwd = (float) Mth.clamp(input.z, -1.0, 1.0);
            float str = (float) Mth.clamp(input.x, -1.0, 1.0);
            this.setLastRiderForward(Math.abs(fwd) > 0.02f ? fwd : 0f);
            this.setLastRiderStrafe(Math.abs(str) > 0.02f ? str : 0f);
        }

        return input;
    }

    @Override
    public void removePassenger(@NotNull Entity passenger) {
        if (passenger == getControllingPassenger()) {
            clearRiderControlLock();
            setRiderPitchKeyMode(false);
            resetRiderFlightThrottle();
            setGoingUp(false);
            setGoingDown(false);
            forceEndActiveAbility();
        }
        super.removePassenger(passenger);
        if (!this.level().isClientSide) {
            this.setAccelerating(false);
            this.setRunning(false);
            this.setLastRiderForward(0f);
            this.setLastRiderStrafe(0f);
            this.entityData.set(getGroundMoveStateAccessor(), 0);
            this.syncAnimState(0, getSyncedFlightMode());
        }
    }


    public void tickAnimationStates() {
        int moveState = this.entityData.get(getGroundMoveStateAccessor());
        if (!isAerial() && getControllingPassenger() != null) {
            float fwd = this.entityData.get(getRiderForwardAccessor());
            float str = this.entityData.get(getRiderStrafeAccessor());
            if (Math.abs(fwd) + Math.abs(str) > 0.05f) {
                moveState = this.isAccelerating() ? 2 : 1;
            } else {
                moveState = 0;
            }
        }
        int flightMode = getFlightMode();
        boolean groundStateChanged = this.entityData.get(getGroundMoveStateAccessor()) != moveState;
        boolean flightModeChanged = this.entityData.get(getFlightModeAccessor()) != flightMode;

        if (groundStateChanged) {
            this.entityData.set(getGroundMoveStateAccessor(), moveState);
        }

        if (flightModeChanged) {
            this.entityData.set(getFlightModeAccessor(), flightMode);
        }
        if (groundStateChanged || flightModeChanged) {
            this.syncAnimState(moveState, flightMode);
        }
    }


    protected int getFlightMode() {
        return -1;
    }

    protected void trackRiderAirborneForLanding() {
        boolean airborneWhileInFlightState = isVehicle()
                && !onGround()
                && (isFlying() || isLanding() || isHovering() || isTakeoff());

        if (airborneWhileInFlightState) {
            riderWasAirborneForLanding = true;
            riderAirborneTicksForLanding++;
            return;
        }
        if (!isVehicle()) {
            riderWasAirborneForLanding = false;
            riderAirborneTicksForLanding = 0;
        }
    }

    protected boolean consumeRiderTouchdownFromAir(double maxUpwardVelocity) {
        boolean touchdown = onGround()
                && isVehicle()
                && riderWasAirborneForLanding
                && riderAirborneTicksForLanding >= 2
                && !isTakeoff()
                && getDeltaMovement().y <= maxUpwardVelocity;

        if (touchdown || onGround() || !isVehicle()) {
            riderWasAirborneForLanding = false;
            riderAirborneTicksForLanding = 0;
        }
        return touchdown;
    }

    protected double getAltitudeAboveCollisionTerrain(int maxDropBlocks, boolean blockOnFluids) {
        BlockPos origin = this.blockPosition();
        if (!level().hasChunkAt(origin)) {
            return Double.POSITIVE_INFINITY;
        }

        final AABB box = this.getBoundingBox();
        final int minBuildY = level().getMinBuildHeight();
        final double[] sampleX = {this.getX(), box.minX + 0.25D, box.maxX - 0.25D};
        final double[] sampleZ = {this.getZ(), box.minZ + 0.25D, box.maxZ - 0.25D};

        double bestAltitude = Double.POSITIVE_INFINITY;
        boolean foundGround = false;

        for (double sx : sampleX) {
            for (double sz : sampleZ) {
                int x = Mth.floor(sx);
                int z = Mth.floor(sz);
                int startY = Mth.floor(box.minY);
                int stopY = Math.max(minBuildY, startY - Math.max(1, maxDropBlocks));

                for (int y = startY; y >= stopY; y--) {
                    BlockPos checkPos = new BlockPos(x, y, z);
                    if (!level().hasChunkAt(checkPos)) {
                        continue;
                    }

                    BlockState state = level().getBlockState(checkPos);
                    if (blockOnFluids && !state.getFluidState().isEmpty()) {
                        return Double.POSITIVE_INFINITY;
                    }

                    VoxelShape shape = state.getCollisionShape(level(), checkPos);
                    if (shape.isEmpty()) {
                        continue;
                    }

                    double topY = y + shape.max(Direction.Axis.Y);
                    double altitude = box.minY - topY;
                    if (altitude < bestAltitude) {
                        bestAltitude = altitude;
                    }
                    foundGround = true;
                    break;
                }
            }
        }

        if (!foundGround) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.max(0.0D, bestAltitude);
    }

    @Override
    public boolean isFlying() {
        return isDragonFlying();
    }

    protected boolean isDragonFlying() {
        return false;
    }

    public boolean isExecutingCombatAction() {
        return DragonBehaviourEligibility.hasCommittedAction(this);
    }

    public final boolean hasCommittedCombatMovement(long gameTime) {
        var movement = getAIMovement();
        return isExecutingCombatAction() || isTakeoff() || isLanding()
                || movement.brainMovement().hasRecentCombatHold(movement.getMovementCommandGeneration(), gameTime);
    }

    public boolean isTakeoff() {
        return false;
    }

    public boolean isLanding() {
        return false;
    }

    public boolean isHovering() {
        return false;
    }

    @Override
    public boolean isWalking() {
        return !isFlying() && getEffectiveGroundState() == 1;
    }

    @Override
    public boolean isRunning() {
        return !isFlying() && getEffectiveGroundState() == 2;
    }

    public void setRunning(boolean running) {
    }

    @Override
    protected void onMovementInputRestricted() {
        super.onMovementInputRestricted();
        if (!level().isClientSide) aiMovement.stopAndClearAllMovement();
        setGoingUp(false);
        setGoingDown(false);
        setAccelerating(false);
    }

    public void prepareForMounting() {
        if (level().isClientSide) {
            return;
        }

        resetForRiderTransition();
        afterPrepareForMounting();
    }

    protected void clearSittingForMounting() {
        setOrderedToSit(false);
    }

    protected void afterPrepareForMounting() {
    }

    private void saveRideableData(CompoundTag tag) {
        tag.putBoolean("Flying", isFlying());
        tag.putBoolean("Takeoff", isTakeoff());
        tag.putBoolean("Hovering", isHovering());
        tag.putBoolean("Landing", isLanding());
        tag.putBoolean("Running", isRunning());
        tag.putBoolean("Accelerating", this.entityData.get(getAcceleratingAccessor()));
        tag.putBoolean("GoingUp", isGoingUp());
        tag.putBoolean("GoingDown", isGoingDown());
        tag.putInt("GroundMoveState", this.entityData.get(getGroundMoveStateAccessor()));
        tag.putInt("FlightMode", this.entityData.get(getFlightModeAccessor()));
        tag.putFloat("RiderForward", this.entityData.get(getRiderForwardAccessor()));
        tag.putFloat("RiderStrafe", this.entityData.get(getRiderStrafeAccessor()));
        tag.putBoolean("IsSitting", this.isOrderedToSit());
        saveSitProgress(tag);
    }

    private void loadRideableData(CompoundTag tag) {
        boolean savedFlying = tag.contains("Flying") ? tag.getBoolean("Flying")
                : this instanceof RideableFlyingDragon && tag.getBoolean("NoGravity") && !tag.getBoolean("OnGround");
        boolean savedTakeoff = tag.getBoolean("Takeoff");
        boolean savedHovering = tag.getBoolean("Hovering");
        boolean savedLanding = tag.getBoolean("Landing");
        savedFlying |= (savedTakeoff || savedHovering || savedLanding) && !tag.getBoolean("OnGround");
        applyLoadedFlightState(savedFlying, false, savedHovering, false);
        boolean restoredFlying = isFlying();

        this.setRunning(tag.getBoolean("Running"));
        this.setAccelerating(tag.getBoolean("Accelerating"));
        this.setGoingUp(restoredFlying && tag.getBoolean("GoingUp"));
        this.setGoingDown(restoredFlying && tag.getBoolean("GoingDown"));

        int groundState = tag.contains("GroundMoveState") ? tag.getInt("GroundMoveState") : 0;
        this.entityData.set(getGroundMoveStateAccessor(), Mth.clamp(groundState, 0, 2));

        int flightMode = tag.contains("FlightMode") ? tag.getInt("FlightMode") : -1;
        this.entityData.set(getFlightModeAccessor(), restoredFlying ? Mth.clamp(flightMode, -1, MAX_PERSISTED_FLIGHT_MODE) : -1);

        float riderForward = tag.contains("RiderForward") ? tag.getFloat("RiderForward") : 0f;
        float riderStrafe = tag.contains("RiderStrafe") ? tag.getFloat("RiderStrafe") : 0f;
        this.entityData.set(getRiderForwardAccessor(), riderForward);
        this.entityData.set(getRiderStrafeAccessor(), riderStrafe);

        boolean savedSitting = tag.contains("IsSitting")
                ? tag.getBoolean("IsSitting")
                : this.isOrderedToSit();
        savedSitting |= this.isTame() && this.getCommand() == 1 && !restoredFlying;
        this.setOrderedToSit(savedSitting);
        clearSitTransitionFlags();
        forceSitProgress(savedSitting ? maxSitTicks() : 0.0F);

        if (!level().isClientSide) {
            this.syncAnimState(this.entityData.get(getGroundMoveStateAccessor()),
                    this.entityData.get(getFlightModeAccessor()));
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide) {
            this.aiMovement.serverTick();
        }

        if (!level().isClientSide && this.tickCount == 1) {
            initializeAnimationState();
            resetAnimationState();
        }
        tickMountedState();
        tickRiderFlexTimers();
        if (level().isClientSide) {
            tickGroundLean();
        }
    }

    public final float getGroundLeanDegrees(float partialTick) {
        return Mth.lerp(partialTick, prevGroundLean, groundLean);
    }

    private void tickGroundLean() {
        boolean offFlightAndWater = canWalk() && !isAerial() && !isInWaterOrBubble() && !isInLava()
                && !isPassenger() && isAlive();
        float previous = groundLean;
        groundLean = DragonGroundLean.step(groundLean, offFlightAndWater,
                offFlightAndWater && isLeaningIntoGroundTurn(),
                walkAnimation.speed(), (float) getYawVelocity().get(1.0F));
        prevGroundLean = offFlightAndWater ? previous : 0.0F;
    }

    private boolean isLeaningIntoGroundTurn() {
        if (!onGround() || isMovementInputRestricted() || isInSitTransition() || isExecutingCombatAction()) {
            return false;
        }
        var movement = getAnimatableInstanceCache().getManagerForId(getId())
                .getAnimationControllers().get(AnimationHelper.MOVEMENT_CONTROLLER);
        if (movement == null || movement.getTriggeredAnimation() != null
                || movement.getAnimationState() == AnimationController.State.STOPPED) {
            return false;
        }
        // Chimera keeps a stable idle base while blending the requested walk or run over it.
        if (movement instanceof ChimeraGroundController<?> chimera && chimera.isMovingGait()) return true;
        var current = movement.getCurrentAnimation();
        if (current == null) return false;
        String name = current.animation().name();
        return switch (name.substring(name.lastIndexOf('.') + 1)) {
            case "walk", "run", "walk2", "run2" -> true;
            default -> false;
        };
    }

    public void restoreMountedAnimationStateAfterLogin() {
        if (level().isClientSide) {
            return;
        }
        setPersistenceRequired();
        initializeAnimationState();
        resetAnimationState();
        tickAnimationStates();
        syncAnimState(getGroundMoveState(), getSyncedFlightMode());
        setAccelerating(false);
        setLastRiderForward(0f);
        setLastRiderStrafe(0f);

        if (isOrderedToSit()) {
            forceSitProgress(maxSitTicks());
        }
    }

    private void tickRiderFlexTimers() {
        if (!level().isClientSide && riderFlexCooldownTicks > 0) {
            riderFlexCooldownTicks--;
        }
        if (!level().isClientSide && riderFlexLookLockTicks > 0) {
            if (!isAlive() || isDying() || isIncapacitated()
                    || !(getControllingPassenger() instanceof Player)) {
                riderFlexLookLockTicks = 0;
            } else {
                riderFlexLookLockTicks--;
            }
            if (riderFlexLookLockTicks == 0) {
                entityData.set(DATA_RIDER_FLEX_LOOK_LOCKED, false);
            }
        }
    }

    private void tickMountedState() {
        if (level().isClientSide) {
            return;
        }

        boolean mounted = isVehicle();
        // Position-only movement updates can interrupt vanilla yaw interpolation on observers.
        int yaw = mounted && getControllingPassenger() instanceof Player
                ? Math.floorMod(Math.round(getYRot() * RIDER_YAW_UNITS_PER_DEGREE), 360 * RIDER_YAW_UNITS_PER_DEGREE)
                : -1;
        entityData.set(DATA_RIDDEN_YAW, yaw);
        if (mounted && !wasVehicleLastTick) {
            onMountedStateStarted();
        } else if (!mounted && wasVehicleLastTick) {
            onMountedStateStopped();
        }
        wasVehicleLastTick = mounted;
    }

    protected void onMountedStateStarted() {
        if (getCommand() == 1
                || isOrderedToSit()
                || isInSittingPose()
                || getSitProgress() > 0.0F
                || isInSitTransition()
                || isSleepLocked()
                || isNapping()
                || getRestComponent().isResting()
                || isPlayingSeatedVocal()) {
            resetForRiderTransition();
        }
    }

    protected void onMountedStateStopped() {
    }

    protected void onSitStateHardReset() {
    }

    protected void resetForRiderTransition() {
        interruptRestForMounting();
        if (getCommand() == 1) {
            setCommand(0);
        } else {
            clearSittingForMounting();
        }
        clearSitTransitionState();
        onSitStateHardReset();
        clearSitProgress();
        setInSittingPose(false);
        clearRiderControlLock();
        setRunning(false);
        setAccelerating(false);
        resetRiderFlightThrottle();
        setGoingUp(false);
        setGoingDown(false);
        setLastRiderForward(0f);
        setLastRiderStrafe(0f);
        setGroundMoveStateFromAI(0);
        stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, null);
        forceEndActiveAbility();
        setAggressive(false);
        setTarget(null);
        getAIMovement().stopAndClearAllMovement();
    }


    protected void applyLoadedFlightState(boolean flying, boolean takeoff, boolean hovering, boolean landing) {
    }

    public void lockRiderControls(int ticks) {
        riderControlLockTicks = Math.max(riderControlLockTicks, Math.max(0, ticks));
        this.entityData.set(DATA_RIDER_LOCKED, true);
    }

    protected final boolean tickIncapacitatedRider(Player player) {
        if (!isIncapacitated()) return false;
        player.fallDistance = 0.0F;
        setTarget(null);
        setLastRiderForward(0.0F);
        setLastRiderStrafe(0.0F);
        setGroundMoveStateFromRider(0);
        restrictMovementInput();
        return true;
    }

    public boolean areRiderControlsLocked() {
        if (isIncapacitated()) return true;
        return level().isClientSide ? this.entityData.get(DATA_RIDER_LOCKED) : riderControlLockTicks > 0 || isGettingUp();
    }

    public boolean isRiderDismountLocked() {
        return areRiderControlsLocked();
    }

    public final boolean isRiderLookLocked() {
        return entityData.get(DATA_RIDER_FLEX_LOOK_LOCKED) && isAlive() && !isDying()
                && !isIncapacitated() && getControllingPassenger() instanceof Player;
    }

    public boolean canRiderShiftDismount() {
        return !isRiderDismountLocked();
    }

    public void clearRiderControlLock() {
        riderFlexLookLockTicks = 0;
        entityData.set(DATA_RIDER_FLEX_LOOK_LOCKED, false);
        if (riderControlLockTicks > 0 || this.entityData.get(DATA_RIDER_LOCKED)) {
            riderControlLockTicks = 0;
            this.entityData.set(DATA_RIDER_LOCKED, false);
        }
    }

    protected void tickRiderControlLock() {
        if (!level().isClientSide && riderControlLockTicks > 0) {
            riderControlLockTicks--;
            if (riderControlLockTicks == 0) {
                this.entityData.set(DATA_RIDER_LOCKED, false);
            }
        }
    }
}
