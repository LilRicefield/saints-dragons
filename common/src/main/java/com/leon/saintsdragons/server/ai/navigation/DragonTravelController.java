package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.ai.DragonAirCombatHelper;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class DragonTravelController {
    private static final int GROUND_ESCAPE_RETRY_TICKS = 100;
    private static final int SURFACE_STALL_TICKS = 100;
    private static final int SHORE_EXIT_TICKS = 240;
    private static final int SURFACE_RETRY_TICKS = 100;
    private static final int OPEN_WATER_RADIUS = 32;
    private static final int OPEN_WATER_STEP = 2;
    private static final double OPEN_WATER_MARGIN = 2.5D;
    private static final int MAX_OPEN_WATER_TRIES = 3;

    private final RideableDragonBase dragon;
    private final DragonAIMovementController movement;
    private final DragonTraversalPlanner planner;
    private @Nullable PathNavigateGround navigation;
    private boolean previousWaterEntry;
    private boolean surface;
    private boolean dryArrival;
    private @Nullable Vec3 touchdown;
    private @Nullable Vec3 flightDestination;
    private @Nullable Vec3 flightOrigin;
    private @Nullable DragonLandingSites.GroundEscape groundEscape;
    private boolean climbingOut;
    private @Nullable Vec3 progressPosition;
    private long progressAt;
    private long surfaceRetryAt;
    private long flightRetryAt;
    private long groundEscapeRetryAt;
    private @Nullable DragonTraversalPlanner.ShoreExit shoreExit;
    private long shoreDeadline;
    private boolean climbingShore;
    private @Nullable Vec3 openWater;
    private int openWaterTries;
    private boolean steeringSwim;
    private long flightStarted;
    private boolean landing;
    private boolean triedAlternate;
    private long nextLandingSearch;

    DragonTravelController(RideableDragonBase dragon, DragonAIMovementController movement) {
        this.dragon = dragon;
        this.movement = movement;
        this.planner = new DragonTraversalPlanner(dragon);
    }

    boolean request(DragonGroundRequest request) {
        long now = dragon.level().getGameTime();
        boolean wet = dragon.isInWaterOrBubble();
        if (!wet) surfaceRetryAt = 0;
        if (touchdown != null && wet && !dragon.isAerial()) {
            // An unplanned splashdown ends the flight leg, even in water too deep to be onGround().
            flightRetryAt = now + 40;
            clear();
        }
        if (touchdown != null) return continueFlight(request, now);
        if (wet && !canResumeWaterTravel()) return false;
        if (tryGroundEscape(request, now)) return continueFlight(request, now);
        DragonTraversalProfile profile = DragonTraversalProfile.of(dragon);
        boolean wetTarget = waterAt(request.target());
        if (profile.aquatic && wet && wetTarget) {
            clear();
            return movement.setWaypoint(request.target(), profile.swimSpeed, request.running());
        }
        if (dragon.isAerial()) return false;
        DragonTraversalPlanner.Terrain terrain = wet ? DragonTraversalPlanner.Terrain.CLEAR
                : planner.terrain(request.target(), now);
        boolean waterAhead = terrain.waterSpan() > 0;
        if (!wet && profile.prefersFlight(terrain, wetTarget) && now >= flightRetryAt
                && !request.arrival().reached(dragon.position(), request.target())
                && !DragonWaterCombatProfile.isFishing(dragon, dragon.getTarget())
                && longTrip(request.target()) && tryCrossingFlight(request, terrain, now)) {
            return continueFlight(request, now);
        }
        if (profile == DragonTraversalProfile.FLYER && !wet && !waterAhead && !surface) {
            return movement.requestGroundMovement(request);
        }
        if (dragon instanceof RideableFlyingDragon flying) flying.switchToGroundNavigation();
        if (!(dragon.getNavigation() instanceof PathNavigateGround ground)) return false;
        if (navigation != ground) {
            releaseNavigation();
            navigation = ground;
            previousWaterEntry = ground.isWaterEntryAllowed();
        }
        if (!surface) dragon.getAiSwimController().clear();
        surface = true;
        dryArrival = !wetTarget;
        ground.setSurfaceTravelAllowed(true);
        ground.setDryTravelArrival(dryArrival);
        ground.setWaterEntryAllowed(true);
        if (wet && progressPosition == null) {
            progressPosition = dragon.position();
            progressAt = now;
        }
        DragonGroundRequest.Arrival arrival = request.arrival();
        if (wet || waterAhead) {
            arrival = DragonGroundRequest.Arrival.atPosition(Math.min(1.0D, arrival.radius()));
        }
        return movement.requestGroundMovement(new DragonGroundRequest(
                request.target(), request.running(), arrival, request.route()));
    }

    private boolean tryCrossingFlight(DragonGroundRequest request, DragonTraversalPlanner.Terrain terrain, long now) {
        if (!dragon.onGround() || !dragon.canTakeoff() || !DragonAirCombatHelper.canTriggerAiFlight(dragon)
                || !(dragon instanceof RideableFlyingDragon flying) || !flying.canStartTravelFlight()) {
            flightRetryAt = now + 10;
            return false;
        }
        Vec3 site = DragonLandingSites.findDryTravelSite(dragon, request.target(), terrain.minimumProgress(), null);
        flightRetryAt = now + 40;
        return site != null && startFlight(request.target(), site, now);
    }

    private boolean startFlight(Vec3 destination, Vec3 site, long now) {
        movement.clearAllWaypoints();
        int takeoffTicks = dragon instanceof DragonAirCombatSettingsProvider settings
                ? settings.getAiAirCombatSettings().takeoffAnimationTicks() : 20;
        DragonAirCombatHelper.startOrResumeFlight(dragon, takeoffTicks);
        if (!dragon.isAerial()) return false;
        touchdown = site;
        flightDestination = destination;
        flightOrigin = dragon.position();
        flightStarted = now;
        landing = false;
        return true;
    }

    private boolean tryGroundEscape(DragonGroundRequest request, long now) {
        if (now < groundEscapeRetryAt || !(dragon instanceof RideableFlyingDragon flying) || dragon.isAerial()
                || !dragon.onGround() || dragon.isInWaterOrBubble() || dragon.isInLava()
                || movement.isPathing() || !movement.hasRepeatedGroundPathFailures()
                || request.arrival().reached(dragon.position(), request.target())
                || DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT) != null) {
            return false;
        }
        groundEscapeRetryAt = now + GROUND_ESCAPE_RETRY_TICKS;
        if (!flying.canTakeoff() || !DragonAirCombatHelper.canTriggerAiFlight(dragon) || !flying.canStartTravelFlight()) {
            dragon.combatManager.recordAiDecision("move-travel", "ground-escape:takeoff-unavailable");
            return false;
        }
        DragonLandingSites.GroundEscape escape = DragonLandingSites.findGroundEscape(dragon, request.target());
        if (escape == null) {
            dragon.combatManager.recordAiDecision("move-travel", "ground-escape:no-clear-exit");
            return false;
        }

        if (!startFlight(request.target(), escape.touchdown(), now)) return false;
        groundEscape = escape;
        climbingOut = true;
        dragon.combatManager.recordAiDecision("move-travel", "ground-escape:climb");
        return true;
    }

    private boolean continueFlight(DragonGroundRequest request, long now) {
        if (!dragon.isAerial() && dragon.onGround()) {
            boolean escaped = groundEscape != null
                    && DragonGroundRequest.Arrival.near(dragon).reached(dragon.position(), touchdown);
            if (escaped) movement.clearGroundPathFailureHistory();
            flightRetryAt = now + 40;
            clear();
            if (escaped && request.route() == DragonGroundRequest.Route.COMPLETE) return true;
            return request(request);
        }
        boolean failed = dragon instanceof RideableFlyingDragon flying && flying.isFlightControllerFailed();
        if (now - flightStarted > 600 || failed && !tryAlternateLanding(request.target())) {
            if (groundEscape != null) groundEscapeRetryAt = now + GROUND_ESCAPE_RETRY_TICKS;
            else flightRetryAt = now + 100;
            clear();
            return false;
        }
        if (groundEscape == null && !landing && now >= nextLandingSearch
                && flightDestination.distanceToSqr(request.target()) > 256.0D) {
            nextLandingSearch = now + 20;
            Vec3 replacement = DragonLandingSites.findDryTravelSite(dragon, request.target());
            if (replacement != null) {
                touchdown = replacement;
                flightDestination = request.target();
                triedAlternate = false;
            }
        }
        DragonTravelFlight settings = ((RideableFlyingDragon) dragon).getTravelFlight();
        double speed = settings.cruiseSpeed();
        if (climbingOut) {
            if (dragon.getY() < groundEscape.climb().y - 0.5D) {
                return movement.requestFlight(DragonFlightRequest.maneuver(
                        groundEscape.climb(), speed, 0.5D, DragonFlightRequest.Arrival.BRAKE));
            }
            climbingOut = false;
        }
        Vec3 offset = touchdown.subtract(dragon.position());
        double approach = settings.approachDistance(-offset.y, dragon.getBbWidth());
        if (!dragon.isTakeoff() && offset.horizontalDistanceSqr() <= approach * approach) {
            landing = movement.requestGroundTransition(touchdown, settings.landingSpeed());
            if (landing) return true;
        }
        if (landing && movement.hasActiveLandingTransition()) return true;
        landing = false;
        if (movement.requestFlight(DragonFlightRequest.cruise(cruisePoint(settings), speed))) return true;
        if (tryAlternateLanding(request.target())
                && movement.requestFlight(DragonFlightRequest.cruise(cruisePoint(settings), speed))) return true;
        flightRetryAt = now + 100;
        clear();
        return false;
    }

    private boolean longTrip(Vec3 target) {
        if (!(dragon instanceof RideableFlyingDragon flying)) return false;
        double minimum = flying.getTravelFlight().minimumTrip();
        return dragon.position().subtract(target).horizontalDistanceSqr() >= minimum * minimum;
    }

    private Vec3 cruisePoint(DragonTravelFlight settings) {
        double height = groundEscape != null ? groundEscape.climb().y - touchdown.y
                : settings.cruiseHeight(flightOrigin.subtract(touchdown).horizontalDistance(), dragon.getBbHeight());
        return touchdown.add(0, height, 0);
    }

    private boolean tryAlternateLanding(Vec3 destination) {
        if (groundEscape != null || triedAlternate) return false;
        triedAlternate = true;
        Vec3 alternate = DragonLandingSites.findDryTravelSite(dragon, destination, 0, touchdown);
        if (alternate == null) return false;
        touchdown = alternate;
        flightDestination = destination;
        landing = false;
        return true;
    }

    boolean canResumeWaterTravel() {
        return !dragon.isInWaterOrBubble() || (dragon.level().getGameTime() >= surfaceRetryAt && !needsAir());
    }

    private boolean needsAir() {
        return DragonWaterCombatProfile.needsAir(dragon);
    }

    boolean approachingShore() {
        return shoreExit != null || openWater != null;
    }

    @Nullable String recover(Vec3 destination, boolean invalidStart) {
        openWater = null;
        if (invalidStart && surface && navigation != null && dragon.isInWaterOrBubble() && !needsAir()) {
            Vec3 position = dragon.position();
            double surfaceY = navigation.surfaceTravelY(position);
            if (surfaceY - position.y > 1.0D) {
                boolean bumpedCeiling = dragon.verticalCollision && !dragon.verticalCollisionBelow;
                if (!bumpedCeiling && fitsAt(new Vec3(position.x, surfaceY, position.z), 0)) return "swim-to-surface";
                if (tryOpenWater(destination)) return "swim-to-open-water";
            }
        }
        return tryShoreExit(destination) ? "swim-to-shore" : null;
    }

    private boolean tryOpenWater(Vec3 destination) {
        if (openWaterTries >= MAX_OPEN_WATER_TRIES) return false;
        openWater = findOpenWater(destination);
        if (openWater == null) return false;
        openWaterTries++;
        dragon.getAiSwimController().stop();
        progressPosition = dragon.position();
        progressAt = dragon.level().getGameTime();
        return true;
    }

    private @Nullable Vec3 findOpenWater(Vec3 destination) {
        Vec3 origin = Vec3.atBottomCenterOf(dragon.blockPosition());
        for (int radius = OPEN_WATER_STEP; radius <= OPEN_WATER_RADIUS; radius += OPEN_WATER_STEP) {
            Vec3 best = null;
            for (int dx = -radius; dx <= radius; dx += OPEN_WATER_STEP) {
                int stride = Math.abs(dx) == radius ? OPEN_WATER_STEP : radius * 2;
                for (int dz = -radius; dz <= radius; dz += stride) {
                    Vec3 column = origin.add(dx, 0, dz);
                    double surfaceY = navigation.surfaceTravelY(column);
                    if (!Double.isFinite(surfaceY)) continue;
                    Vec3 spot = new Vec3(column.x, surfaceY, column.z);
                    if (best != null && best.distanceToSqr(destination) <= spot.distanceToSqr(destination)
                            || dragon.getAiSwimController().isRejectedTarget(spot) || !fitsAt(spot, OPEN_WATER_MARGIN)) continue;
                    best = spot;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    private boolean fitsAt(Vec3 spot, double margin) {
        BlockPos above = BlockPos.containing(spot).above();
        return dragon.level().getBlockState(above).getCollisionShape(dragon.level(), above).isEmpty()
                && dragon.level().noCollision(dragon,
                dragon.getBoundingBox().move(spot.subtract(dragon.position()))
                        .inflate(margin, 0, margin).deflate(1.0E-3D));
    }

    private void tickOpenWater(DragonTraversalProfile profile) {
        var controller = dragon.getAiSwimController();
        if (controller.hasReachedPathEnd() || !controller.trackTarget(openWater, profile.swimSpeed, 8.0F)) {
            stopSwimSteering();
            openWater = null;
            return;
        }
        steeringSwim = true;
        controller.serverTick();
    }

    private boolean tryShoreExit(Vec3 destination) {
        if (!surface || !dryArrival || navigation == null || shoreExit != null || !dragon.isInWaterOrBubble()
                || dragon.isVehicle() || dragon.isPassenger() || dragon.isMovementInputRestricted() || needsAir()) return false;
        shoreExit = planner.findExit(destination, navigation.surfaceTravelY(dragon.position()));
        if (shoreExit == null) return false;
        progressPosition = dragon.position();
        progressAt = dragon.level().getGameTime();
        shoreDeadline = progressAt + SHORE_EXIT_TICKS;
        return true;
    }

    void failedGroundRoute() {
        if (surface && dragon.isInWaterOrBubble()) surfaceRetryAt = dragon.level().getGameTime() + SURFACE_RETRY_TICKS;
        clear();
    }

    private boolean tickShoreExit(long now, DragonTraversalProfile profile) {
        if (now >= shoreDeadline) return false;
        double reach = Math.max(2.5D, dragon.getBbWidth() * 0.75D + 1.0D);
        if (!climbingShore && dragon.position().distanceToSqr(shoreExit.water()) > reach * reach) {
            var controller = dragon.getAiSwimController();
            if (!controller.trackTarget(shoreExit.water(), profile.swimSpeed, 8.0F)) return false;
            steeringSwim = true;
            controller.serverTick();
            return true;
        }
        if (!climbingShore) {
            stopSwimSteering();
            climbingShore = true;
        }
        movement.steerOntoShore(shoreExit.land());
        return true;
    }

    private void stopSwimSteering() {
        if (steeringSwim) dragon.getAiSwimController().stop();
        steeringSwim = false;
    }

    boolean tickSurface() {
        if (!surface) return true;
        if (dragon.isMovementInputRestricted() || dragon.isAerial() || dragon.isVehicle() || dragon.isPassenger()) {
            clear();
            return true;
        }
        long now = dragon.level().getGameTime();
        if (!dragon.isInWaterOrBubble()) {
            stopSwimSteering();
            shoreExit = null;
            openWater = null;
            climbingShore = false;
            progressPosition = null;
            return true;
        }
        if (needsAir()) return false;
        if (progressPosition == null || dragon.position().distanceToSqr(progressPosition) >= 1.0D) {
            progressPosition = dragon.position();
            progressAt = now;
        } else if (now - progressAt >= SURFACE_STALL_TICKS) {
            return false;
        }
        DragonTraversalProfile profile = DragonTraversalProfile.of(dragon);
        if (openWater != null) {
            tickOpenWater(profile);
            return true;
        }
        if (shoreExit != null) return tickShoreExit(now, profile);
        if (navigation == null) return true;
        double desiredY = navigation.surfaceTravelY(dragon.position());
        Vec3 target = navigation.surfaceTravelTarget();
        boolean following = target != null && movement.isFollowingGroundPath();
        if (following && profile.aquatic) {
            // The surface path already selected the channel. Use native swim steering between its nodes.
            var controller = dragon.getAiSwimController();
            controller.trackMovingTarget(target, profile.swimSpeed, 8.0F, 0.5D);
            steeringSwim = true;
            controller.serverTick();
        } else {
            stopSwimSteering();
        }
        Vec3 velocity = dragon.getDeltaMovement();
        if (following && !profile.aquatic) {
            Vec3 direction = target.subtract(dragon.position()).multiply(1, 0, 1);
            double speed = Mth.clamp(dragon.getGroundSpeed(dragon.isRunning())
                    * dragon.getGroundForwardInput() * 0.75D, profile.swimSpeed, 0.35D);
            Vec3 desired = direction.lengthSqr() < 0.01D ? Vec3.ZERO : direction.normalize().scale(speed);
            velocity = new Vec3(velocity.x + (desired.x - velocity.x) * 0.4D,
                    velocity.y, velocity.z + (desired.z - velocity.z) * 0.4D);
        }
        double lift = Double.isFinite(desiredY)
                ? Mth.clamp((desiredY - dragon.getY()) * 0.18D + 0.035D, -0.04D, 0.16D) : velocity.y;
        dragon.setDeltaMovement(velocity.x, Math.max(velocity.y, lift), velocity.z);
        if (following && dragon.horizontalCollision) movement.requestShoreClimb();
        return true;
    }

    boolean surfaceActive() {
        return surface;
    }

    boolean canArrive() {
        return !approachingShore() && (!surface || !dryArrival || !dragon.isInWaterOrBubble());
    }

    boolean flightActive() {
        return touchdown != null;
    }

    boolean crossing() {
        return touchdown != null || surface && dragon.isInWaterOrBubble();
    }

    void clear() {
        stopSwimSteering();
        shoreExit = null;
        openWater = null;
        openWaterTries = 0;
        climbingShore = false;
        planner.reset();
        releaseNavigation();
        surface = false;
        touchdown = null;
        flightDestination = null;
        flightOrigin = null;
        groundEscape = null;
        climbingOut = false;
        triedAlternate = false;
        nextLandingSearch = 0;
        progressPosition = null;
        landing = false;
    }

    private void releaseNavigation() {
        if (navigation != null) {
            navigation.setSurfaceTravelAllowed(false);
            navigation.setDryTravelArrival(false);
            navigation.setWaterEntryAllowed(previousWaterEntry);
            navigation = null;
        }
    }

    private boolean waterAt(Vec3 position) {
        BlockPos pos = BlockPos.containing(position);
        return dragon.level().hasChunkAt(pos) && dragon.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
