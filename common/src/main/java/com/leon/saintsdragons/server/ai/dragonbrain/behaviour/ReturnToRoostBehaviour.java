package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.navigation.DragonAIMovementController;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncSwimController;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.component.DragonRoostProfile;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class ReturnToRoostBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final int MAX_ROUTE_FAILURES = 3;
    private static final int FAILED_ROUTE_RETRY_TICKS = 100;
    private static final double MAX_LOCAL_FLIGHT_LEG = 96.0D;
    private static final double MIN_LOCAL_FLIGHT_LEG = 12.0D;
    private static final double MIN_ROUTE_PROGRESS = 2.0D;

    private final double arrivalRadius;
    private final double arrivalRadiusSqr;
    private final double territoryRadiusSqr;
    private final double territoryReturnRadiusSqr;
    private final double swimSpeedModifier;
    private final float swimTurnSpeed;
    @Nullable
    private final AutonomousFlightBehaviour<?> autonomousFlight;
    private boolean returningToTerritory;
    private int routeFailures;
    private boolean routeRetryRequested;
    private double attemptStartDistance = Double.NaN;
    private ReturnPhase returnPhase = ReturnPhase.INACTIVE;
    private String returnPhaseReason = "not-started";

    public ReturnToRoostBehaviour(DragonRoostProfile profile,
                                  double swimSpeedModifier,
                                  float swimTurnSpeed) {
        this(
                profile,
                swimSpeedModifier,
                swimTurnSpeed,
                null
        );
    }

    public ReturnToRoostBehaviour(DragonRoostProfile profile,
                                  double swimSpeedModifier,
                                  float swimTurnSpeed,
                                  @Nullable AutonomousFlightBehaviour<?> autonomousFlight) {
        super(Map.of(
                DragonMemories.HOME, MemoryStatus.VALUE_PRESENT,
                DragonMemories.ROOST_SLEEP_POSITION, MemoryStatus.REGISTERED,
                DragonMemories.MOVEMENT_INTENT, MemoryStatus.REGISTERED
        ));
        this.arrivalRadius = profile.sleepRadius();
        this.arrivalRadiusSqr = profile.sleepRadius() * profile.sleepRadius();
        this.territoryRadiusSqr = profile.territoryRadius() * profile.territoryRadius();
        this.territoryReturnRadiusSqr = profile.returnRadius() * profile.returnRadius();
        this.swimSpeedModifier = swimSpeedModifier;
        this.swimTurnSpeed = swimTurnSpeed;
        this.autonomousFlight = autonomousFlight;
    }

    protected ReturnToRoostBehaviour(double swimSpeedModifier, float swimTurnSpeed) {
        super(Map.of(DragonMemories.MOVEMENT_INTENT, MemoryStatus.REGISTERED));
        this.arrivalRadius = 0.0D;
        this.arrivalRadiusSqr = 0.0D;
        this.territoryRadiusSqr = 0.0D;
        this.territoryReturnRadiusSqr = 0.0D;
        this.swimSpeedModifier = swimSpeedModifier;
        this.swimTurnSpeed = swimTurnSpeed;
        this.autonomousFlight = null;
    }

    @Override
    public DragonBehaviourInterruption interruptionType() {
        return DragonBehaviourInterruption.RETURN_HOME;
    }

    @Override
    public boolean canYieldTo(DragonBrainContext<T> context, DragonBehaviourInterruption interruption) {
        return super.canYieldTo(context, interruption)
                && (interruption != DragonBehaviourInterruption.WATER_ESCAPE || !context.dragon().canSwim());
    }

    @Override
    public boolean requestsInterruption(DragonBrainContext<T> context) {
        return wantsToReturn(context);
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return wantsToReturn(context);
    }

    protected boolean wantsToReturn(DragonBrainContext<T> context) {
        if (context.dragon().isInLove()) {
            return false;
        }
        boolean returningForSleep = shouldReturnForSleep(context);
        return (returningForSleep && needsSleepReturnMovement(context))
                || isOutsideTerritory(context, territoryRadiusSqr);
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        if (routeRetryRequested || context.dragon().isInLove()) {
            return false;
        }
        return stillReturning(context);
    }

    protected boolean stillReturning(DragonBrainContext<T> context) {
        if (shouldReturnForSleep(context)) {
            return needsSleepReturnMovement(context);
        }
        if (!returningToTerritory && isOutsideTerritory(context, territoryRadiusSqr)) {
            returningToTerritory = true;
        }
        return returningToTerritory
                && (context.dragon().getAIMovement().hasTravelCrossing() || context.dragon().isAerial()
                || isOutsideTerritory(context, territoryReturnRadiusSqr));
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        routeFailures = 0;
        routeRetryRequested = false;
        attemptStartDistance = Double.NaN;
        returningToTerritory = !shouldReturnForSleep(context)
                && isOutsideTerritory(context, territoryRadiusSqr);
        setReturnPhase(ReturnPhase.INACTIVE, "starting");
        if (context.dragon().getAIMovement().hasFailed()) clearMovement(context);
        updateReturnMovement(context);
    }

    @Override
    protected int cooldownForTicks(DragonBrainContext<T> context) {
        return routeRetryRequested ? FAILED_ROUTE_RETRY_TICKS : 0;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        updateReturnMovement(context);
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        if (!routeRetryRequested) setReturnPhase(ReturnPhase.INACTIVE, "behaviour-stopped");
        stopReturnMovement(context);
    }

    @Override
    public List<MemoryModuleType<?>> clearMemoriesWhenStopped() {
        return List.of(
                DragonMemories.MOVEMENT_INTENT,
                DragonMemories.WALK_TARGET,
                DragonMemories.PATH,
                DragonMemories.CANT_REACH_WALK_TARGET_SINCE
        );
    }

    private boolean shouldReturnForSleep(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        GlobalPos home = context.memories().get(DragonMemories.HOME).orElse(null);
        return home != null
                && home.dimension().equals(context.level().dimension())
                && !dragon.isTame()
                && dragon.wantsToReturnToSleepSite()
                && dragon.isAlive()
                && !dragon.isDying()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleeping()
                && !dragon.isSleepTransitioning()
                && dragon.hurtTime <= 0
                && dragon.getTarget() == null;
    }

    private boolean needsSleepReturnMovement(DragonBrainContext<T> context) {
        GlobalPos destination = getDestination(context, true);
        return context.dragon().isInWaterOrBubble()
                || context.dragon().isAerial()
                || destination.pos().distSqr(context.dragon().blockPosition()) > arrivalRadiusSqr;
    }

    private void updateReturnMovement(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        GlobalPos destination = destination(context);
        if (routeRetryRequested || destination == null) {
            return;
        }
        boolean wet = dragon.isInWaterOrBubble();
        if (!needsMovement(context)) {
            setReturnPhase(ReturnPhase.ARRIVED, "inside-return-radius");
            stopReturnMovement(context);
            return;
        }

        DragonAIMovementController movement = dragon.getAIMovement();
        Vec3 target = Vec3.atBottomCenterOf(destination.pos());
        if (movement.hasTravelFlight() && requestTrip(context, target)) {
            setReturnPhase(dragon.isAerial() ? ReturnPhase.AIR_ROUTE : ReturnPhase.WATER_ROUTE, "travel-crossing");
            return;
        }
        if (!wet && dragon.isAerial() && dragon instanceof RideableFlyingDragon flying) {
            flyHome(context, flying, target);
            return;
        }
        if (movement.hasFailed()) {
            recoverRoute(context, target);
            return;
        }
        if (wet) {
            if (requestTrip(context, target)) {
                setReturnPhase(ReturnPhase.WATER_ROUTE, "travel-crossing");
            } else {
                swimUntilRetry(dragon, target);
                setReturnPhase(ReturnPhase.WATER_ROUTE, "swimming-until-retry");
            }
            return;
        }
        if (shouldIssueRoute(context, ReturnPhase.GROUND_ROUTE)) requestTrip(context, target);
        setReturnPhase(ReturnPhase.GROUND_ROUTE, "path-to-final-destination");
    }

    protected boolean needsMovement(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return shouldReturnForSleep(context)
                ? needsSleepReturnMovement(context)
                : dragon.isInWaterOrBubble() || dragon.isAerial()
                || isOutsideTerritory(context, territoryReturnRadiusSqr);
    }

    protected @Nullable GlobalPos destination(DragonBrainContext<T> context) {
        return getDestination(context, shouldReturnForSleep(context));
    }

    protected double arrivalRadius(T dragon) {
        return arrivalRadius;
    }

    private boolean requestTrip(DragonBrainContext<T> context, Vec3 target) {
        T dragon = context.dragon();
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        context.memories().erase(DragonMemories.WALK_TARGET);
        if (Double.isNaN(attemptStartDistance)) attemptStartDistance = dragon.position().distanceTo(target);
        return dragon.getAIMovement().requestTravelMovement(DragonGroundRequest.travel(
                target, false, DragonGroundRequest.Arrival.atPosition(arrivalRadius(dragon))));
    }

    private void swimUntilRetry(T dragon, Vec3 target) {
        if (!dragon.getAIMovement().beginSwimMovement()) return;
        AsyncSwimController controller = dragon.getAiSwimController();
        double speed = swimSpeedModifier;
        if (dragon instanceof SemiAquaticDragon swimmer) {
            speed *= swimmer.getSwimSpeed();
        }
        if (controller.trackTarget(target, speed, swimTurnSpeed)) controller.serverTick();
    }

    private void recoverRoute(DragonBrainContext<T> context, Vec3 target) {
        T dragon = context.dragon();
        boolean progressed = attemptStartDistance - dragon.position().distanceTo(target) >= MIN_ROUTE_PROGRESS;
        attemptStartDistance = Double.NaN;
        clearMovement(context);
        if (progressed) {
            dragon.getAIMovement().clearGroundPathFailureRetry();
        } else if (++routeFailures >= MAX_ROUTE_FAILURES) {
            failReturnRoute(context, "route-unreachable");
        }
    }

    private void flyHome(DragonBrainContext<T> context, RideableFlyingDragon flying, Vec3 homePosition) {
        T dragon = context.dragon();
        DragonAIMovementController movement = dragon.getAIMovement();
        if (returnPhase != ReturnPhase.AIR_ROUTE) {
            clearMovement(context);
            movement.clearLandingPlanRetry();
        }
        double landingRange = Math.max(32.0D, dragon.getBbWidth() * 3.0D);
        boolean nearHome = dragon.position().subtract(homePosition).horizontalDistanceSqr() <= landingRange * landingRange;
        boolean landing = movement.hasActiveLandingTransition();
        if (!landing && !flying.isAiLandingRecoveryActive()) {
            if (nearHome) {
                double landingSpeed = dragon instanceof DragonAirCombatSettingsProvider settings
                        ? settings.getAiAirCombatSettings().landingSpeed() : 1.0D;
                context.memories().set(DragonMemories.MOVEMENT_INTENT,
                        DragonMovementIntent.transitionToGround(homePosition, landingSpeed));
            } else if (shouldIssueRoute(context, ReturnPhase.AIR_ROUTE)) {
                Vec3 approach = homePosition.add(0.0D, Math.max(8.0D, dragon.getBbHeight() + 4.0D), 0.0D);
                double cruiseSpeed = autonomousFlight == null ? 1.0D : autonomousFlight.getCruiseSpeed();
                boolean failedInFlight = returnPhase == ReturnPhase.AIR_ROUTE && movement.hasFailed();
                if (failedInFlight || !requestAirReturnLeg(movement, dragon.position(), approach, cruiseSpeed)) {
                    movement.clearAllWaypoints();
                    failReturnRoute(context, failedInFlight ? "air-route-failed" : "no-usable-air-approach");
                    return;
                }
            }
        }
        setReturnPhase(ReturnPhase.AIR_ROUTE, landing || nearHome ? "landing-near-home" : "cruising-home");
    }

    private GlobalPos getDestination(DragonBrainContext<T> context, boolean returningForSleep) {
        GlobalPos home = context.memories().get(DragonMemories.HOME).orElse(null);
        if (!returningForSleep || home == null) {
            return home;
        }
        return context.memories().get(DragonMemories.ROOST_SLEEP_POSITION)
                .filter(position -> position.dimension().equals(context.level().dimension()))
                .orElse(home);
    }

    private boolean isOutsideTerritory(DragonBrainContext<T> context, double radiusSqr) {
        T dragon = context.dragon();
        GlobalPos home = context.memories().get(DragonMemories.HOME).orElse(null);
        if (home == null
                || !home.dimension().equals(context.level().dimension())
                || dragon.isTame()
                || !dragon.isAlive()
                || dragon.isDying()
                || dragon.isVehicle()
                || dragon.isPassenger()
                || dragon.isOrderedToSit()) {
            return false;
        }
        double dx = dragon.getX() - (home.pos().getX() + 0.5D);
        double dz = dragon.getZ() - (home.pos().getZ() + 0.5D);
        return dx * dx + dz * dz > radiusSqr;
    }

    private void stopReturnMovement(DragonBrainContext<T> context) {
        if (!routeRetryRequested) {
            routeFailures = 0;
        }
        attemptStartDistance = Double.NaN;
        returningToTerritory = false;
        context.dragon().getAiSwimController().stop();
        clearMovement(context);
    }

    static boolean requestAirReturnLeg(DragonAIMovementController movement, Vec3 origin, Vec3 approach, double speed) {
        if (movement.requestFlight(DragonFlightRequest.cruise(approach, speed))) return true;

        // home can be outside loaded chunks
        double distance = origin.distanceTo(approach);
        for (double leg = Math.min(MAX_LOCAL_FLIGHT_LEG, distance * 0.5D); leg >= MIN_LOCAL_FLIGHT_LEG; leg *= 0.5D) {
            Vec3 waypoint = origin.lerp(approach, leg / distance);
            if (movement.requestFlight(DragonFlightRequest.cruise(waypoint, speed))) return true;
        }
        return false;
    }

    private boolean shouldIssueRoute(DragonBrainContext<T> context, ReturnPhase phase) {
        return returnPhase != phase
                || (!context.dragon().getAIMovement().isPathing()
                && !context.memories().has(DragonMemories.MOVEMENT_INTENT));
    }

    private void failReturnRoute(DragonBrainContext<T> context, String reason) {
        routeRetryRequested = true;
        clearMovement(context);
        context.dragon().getAiSwimController().stop();
        setReturnPhase(ReturnPhase.ROUTE_FAILED, reason);
    }

    private void clearMovement(DragonBrainContext<T> context) {
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        context.memories().erase(DragonMemories.WALK_TARGET);
        context.memories().erase(DragonMemories.PATH);
        context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
        context.dragon().getAIMovement().stop();
    }

    private void setReturnPhase(ReturnPhase phase, String reason) {
        returnPhase = phase;
        returnPhaseReason = reason;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "phase", returnPhase.name().toLowerCase(),
                "reason", returnPhaseReason,
                "route_retry", Boolean.toString(routeRetryRequested),
                "ground_failures", Integer.toString(routeFailures)
        );
    }

    private enum ReturnPhase {
        INACTIVE,
        WATER_ROUTE,
        AIR_ROUTE,
        GROUND_ROUTE,
        ROUTE_FAILED,
        ARRIVED
    }
}
