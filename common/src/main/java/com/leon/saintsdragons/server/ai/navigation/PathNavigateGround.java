package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import com.leon.saintsdragons.server.ai.pathfinding.DragonWalkNodeEvaluator;
import com.leon.saintsdragons.server.ai.navigation.async.VoxelAabbSweeper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.dragons.util.DragonDestructionManager;
import com.leon.saintsdragons.server.entity.interfaces.DragonMovementCapable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Predicate;
import javax.annotation.Nonnull;

public class PathNavigateGround extends GroundPathNavigation {
    private static final double MAX_SHORTCUT_DISTANCE = 10.0D;
    private static final double MAX_GROUNDED_ASCENDING_WAYPOINT_OFFSET = 0.5D;
    private static final double MAX_DESCENDING_WAYPOINT_OFFSET = 1.5D;
    private static final double MIN_BLOCKED_ASCENT_RISE = 0.25D;
    private static final double MAX_BLOCKED_ASCENT_RISE = 1.5D;
    private static final int BLOCKED_ASCENT_STALL_TICKS = 4;
    private static final int BLOCKED_ASCENT_JUMP_COOLDOWN_TICKS = 10;
    private static final int MAX_BLOCKED_ASCENT_JUMPS_PER_NODE = 2;
    private static final int MAX_DIVE_DROP = 10;
    private static final int MAX_SURFACE_RISE = 64;
    private boolean waterEntryAllowed;
    private boolean surfaceTravelAllowed;
    private boolean dryTravelArrival;
    private float finalWaypointTolerance = Float.NaN;
    private @Nullable Path debugTrackedPath;
    private int debugTrackedNodeIndex = -1;
    private int debugNodeStallTicks;
    private int debugSkippedFollowTicks;
    private boolean debugPathActive;
    private boolean debugCanUpdatePath = true;
    private int blockedAscentNodeIndex = -1;
    private int blockedAscentJumpAttempts;
    private int blockedAscentJumpCooldown;
    private int debugBlockedAscentJumpCount;
    private int debugLastBlockedAscentNode = -1;
    private final GroundRouteWatch routeWatch = new GroundRouteWatch();
    private @Nullable String lostRoute;

    public PathNavigateGround(Mob mob, Level world) {
        super(mob, world);
    }

    public void setWaterEntryAllowed(boolean allowed) {
        if (waterEntryAllowed == allowed) {
            return;
        }
        waterEntryAllowed = allowed;
        setCanFloat(allowed);
    }

    public boolean isWaterEntryAllowed() {
        return waterEntryAllowed;
    }

    public void setSurfaceTravelAllowed(boolean allowed) {
        surfaceTravelAllowed = allowed;
    }

    public boolean isSurfaceTravelAllowed() {
        return surfaceTravelAllowed;
    }

    public double surfaceWaterCost() {
        return mob instanceof RideableDragonBase dragon ? DragonTraversalProfile.of(dragon).waterCost : 0.0D;
    }

    public int waterDropLimit(int dryDrop) {
        return surfaceTravelAllowed && !dryTravelArrival && mob instanceof RideableDragonBase dragon
                && DragonTraversalProfile.of(dragon).aquatic ? Math.max(dryDrop, MAX_DIVE_DROP) : dryDrop;
    }

    public void setDryTravelArrival(boolean required) {
        dryTravelArrival = required;
    }

    public boolean isDryTravelArrival() {
        return dryTravelArrival;
    }

    @Override
    protected boolean canUpdatePath() {
        return super.canUpdatePath() || surfaceTravelAllowed && this.mob.isInWaterOrBubble()
                || this.mob instanceof DragonMovementCapable dragon
                && this.mob.getDeltaMovement().y <= 0.0D && dragon.isGroundedForAi();
    }

    @Nullable
    Vec3 surfaceTravelTarget() {
        return surfaceTravelAllowed && this.path != null && !this.path.isDone()
                ? getNextGroundedPathPosition(this.path) : null;
    }

    double surfaceTravelY(Vec3 position) {
        if (!surfaceTravelAllowed) return Double.NaN;
        BlockPos origin = BlockPos.containing(position);
        for (int offset = 1; offset >= -1; offset--) {
            BlockPos water = origin.above(offset);
            if (!this.level.hasChunkAt(water)) return Double.NaN;
            if (!this.level.getFluidState(water).is(FluidTags.WATER)) continue;
            for (int rise = 0; rise < MAX_SURFACE_RISE; rise++) {
                BlockPos above = water.above();
                if (!this.level.hasChunkAt(above)) return Double.NaN;
                if (!this.level.getFluidState(above).is(FluidTags.WATER)) {
                    return water.getY() + this.level.getFluidState(water).getHeight(this.level, water) - 0.3D;
                }
                water = above;
            }
            return Double.NaN;
        }
        return Double.NaN;
    }

    public void setFinalWaypointTolerance(double tolerance) {
        finalWaypointTolerance = (float) Math.max(0.05D, tolerance);
    }

    public void clearFinalWaypointTolerance() {
        finalWaypointTolerance = Float.NaN;
    }

    @Override
    public void tick() {
        if (blockedAscentJumpCooldown > 0) {
            blockedAscentJumpCooldown--;
        }

        if (DragonPathSearchDebug.isActive(mob.getUUID())) {
            debugCanUpdatePath = canUpdatePath();
            if (path != null && !path.isDone()) {
                debugSkippedFollowTicks = debugCanUpdatePath ? 0 : path == debugTrackedPath ? debugSkippedFollowTicks + 1 : 1;
            }
        } else {
            debugSkippedFollowTicks = 0;
        }

        super.tick();

        Path activePath = this.path;
        debugPathActive = activePath != null && !activePath.isDone();
        if (debugPathActive) {
            int nodeIndex = activePath.getNextNodeIndex();
            boolean newPath = activePath != debugTrackedPath;
            if (newPath || nodeIndex != debugTrackedNodeIndex) {
                if (newPath) {
                    debugBlockedAscentJumpCount = 0;
                    debugLastBlockedAscentNode = -1;
                }
                debugTrackedPath = activePath;
                debugTrackedNodeIndex = nodeIndex;
                debugNodeStallTicks = 0;
                blockedAscentNodeIndex = nodeIndex;
                blockedAscentJumpAttempts = 0;
                blockedAscentJumpCooldown = 0;
                routeWatch.restart();
            } else {
                debugNodeStallTicks++;
            }

            tryAssistBlockedAscent(activePath, nodeIndex);
            watchRoute(activePath, nodeIndex);
        }
    }

    public DebugSnapshot getDebugSnapshot() {
        MoveControl moveControl = mob.getMoveControl();
        boolean moving = moveControl != null && moveControl.hasWanted();
        return new DebugSnapshot(
                debugPathActive,
                debugCanUpdatePath,
                debugSkippedFollowTicks,
                debugNodeStallTicks,
                moving,
                moving ? new Vec3(moveControl.getWantedX(), moveControl.getWantedY(), moveControl.getWantedZ()) : null,
                moving ? moveControl.getSpeedModifier() : 0.0D,
                finalWaypointTolerance,
                debugBlockedAscentJumpCount,
                debugLastBlockedAscentNode,
                blockedAscentJumpCooldown,
                routeWatch.stallTicks(),
                routeWatch.belowTicks(),
                lostRoute
        );
    }

    @Nullable
    public String lostRoute() {
        return lostRoute;
    }

    private void watchRoute(Path path, int nodeIndex) {
        String loss = routeWatch.observe(this.mob.position(), path.getEntityPosAtNode(this.mob, nodeIndex),
                this.mob.maxUpStep(), isRouteWatchPaused());
        if (loss == null) {
            return;
        }
        routeWatch.restart();
        lostRoute = loss;
        debugPathActive = false;
        this.stop();
    }

    private boolean isRouteWatchPaused() {
        return this.mob.isInWaterOrBubble()
                || this.mob.isPassenger()
                || this.mob instanceof DragonEntity dragon && dragon.isMovementInputRestricted();
    }

    private void tryAssistBlockedAscent(Path path, int nodeIndex) {
        if (nodeIndex != blockedAscentNodeIndex
                || debugNodeStallTicks < BLOCKED_ASCENT_STALL_TICKS
                || blockedAscentJumpCooldown > 0
                || blockedAscentJumpAttempts >= MAX_BLOCKED_ASCENT_JUMPS_PER_NODE
                || !this.mob.onGround()
                || !this.mob.horizontalCollision
                || this.mob.isInWaterOrBubble()) {
            return;
        }

        Vec3 waypoint = this.getNextGroundedPathPosition(path);
        double rise = waypoint.y - this.mob.getY();
        double dx = waypoint.x - this.mob.getX();
        double dz = waypoint.z - this.mob.getZ();
        double maximumHorizontalDistance = Math.max(1.0D, this.mob.getBbWidth());
        if (rise <= MIN_BLOCKED_ASCENT_RISE
                || rise > MAX_BLOCKED_ASCENT_RISE
                || dx * dx + dz * dz > maximumHorizontalDistance * maximumHorizontalDistance) {
            return;
        }

        this.mob.getJumpControl().jump();
        blockedAscentJumpAttempts++;
        blockedAscentJumpCooldown = BLOCKED_ASCENT_JUMP_COOLDOWN_TICKS;
        debugBlockedAscentJumpCount++;
        debugLastBlockedAscentNode = nodeIndex;
    }

    @Override
    public boolean moveTo(Path path, double speedModifier) {
        clearFinalWaypointTolerance();
        lostRoute = null;
        return super.moveTo(path, speedModifier);
    }

    @Override
    public void stop() {
        clearFinalWaypointTolerance();
        timeoutCachedNode = Vec3i.ZERO;
        timeoutTimer = 0L;
        super.stop();
    }

    @Override
    protected void doStuckDetection(Vec3 position) {
        if (this.path != null && !this.path.isDone() && !this.path.getNextNodePos().equals(timeoutCachedNode)) {
            timeoutTimer = 0L;
        }
        super.doStuckDetection(position);
    }

    @Override
    protected @NotNull PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new DragonWalkNodeEvaluator(() ->
                this.mob instanceof DragonEntity dragon
                        && this.level instanceof ServerLevel serverLevel
                        && DragonDestructionManager.canApplyPassiveTreeDestruction(serverLevel, dragon));
        this.nodeEvaluator.setCanPassDoors(true);
        return new PathFinderGround(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected void followThePath() {
        Path path = Objects.requireNonNull(this.path);
        Vec3 entityPos = this.getTempMobPos();
        Vec3 actualEntityPos = this.mob.position();
        int pathLength = path.getNodeCount();

        // Use the current path-node plane instead of the mob's rounded Y. Thin
        // supports place the mob below the raw node plane without creating a climb.
        int currentNodeY = path.getNode(path.getNextNodeIndex()).y;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (path.getNode(i).y != currentNodeY) {
                pathLength = i;
                break;
            }
        }

        float waypointTolerance = this.mob.getBbWidth() > 0.75F
                ? this.mob.getBbWidth() * 0.5F
                : 0.75F - this.mob.getBbWidth() * 0.5F;
        if (path.getNextNodeIndex() == path.getNodeCount() - 1
                && Float.isFinite(finalWaypointTolerance)) {
            waypointTolerance = Math.min(waypointTolerance, finalWaypointTolerance);
        }

        if (this.tryShortcut(path, actualEntityPos, pathLength) && this.isAt(path, waypointTolerance)) {
            path.setNextNodeIndex(path.getNextNodeIndex() + 1);
        }
        this.doStuckDetection(entityPos);
    }

    private boolean isAt(Path path, float threshold) {
        Vec3 node = path.getEntityPosAtNode(this.mob, path.getNextNodeIndex());
        if (Mth.abs((float) (this.mob.getX() - node.x)) >= threshold
                || Mth.abs((float) (this.mob.getZ() - node.z)) >= threshold) {
            return false;
        }
        Vec3 pathPos = groundedPosition(node);
        final double verticalOffset = this.mob.getY() - pathPos.y;
        final boolean reachedAscendingElevation = verticalOffset >= 0.0D
                || this.mob.onGround()
                && verticalOffset >= -MAX_GROUNDED_ASCENDING_WAYPOINT_OFFSET
                || surfaceTravelAllowed && this.mob.isInWaterOrBubble()
                && Double.isFinite(surfaceTravelY(pathPos)) && verticalOffset >= -0.5D;
        return reachedAscendingElevation && verticalOffset <= MAX_DESCENDING_WAYPOINT_OFFSET;
    }

    private boolean tryShortcut(Path path, Vec3 entityPos, int pathLength) {
        for (int i = pathLength; --i > path.getNextNodeIndex(); ) {
            Vec3 node = path.getEntityPosAtNode(this.mob, i);
            double dx = node.x - entityPos.x;
            double dz = node.z - entityPos.z;
            if (dx * dx + dz * dz > MAX_SHORTCUT_DISTANCE * MAX_SHORTCUT_DISTANCE) {
                continue;
            }
            Vec3 vec = new Vec3(dx, this.getGroundY(node) - entityPos.y, dz);
            if (vec.lengthSqr() > MAX_SHORTCUT_DISTANCE * MAX_SHORTCUT_DISTANCE) {
                continue;
            }
            if (hasClearGroundPath(vec, true)) {
                path.setNextNodeIndex(i);
                return false; // Found a shortcut
            }
        }
        return true; // No shortcut found, continue normally
    }

    boolean canCurveToward(Vec3 movement) {
        // Only a planned route may overhang a drop. Keep the whole turning arc on safe ground.
        return hasClearGroundPath(movement, false);
    }

    private boolean hasClearGroundPath(Vec3 movement, boolean allowOverhang) {
        return GroundPathGeometry.canShortcut(this.mob.getBoundingBox(), movement,
                (body, delta) -> VoxelAabbSweeper.isClear(this.level, this.mob, body, delta),
                new ShortcutSupport(allowOverhang));
    }

    private Vec3 getNextGroundedPathPosition(Path path) {
        return groundedPosition(path.getEntityPosAtNode(this.mob, path.getNextNodeIndex()));
    }

    private Vec3 groundedPosition(Vec3 pathPos) {
        return new Vec3(pathPos.x, this.getGroundY(pathPos), pathPos.z);
    }

    @Override
    protected double getGroundY(Vec3 pathPos) {
        AABB body = this.mob.getBoundingBox().move(pathPos.subtract(this.mob.position()));
        double support = findSupportHeight(body);
        double surfaceY = surfaceTravelY(pathPos);
        if (Double.isFinite(surfaceY)) return Double.isFinite(support) ? Math.max(support, surfaceY) : surfaceY;
        return Double.isFinite(support) ? support : super.getGroundY(pathPos);
    }

    private Iterable<VoxelShape> supportShapes(AABB body) {
        AABB below = new AABB(body.minX, body.minY - GroundPathGeometry.MAX_SUPPORT_GAP, body.minZ,
                body.maxX, body.minY + GroundPathGeometry.SUPPORT_EPSILON, body.maxZ);
        return this.level.getBlockCollisions(this.mob, below);
    }

    private double findSupportHeight(AABB body) {
        double highestSurfaceY = Double.NEGATIVE_INFINITY;
        for (VoxelShape shape : supportShapes(body)) {
            for (AABB obstacle : shape.toAabbs()) {
                highestSurfaceY = Math.max(highestSurfaceY, GroundPathGeometry.supportHeight(body, obstacle));
            }
        }
        return highestSurfaceY;
    }

    private boolean hasLevelSupport(AABB body) {
        // A shortcut only needs one surface touching the feet. Waypoints need the highest surface.
        for (VoxelShape shape : supportShapes(body)) {
            for (AABB obstacle : shape.toAabbs()) {
                double height = GroundPathGeometry.supportHeight(body, obstacle);
                if (Math.abs(height - body.minY) <= GroundPathGeometry.SUPPORT_EPSILON) {
                    return true;
                }
            }
        }
        return false;
    }

    // One instance per straight sweep. A cell stays inside the footprint for a contiguous
    // run of samples, so only cells outside the previous footprint need classification.
    private final class ShortcutSupport implements Predicate<AABB> {
        private final boolean allowOverhang;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private int previousY = Integer.MIN_VALUE;
        private int previousMinX, previousMaxX, previousMinZ, previousMaxZ;

        private ShortcutSupport(boolean allowOverhang) {
            this.allowOverhang = allowOverhang;
        }

        @Override
        public boolean test(AABB body) {
            if (!hasLevelSupport(body)) return false;

            int y = Mth.floor(body.minY + GroundPathGeometry.SUPPORT_EPSILON);
            int minX = Mth.floor(body.minX);
            int maxX = Mth.floor(body.maxX - GroundPathGeometry.SUPPORT_EPSILON);
            int minZ = Mth.floor(body.minZ);
            int maxZ = Mth.floor(body.maxZ - GroundPathGeometry.SUPPORT_EPSILON);
            for (int x = minX; x <= maxX; x++) {
                boolean knownColumn = y == previousY && x >= previousMinX && x <= previousMaxX;
                for (int z = minZ; z <= maxZ; z++) {
                    if (knownColumn && z >= previousMinZ && z <= previousMaxZ) continue;
                    BlockPathTypes type = WalkNodeEvaluator.getBlockPathTypeStatic(level, cursor.set(x, y, z));
                    if ((!allowOverhang && type == BlockPathTypes.OPEN)
                            || type == BlockPathTypes.LAVA || type == BlockPathTypes.WATER
                            || type == BlockPathTypes.WATER_BORDER || mob.getPathfindingMalus(type) != 0.0F) {
                        return false;
                    }
                }
            }
            previousY = y;
            previousMinX = minX;
            previousMaxX = maxX;
            previousMinZ = minZ;
            previousMaxZ = maxZ;
            return true;
        }
    }

    @Override
    protected boolean hasValidPathType(@Nonnull BlockPathTypes pathType) {
        if (pathType == BlockPathTypes.LAVA) {
            return false; // Dragons avoid lava paths entirely
        }

        if (pathType == BlockPathTypes.WATER) {
            return waterEntryAllowed || this.mob.isInWaterOrBubble();
        }

        return pathType != BlockPathTypes.OPEN;
    }

    public record DebugSnapshot(boolean pathActive,
                                boolean canUpdatePath,
                                int skippedFollowTicks,
                                int nodeStallTicks,
                                boolean moveCommandIssued,
                                @Nullable Vec3 moveTarget,
                                double moveSpeed,
                                float finalWaypointTolerance,
                                int blockedAscentJumpCount,
                                int lastBlockedAscentNode,
                                int blockedAscentJumpCooldown,
                                int routeStallTicks,
                                int belowRouteTicks,
                                @Nullable String lostRoute) {
    }
}
