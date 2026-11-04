package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.ai.navigation.GenericSwimSteeringController;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;

public class AsyncSwimController {
    private static final int PATH_RECALC_COOLDOWN_TICKS = 20;
    private static final int PATH_CAPACITY_RETRY_TICKS = 8;
    private static final int STUCK_CHECK_INTERVAL_TICKS = 10;
    private static final int STUCK_THRESHOLD_TICKS = 30;
    private static final double STUCK_MOVEMENT_THRESHOLD_SQR = 0.18D * 0.18D;
    private static final int MAX_PATH_RETRIES = 4;
    private static final int REJECTED_TARGET_COOLDOWN_TICKS = 100;
    private static final double REJECTED_TARGET_DISTANCE_SQR = 4.0D * 4.0D;
    private static final double RETRY_TARGET_DISTANCE_SQR = 8.0D * 8.0D;
    private static final double RETRY_PROGRESS_DISTANCE_SQR = 8.0D * 8.0D;
    private static final int PATH_PROGRESS_SEARCH_NODES = 6;
    private static final double COLLISION_SAMPLE_STEP = 0.5D;

    private final Mob host;
    private final GenericSwimSteeringController steering;
    private final List<Vec3> pathNodes = new ArrayList<>();
    private Vec3 target;
    private Vec3 pathTarget;
    private double speed;
    private float turnSpeed = 8.0F;
    private boolean liveTracking;
    private double liveArrivalDistance = 1.5D;
    private int currentPathIndex;
    private int recalcCooldown;
    private boolean calculating;
    private long pathRequestGeneration;
    private @Nullable Future<?> activePathRequest;
    private @Nullable Vec3 requestedPathTarget;
    private Vec3 lastStuckCheckPosition;
    private int stuckCheckTimer;
    private int stuckTicks;
    private int pathRetries;
    private Vec3 retryTarget;
    private Vec3 retryProgressOrigin;
    private int rejectedTargetCooldown;
    private Vec3 rejectedTarget;
    private int failedSearches;
    private final DragonPathSearchRetry searchRetry = new DragonPathSearchRetry();
    private String lastSearch = "none";
    private boolean completeRoute;
    private boolean arrivalRecorded;

    public AsyncSwimController(Mob host, GenericSwimSteeringController steering) {
        this.host = host;
        this.steering = steering;
        this.lastStuckCheckPosition = host.position();
        this.retryProgressOrigin = host.position();
    }

    public boolean trackTarget(Vec3 target, double speed, float turnSpeed) {
        if (isRejectedTarget(target)) {
            return false;
        }
        prepareRetryBudget(target);
        this.liveTracking = false;
        this.target = target;
        this.speed = speed;
        this.turnSpeed = turnSpeed;
        if (shouldRepath(target)) {
            requestPath(target);
        }
        return true;
    }

    public boolean trackMovingTarget(Vec3 target, double speed, float turnSpeed, double arrivalDistance) {
        if (target == null) {
            return false;
        }
        this.liveTracking = true;
        this.target = target;
        this.speed = speed;
        this.turnSpeed = turnSpeed;
        this.liveArrivalDistance = Math.max(0.5D, arrivalDistance);
        this.pathNodes.clear();
        this.pathTarget = null;
        this.currentPathIndex = 0;
        this.pathRequestGeneration++;
        cancelActivePathRequest();
        return true;
    }

    public void serverTick() {
        tickRejectedTargetCooldown();
        if (target == null) {
            steering.slow(0.86D);
            return;
        }
        resetRetryBudgetAfterProgress();
        if (liveTracking) {
            tickLiveTracking();
            return;
        }

        if (recalcCooldown > 0) {
            recalcCooldown--;
        }

        Vec3 waypoint = getCurrentLookAhead();
        if (waypoint == null) {
            if (hasReachedPathEnd()) {
                recordArrival();
                resetRetryBudget(target);
                steering.slow(0.90D);
                return;
            }
            if (!calculating && recalcCooldown <= 0) {
                requestPath(target);
            }
            steering.slow(0.90D);
            return;
        }

        tickStuckDetector(waypoint);
        if (host.position().distanceToSqr(waypoint) < arrivalDistanceSqr()) {
            currentPathIndex++;
            waypoint = getCurrentLookAhead();
            if (waypoint == null) {
                if (hasReachedPathEnd()) {
                    recordArrival();
                    resetRetryBudget(target);
                } else if (!calculating && recalcCooldown <= 0) {
                    requestPath(target);
                }
                steering.slow(0.90D);
                return;
            }
        }

        steering.moveToward(waypoint, speed, turnSpeed);
    }

    public void stop() {
        this.searchRetry.reset();
        this.completeRoute = false;
        this.target = null;
        this.failedSearches = 0;
        this.liveTracking = false;
        this.pathNodes.clear();
        this.pathTarget = null;
        this.currentPathIndex = 0;
        this.pathRequestGeneration++;
        cancelActivePathRequest();
        resetStuckDetector();
        this.steering.slow(0.8D);
        this.steering.resetFromMob();
    }

    public void pause() {
        this.steering.slow(0.8D);
    }

    public void clear() {
        this.searchRetry.reset();
        this.completeRoute = false;
        this.target = null;
        this.liveTracking = false;
        this.pathNodes.clear();
        this.pathTarget = null;
        this.currentPathIndex = 0;
        this.pathRequestGeneration++;
        cancelActivePathRequest();
        this.recalcCooldown = 0;
        this.pathRetries = 0;
        this.retryTarget = null;
        this.retryProgressOrigin = this.host.position();
        this.rejectedTargetCooldown = 0;
        this.rejectedTarget = null;
        this.failedSearches = 0;
        resetStuckDetector();
        this.steering.clear();
    }

    public boolean isMoving() {
        return steering.isMoving();
    }

    public int failedSearches() {
        return failedSearches;
    }

    public boolean hasRouteOrSearch() {
        return calculating || !pathNodes.isEmpty() && currentPathIndex < pathNodes.size();
    }

    public boolean hasReachedPathEnd() {
        return completeRoute && !calculating && !pathNodes.isEmpty() && currentPathIndex >= pathNodes.size();
    }

    public boolean isNearPathEnd(double distance) {
        Vec3 endpoint = getPathEndpoint();
        return completeRoute && endpoint != null && host.position().distanceToSqr(endpoint) <= distance * distance;
    }

    @Nullable
    public Vec3 getPathEndpoint() {
        return pathNodes.isEmpty() ? null : pathNodes.get(pathNodes.size() - 1);
    }

    public DebugSnapshot getDebugSnapshot() {
        return new DebugSnapshot(
                target,
                getPathEndpoint(),
                List.copyOf(pathNodes),
                currentPathIndex,
                pathNodes.size(),
                calculating,
                steering.isMoving(),
                liveTracking,
                recalcCooldown,
                stuckTicks,
                pathRetries,
                rejectedTarget,
                rejectedTargetCooldown
        );
    }

    private boolean shouldRepath(Vec3 newTarget) {
        if (calculating) {
            return requestedPathTarget == null || requestedPathTarget.distanceToSqr(newTarget) > 9.0D;
        }
        if (recalcCooldown > 0) {
            return false;
        }
        if (pathNodes.isEmpty() || !completeRoute && currentPathIndex >= pathNodes.size()) {
            return true;
        }
        return pathTarget == null || pathTarget.distanceToSqr(newTarget) > 9.0D;
    }

    private void tickLiveTracking() {
        double distSq = host.position().distanceToSqr(target);
        double arrivalSq = liveArrivalDistance * liveArrivalDistance;
        if (distSq <= arrivalSq) {
            steering.slow(0.82D);
            return;
        }

        double distance = Math.sqrt(distSq);
        double easingRange = Math.max(2.0D, liveArrivalDistance * 2.5D);
        double easedSpeed = speed * Math.min(1.0D, Math.max(0.25D, (distance - liveArrivalDistance) / easingRange));
        steering.moveToward(target, easedSpeed, turnSpeed);
    }

    private void requestPath(Vec3 requestedTarget) {
        cancelActivePathRequest();
        this.calculating = true;
        this.recalcCooldown = PATH_RECALC_COOLDOWN_TICKS;
        this.requestedPathTarget = requestedTarget;
        long requestGeneration = ++this.pathRequestGeneration;
        Future<?> request = AsyncDragonPathfinder.calculateSwimPathAsync(this.host, requestedTarget,
                AsyncDragonPathfinder.<List<Vec3>>withOutcome(result -> {
                    if (requestGeneration != this.pathRequestGeneration) return;
                    this.activePathRequest = null;
                    this.requestedPathTarget = null;
                    this.calculating = false;
                    this.lastSearch = result.describe();
                    DragonPathDiagnostics.record(this.host, "swim", result);
                    if (result.outcome() == DragonPathOutcome.REJECTED) {
                        this.recalcCooldown = Math.min(this.recalcCooldown, PATH_CAPACITY_RETRY_TICKS);
                        return;
                    }
                    List<Vec3> path = result.path();
                    boolean useful = path != null && !path.isEmpty()
                            && (result.outcome() == DragonPathOutcome.REACHED
                                || path.get(path.size() - 1).distanceTo(requestedTarget) + 1.0D
                                    < this.host.position().distanceTo(requestedTarget));
                    if (useful) {
                        this.pathNodes.clear();
                        this.currentPathIndex = 0;
                        this.pathNodes.addAll(path);
                        this.pathTarget = requestedTarget;
                        this.completeRoute = result.outcome() == DragonPathOutcome.REACHED;
                        this.arrivalRecorded = false;
                        this.failedSearches = 0;
                        this.searchRetry.reset();
                        resetStuckDetector();
                    } else if (this.currentPathIndex < this.pathNodes.size()) {
                        return;
                    } else if (this.searchRetry.defer(result.outcome(), requestedTarget)) {
                        this.recalcCooldown = Math.min(this.recalcCooldown, PATH_CAPACITY_RETRY_TICKS);
                    } else {
                        this.pathNodes.clear();
                        this.pathTarget = null;
                        this.currentPathIndex = 0;
                        this.failedSearches++;
                        DragonPathDiagnostics.event(this.host, "move-swim", "route-failed:" + result.outcome().id());
                        recordPathFailure(requestedTarget);
                    }
                }));
        this.activePathRequest = this.calculating && requestGeneration == this.pathRequestGeneration ? request : null;
    }

    public String getLastSearch() {
        return this.lastSearch;
    }

    private void recordArrival() {
        if (!this.arrivalRecorded) {
            this.arrivalRecorded = true;
            this.searchRetry.reset();
            DragonPathDiagnostics.event(this.host, "move-swim", "arrived");
        }
    }

    private void cancelActivePathRequest() {
        if (this.activePathRequest != null) {
            this.activePathRequest.cancel(true);
            this.activePathRequest = null;
        }
        this.requestedPathTarget = null;
        this.calculating = false;
    }

    private Vec3 getCurrentLookAhead() {
        if (pathNodes.isEmpty() || currentPathIndex >= pathNodes.size()) {
            return null;
        }

        Vec3 position = steeringOrigin();
        recoverPathProgress(position);
        if (currentPathIndex >= pathNodes.size()) {
            return null;
        }

        double reachedDistanceSqr = nodeReachedDistanceSqr();
        while (currentPathIndex + 1 < pathNodes.size()
                && position.distanceToSqr(pathNodes.get(currentPathIndex)) <= reachedDistanceSqr) {
            currentPathIndex++;
        }

        int lookAheadIndex = currentPathIndex;
        double lookAheadDistanceSqr = lookAheadDistanceSqr();
        for (int candidate = currentPathIndex + 1; candidate < pathNodes.size(); candidate++) {
            Vec3 candidateNode = pathNodes.get(candidate);
            if (position.distanceToSqr(candidateNode) > lookAheadDistanceSqr
                    || !isSegmentClear(position, candidateNode)) {
                break;
            }
            lookAheadIndex = candidate;
        }
        currentPathIndex = lookAheadIndex;
        return pathNodes.get(currentPathIndex);
    }

    private double arrivalDistanceSqr() {
        double arrival = Math.max(1.25D, Math.min(2.5D, host.getBbWidth() * 0.55D));
        return arrival * arrival;
    }

    private double nodeReachedDistanceSqr() {
        double distance = Math.max(1.5D, Math.min(3.5D, host.getBbWidth() * 0.7D));
        return distance * distance;
    }

    private double lookAheadDistanceSqr() {
        double distance = Math.max(3.0D, Math.min(7.0D, host.getBbWidth() * 1.5D));
        return distance * distance;
    }

    private Vec3 steeringOrigin() {
        return host.position().add(0.0D, host.getBbHeight() * 0.18D, 0.0D);
    }

    private void recoverPathProgress(Vec3 position) {
        if (pathNodes.size() < 2 || currentPathIndex >= pathNodes.size() - 1) {
            return;
        }

        int searchStart = Math.max(0, currentPathIndex - 1);
        int searchEnd = Math.min(pathNodes.size() - 2, currentPathIndex + PATH_PROGRESS_SEARCH_NODES);
        int bestSegment = -1;
        double bestDistanceSqr = Double.MAX_VALUE;
        for (int segment = searchStart; segment <= searchEnd; segment++) {
            Vec3 closest = closestPointOnSegment(
                    position,
                    pathNodes.get(segment),
                    pathNodes.get(segment + 1)
            );
            double distanceSqr = position.distanceToSqr(closest);
            if (distanceSqr < bestDistanceSqr) {
                bestDistanceSqr = distanceSqr;
                bestSegment = segment;
            }
        }

        int recoveredIndex = bestSegment + 1;
        if (recoveredIndex > currentPathIndex
                && isSegmentClear(position, pathNodes.get(recoveredIndex))) {
            currentPathIndex = recoveredIndex;
        }
    }

    private boolean isSegmentClear(Vec3 start, Vec3 end) {
        Vec3 offset = end.subtract(start);
        double distance = offset.length();
        if (distance < 1.0E-4D) {
            return true;
        }

        Vec3 boxOffset = start.subtract(this.host.position());
        int sweeps = Math.max(1, (int) Math.ceil(distance / 4.0D));
        Vec3 cursor = Vec3.ZERO;
        for (int sweep = 1; sweep <= sweeps; sweep++) {
            Vec3 endOffset = sweep == sweeps ? offset : offset.scale((double) sweep / sweeps);
            if (!VoxelAabbSweeper.isClear(
                    this.host.level(),
                    this.host,
                    this.host.getBoundingBox().move(boxOffset).move(cursor),
                    endOffset.subtract(cursor)
            )) {
                return false;
            }
            cursor = endOffset;
        }

        int samples = Math.max(1, (int)Math.ceil(distance / COLLISION_SAMPLE_STEP));
        for (int sampleIndex = 1; sampleIndex <= samples; sampleIndex++) {
            Vec3 sample = start.add(offset.scale((double)sampleIndex / samples));
            if (!host.level().getFluidState(BlockPos.containing(sample)).is(FluidTags.WATER)) {
                return false;
            }
        }
        return true;
    }

    private static Vec3 closestPointOnSegment(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 segment = end.subtract(start);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-8D) {
            return start;
        }
        double progress = point.subtract(start).dot(segment) / lengthSqr;
        return start.add(segment.scale(Math.max(0.0D, Math.min(1.0D, progress))));
    }

    private void tickStuckDetector(Vec3 waypoint) {
        if (++stuckCheckTimer < STUCK_CHECK_INTERVAL_TICKS) {
            return;
        }
        stuckCheckTimer = 0;
        double movedSq = host.position().distanceToSqr(lastStuckCheckPosition);
        if (movedSq < STUCK_MOVEMENT_THRESHOLD_SQR) {
            stuckTicks += STUCK_CHECK_INTERVAL_TICKS;
        } else {
            stuckTicks = 0;
            lastStuckCheckPosition = host.position();
        }

        if (stuckTicks < STUCK_THRESHOLD_TICKS) {
            return;
        }

        stuckTicks = 0;
        pathNodes.clear();
        pathTarget = null;
        currentPathIndex = 0;
        if (recordPathFailure(target)) {
            return;
        }
        if (!calculating && target != null) {
            recalcCooldown = 0;
            requestPath(target);
        }
    }

    private void resetStuckDetector() {
        this.stuckCheckTimer = 0;
        this.stuckTicks = 0;
        this.lastStuckCheckPosition = this.host.position();
    }

    private void prepareRetryBudget(Vec3 candidate) {
        if (this.retryTarget != null
                && this.retryTarget.distanceToSqr(candidate) <= RETRY_TARGET_DISTANCE_SQR) {
            return;
        }
        resetRetryBudget(candidate);
    }

    private void resetRetryBudget(@Nullable Vec3 currentTarget) {
        this.pathRetries = 0;
        this.retryTarget = currentTarget;
        this.retryProgressOrigin = this.host.position();
    }

    private void resetRetryBudgetAfterProgress() {
        if (this.retryProgressOrigin == null
                || this.host.position().distanceToSqr(this.retryProgressOrigin) < RETRY_PROGRESS_DISTANCE_SQR) {
            return;
        }
        resetRetryBudget(this.target);
    }

    private boolean recordPathFailure(@Nullable Vec3 failedTarget) {
        if (failedTarget == null) {
            return false;
        }
        prepareRetryBudget(failedTarget);
        this.pathRetries++;
        if (this.pathRetries <= MAX_PATH_RETRIES) {
            return false;
        }
        rejectCurrentTarget(failedTarget);
        return true;
    }

    private boolean isRejectedTarget(Vec3 candidate) {
        return candidate != null
                && rejectedTarget != null
                && rejectedTargetCooldown > 0
                && rejectedTarget.distanceToSqr(candidate) <= REJECTED_TARGET_DISTANCE_SQR;
    }

    private void tickRejectedTargetCooldown() {
        if (rejectedTargetCooldown > 0) {
            rejectedTargetCooldown--;
            if (rejectedTargetCooldown == 0) {
                rejectedTarget = null;
            }
        }
    }

    private void rejectCurrentTarget(Vec3 rejected) {
        DragonPathDiagnostics.event(this.host, "move-swim", "target-rejected");
        this.rejectedTarget = rejected;
        this.rejectedTargetCooldown = REJECTED_TARGET_COOLDOWN_TICKS;
        this.target = null;
        this.pathRetries = 0;
        this.retryTarget = null;
        this.retryProgressOrigin = this.host.position();
        this.pathNodes.clear();
        this.pathTarget = null;
        this.currentPathIndex = 0;
        this.calculating = false;
        this.steering.slow(0.6D);
    }

    public record DebugSnapshot(@Nullable Vec3 target,
                                @Nullable Vec3 endpoint,
                                List<Vec3> pathNodes,
                                int pathIndex,
                                int pathSize,
                                boolean calculating,
                                boolean moving,
                                boolean liveTracking,
                                int recalcCooldown,
                                int stuckTicks,
                                int retries,
                                @Nullable Vec3 rejectedTarget,
                                int rejectedCooldown) {
    }
}
