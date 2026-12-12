package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.ai.DragonAirCombatHelper;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class DragonTravelController {
    private static final int GROUND_ESCAPE_RETRY_TICKS = 100;

    private final RideableDragonBase dragon;
    private final DragonAIMovementController movement;
    private @Nullable PathNavigateGround navigation;
    private boolean previousWaterEntry;
    private boolean surface;
    private boolean dryArrival;
    private @Nullable Vec3 touchdown;
    private @Nullable Vec3 flightDestination;
    private @Nullable DragonLandingSites.GroundEscape groundEscape;
    private boolean climbingOut;
    private @Nullable Vec3 progressPosition;
    private long progressAt;
    private long surfaceRetryAt;
    private long flightRetryAt;
    private long groundEscapeRetryAt;
    private long nextWaterCheck;
    private boolean waterAhead;
    private long flightStarted;
    private boolean landing;

    DragonTravelController(RideableDragonBase dragon, DragonAIMovementController movement) {
        this.dragon = dragon;
        this.movement = movement;
    }

    boolean request(DragonGroundRequest request) {
        long now = dragon.level().getGameTime();
        if (!dragon.isInWaterOrBubble()) surfaceRetryAt = 0;
        if (now < surfaceRetryAt) return false;
        if (touchdown != null) return continueFlight(request, now);
        if (tryGroundEscape(request, now)) return continueFlight(request, now);
        boolean swimmer = dragon instanceof SemiAquaticDragon && dragon.canSwim();
        if (swimmer && dragon.isInWaterOrBubble() && waterAt(request.target())) {
            clear();
            return movement.setWaypoint(request.target(), 1.0D, request.running());
        }
        if (now >= nextWaterCheck) {
            nextWaterCheck = now + 20;
            waterAhead = crossesWater(request.target());
        }
        boolean flyAcross = dragon instanceof RideableFlyingDragon && dragon.canFly() && !dragon.isBaby() && !swimmer;
        if (flyAcross) {
            if (now < flightRetryAt) return movement.requestGroundMovement(request);
            if (waterAhead && !dragon.isAerial() && dragon.canTakeoff()
                    && DragonAirCombatHelper.canTriggerAiFlight(dragon)) {
                Vec3 site = DragonLandingSites.findDryTravelSite(dragon, request.target());
                if (site != null) {
                    movement.clearAllWaypoints();
                    DragonAirCombatHelper.startOrResumeFlight(dragon, 20);
                    if (dragon.isAerial()) {
                        touchdown = site;
                        flightDestination = request.target();
                        flightStarted = now;
                        landing = false;
                        return continueFlight(request, now);
                    }
                }
                flightRetryAt = now + 40;
            }
            return movement.requestGroundMovement(request);
        }
        if (dragon.isAerial()) return false;
        if (dragon instanceof RideableFlyingDragon flying) flying.switchToGroundNavigation();
        if (!(dragon.getNavigation() instanceof PathNavigateGround ground)) return false;
        if (navigation != ground) {
            releaseNavigation();
            navigation = ground;
            previousWaterEntry = ground.isWaterEntryAllowed();
        }
        if (!surface) dragon.getAiSwimController().clear();
        surface = true;
        dryArrival = !waterAt(request.target());
        ground.setSurfaceTravelAllowed(true);
        ground.setDryTravelArrival(dryArrival);
        ground.setWaterEntryAllowed(true);
        if (progressPosition == null) {
            progressPosition = dragon.position();
            progressAt = now;
        }
        DragonGroundRequest.Arrival arrival = request.arrival();
        if (dragon.isInWaterOrBubble() || waterAhead) {
            arrival = DragonGroundRequest.Arrival.atPosition(Math.min(1.0D, arrival.radius()));
        }
        return movement.requestGroundMovement(new DragonGroundRequest(
                request.target(), request.running(), arrival, request.route()));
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
        if (!flying.canTakeoff() || !DragonAirCombatHelper.canTriggerAiFlight(dragon)) {
            dragon.combatManager.recordAiDecision("move-travel", "ground-escape:takeoff-unavailable");
            return false;
        }
        DragonLandingSites.GroundEscape escape = DragonLandingSites.findGroundEscape(dragon, request.target());
        if (escape == null) {
            dragon.combatManager.recordAiDecision("move-travel", "ground-escape:no-clear-exit");
            return false;
        }

        movement.clearAllWaypoints();
        int takeoffTicks = flying instanceof DragonAirCombatSettingsProvider settings
                ? settings.getAiAirCombatSettings().takeoffAnimationTicks() : 20;
        DragonAirCombatHelper.startOrResumeFlight(dragon, takeoffTicks);
        if (!dragon.isAerial()) return false;
        groundEscape = escape;
        climbingOut = true;
        touchdown = escape.touchdown();
        flightDestination = request.target();
        flightStarted = now;
        landing = false;
        dragon.combatManager.recordAiDecision("move-travel", "ground-escape:climb");
        return true;
    }

    private boolean continueFlight(DragonGroundRequest request, long now) {
        if (!dragon.isAerial() && dragon.onGround()) {
            boolean escaped = groundEscape != null
                    && DragonGroundRequest.Arrival.near(dragon).reached(dragon.position(), touchdown);
            if (escaped) movement.clearGroundPathFailureHistory();
            clear();
            if (escaped && request.route() == DragonGroundRequest.Route.COMPLETE) return true;
            return request(request);
        }
        if (now - flightStarted > 600
                || dragon instanceof RideableFlyingDragon flying && flying.isFlightControllerFailed()) {
            if (groundEscape != null) groundEscapeRetryAt = now + GROUND_ESCAPE_RETRY_TICKS;
            else flightRetryAt = now + 100;
            clear();
            return false;
        }
        if (groundEscape == null && !landing && flightDestination.distanceToSqr(request.target()) > 256.0D) {
            Vec3 replacement = DragonLandingSites.findDryTravelSite(dragon, request.target());
            if (replacement != null) {
                touchdown = replacement;
                flightDestination = request.target();
            }
        }
        double speed = Math.max(1.0D, ((RideableFlyingDragon) dragon).getFlightSpeed());
        if (climbingOut) {
            if (dragon.getY() < groundEscape.climb().y - 0.5D) {
                return movement.requestFlight(DragonFlightRequest.maneuver(
                        groundEscape.climb(), speed, 0.5D, DragonFlightRequest.Arrival.BRAKE));
            }
            climbingOut = false;
        }
        double approachRadius = Math.max(6.0D, dragon.getBbWidth() * 1.5D);
        if (!dragon.isTakeoff() && touchdown.subtract(dragon.position()).multiply(1, 0, 1).lengthSqr()
                <= approachRadius * approachRadius) {
            landing = movement.requestGroundTransition(touchdown, speed);
            if (landing) return true;
        }
        if (landing && movement.hasActiveLandingTransition()) return true;
        landing = false;
        Vec3 approach = touchdown.add(0, Math.max(8.0D, dragon.getBbHeight() + 4.0D), 0);
        return movement.requestFlight(DragonFlightRequest.cruise(approach, speed));
    }

    boolean tickSurface() {
        if (!surface) return true;
        if (dragon.isMovementInputRestricted() || dragon.isAerial() || dragon.isVehicle() || dragon.isPassenger()) {
            clear();
            return true;
        }
        long now = dragon.level().getGameTime();
        if (progressPosition == null || dragon.position().distanceToSqr(progressPosition) >= 1.0D) {
            progressPosition = dragon.position();
            progressAt = now;
        } else if (dragon.isInWaterOrBubble() && now - progressAt >= 100) {
            clear();
            surfaceRetryAt = now + 200;
            return false;
        }
        if (!dragon.isInWaterOrBubble()) return true;
        if (navigation == null) return true;
        double desiredY = navigation.surfaceTravelY(dragon.position());
        Vec3 velocity = dragon.getDeltaMovement();
        Vec3 target = navigation.surfaceTravelTarget();
        if (target != null && movement.isFollowingGroundPath()) {
            Vec3 direction = target.subtract(dragon.position()).multiply(1, 0, 1);
            double speed = Mth.clamp(dragon.getGroundSpeed(dragon.isRunning())
                    * dragon.getGroundForwardInput() * 0.75D, 0.0D, 0.35D);
            Vec3 desired = direction.lengthSqr() < 0.01D ? Vec3.ZERO : direction.normalize().scale(speed);
            velocity = new Vec3(velocity.x + (desired.x - velocity.x) * 0.4D,
                    velocity.y, velocity.z + (desired.z - velocity.z) * 0.4D);
        }
        double lift = Double.isFinite(desiredY)
                ? Mth.clamp((desiredY - dragon.getY()) * 0.18D + 0.035D, -0.04D, 0.16D) : velocity.y;
        dragon.setDeltaMovement(velocity.x, Math.max(velocity.y, lift), velocity.z);
        if (dragon.horizontalCollision) dragon.getJumpControl().jump();
        return true;
    }

    boolean surfaceActive() {
        return surface;
    }

    boolean canArrive() {
        return !surface || !dryArrival || !dragon.isInWaterOrBubble();
    }

    boolean flightActive() {
        return touchdown != null;
    }

    boolean crossing() {
        return touchdown != null || surface && dragon.isInWaterOrBubble();
    }

    void clear() {
        releaseNavigation();
        surface = false;
        touchdown = null;
        flightDestination = null;
        groundEscape = null;
        climbingOut = false;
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

    private boolean crossesWater(Vec3 target) {
        Vec3 offset = target.subtract(dragon.position()).multiply(1, 0, 1);
        double distance = Math.min(16.0D, offset.length());
        if (distance < 1.0D) return dragon.isInWaterOrBubble();
        Vec3 direction = offset.normalize();
        for (double step = 1.0D; step <= distance; step += 2.0D) {
            BlockPos column = BlockPos.containing(dragon.position().add(direction.scale(step)));
            for (int depth = 0; depth <= 2; depth++) {
                BlockPos sample = column.below(depth);
                if (!dragon.level().hasChunkAt(sample)) return false;
                if (dragon.level().getFluidState(sample).is(FluidTags.WATER)) return true;
                if (!dragon.level().getBlockState(sample).getCollisionShape(dragon.level(), sample).isEmpty()) break;
            }
        }
        return false;
    }

    private boolean waterAt(Vec3 position) {
        BlockPos pos = BlockPos.containing(position);
        return dragon.level().hasChunkAt(pos) && dragon.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
