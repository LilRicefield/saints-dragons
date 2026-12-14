package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonDestinationMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementProgress;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonNeeds;
import com.leon.saintsdragons.server.ai.navigation.DragonAIMovementController;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.PackMember;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** A finite outing. Only completed stops and unreachable destinations outlive this behaviour. */
public final class DragonExploreBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final int VISIT_TICKS = 20 * 180;
    private static final int FAILURE_TICKS = 20 * 30;
    private static final int RETRY_TICKS = 20 * 5;

    private final DragonExplorationProfile profile;
    private final Predicate<T> eligible;
    private final BiPredicate<T, Vec3> allowed;
    private final double floatSpeed;
    private final DragonMovementProgress progress = new DragonMovementProgress();

    private long lastTripAt = Long.MIN_VALUE;
    private Vec3 origin;
    private Vec3 heading;
    private Vec3 departure;
    private DragonExplorationTargets.Target target;
    private DragonGroundRequest trip;
    private DragonGroundRequest.Arrival arrival;
    private long generation = -1;
    private long resumeAt;
    private int stops;
    private boolean finished;

    public DragonExploreBehaviour(DragonExplorationProfile profile) {
        this(profile, dragon -> true, (dragon, position) -> true);
    }

    public DragonExploreBehaviour(DragonExplorationProfile profile, Predicate<T> eligible, BiPredicate<T, Vec3> allowed) {
        this(profile, eligible, allowed, 0.0D);
    }

    private DragonExploreBehaviour(DragonExplorationProfile profile, Predicate<T> eligible,
                                   BiPredicate<T, Vec3> allowed, double floatSpeed) {
        this.profile = profile;
        this.eligible = eligible;
        this.allowed = allowed;
        this.floatSpeed = floatSpeed;
    }

    public static <T extends RideableFlyingDragon> DragonExploreBehaviour<T> floating(
            DragonExplorationProfile profile, Predicate<T> eligible, double speed) {
        if (!Double.isFinite(speed) || speed <= 0) throw new IllegalArgumentException("Invalid floating speed");
        return new DragonExploreBehaviour<>(profile, eligible, (dragon, position) -> true, speed);
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        long elapsed = lastTripAt == Long.MIN_VALUE ? dragon.tickCount : context.gameTime() - lastTripAt;
        int delay = profile.timeToExplore(DragonNeeds.hunger(dragon), dragon.getRestComponent().need());
        // Stagger herd members. At full curiosity, flight, rest and active needs still take priority.
        delay += Math.floorMod(dragon.getId(), Math.max(1, profile.curiosityTicks() / 3));
        if (elapsed < delay) return 0.0F;
        return 0.22F + 0.06F * Math.min(1.0F, (elapsed - delay) / (float) delay);
    }

    @Override
    protected @Nullable String idleRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        String blocked = DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT);
        if (blocked != null) return blocked;
        if (dragon.isBaby() || dragon.isLeashed() || dragon.isMovementInputRestricted()
                || dragon.isTame() && dragon.getCommand() != 2) return "not-free";
        if (!dragon.isTame() && dragon instanceof PackMember<?> member
                && member.getPackLeaderUuid() != null && !dragon.getUUID().equals(member.getPackLeaderUuid())) {
            return "pack-follower";
        }
        if (dragon.wantsToSleep() || dragon.isInLava() || dragon.isOnFire()) {
            return "unavailable";
        }
        return null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (idleRejection(context) != null || idleDesire(context) <= 0 || !canDepart(dragon)
                || !eligible.test(dragon)) return false;
        origin = dragon.position();
        heading = dragon.getViewVector(1.0F).multiply(1, 0, 1).normalize();
        if (chooseNext(context)) return true;
        deferStart(context, RETRY_TICKS);
        return false;
    }

    private boolean canDepart(T dragon) {
        if (dragon.getAIMovement().isPathing()) return false;
        if (floatSpeed > 0) return dragon.isAerial();
        return !dragon.isAerial() && (dragon.isInWaterOrBubble()
                ? dragon instanceof SemiAquaticDragon && dragon.canSwim() : dragon.onGround());
    }

    private boolean chooseNext(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (dragon.hasNearbyAssignedBabies(dragon.getClass())) return false;
        target = DragonExplorationTargets.choose(context, profile, origin, heading, floatSpeed > 0, allowed);
        return target != null;
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        stops = 0;
        finished = false;
        depart(context);
    }

    private void depart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        var movement = dragon.getAIMovement();
        departure = dragon.position();
        Vec3 destination = target.position();
        boolean accepted;
        if (floatSpeed > 0 && dragon instanceof RideableFlyingDragon flying) {
            flying.beginAiFlight();
            DragonFlightRequest flight = DragonFlightRequest.wander(destination, floatSpeed, DragonFlightRequest.Arrival.BRAKE);
            arrival = DragonGroundRequest.Arrival.within(flight.arrivalDistance(dragon.getBbWidth()));
            accepted = movement.requestFlight(flight);
        } else {
            arrival = target.swimming() ? DragonGroundRequest.Arrival.within(Math.max(2.0D, dragon.getBbWidth() * 0.75D))
                    : DragonGroundRequest.Arrival.near(dragon);
            trip = DragonGroundRequest.complete(destination, false, arrival);
            accepted = movement.requestTravelMovement(trip);
        }
        generation = movement.getMovementCommandGeneration();
        progress.reset();
        if (!accepted) fail(context);
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        return !context.dragon().getAIMovement().hasTravelCrossing() && !hasCommittedAction(context.dragon());
    }

    @Override
    public int idleCommitmentTicks() {
        return 0;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return !finished && context.dragon().getAIMovement().isMovementCommandCurrent(generation)
                && idleRejection(context) == null && eligible.test(context.dragon());
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        var movement = dragon.getAIMovement();
        if (target == null) {
            if (context.gameTime() < resumeAt) return;
            boolean wantsRest = dragon.supportsResting() && dragon.onGround()
                    && dragon.getRestComponent().desire(context.gameTime()) > 0;
            if (!canDepart(dragon) || wantsRest || !chooseNext(context)) {
                finished = true;
                return;
            }
            depart(context);
            return;
        }

        Vec3 destination = target.position();
        if (!DragonDestinationMemory.loaded(context.level(), BlockPos.containing(destination))
                || !allowed.test(dragon, destination)) {
            finished = true;
            return;
        }
        if (trip != null && movement.hasTravelFlight()) {
            // Crossing flights own their timeout and landing site. Resume ground tracking after touchdown.
            progress.reset();
            boolean accepted = movement.requestTravelMovement(trip);
            generation = movement.getMovementCommandGeneration();
            if (!accepted) fail(context);
            return;
        }

        if (progress.status() == DragonMovementProgress.Status.IDLE) {
            progress.begin(destination, dragon.position(), context.gameTime(), 20 * 40, 20 * 7, 0.75D);
        }
        boolean failed = movement.hasFailed()
                || target.swimming() && dragon.getAiSwimController().isRejectedTarget(destination);
        var path = dragon.getNavigation().getPath();
        var status = progress.observe(dragon.position(), context.gameTime(), true,
                reached(dragon), failed, path == null ? -1 : path.getNextNodeIndex());
        if (status == DragonMovementProgress.Status.ARRIVED) {
            remember(context, DragonDestinationMemory.Outcome.SUCCESS, VISIT_TICKS);
            heading = destination.subtract(departure).multiply(1, 0, 1).normalize();
            releaseMovement(movement);
            generation = movement.getMovementCommandGeneration();
            target = null;
            trip = null;
            finished = ++stops >= profile.stops();
            resumeAt = context.gameTime() + profile.pauseTicks() + dragon.getRandom().nextInt(profile.pauseTicks());
        } else if (status != DragonMovementProgress.Status.IN_PROGRESS || !movement.isPathing()) {
            fail(context);
        }
    }

    private boolean reached(T dragon) {
        if (!arrival.reached(dragon.position(), target.position())) return false;
        if (floatSpeed > 0) return dragon.isAerial();
        if (target.swimming()) return dragon.isInWaterOrBubble();
        return !dragon.isAerial() && !dragon.isInWaterOrBubble() && (dragon.onGround() || dragon.isGroundedForAi());
    }

    private void fail(DragonBrainContext<T> context) {
        remember(context, DragonDestinationMemory.Outcome.FAILED, FAILURE_TICKS);
        finished = true;
    }

    private void remember(DragonBrainContext<T> context, DragonDestinationMemory.Outcome outcome, int ttl) {
        context.utilities().destinations().remember(DragonExplorationTargets.EXPLORE, context.level(),
                BlockPos.containing(target.position()), outcome, ttl);
    }

    private void releaseMovement(DragonAIMovementController movement) {
        if (!movement.isMovementCommandCurrent(generation)) return;
        if (floatSpeed > 0 || movement.hasTravelFlight()) movement.stopAndClearAllMovement();
        else movement.stop();
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        if (target != null) releaseMovement(context.dragon().getAIMovement());
        lastTripAt = context.gameTime();
        target = null;
        trip = null;
        generation = -1;
        progress.reset();
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of("target", target == null ? "paused" : target.position().toString(),
                "stops", stops + "/" + profile.stops(), "progress", progress.status().name());
    }
}
