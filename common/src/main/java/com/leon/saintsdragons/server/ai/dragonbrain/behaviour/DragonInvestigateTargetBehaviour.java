package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.DragonAirCombatHelper;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonFlightEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonAwarenessMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonInvestigation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerceptionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSoundTrack;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetTrack;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatPositioning;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.ai.navigation.DragonAIMovementController;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonEncounterMemory;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class DragonInvestigateTargetBehaviour<T extends DragonEntity> extends DragonBehaviour<T> {
    private static final int RECENT_LOCATION_MEMORY_TICKS = 20 * 30;
    private static final int FAILED_LOCATION_MEMORY_TICKS = 20 * 5;
    private static final int MAX_RECENT_LOCATIONS = 4;
    private static final double DESTINATION_REFRESH_DISTANCE_SQR = 1.0D;
    private static final int AIR_CHASE_TICKS = 20 * 3;
    private static final int ATTACKER_AIR_CHASE_TICKS = 20 * 15;
    private static final int TAKEOFF_TIMEOUT_TICKS = 20 * 3;
    private static final int TAKEOFF_RETRY_TICKS = 20;
    private static final int CRUISE_HANDOFF_TICKS = 40;
    private static final int AIR_SEARCH_TICKS = 20 * 6;
    private static final int AIR_SEARCH_WAYPOINT_TICKS = 20 * 2;
    private static final int GROUND_PURSUIT_SEARCH_TICKS = 20 * 5;
    private static final int GROUND_SEARCH_WAYPOINT_TICKS = 20 * 2;
    private static final int MAX_GROUND_SEARCH_WAYPOINTS = 3;
    private static final double GROUND_PURSUIT_ARRIVAL_DISTANCE = 1.5D;
    private static final double OVERHEAD_LEAD_HEIGHT = 6.0D;
    private static final int MOVEMENT_RETRY_TICKS = 20;
    private static final int MAX_MOVEMENT_FAILURES = 3;
    private static final int REAIM_INTERVAL_TICKS = 10;
    private static final long REAIM_TRACK_FRESH_TICKS = 30L;
    private static final int REAIM_LEAD_TICKS = 20;
    private static final double REAIM_MAX_LEAD = 6.0D;
    private static final double REAIM_DISTANCE = 2.5D;
    private static final double SHOT_TRAIL_DISTANCE = 72.0D;
    private static final double SHOT_TRAIL_STEP = 24.0D;
    private static final double SHOT_TRAIL_MIN_STEP = 6.0D;
    private static final double SHOT_TRAIL_HANDOFF = 8.0D;
    private static final double SHOT_TRAIL_MAX_CLIMB = 16.0D;
    private static final double SHOT_TRAIL_AIR_CLEARANCE = 8.0D;
    private static final double SHOT_LOOK_SWEEP = 1.4D;
    private static final double SHOT_LOOK_SPEED = 0.12D;

    private final Deque<RecentLocation> recentLocations = new ArrayDeque<>();
    private final Deque<Vec3> searchVisits = new ArrayDeque<>();
    private int searchTicks;
    private boolean issuedMovement;
    private long movementGeneration = Long.MIN_VALUE;
    private Vec3 destination;
    private DragonSensoryObservation activeObservation;
    private boolean airborneSearch;
    private boolean airChase;
    private int airChaseTicks;
    private int airChaseLimit = AIR_CHASE_TICKS;
    private int takeoffTicks;
    private long nextTakeoffAttemptAt;
    private Vec3 searchWaypoint;
    private double searchAngle;
    private int searchWaypointTicks;
    private Vec3 searchForward = Vec3.ZERO;
    private String headingSource = "none";
    private int groundSearchAttempts;
    private boolean combatPursuit;
    private double pursuitSpeed;
    private int movementFailures;
    private long nextMovementAttemptAt;
    private String investigationKind = "none";
    private Phase phase = Phase.IDLE;
    private String outcome = "none";
    private boolean actionPaused;
    private long nextReaimAt;
    private int reaims;
    private Vec3 shotBearing;
    private double shotTrailLeft;

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        DragonSensoryObservation observation = context.memories().get(DragonMemories.INVESTIGATION_TARGET)
                .orElse(activeObservation);
        return isPursuit(context, observation) ? 1.0F : DragonInvestigation.curiosityDesire(observation);
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        return hasCommittedAction(context.dragon()) ? "committed-action" : investigationRejection(context);
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        return !isPursuit(context) && !hasCommittedAction(context.dragon())
                && !context.dragon().isAerial();
    }

    @Override
    public boolean canYieldTo(DragonBrainContext<T> context, DragonBehaviourInterruption interruption) {
        return interruption.outranks(isPursuit(context)
                ? DragonBehaviourInterruption.PURSUIT : DragonBehaviourInterruption.NONE);
    }

    @Override
    public DragonBehaviourInterruption interruptionType() {
        return DragonBehaviourInterruption.PURSUIT;
    }

    @Override
    public boolean requestsInterruption(DragonBrainContext<T> context) {
        return idleRejection(context) == null
                && isPursuit(context, context.memories().get(DragonMemories.INVESTIGATION_TARGET).orElse(null));
    }

    private boolean isPursuit(DragonBrainContext<T> context) {
        return isPursuit(context, context.memories().get(DragonMemories.INVESTIGATION_TARGET)
                .orElse(activeObservation));
    }

    private static boolean isPursuit(DragonBrainContext<?> context, DragonSensoryObservation observation) {
        if (context.memories().has(DragonMemories.ATTACK_TARGET)
                || observation != null && observation.kind() == DragonSensoryObservation.Kind.PROJECTILE) {
            return true;
        }
        DragonTargetTrack track = context.memories().get(DragonMemories.TARGET_TRACK).orElse(null);
        return observation != null && observation.sourceUuid() != null && track != null
                && observation.sourceUuid().equals(track.sourceUuid()) && track.isActive(context.gameTime());
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return !hasCommittedAction(context.dragon()) && canInvestigate(context);
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return canInvestigate(context)
                && (!airborneSearch || takeoffTicks > 0 || (context.dragon().isAerial()
                && !context.dragon().onGround() && !context.dragon().isInWaterOrBubble()));
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        searchVisits.clear();
        searchTicks = 0;
        issuedMovement = false;
        movementGeneration = Long.MIN_VALUE;
        destination = null;
        activeObservation = null;
        airborneSearch = false;
        airChase = false;
        airChaseTicks = 0;
        airChaseLimit = AIR_CHASE_TICKS;
        takeoffTicks = 0;
        nextTakeoffAttemptAt = 0;
        searchWaypoint = null;
        searchWaypointTicks = 0;
        searchForward = Vec3.ZERO;
        headingSource = "none";
        groundSearchAttempts = 0;
        investigationKind = "none";
        combatPursuit = false;
        movementFailures = 0;
        nextMovementAttemptAt = 0;
        phase = Phase.IDLE;
        outcome = "none";
        actionPaused = false;
        nextReaimAt = 0L;
        reaims = 0;
        shotBearing = null;
        shotTrailLeft = 0.0D;
        context.dragon().combatManager.recordAiDecision("investigation", "started");
        pruneRecentLocations(context.gameTime());
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        if (!(context.dragon() instanceof RideableDragonBase dragon)) {
            return;
        }
        if (dragon.isInWaterOrBubble() && DragonWaterCombatProfile.avoidsSwimming(dragon)
                && !dragon.getAIMovement().hasSurfaceTravelRoute()) return;
        if (hasCommittedAction(dragon)) {
            if (!actionPaused) {
                dragon.combatManager.recordAiDecision("investigation", "paused:committed-action");
                actionPaused = true;
            }
            return;
        }
        if (actionPaused) {
            actionPaused = false;
            dragon.combatManager.recordAiDecision("investigation", "resumed");
        }
        DragonSensoryObservation observation = context.memories()
                .get(DragonMemories.INVESTIGATION_TARGET)
                .orElse(null);
        if (observation == null) {
            return;
        }

        DragonPerceptionProfile profile = DragonPerceptionProfile.forDragon(dragon);
        if (!observation.equals(activeObservation)) {
            boolean searching = phase == Phase.TRAVELLING || phase == Phase.SEARCHING;
            if (searching && (refreshesNearbyPursuit(observation)
                    || DragonInvestigation.refreshesAmbientSearch(activeObservation, observation, destination,
                    dragon.getTarget() != null || context.memories().has(DragonMemories.ATTACK_TARGET)))) {
                activeObservation = observation;
                DragonEncounterMemory.Encounter encounter = dragon.getEncounters().get(observation.sourceUuid(), context.gameTime());
                if (encounter != null) {
                    Vec3 heading = encounter.heading(observation);
                    if (heading.lengthSqr() > 0.0D) {
                        searchForward = heading;
                        searchAngle = Math.atan2(heading.z, heading.x);
                        headingSource = observation.kind() == DragonSensoryObservation.Kind.SIGHT ? "sight" : "sound";
                    }
                }
                outcome = "evidence-refreshed";
            } else {
                beginObservation(context, dragon, observation, profile);
            }
            if (activeObservation == null || phase == Phase.SKIPPED_RECENT) {
                return;
            }
        }

        LivingEntity source = resolveLivingSource(context);
        if (sourceBecameVisible(context, dragon, source)) {
            DragonTargetTrack track = DragonTargetMemory.get(dragon.getBrain());
            if (source != null && activeObservation.sourceUuid() != null
                    && activeObservation.sourceUuid().equals(source.getUUID())
                    && track != null && track.isActive(context.gameTime())
                    && track.sourceUuid().equals(source.getUUID())) {
                DragonTargetMemory.observeVisible(dragon.getBrain(), source, context.gameTime());
            }
            finish(context, dragon, Phase.COMPLETE, "source-visible", 0);
            return;
        }

        if (isLeavingWater(dragon)) return;
        if (takeoffTicks > 0) {
            tickTakeoff(context, dragon, profile);
        } else if (shouldTakeOff(context, dragon)) {
            takeOff(context, dragon, profile);
            if (isLeavingWater(dragon)) return;
        }
        if (phase != Phase.TRAVELLING && phase != Phase.SEARCHING) {
            return;
        }

        if (!isDestinationUsable(context, destination)) {
            finish(context, dragon, Phase.FAILED, "invalid-destination", FAILED_LOCATION_MEMORY_TICKS);
            return;
        }
        if (airChase && phase == Phase.TRAVELLING && ++airChaseTicks >= airChaseLimit) {
            finish(context, dragon, Phase.COMPLETE, "escaped", RECENT_LOCATION_MEMORY_TICKS);
            return;
        }
        reaimFromSoundTrack(context, dragon, profile);
        followShot(context, dragon, profile);

        DragonAIMovementController movement = dragon.getAIMovement();
        if (issuedMovement && !movement.isMovementCommandCurrent(movementGeneration)) {
            issuedMovement = false;
            finish(context, dragon, Phase.SUPERSEDED, "movement-replaced", 0);
            return;
        }
        if (issuedMovement && phase == Phase.TRAVELLING && movement.hasTravelFlight()) {
            var arrival = combatPursuit ? DragonGroundRequest.Arrival.atPosition(GROUND_PURSUIT_ARRIVAL_DISTANCE)
                    : DragonGroundRequest.Arrival.within(profile.arrivalDistance());
            boolean accepted = movement.requestTravelMovement(DragonGroundRequest.travel(destination, combatPursuit, arrival));
            movementGeneration = movement.getMovementCommandGeneration();
            if (!accepted) retryMovement(context, dragon, "travel-flight-failed");
            return;
        }
        if (isOverShotLead(dragon, movement, profile)) {
            stopOwnedMovement(dragon);
            destination = dragon.position();
            searchTicks = 0;
            phase = Phase.SEARCHING;
            dragon.combatManager.recordAiDecision("investigation", "searching-from-here");
        }
        if (issuedMovement && movement.hasFailed()) {
            if (phase == Phase.SEARCHING && (airborneSearch || canSearchGround(dragon) || canSearchWater(dragon))) {
                stopOwnedMovement(dragon);
                searchWaypoint = null;
                nextMovementAttemptAt = context.gameTime() + MOVEMENT_RETRY_TICKS;
            } else {
                retryMovement(context, dragon, "path-failed");
                return;
            }
        }

        Vec3 lookAt = lookPosition(dragon);
        dragon.getLookControl().setLookAt(
                lookAt.x,
                lookAt.y,
                lookAt.z,
                10.0F,
                dragon.getMaxHeadXRot()
        );

        if (phase == Phase.SEARCHING) {
            tickSearch(context, dragon, profile);
            return;
        }

        double arrivalDistance = canSearchGround(dragon)
                ? GROUND_PURSUIT_ARRIVAL_DISTANCE : profile.arrivalDistance();
        boolean groundApproach = !airborneSearch && dragon.isGroundedForAi() && !dragon.isInWaterOrBubble();
        DragonGroundRequest.Arrival groundArrival = canSearchGround(dragon)
                ? DragonGroundRequest.Arrival.atPosition(arrivalDistance)
                : DragonGroundRequest.Arrival.within(arrivalDistance);
        boolean movementArrived = issuedMovement && movement.hasArrived();
        boolean closeEnough = groundApproach ? groundArrival.reached(dragon.position(), destination)
                : dragon.position().distanceToSqr(destination) <= arrivalDistance * arrivalDistance;
        if (!movementArrived && (!closeEnough || issuedMovement && movement.hasTravelCrossing())) {
            searchTicks = 0;
            if (!issuedMovement) {
                if (context.gameTime() < nextMovementAttemptAt) return;
                boolean accepted;
                if (airborneSearch) {
                    accepted = movement.setAsyncAirWaypoint(destination, Math.max(3.0D, pursuitSpeed));
                } else if (groundApproach) {
                    accepted = movement.requestTravelMovement(DragonGroundRequest.travel(
                            destination, combatPursuit, groundArrival));
                } else {
                    accepted = movement.setWaypoint(destination, pursuitSpeed, combatPursuit);
                }
                if (!accepted) {
                    retryMovement(context, dragon, "movement-rejected");
                    return;
                }
                movementGeneration = movement.getMovementCommandGeneration();
                issuedMovement = true;
                phase = Phase.TRAVELLING;
                outcome = "approaching";
            }
            return;
        }

        stopOwnedMovement(dragon);
        phase = Phase.SEARCHING;
        tickSearch(context, dragon, profile);
    }

    private void tickSearch(DragonBrainContext<T> context, RideableDragonBase dragon,
                            DragonPerceptionProfile profile) {
        if (airChase && dragon.getEncounters().get(activeObservation.sourceUuid(), context.gameTime()) == null) {
            finish(context, dragon, Phase.COMPLETE, "escaped", RECENT_LOCATION_MEMORY_TICKS);
            return;
        }
        outcome = "searching";
        if (airborneSearch || canSearchWater(dragon)) {
            tickAreaSearch(context, dragon, profile);
            return;
        }
        if (canSearchGround(dragon)) {
            tickGroundSearch(context, dragon);
            return;
        }
        searchTicks++;
        double angle = Math.toRadians((context.gameTime() * 9L) % 360L);
        dragon.getLookControl().setLookAt(
                destination.x + Math.cos(angle) * 4.0D,
                destination.y + 1.0D,
                destination.z + Math.sin(angle) * 4.0D,
                12.0F,
                dragon.getMaxHeadXRot()
        );
        if (searchTicks >= profile.searchTicks()) {
            finish(context, dragon, Phase.COMPLETE, "searched", RECENT_LOCATION_MEMORY_TICKS);
        }
    }

    private void beginObservation(DragonBrainContext<T> context,
                                  RideableDragonBase dragon,
                                  DragonSensoryObservation observation,
                                  DragonPerceptionProfile profile) {
        stopOwnedMovement(dragon);
        activeObservation = observation;
        shotBearing = null;
        shotTrailLeft = observation.kind() == DragonSensoryObservation.Kind.PROJECTILE ? SHOT_TRAIL_DISTANCE : 0.0D;
        searchVisits.clear();
        airborneSearch = takeoffTicks > 0 || dragon instanceof RideableFlyingDragon flying
                && flying.isAerial() && !flying.onGround() && !flying.isInWaterOrBubble();
        searchWaypoint = null;
        searchWaypointTicks = 0;
        destination = observation.position();
        if (!airborneSearch && observation.kind() == DragonSensoryObservation.Kind.PROJECTILE) {
            Vec3 grounded = dragon.getAIMovement().findGroundWaypointBelow(destination);
            if (grounded != null) destination = grounded;
        }
        DragonTargetTrack track = context.memories().get(DragonMemories.TARGET_TRACK).orElse(null);
        if (observation.kind() != DragonSensoryObservation.Kind.PROJECTILE && track != null && observation.sourceUuid() != null
                && observation.sourceUuid().equals(track.sourceUuid())
                && DragonTargetMemory.hasActive(dragon.getBrain(), context.gameTime())) {
            if (track.lastEvidenceAt() >= observation.observedAt()) destination = track.lastKnownPosition();
            DragonTargetMemory.beginSearch(dragon.getBrain(), context.gameTime());
        }
        if (!airborneSearch && observation.kind() == DragonSensoryObservation.Kind.COMBAT) {
            destination = groundBelow(context, dragon, destination);
        }
        investigationKind = observation.kind().name().toLowerCase(Locale.ROOT);
        searchTicks = 0;
        phase = Phase.TRAVELLING;
        outcome = "new-observation";
        movementFailures = 0;
        nextMovementAttemptAt = 0;
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        combatPursuit = observation.kind() == DragonSensoryObservation.Kind.PROJECTILE
                || target != null && target.getUUID().equals(observation.sourceUuid())
                || track != null && observation.sourceUuid() != null
                && observation.sourceUuid().equals(track.sourceUuid())
                && DragonTargetMemory.hasActive(dragon.getBrain(), context.gameTime());
        airChase = airborneSearch && combatPursuit
                && observation.kind() != DragonSensoryObservation.Kind.PROJECTILE;
        airChaseTicks = 0;
        airChaseLimit = observation.kind() == DragonSensoryObservation.Kind.COMBAT
                ? ATTACKER_AIR_CHASE_TICKS : AIR_CHASE_TICKS;
        pursuitSpeed = profile.investigationSpeed();
        if (combatPursuit) {
            var rememberedWalk = context.memories().get(DragonMemories.LAST_SEEN_WALK_TARGET).orElse(null);
            pursuitSpeed = rememberedWalk == null ? Math.max(1.25D, pursuitSpeed) : rememberedWalk.getSpeedModifier();
            if (!airborneSearch
                    && observation.kind() == DragonSensoryObservation.Kind.SIGHT && rememberedWalk != null
                    && target != null && target.getUUID().equals(observation.sourceUuid())) {
                destination = rememberedWalk.getTarget().currentPosition();
            }
        }
        DragonEncounterMemory.Encounter encounter = dragon.getEncounters().get(observation.sourceUuid(), context.gameTime());
        searchForward = encounter == null ? Vec3.ZERO : encounter.heading(observation);
        headingSource = observation.kind() == DragonSensoryObservation.Kind.SIGHT ? "sight" : "sound";
        if (searchForward.lengthSqr() < 1.0E-4D && track != null
                && track.sourceUuid().equals(observation.sourceUuid()) && observation.kind() == DragonSensoryObservation.Kind.SIGHT
                && track.lastVisibleAt() == observation.observedAt()) {
            searchForward = track.lastKnownDirection();
        }
        if (searchForward.lengthSqr() < 1.0E-4D) {
            headingSource = "approach";
            searchForward = destination.subtract(dragon.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
        }
        if (searchForward.lengthSqr() < 1.0E-4D) {
            searchForward = dragon.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize();
        }
        if (searchForward.lengthSqr() < 1.0E-4D) {
            searchForward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        searchAngle = Math.atan2(searchForward.z, searchForward.x);
        groundSearchAttempts = 0;

        double recentRadius = Math.max(2.0D, profile.arrivalDistance());
        if (wasRecentlySearched(destination, context.gameTime(), observation.observedAt(), recentRadius * recentRadius)) {
            finish(context, dragon, Phase.SKIPPED_RECENT, "recent-location", 0);
        }
    }

    private static boolean isLeavingWater(RideableDragonBase dragon) {
        return dragon.isTakeoff() && DragonWaterCombatProfile.isSwimming(dragon);
    }

    private boolean shouldTakeOff(DragonBrainContext<T> context, RideableDragonBase dragon) {
        return phase == Phase.TRAVELLING && combatPursuit && isLeadOverhead()
                && context.gameTime() >= nextTakeoffAttemptAt
                && dragon instanceof DragonAirCombatSettingsProvider
                && dragon instanceof RideableFlyingDragon flying && !flying.isAerial()
                && DragonFlightEligibility.takeoffBlockReason(flying) == null
                && isDestinationUsable(context, activeObservation.position())
                && flying.canTakeoff() && DragonAirCombatHelper.canTriggerAiFlight(flying);
    }

    private void takeOff(DragonBrainContext<T> context, RideableDragonBase dragon, DragonPerceptionProfile profile) {
        nextTakeoffAttemptAt = context.gameTime() + TAKEOFF_RETRY_TICKS;
        stopOwnedMovement(dragon);
        dragon.getAIMovement().clearGroundPathFailureHistory();
        DragonAirCombatHelper.startOrResumeFlight(dragon,
                ((DragonAirCombatSettingsProvider) dragon).getAiAirCombatSettings().takeoffAnimationTicks());
        if (!dragon.isAerial()) return;
        takeoffTicks = 1;
        beginObservation(context, dragon, activeObservation, profile);
        dragon.combatManager.recordAiDecision("investigation", "take-off:attacker-overhead");
    }

    private void tickTakeoff(DragonBrainContext<T> context, RideableDragonBase dragon, DragonPerceptionProfile profile) {
        if (dragon instanceof RideableFlyingDragon flying && flying.isFlying() && !flying.onGround()) {
            flying.beginAiFlight();
            if (!flying.isTakeoff()) takeoffTicks = 0;
            return;
        }
        if (dragon.isAerial() && ++takeoffTicks <= TAKEOFF_TIMEOUT_TICKS) return;
        takeoffTicks = 0;
        if (dragon.isAerial()) return;
        nextTakeoffAttemptAt = context.gameTime() + TAKEOFF_RETRY_TICKS;
        beginObservation(context, dragon, activeObservation, profile);
    }

    private Vec3 groundBelow(DragonBrainContext<T> context, RideableDragonBase dragon, Vec3 position) {
        BlockPos column = BlockPos.containing(position);
        if (!context.level().hasChunkAt(column)) return position;
        int surface = context.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        if (position.y >= surface) {
            boolean water = context.level().getFluidState(column.atY(surface - 1)).is(FluidTags.WATER);
            return new Vec3(position.x, water ? surface - 0.5D : surface, position.z);
        }
        Vec3 grounded = dragon.getAIMovement().findGroundWaypointBelow(position);
        return grounded != null ? grounded : position;
    }

    private void reaimFromSoundTrack(DragonBrainContext<T> context, RideableDragonBase dragon,
                                     DragonPerceptionProfile profile) {
        if (activeObservation == null || activeObservation.sourceUuid() == null || destination == null
                || (phase != Phase.TRAVELLING && phase != Phase.SEARCHING)
                || context.gameTime() < nextReaimAt) {
            return;
        }
        DragonSoundTrack track = DragonAwarenessMemory.get(dragon)
                .soundTrack(activeObservation.sourceUuid(), context.gameTime());
        if (track == null || track.steps() < 2 || track.updatedAt() <= activeObservation.observedAt()
                || context.gameTime() - track.updatedAt() > REAIM_TRACK_FRESH_TICKS) {
            return;
        }
        nextReaimAt = context.gameTime() + REAIM_INTERVAL_TICKS;
        Vec3 aim = track.predict(context.gameTime(), REAIM_LEAD_TICKS, REAIM_MAX_LEAD);
        if (aim.distanceToSqr(destination) < REAIM_DISTANCE * REAIM_DISTANCE || !isDestinationUsable(context, aim)) {
            return;
        }
        stopOwnedMovement(dragon);
        DragonSensoryObservation refreshed = new DragonSensoryObservation(track.estimate(), track.sourceUuid(),
                track.kind(), Math.min(0.6F, 1.0F / (1.0F + (float)track.uncertainty())), track.updatedAt());
        context.memories().set(DragonMemories.INVESTIGATION_TARGET, refreshed,
                profile.investigationMemoryTicks(dragon, aim));
        activeObservation = refreshed;
        destination = aim;
        Vec3 forward = track.velocity().multiply(1.0D, 0.0D, 1.0D);
        if (forward.lengthSqr() > 0.0025D) {
            searchForward = forward.normalize();
            headingSource = "sound";
            searchAngle = Math.atan2(searchForward.z, searchForward.x);
        }
        phase = Phase.TRAVELLING;
        searchTicks = 0;
        searchWaypoint = null;
        searchWaypointTicks = 0;
        groundSearchAttempts = 0;
        nextMovementAttemptAt = 0L;
        reaims++;
        outcome = "re-aimed";
        dragon.combatManager.recordAiDecision("investigation", "re-aimed:footsteps");
    }

    private void followShot(DragonBrainContext<T> context, RideableDragonBase dragon,
                            DragonPerceptionProfile profile) {
        if (shotTrailLeft <= 0.0D || destination == null || !isTracingShot()
                || (phase != Phase.TRAVELLING && phase != Phase.SEARCHING)) {
            return;
        }
        Vec3 bearing = dragon.getVision().shotBearing(context.gameTime());
        if (bearing != null && dragon.canFollowShotTo(dragon.position())) shotBearing = bearing;
        DragonAIMovementController movement = dragon.getAIMovement();
        if (shotBearing == null || movement.hasTravelFlight() || movement.hasTravelCrossing()
                || issuedMovement && !movement.isMovementCommandCurrent(movementGeneration)) {
            return;
        }
        double handoff = shotHandoff(profile);
        if (phase == Phase.TRAVELLING
                && destination.subtract(dragon.position()).horizontalDistanceSqr() > handoff * handoff) {
            return;
        }
        double step = Math.min(SHOT_TRAIL_STEP, shotTrailLeft);
        Vec3 next = null;
        while (next == null && step >= SHOT_TRAIL_MIN_STEP) {
            next = shotTrailPoint(context, dragon, destination.add(shotBearing.scale(step)));
            if (next == null) step *= 0.5D;
        }
        if (next == null) {
            shotTrailLeft = 0.0D;
            return;
        }
        shotTrailLeft -= step;
        stopOwnedMovement(dragon);
        destination = next;
        searchForward = shotBearing;
        searchAngle = Math.atan2(searchForward.z, searchForward.x);
        headingSource = "shot";
        searchVisits.clear();
        searchTicks = 0;
        searchWaypoint = null;
        searchWaypointTicks = 0;
        groundSearchAttempts = 0;
        movementFailures = 0;
        nextMovementAttemptAt = 0L;
        phase = Phase.TRAVELLING;
        outcome = "following-shot";
        context.memories().set(DragonMemories.INVESTIGATION_TARGET, activeObservation,
                profile.investigationMemoryTicks(dragon, destination));
        dragon.combatManager.recordAiDecision("investigation", "following-shot");
    }

    private static double shotHandoff(DragonPerceptionProfile profile) {
        return Math.max(SHOT_TRAIL_HANDOFF, profile.arrivalDistance() + 2.0D);
    }

    private boolean isOverShotLead(RideableDragonBase dragon, DragonAIMovementController movement,
                                   DragonPerceptionProfile profile) {
        if (phase != Phase.TRAVELLING || airborneSearch || !isTracingShot() || !dragon.isGroundedForAi()
                || dragon.isInWaterOrBubble() || movement.hasTravelCrossing()) {
            return false;
        }
        double reach = issuedMovement && movement.hasFailed() ? shotHandoff(profile)
                : Math.max(GROUND_PURSUIT_ARRIVAL_DISTANCE, dragon.getBbWidth() * 0.5D + 1.0D);
        return destination.subtract(dragon.position()).horizontalDistanceSqr() <= reach * reach;
    }

    private Vec3 lookPosition(RideableDragonBase dragon) {
        if (isLeadOverhead()) return activeObservation.position();
        if (isTracingShot() && phase == Phase.TRAVELLING && shotBearing != null) {
            return dragon.getEyePosition().add(shotBearing.scale(SHOT_TRAIL_STEP));
        }
        if (phase == Phase.SEARCHING && searchWaypoint != null) return searchWaypoint;
        if (isTracingShot() && phase == Phase.SEARCHING) {
            double angle = Math.atan2(searchForward.z, searchForward.x)
                    + Math.sin(searchTicks * SHOT_LOOK_SPEED) * SHOT_LOOK_SWEEP;
            return dragon.getEyePosition().add(Math.cos(angle) * SHOT_TRAIL_STEP, 0.0D, Math.sin(angle) * SHOT_TRAIL_STEP);
        }
        return destination;
    }

    private Vec3 shotTrailPoint(DragonBrainContext<T> context, RideableDragonBase dragon, Vec3 candidate) {
        if (!isDestinationUsable(context, candidate) || !dragon.canFollowShotTo(candidate)) return null;
        BlockPos column = BlockPos.containing(candidate);
        int surface = context.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        if (airborneSearch) {
            Vec3 fit = dragon.getAIMovement().flightSpace().fitDestination(new Vec3(candidate.x,
                    Math.max(candidate.y, surface + SHOT_TRAIL_AIR_CLEARANCE), candidate.z));
            return isDestinationUsable(context, fit) ? fit : null;
        }
        int overhead = context.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                dragon.getBlockX(), dragon.getBlockZ());
        Vec3 grounded = dragon.isInWaterOrBubble() || dragon.getY() >= overhead - 2
                ? groundBelow(context, dragon, new Vec3(candidate.x, Math.max(candidate.y, surface), candidate.z))
                : dragon.getAIMovement().findGroundWaypointBelow(candidate);
        return isDestinationUsable(context, grounded)
                && Math.abs(grounded.y - dragon.getY()) <= SHOT_TRAIL_MAX_CLIMB ? grounded : null;
    }

    private boolean refreshesNearbyPursuit(DragonSensoryObservation observation) {
        // Footsteps near the remembered corner should update evidence without restarting the route or search clock.
        if (!combatPursuit || activeObservation == null || destination == null) return false;
        Vec3 offset = observation.position().subtract(destination);
        double distanceSqr = !airborneSearch && observation.kind() == DragonSensoryObservation.Kind.COMBAT
                ? offset.horizontalDistanceSqr() : offset.lengthSqr();
        return activeObservation.sourceUuid() != null
                && activeObservation.sourceUuid().equals(observation.sourceUuid())
                && activeObservation.kind() != DragonSensoryObservation.Kind.PROJECTILE
                && observation.kind() != DragonSensoryObservation.Kind.PROJECTILE
                && observation.kind() != DragonSensoryObservation.Kind.SIGHT
                && distanceSqr <= 16.0D;
    }

    private boolean canSearchGround(RideableDragonBase dragon) {
        return combatPursuit && !airborneSearch
                && dragon.isGroundedForAi() && !dragon.isInWaterOrBubble();
    }

    private boolean canSearchWater(RideableDragonBase dragon) {
        return combatPursuit && dragon instanceof SemiAquaticDragon && dragon.canSwim() && dragon.isInWaterOrBubble();
    }

    private void tickGroundSearch(DragonBrainContext<T> context, RideableDragonBase dragon) {
        outcome = "searching-ground";
        if (++searchTicks >= GROUND_PURSUIT_SEARCH_TICKS) {
            finish(context, dragon, Phase.COMPLETE, "searched", RECENT_LOCATION_MEMORY_TICKS);
            return;
        }
        DragonAIMovementController movement = dragon.getAIMovement();
        if (issuedMovement && (movement.hasArrived() || ++searchWaypointTicks >= GROUND_SEARCH_WAYPOINT_TICKS)) {
            stopOwnedMovement(dragon);
            searchWaypoint = null;
        }
        if (issuedMovement || groundSearchAttempts >= MAX_GROUND_SEARCH_WAYPOINTS
                || context.gameTime() < nextMovementAttemptAt) {
            return;
        }

        // Probe ahead and either side of the last known position; never query the hidden target's position.
        double radius = Math.min(8.0D, Math.max(4.0D, dragon.getBbWidth() * 1.25D));
        boolean spatialSearch = dragon instanceof RideableFlyingDragon flying && flying.getCombatDecisionSupport() != null;
        if (spatialSearch && activeObservation != null) {
            radius += Math.min(4.0D, Math.max(0, context.gameTime() - activeObservation.observedAt()) / 40.0D);
        }
        int attempt = groundSearchAttempts++;
        Vec3 side = new Vec3(-searchForward.z, 0.0D, searchForward.x);
        Vec3 candidate = destination.add(searchForward.scale(radius * (attempt == 0 ? 1.0D : 0.5D)))
                .add(side.scale(attempt == 0 ? 0.0D : attempt == 1 ? radius : -radius));
        nextMovementAttemptAt = context.gameTime() + MOVEMENT_RETRY_TICKS;
        if (!isDestinationUsable(context, candidate)) return;
        Vec3 grounded;
        if (spatialSearch && dragon instanceof RideableFlyingDragon flying) {
            grounded = DragonCombatPositioning.searchPosition(flying, destination, candidate, option -> {
                if (!isDestinationUsable(context, option)) return null;
                Vec3 fit = movement.findGroundWaypointBelow(option);
                return isDestinationUsable(context, fit) && Math.abs(fit.y - destination.y) <= 3
                        && unvisitedSearchPosition(fit) ? fit : null;
            });
        } else {
            grounded = movement.findGroundWaypointBelow(candidate);
        }
        if (!isDestinationUsable(context, grounded) || !unvisitedSearchPosition(grounded)
                || Math.abs(grounded.y - destination.y) > 3.0D
                || !context.level().noCollision(dragon,
                dragon.getBoundingBox().move(grounded.subtract(dragon.position())).deflate(1.0E-3D))) {
            return;
        }
        if (movement.requestGroundMovement(DragonGroundRequest.travel(grounded, true,
                DragonGroundRequest.Arrival.atPosition(GROUND_PURSUIT_ARRIVAL_DISTANCE)))) {
            searchWaypoint = grounded;
            rememberSearchVisit(grounded);
            movementGeneration = movement.getMovementCommandGeneration();
            issuedMovement = true;
            searchWaypointTicks = 0;
        }
    }

    private void retryMovement(DragonBrainContext<T> context, RideableDragonBase dragon, String reason) {
        stopOwnedMovement(dragon);
        nextMovementAttemptAt = context.gameTime() + MOVEMENT_RETRY_TICKS;
        if (++movementFailures >= MAX_MOVEMENT_FAILURES) {
            double nearbyDistance = Math.max(8.0D, dragon.getBbWidth() * 2.0D);
            if (canSearchGround(dragon) && destination != null
                    && dragon.position().distanceToSqr(destination) <= nearbyDistance * nearbyDistance) {
                // A target may have disappeared into a gap too small for this dragon. Search around it.
                phase = Phase.SEARCHING;
                searchTicks = 0;
                outcome = "blocked-approach:search-nearby";
                return;
            }
            finish(context, dragon, Phase.FAILED, reason, FAILED_LOCATION_MEMORY_TICKS);
            return;
        }
        phase = Phase.TRAVELLING;
        outcome = "retry:" + reason;
    }

    private void tickAreaSearch(DragonBrainContext<T> context, RideableDragonBase dragon,
                                DragonPerceptionProfile profile) {
        outcome = airborneSearch ? "searching-air" : "searching-water";

        if (++searchTicks >= AIR_SEARCH_TICKS) {
            finish(context, dragon, Phase.COMPLETE, "searched", RECENT_LOCATION_MEMORY_TICKS);
            return;
        }
        DragonAIMovementController movement = dragon.getAIMovement();
        if (issuedMovement && (movement.hasArrived() || ++searchWaypointTicks >= AIR_SEARCH_WAYPOINT_TICKS)) {
            stopOwnedMovement(dragon);
            searchWaypoint = null;
        }
        if (issuedMovement || context.gameTime() < nextMovementAttemptAt) {
            return;
        }

        double radius = Math.max(6.0D, dragon.getBbWidth() * 1.5D);
        Vec3 candidate = destination.add(Math.cos(searchAngle) * radius, airborneSearch ? 2.0D : 0.0D,
                Math.sin(searchAngle) * radius);
        searchAngle += Math.PI / 2.0D;
        nextMovementAttemptAt = context.gameTime() + MOVEMENT_RETRY_TICKS;
        if (airborneSearch && dragon instanceof RideableFlyingDragon flying && flying.getCombatDecisionSupport() != null) {
            candidate = DragonCombatPositioning.searchPosition(flying, destination, candidate, option -> {
                if (!isDestinationUsable(context, option)) return null;
                Vec3 fit = movement.flightSpace().fitDestination(option);
                return isDestinationUsable(context, fit) && unvisitedSearchPosition(fit) ? fit : null;
            });
        }
        if (!isDestinationUsable(context, candidate) || !unvisitedSearchPosition(candidate)
                || !airborneSearch && !context.level().getFluidState(BlockPos.containing(candidate)).is(FluidTags.WATER)
                || !context.level().noCollision(dragon,
                dragon.getBoundingBox().move(candidate.subtract(dragon.position())).deflate(1.0E-3D))) {
            return;
        }
        boolean accepted = airborneSearch ? movement.setAsyncAirWaypoint(candidate, Math.max(1.5D, profile.investigationSpeed()))
                : movement.setWaypoint(candidate, profile.investigationSpeed(), true);
        if (accepted) {
            searchWaypoint = candidate;
            rememberSearchVisit(candidate);
            movementGeneration = movement.getMovementCommandGeneration();
            issuedMovement = true;
            searchWaypointTicks = 0;
        }
    }

    private boolean unvisitedSearchPosition(Vec3 position) {
        return searchVisits.stream().noneMatch(visited -> visited.distanceToSqr(position) < 9);
    }

    private void rememberSearchVisit(Vec3 position) {
        if (searchVisits.size() >= 8) searchVisits.removeFirst();
        searchVisits.addLast(position);
    }

    private boolean isDestinationUsable(DragonBrainContext<T> context, Vec3 target) {
        if (target == null || !Double.isFinite(target.x) || !Double.isFinite(target.y) || !Double.isFinite(target.z)) {
            return false;
        }
        BlockPos blockPos = BlockPos.containing(target.x, target.y, target.z);
        return !context.level().isOutsideBuildHeight(blockPos)
                && context.level().getWorldBorder().isWithinBounds(blockPos)
                && context.level().hasChunkAt(blockPos);
    }

    private LivingEntity resolveLivingSource(DragonBrainContext<T> context) {
        if (activeObservation == null || activeObservation.sourceUuid() == null) {
            return null;
        }
        Entity source = context.level().getEntity(activeObservation.sourceUuid());
        return source instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private boolean sourceBecameVisible(DragonBrainContext<T> context,
                                        RideableDragonBase dragon,
                                        LivingEntity source) {
        if (source == null || isClosingOnAttacker(context)) {
            return false;
        }
        if (DragonInvestigation.isVisibleAmbientSource(dragon, source, activeObservation.kind())) {
            return true;
        }
        DragonTargetTrack track = context.memories().get(DragonMemories.TARGET_TRACK).orElse(null);
        if (track != null && activeObservation.sourceUuid() != null
                && activeObservation.sourceUuid().equals(track.sourceUuid())
                && DragonTargetMemory.hasActive(dragon.getBrain(), context.gameTime())) {
            return dragon.getVision().recognizes(source);
        }
        if (airborneSearch) {
            return context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null) == source
                    && context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false);
        }
        if (activeObservation.kind() == DragonSensoryObservation.Kind.PROJECTILE
                && DragonAwarenessMemory.get(dragon).isProjectileThreat(
                activeObservation.sourceUuid(),
                context.gameTime()
        )) {
            return false;
        }
        return dragon.getVision().recognizes(source);
    }

    private boolean isTracingShot() {
        return activeObservation != null && activeObservation.kind() == DragonSensoryObservation.Kind.PROJECTILE;
    }

    private boolean isLeadOverhead() {
        return !airborneSearch && activeObservation.kind() == DragonSensoryObservation.Kind.COMBAT
                && activeObservation.position().y - destination.y >= OVERHEAD_LEAD_HEIGHT;
    }

    private boolean isClosingOnAttacker(DragonBrainContext<T> context) {
        return combatPursuit && activeObservation.kind() == DragonSensoryObservation.Kind.COMBAT
                && !context.memories().has(DragonMemories.ATTACK_TARGET);
    }

    private void finish(DragonBrainContext<T> context,
                        RideableDragonBase dragon,
                        Phase finalPhase,
                        String finalOutcome,
                        int rememberTicks) {
        stopOwnedMovement(dragon);
        if (rememberTicks > 0 && destination != null) {
            rememberLocation(destination, context.gameTime() + rememberTicks);
        }
        boolean gaveUp = finalPhase == Phase.FAILED || finalPhase == Phase.SKIPPED_RECENT
                || (finalPhase == Phase.COMPLETE
                && ("searched".equals(finalOutcome) || "escaped".equals(finalOutcome)));
        boolean cruised = gaveUp && airChase && cruisedBeforeFight(context, dragon);
        clearOwnedInvestigationMemories(context);
        phase = finalPhase;
        outcome = finalOutcome;
        dragon.combatManager.recordAiDecision("investigation", finalOutcome);
        if (!gaveUp) {
            return;
        }
        DragonTargetMemory.finishSearch(dragon, activeObservation.sourceUuid(), activeObservation.observedAt());
        if (airChase) {
            endAirChase(context, dragon, cruised);
        } else {
            landAfterAirSearch(context, dragon);
        }
    }

    private boolean cruisedBeforeFight(DragonBrainContext<T> context, RideableDragonBase dragon) {
        DragonTargetTrack track = DragonTargetMemory.get(dragon.getBrain());
        return dragon instanceof RideableFlyingDragon flying && !dragon.isTame()
                && track != null && activeObservation != null
                && track.sourceUuid().equals(activeObservation.sourceUuid())
                && flying.timeFlying > context.gameTime() - track.firstEvidenceAt();
    }

    private void endAirChase(DragonBrainContext<T> context, RideableDragonBase dragon, boolean cruised) {
        if (activeObservation == null
                || !(dragon instanceof RideableFlyingDragon flying)
                || !(dragon instanceof DragonAirCombatSettingsProvider settings)
                || !flying.isAerial() || flying.onGround()
                || dragon.isVehicle() || dragon.isPassenger() || dragon.isOrderedToSit()
                || dragon.isSleepLocked() || dragon.isDying()
                || context.memories().has(DragonMemories.RESCUE_TARGET)) {
            return;
        }
        LivingEntity target = dragon.getTarget();
        LivingEntity rememberedTarget = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if ((target != null && !target.getUUID().equals(activeObservation.sourceUuid()))
                || (rememberedTarget != null && !rememberedTarget.getUUID().equals(activeObservation.sourceUuid()))) {
            return;
        }
        DragonTargetLifecycle.clearCombatTarget(context.memories(), context.dragon(), true);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        if (cruised) {
            flying.keepCruisingAfterCombat(CRUISE_HANDOFF_TICKS);
            flying.beginAiFlight();
            dragon.combatManager.recordAiDecision("investigation", "escaped:keep-flying");
            return;
        }
        dragon.getAIMovement().requestGroundTransition((LivingEntity) null,
                settings.getAiAirCombatSettings().landingSpeed());
        dragon.combatManager.recordAiDecision("investigation", "escaped:landing");
    }

    private void landAfterAirSearch(DragonBrainContext<T> context, RideableDragonBase dragon) {
        if (!airborneSearch || activeObservation == null
                || !(dragon instanceof RideableFlyingDragon flying)
                || !(dragon instanceof DragonAirCombatSettingsProvider settings)
                || !flying.isAerial() || flying.onGround()
                || dragon.isVehicle() || dragon.isPassenger() || dragon.isOrderedToSit()
                || dragon.isSleepLocked() || dragon.isDying()
                || context.memories().has(DragonMemories.RESCUE_TARGET)
                || context.memories().has(DragonMemories.INVESTIGATION_TARGET)
                || context.memories().has(DragonMemories.LAST_SEEN_TARGET)
                || context.memories().has(DragonMemories.HEARD_TARGET)
                || context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)) {
            return;
        }
        LivingEntity target = dragon.getTarget();
        LivingEntity rememberedTarget = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if ((target != null && !target.getUUID().equals(activeObservation.sourceUuid()))
                || (rememberedTarget != null && !rememberedTarget.getUUID().equals(activeObservation.sourceUuid()))) {
            return;
        }
        DragonTargetLifecycle.clearCombatTarget(context.memories(), context.dragon(), false);
        dragon.getAIMovement().requestGroundTransition((LivingEntity) null,
                settings.getAiAirCombatSettings().landingSpeed());
    }

    private void stopOwnedMovement(RideableDragonBase dragon) {
        if (issuedMovement) {
            dragon.getAIMovement().stopIfMovementCommandCurrent(movementGeneration);
        }
        issuedMovement = false;
        movementGeneration = Long.MIN_VALUE;
    }

    private void clearOwnedInvestigationMemories(DragonBrainContext<T> context) {
        if (activeObservation == null) {
            return;
        }
        context.memories().get(DragonMemories.INVESTIGATION_TARGET)
                .filter(activeObservation::equals)
                .ifPresent(ignored -> context.memories().erase(DragonMemories.INVESTIGATION_TARGET));
        eraseEvidenceIfConsumed(context, DragonMemories.LAST_SEEN_TARGET);
        eraseEvidenceIfConsumed(context, DragonMemories.HEARD_TARGET);
    }

    private void eraseEvidenceIfConsumed(DragonBrainContext<T> context,
                                         MemoryModuleType<DragonSensoryObservation> memoryType) {
        context.memories().get(memoryType)
                .filter(observation -> observation.observedAt() <= activeObservation.observedAt())
                .filter(observation -> Objects.equals(observation.sourceUuid(), activeObservation.sourceUuid()))
                .ifPresent(ignored -> context.memories().erase(memoryType));
    }

    private boolean wasRecentlySearched(Vec3 target, long gameTime, long observedAt, double distanceSqr) {
        pruneRecentLocations(gameTime);
        boolean freshThreatEvidence = combatPursuit
                && (activeObservation.kind() == DragonSensoryObservation.Kind.SIGHT
                || activeObservation.kind() == DragonSensoryObservation.Kind.PROJECTILE
                || activeObservation.kind() == DragonSensoryObservation.Kind.COMBAT
                || activeObservation.kind() == DragonSensoryObservation.Kind.STEP
                || activeObservation.kind() == DragonSensoryObservation.Kind.SPLASH);
        return recentLocations.stream()
                .anyMatch(location -> Objects.equals(location.source(), activeObservation.sourceUuid())
                        && (!freshThreatEvidence || observedAt <= location.observedAt())
                        && location.position().distanceToSqr(target) <= distanceSqr);
    }

    private void rememberLocation(Vec3 target, long expiresAt) {
        recentLocations.removeIf(location -> Objects.equals(location.source(), activeObservation.sourceUuid())
                && location.position().distanceToSqr(target) <= DESTINATION_REFRESH_DISTANCE_SQR);
        recentLocations.addLast(new RecentLocation(activeObservation.sourceUuid(), target, activeObservation.observedAt(), expiresAt));
        while (recentLocations.size() > MAX_RECENT_LOCATIONS) {
            recentLocations.removeFirst();
        }
    }

    private void pruneRecentLocations(long gameTime) {
        recentLocations.removeIf(location -> location.expiresAt() <= gameTime);
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        searchVisits.clear();
        boolean expired = activeObservation != null
                && (phase == Phase.TRAVELLING || phase == Phase.SEARCHING)
                && !context.memories().has(DragonMemories.INVESTIGATION_TARGET)
                && !context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)
                && (!issuedMovement || (context.dragon() instanceof RideableDragonBase dragon
                && dragon.getAIMovement().isMovementCommandCurrent(movementGeneration)));
        if (context.dragon() instanceof RideableDragonBase dragon) {
            stopOwnedMovement(dragon);
        }
        if (activeObservation != null && (phase == Phase.TRAVELLING || phase == Phase.SEARCHING)) {
            clearOwnedInvestigationMemories(context);
            phase = Phase.CANCELLED;
            outcome = interruptionReason(context);
        }
        if (expired && context.dragon() instanceof RideableDragonBase dragon) {
            DragonTargetMemory.finishSearch(dragon, activeObservation.sourceUuid(), activeObservation.observedAt());
            if (airChase) {
                boolean cruised = cruisedBeforeFight(context, dragon);
                endAirChase(context, dragon, cruised);
            } else {
                landAfterAirSearch(context, dragon);
            }
            outcome = "memory-expired";
        }
        destination = null;
        actionPaused = false;
        if (context.observingDecisions()) {
            context.dragon().combatManager.recordAiDecision("investigation", "stopped:" + outcome);
        }
        activeObservation = null;
        shotBearing = null;
        shotTrailLeft = 0.0D;
        airborneSearch = false;
        airChase = false;
        airChaseTicks = 0;
        takeoffTicks = 0;
        searchWaypoint = null;
        searchWaypointTicks = 0;
        searchTicks = 0;
    }

    private String interruptionReason(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!dragon.isAlive() || dragon.isDying()) return "dying";
        if (dragon.isVehicle() || dragon.isPassenger()) return "rider-control";
        if (dragon.isOrderedToSit()) return "sit-command";
        if (dragon.isSleepLocked()) return "sleep";
        if ((dragon.isInLove() || context.memories().has(DragonMemories.BREED_TARGET))
                && !context.memories().has(DragonMemories.ATTACK_TARGET)) return "breeding";
        if (dragon instanceof RideableDragonBase rideable
                && DragonFollowOwnerBehaviour.hasOwnerFollowPriority(rideable)) return "owner-follow";
        if (context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)) return "target-visible";
        if (activity() != null && !dragon.getBrain().getActiveActivities().contains(activity())) return "activity-changed";
        return "state-changed";
    }

    private boolean canInvestigate(DragonBrainContext<T> context) {
        return investigationRejection(context) == null;
    }

    private String investigationRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!(dragon instanceof RideableDragonBase rideable)) return "unsupported";
        if (!context.memories().has(DragonMemories.INVESTIGATION_TARGET)) return "no-lead";
        if (DragonFollowOwnerBehaviour.hasOwnerFollowPriority(rideable)) return "owner-follow";
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target != null && !target.isAlive()) return "target-dead";
        if (target == null && (dragon.isInLove() || context.memories().has(DragonMemories.BREED_TARGET))) {
            return "breeding";
        }
        if (target != null && context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)) {
            return "target-visible";
        }
        return DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.INVESTIGATION);
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("phase", phase.name().toLowerCase(Locale.ROOT));
        details.put("outcome", outcome);
        details.put("action_paused", Boolean.toString(actionPaused));
        details.put("destination", destination == null ? "none" : destination.toString());
        details.put("kind", investigationKind);
        details.put("search_ticks", Integer.toString(searchTicks));
        details.put("movement_owned", Boolean.toString(issuedMovement));
        details.put("airborne_search", Boolean.toString(airborneSearch));
        details.put("air_chase", airChase ? Integer.toString(airChaseLimit - airChaseTicks) : "none");
        details.put("taking_off", Boolean.toString(takeoffTicks > 0));
        details.put("search_waypoint", searchWaypoint == null ? "none" : searchWaypoint.toString());
        details.put("search_heading", headingSource);
        details.put("shot_trail", shotBearing == null ? "none" : Integer.toString((int) shotTrailLeft));
        details.put("ground_search_attempts", Integer.toString(groundSearchAttempts));
        details.put("recent_locations", Integer.toString(recentLocations.size()));
        details.put("combat_pursuit", Boolean.toString(combatPursuit));
        details.put("movement_failures", Integer.toString(movementFailures));
        details.put("reaims", Integer.toString(reaims));
        return Map.copyOf(details);
    }

    private enum Phase {
        IDLE,
        TRAVELLING,
        SEARCHING,
        COMPLETE,
        FAILED,
        SUPERSEDED,
        SKIPPED_RECENT,
        CANCELLED
    }

    private record RecentLocation(UUID source, Vec3 position, long observedAt, long expiresAt) {
    }
}
