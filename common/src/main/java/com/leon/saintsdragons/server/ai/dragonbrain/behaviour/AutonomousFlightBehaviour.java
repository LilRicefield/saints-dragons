package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.DragonAirCombatHelper;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.DragonFlightBehaviorProfile;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class AutonomousFlightBehaviour<T extends RideableFlyingDragon> extends DragonBehaviour<T> {
    private static final int STUCK_RETARGET_TICKS = 20;
    private static final double FORAGING_MIN_RANGE = 24.0D;
    private static final double FORAGING_EXTRA_RANGE = 40.0D;
    private static final int FORAGING_TARGET_ATTEMPTS = 10;
    protected final DragonFlightBehaviorProfile profile;
    private final double cruiseSpeed;
    private final int takeoffAnimationTicks;

    private Vec3 targetPosition;
    private int timeSinceTargetChange;
    private long lastLandingTime;
    private long nextDecisionAt;
    private boolean currentCruiseDive;
    private int spaceRetryTicks;
    private boolean landingRequested;

    public AutonomousFlightBehaviour(DragonFlightBehaviorProfile profile,
                                     double cruiseSpeed,
                                     int takeoffAnimationTicks) {
        super(Map.of(DragonMemories.MOVEMENT_INTENT, MemoryStatus.REGISTERED));
        this.profile = profile;
        this.cruiseSpeed = cruiseSpeed;
        this.takeoffAnimationTicks = takeoffAnimationTicks;
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return 0.3F;
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return !dragon.isTakeoff() && !dragon.isLanding() && !landingRequested
                && !dragon.getAIMovement().hasActiveLandingTransition() && !hasCommittedAction(dragon);
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!canUseAutonomousFlight(dragon) || dragon.getAIMovement().hasActiveLandingTransition()) {
            return "flight-unavailable";
        }
        if (!dragon.isAerial() && !DragonAirCombatHelper.canTriggerAiFlight(dragon)) {
            return "takeoff-unavailable";
        }
        if (!shouldRecoverFromGroundPathFailure(dragon)) {
            if (!dragon.isFlying() && context.gameTime() - lastLandingTime < getLandingCooldownTicks(dragon)) {
                return "landing-cooldown";
            }
            if (context.gameTime() < nextDecisionAt) return "decision-cooldown:" + (nextDecisionAt - context.gameTime());
        }
        return null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (idleRejection(context) != null) return false;
        boolean recoveringGroundPath = shouldRecoverFromGroundPathFailure(dragon);

        boolean shouldFly = recoveringGroundPath
                || dragon.isOverStandardFlightDanger()
                || (dragon.isFlying()
                ? shouldKeepFlying(dragon)
                : dragon.hasStandardTakeoffClearance(getTakeoffClearanceHeight(dragon)) && shouldTakeOff(dragon));
        nextDecisionAt = context.gameTime() + Math.max(1, nextDecisionCooldown(dragon, getDecisionIntervalTicks(dragon)));

        if (!shouldFly) {
            return false;
        }

        landingRequested = false;
        targetPosition = findCruiseTarget(dragon);
        return targetPosition != null || dragon.isFlying();
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (dragon.isVehicle() || dragon.isPassenger()) {
            return false;
        }
        if (dragon.getAIMovement().hasActiveLandingTransition()) return !dragon.onGround();
        if (!canContinueAutonomousFlight(dragon)) {
            if (!dragon.isAerial() || !shouldLandWhenAutonomousFlightBlocked(dragon)) return false;
            landingRequested = true;
        }
        if (dragon.isLanding() || !landingRequested && shouldLandNow(dragon)) landingRequested = true;
        return dragon.isAerial() && (landingRequested || targetPosition == null
                || (usesAmbientCourse(dragon) && !currentCruiseDive) || dragon.distanceToSqr(targetPosition) > 9.0D);
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        dragon.getAIMovement().clearGroundPathFailureHistory();
        if (targetPosition == null) {
            beginLandingApproach(context);
            return;
        }
        if (dragon.onGround() && !dragon.isFlying() && !dragon.isTakeoff() && !dragon.isLanding()) {
            beginAutonomousTakeoff(dragon);
        } else {
            dragon.beginAiFlight();
        }
        setMoveIntent(context, targetPosition, getCruiseSpeed(targetPosition));
        dragon.setAccelerating(currentCruiseDive);
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        timeSinceTargetChange++;
        if (spaceRetryTicks > 0) {
            spaceRetryTicks--;
            return;
        }

        if (dragon.isTakeoff() && dragon.isFlying() && !dragon.onGround()) {
            dragon.beginAiFlight();
        }

        if (dragon.getAIMovement().hasActiveLandingTransition()) {
            dragon.setAccelerating(false);
            return;
        }
        if (landingRequested || dragon.isLanding()) {
            // A failed attempt may be repositioning through the movement controller.
            // Wait for that flight, then search afresh instead of retrying a stale cruise point.
            if (!dragon.getAIMovement().isPathing()) beginLandingApproach(context);
            return;
        }

        boolean needsTarget = needsNewCruiseTarget(dragon);
        if (needsTarget || approachingWanderTarget(dragon)) {
            Vec3 next = findCruiseTarget(dragon);
            // An early handoff is optional. Keep flying the valid leg if the next one isn't ready.
            if (next == null && !needsTarget) return;
            targetPosition = next;
            timeSinceTargetChange = 0;
            if (targetPosition == null) {
                beginLandingApproach(context);
                return;
            }
            setMoveIntent(context, targetPosition, getCruiseSpeed(targetPosition));
            dragon.setAccelerating(currentCruiseDive);
        }
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        targetPosition = null;
        timeSinceTargetChange = 0;
        currentCruiseDive = false;
        spaceRetryTicks = 0;
        landingRequested = false;
        dragon.setAccelerating(false);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        dragon.getAIMovement().stopAndClearAllMovement();
        if (!dragon.isFlying()) {
            lastLandingTime = dragon.level().getGameTime();
        }
    }

    protected final boolean isGroundedByTaming(T dragon) {
        return dragon.isTame() && !dragon.isForaging();
    }

    protected boolean canUseAutonomousFlight(T dragon) {
        LivingEntity target = dragon.getTarget();
        return !dragon.isBaby()
                && !dragon.isInLove()
                && !dragon.isLanding()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleeping()
                && !dragon.isSleepingExiting()
                && !dragon.isAiLandingRecoveryActive()
                && (target == null || !target.isAlive());
    }

    protected boolean canContinueAutonomousFlight(T dragon) {
        LivingEntity target = dragon.getTarget();
        return !dragon.isInLove()
                && !dragon.isOrderedToSit()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isSleeping()
                && !dragon.isSleepingExiting()
                && (target == null || !target.isAlive());
    }

    protected boolean shouldLandWhenAutonomousFlightBlocked(T dragon) {
        return false;
    }

    protected void beginAutonomousTakeoff(T dragon) {
        dragon.beginAiTakeoff(takeoffAnimationTicks);
    }

    protected boolean shouldLandNow(T dragon) {
        return dragon.isFlying() && !shouldKeepFlying(dragon) && !dragon.isOverStandardFlightDanger();
    }

    protected boolean shouldTakeOff(T dragon) {
        return dragon.isOverStandardFlightDanger()
                || dragon.getRandom().nextInt(Math.max(1, getTakeoffRoll(dragon))) == 0;
    }

    protected boolean shouldRecoverFromGroundPathFailure(T dragon) {
        return !dragon.isAerial()
                && dragon.getAIMovement().hasRepeatedGroundPathFailures()
                && DragonAirCombatHelper.canTriggerAiFlight(dragon);
    }

    protected boolean shouldKeepFlying(T dragon) {
        return dragon.isOverStandardFlightDanger()
                || dragon.getRandom().nextInt(Math.max(1, getKeepFlyingRoll(dragon))) != 0;
    }

    protected Vec3 findCruiseTarget(T dragon) {
        if (dragon.isForaging()) return findCruiseTarget(dragon, FORAGING_MIN_RANGE, FORAGING_EXTRA_RANGE);
        return findCruiseTarget(dragon, getCruiseMinRange(dragon), getCruiseExtraRange(dragon));
    }

    protected boolean usesAmbientCourse(T dragon) {
        return !dragon.isTame();
    }

    protected Vec3 findCruiseTarget(T dragon, double minimumRange, double extraRange) {
        int attempts = Math.max(dragon.isForaging() ? FORAGING_TARGET_ATTEMPTS : 1, getCruiseTargetAttempts(dragon));
        for (int attempt = 0; attempt < attempts; attempt++) {
            currentCruiseDive = false;
            Vec3 cruiseTarget = usesAmbientCourse(dragon) && attempt == 0
                    ? dragon.getAIMovement().flightSpace().findCruiseTarget(getCruiseTurnDegrees(dragon),
                        minimumRange, extraRange, getMaxHeightAboveGround(dragon),
                        dragon.isFlightControllerStuck() || dragon.horizontalCollision, true)
                    : dragon.findStandardAiFlightTarget(getCruiseTurnDegrees(dragon), minimumRange, extraRange,
                        getMaxHeightAboveGround(dragon), dragon.isFlightControllerStuck());
            Vec3 target = adjustCruiseTarget(dragon, cruiseTarget);
            if (cruiseTarget != null && shouldUseAutonomousDiveTarget(dragon, cruiseTarget)) {
                Vec3 diveTarget = buildAutonomousDiveTarget(dragon, cruiseTarget);
                currentCruiseDive = diveTarget != cruiseTarget;
                target = adjustCruiseTarget(dragon, diveTarget);
            }
            if (target != null && !dragon.isBeyondForagingRange(target) && isCruiseTargetAllowed(dragon, target)
                    && dragon.isValidStandardFlightTarget(target)) {
                return target;
            }
        }

        currentCruiseDive = false;
        return null;
    }

    protected Vec3 adjustCruiseTarget(T dragon, Vec3 cruiseTarget) {
        return cruiseTarget;
    }

    protected int getCruiseTargetAttempts(T dragon) {
        return 1;
    }

    protected boolean isCruiseTargetAllowed(T dragon, Vec3 cruiseTarget) {
        return true;
    }

    public final double getCruiseSpeed() {
        return cruiseSpeed;
    }

    protected double getCruiseSpeed(Vec3 targetPosition) {
        return currentCruiseDive ? getAutonomousDiveSpeed() : cruiseSpeed;
    }

    protected void beginLandingApproach(DragonBrainContext<T> context) {
        landingRequested = true;
        targetPosition = null;
        currentCruiseDive = false;
        context.dragon().setAccelerating(false);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        Vec3 landingTarget = getLandingTarget(context.dragon());
        if (landingTarget == null) {
            context.dragon().getAIMovement().requestGroundTransition((LivingEntity) null,
                    getLandingSpeed(context.dragon()));
        } else {
            context.dragon().getAIMovement().requestGroundTransition(landingTarget,
                    getLandingSpeed(context.dragon()));
        }
        spaceRetryTicks = 20;
    }

    protected @Nullable Vec3 getLandingTarget(T dragon) {
        return null;
    }

    protected double getLandingSpeed(T dragon) {
        return dragon instanceof DragonAirCombatSettingsProvider settings
                ? settings.getAiAirCombatSettings().landingSpeed() : 1.0D;
    }

    protected boolean isCurrentCruiseDive() {
        return currentCruiseDive;
    }

    private boolean needsNewCruiseTarget(T dragon) {
        if (targetPosition == null) {
            return true;
        }
        if (dragon.distanceToSqr(targetPosition) < profile.targetReachedDistanceSq()) {
            return true;
        }
        if (dragon.isFlightControllerRetrying()) {
            return timeSinceTargetChange >= STUCK_RETARGET_TICKS;
        }
        if (dragon.isFlightControllerFailed()) {
            return true;
        }
        if (timeSinceTargetChange > profile.maxTargetAgeTicks()) {
            return true;
        }
        return dragon.tickCount % 20 == 0 && !dragon.isValidStandardFlightTarget(targetPosition);
    }

    private boolean approachingWanderTarget(T dragon) {
        if (currentCruiseDive || dragon.isTakeoff() || timeSinceTargetChange < 12 || timeSinceTargetChange % 5 != 0
                || !usesAmbientCourse(dragon) || dragon.isFlightControllerRetrying()) return false;
        return dragon.getAIMovement().flightSpace().canLeadWander(targetPosition, profile.targetReachedDistanceSq());
    }

    protected void setMoveIntent(DragonBrainContext<T> context, Vec3 target, double speed) {
        if (target != null) {
            DragonFlightRequest request = usesAmbientCourse(context.dragon()) && !currentCruiseDive
                    ? DragonFlightRequest.wander(target, speed, DragonFlightRequest.Arrival.PASS_THROUGH)
                    : DragonFlightRequest.cruise(target, speed);
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.flight(request));
        }
    }

    protected int nextDecisionCooldown(T dragon, int baseInterval) {
        int jitter = Math.max(1, baseInterval / 2);
        return baseInterval + dragon.getRandom().nextInt(jitter);
    }

    protected int getLandingCooldownTicks(T dragon) {
        return profile.landingCooldownTicks();
    }

    protected int getDecisionIntervalTicks(T dragon) {
        return profile.decisionIntervalClear();
    }

    protected int getTakeoffRoll(T dragon) {
        return profile.takeoffRollClear();
    }

    protected int getKeepFlyingRoll(T dragon) {
        return profile.keepFlyingRollClear();
    }

    protected int getTakeoffClearanceHeight(T dragon) {
        return 10;
    }

    protected double getCruiseTurnDegrees(T dragon) {
        return 180.0D;
    }

    protected double getCruiseMinRange(T dragon) {
        return 50.0D;
    }

    protected double getCruiseExtraRange(T dragon) {
        return 80.0D;
    }

    protected double getMaxHeightAboveGround(T dragon) {
        return 50.0D;
    }

    protected boolean shouldUseAutonomousDiveTarget(T dragon, Vec3 cruiseTarget) {
        if (!dragon.isFlying() || dragon.isLanding() || dragon.getTarget() != null) {
            return false;
        }
        if (dragon.isInWater() || dragon.isInWaterOrBubble() || dragon.isInLava()) {
            return false;
        }
        if (!canAutonomousDiveInWeather(dragon) && (dragon.level().isThundering() || dragon.level().isRaining())) {
            return false;
        }
        if (dragon.getRandom().nextInt(Math.max(1, getAutonomousDiveRoll(dragon))) != 0) {
            return false;
        }
        return altitudeAboveTerrain(dragon, dragon.position()) >= getAutonomousDiveMinAltitude(dragon);
    }

    protected boolean canAutonomousDiveInWeather(T dragon) {
        return false;
    }

    protected int getAutonomousDiveRoll(T dragon) {
        return 3;
    }

    protected double getAutonomousDiveMinAltitude(T dragon) {
        return 28.0D;
    }

    protected double getAutonomousDiveAngleDegrees(T dragon) {
        return 34.0D;
    }

    protected double getAutonomousDivePullOutAltitude(T dragon) {
        return 10.0D;
    }

    protected double getAutonomousDiveSpeed() {
        return cruiseSpeed * 1.6D;
    }

    protected Vec3 buildAutonomousDiveTarget(T dragon, Vec3 cruiseTarget) {
        Vec3 current = dragon.position();
        double dx = cruiseTarget.x - current.x;
        double dz = cruiseTarget.z - current.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        if (horizontalDistance < 8.0D) {
            return cruiseTarget;
        }

        var space = dragon.getAIMovement().flightSpace().observe(cruiseTarget);
        if (space == null || !space.clear() || !space.floorKnown() || space.ceilingKnown()) return cruiseTarget;
        double groundY = space.floor();
        double pullOutY = groundY + getAutonomousDivePullOutAltitude(dragon);
        double angledY = current.y - horizontalDistance * Math.tan(Math.toRadians(getAutonomousDiveAngleDegrees(dragon)));
        double targetY = Mth.clamp(angledY, pullOutY, current.y - 2.0D);
        return new Vec3(cruiseTarget.x, targetY, cruiseTarget.z);
    }

    protected double altitudeAboveTerrain(T dragon, Vec3 position) {
        var space = dragon.getAIMovement().flightSpace().observe(position);
        return space == null || !space.clear() || space.ceilingKnown() ? 0.0D : position.y - space.floor();
    }
}
