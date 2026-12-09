package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AsyncFlightPathSearch {
    private static final int MAX_VISITED_NODES = 12000;
    private static final int SEARCH_CAPACITY = 1024;
    private static final int COARSE_VISIT_BUDGET = MAX_VISITED_NODES * 2 / 3;
    private static final int MAX_NODE_SPACING = 3;
    private static final double NODE_SPACING_BODY_FRACTION = 0.4D;
    private static final double MAX_SHORTCUT_DISTANCE = 24.0D;
    private static final double SWEEP_SEGMENT_LENGTH = 4.0D;
    private static final double HEURISTIC_WEIGHT = 1.25D;
    private static final int GOAL_SWEEP_INTERVAL = 16;
    private static final long NO_PARENT = Long.MIN_VALUE;
    private static final byte NODE_CLEAR = 1;
    private static final byte NODE_BLOCKED = 2;
    private static final int[][] NEIGHBOR_OFFSETS = createNeighborOffsets();

    private final CollisionView collisionView;
    private final Vec3 origin;
    private final Vec3 target;
    private final Vec3 requestedTarget;
    private final AABB relativeBounds;
    private final BlockPos startNode;
    private final long startKey;
    private final BlockPos targetNode;
    private final BlockPos requestedTargetNode;
    private final BlockPos minNode;
    private final BlockPos maxNode;
    private final boolean completeRoute;
    private final int coarseSpacing;
    private final BooleanSupplier cancelled;
    private final Long2ByteOpenHashMap nodeClearance = new Long2ByteOpenHashMap();
    private final Long2IntOpenHashMap edgeNodeIds = new Long2IntOpenHashMap();
    private final Long2ByteOpenHashMap clearEdges = new Long2ByteOpenHashMap();
    private byte destinationClearance;

    AsyncFlightPathSearch(ImmutableBlockSnapshot blocks,
                          Predicate<BlockState> ignoredBlocks,
                          Predicate<FluidState> blockingFluids,
                          Predicate<FluidState> nodeBlockingFluids,
                          Vec3 origin,
                          Vec3 target,
                          Vec3 requestedTarget,
                          AABB relativeBounds,
                          BlockPos minNode,
                          BlockPos maxNode,
                          BooleanSupplier cancelled) {
        this(
                new SnapshotCollisionView(blocks, ignoredBlocks, blockingFluids, nodeBlockingFluids),
                origin,
                target,
                requestedTarget,
                relativeBounds,
                minNode,
                maxNode,
                cancelled
        );
    }

    AsyncFlightPathSearch(CollisionView collisionView,
                          Vec3 origin,
                          Vec3 target,
                          AABB relativeBounds,
                          BlockPos minNode,
                          BlockPos maxNode,
                          BooleanSupplier cancelled) {
        this(
                collisionView,
                origin,
                target,
                target,
                relativeBounds,
                minNode,
                maxNode,
                cancelled
        );
    }

    AsyncFlightPathSearch(CollisionView collisionView,
                          Vec3 origin,
                          Vec3 target,
                          Vec3 requestedTarget,
                          AABB relativeBounds,
                          BlockPos minNode,
                          BlockPos maxNode,
                          BooleanSupplier cancelled) {
        this.collisionView = collisionView;
        this.origin = origin;
        this.target = target;
        this.requestedTarget = requestedTarget;
        this.relativeBounds = relativeBounds;
        this.startNode = BlockPos.containing(origin);
        this.startKey = this.startNode.asLong();
        this.targetNode = BlockPos.containing(target);
        this.requestedTargetNode = BlockPos.containing(requestedTarget);
        this.minNode = minNode;
        this.maxNode = maxNode;
        this.completeRoute = target.distanceToSqr(requestedTarget) < 1.0E-8D;
        this.coarseSpacing = nodeSpacing(relativeBounds);
        this.cancelled = cancelled;
        this.edgeNodeIds.defaultReturnValue(-1);
    }

    static int nodeSpacing(AABB bounds) {
        double body = Math.min(bounds.getXsize(), Math.min(bounds.getYsize(), bounds.getZsize()));
        return Mth.clamp(Mth.floor(body * NODE_SPACING_BODY_FRACTION), 1, MAX_NODE_SPACING);
    }

    @Nullable
    Path findPath(@Nullable DragonPathSearchDebug.SearchSession debugSession) {
        return findResult(debugSession).path();
    }

    DragonPathResult<Path> findResult(@Nullable DragonPathSearchDebug.SearchSession debugSession) {
        long startedNanos = System.nanoTime();
        boolean debug = debugSession != null;
        Search search = new Search(this.coarseSpacing,
                this.coarseSpacing > 1 ? COARSE_VISIT_BUDGET : MAX_VISITED_NODES, debug);
        if (!search.run(true)) {
            return DragonPathResult.empty(DragonPathOutcome.CANCELLED);
        }
        int visited = search.visited;
        boolean limited = search.hitNodeLimit;
        boolean boundary = search.hitBoundary;
        if (!search.reached && this.coarseSpacing > 1 && search.visited < MAX_VISITED_NODES) {
            Search fine = new Search(1, MAX_VISITED_NODES - search.visited, debug);
            if (!fine.run(false)) {
                return DragonPathResult.empty(DragonPathOutcome.CANCELLED);
            }
            visited += fine.visited;
            limited = fine.hitNodeLimit;
            boundary = fine.hitBoundary;
            if (fine.reached || fine.bestHeuristic < search.bestHeuristic) {
                search = fine;
            }
        }
        if (this.isCancelled()) {
            return DragonPathResult.empty(DragonPathOutcome.CANCELLED);
        }
        boolean reachedRequestedTarget = search.reached && this.completeRoute;
        Path path = search.buildPath(reachedRequestedTarget);
        if (debug && !this.isCancelled()) {
            search.publish(debugSession, reachedRequestedTarget, startedNanos);
        }
        DragonPathOutcome outcome = reachedRequestedTarget ? DragonPathOutcome.REACHED
                : search.reached ? DragonPathOutcome.SEARCH_BOUNDARY
                : limited ? DragonPathOutcome.NODE_LIMIT
                : boundary ? DragonPathOutcome.SEARCH_BOUNDARY : DragonPathOutcome.BLOCKED;
        return new DragonPathResult<>(path, outcome, visited);
    }

    private boolean isCancelled() {
        return this.cancelled.getAsBoolean();
    }

    private boolean canFinishAtTarget(long currentKey) {
        if (this.destinationClearance == 0) {
            this.destinationClearance = this.collisionView.isDestinationClear(this.relativeBounds.move(this.target))
                    ? NODE_CLEAR : NODE_BLOCKED;
        }
        return this.destinationClearance == NODE_CLEAR
                && this.collisionView.isDestinationClear(this.relativeBounds.move(this.nodePosition(currentKey)))
                && this.isSegmentClear(this.nodePosition(currentKey), this.target);
    }

    private boolean isNodeClear(long key) {
        byte cached = this.nodeClearance.get(key);
        if (cached == 0) {
            cached = this.collisionView.isClear(this.relativeBounds.move(nodeCenter(key)), Vec3.ZERO)
                    ? NODE_CLEAR : NODE_BLOCKED;
            this.nodeClearance.put(key, cached);
        }
        return cached == NODE_CLEAR;
    }

    private boolean isEdgeClear(long fromKey, long toKey) {
        long edge = edgeKey(this.edgeNodeId(fromKey), this.edgeNodeId(toKey));
        byte cached = this.clearEdges.get(edge);
        if (cached == 0) {
            cached = this.isSegmentClear(this.nodePosition(fromKey), this.nodePosition(toKey)) ? NODE_CLEAR : NODE_BLOCKED;
            this.clearEdges.put(edge, cached);
        }
        return cached == NODE_CLEAR;
    }

    private boolean isKnownBlockedEdge(long fromKey, long toKey) {
        int from = this.edgeNodeIds.get(fromKey);
        int to = this.edgeNodeIds.get(toKey);
        return from >= 0 && to >= 0 && this.clearEdges.get(edgeKey(from, to)) == NODE_BLOCKED;
    }

    private int edgeNodeId(long key) {
        int id = this.edgeNodeIds.get(key);
        if (id < 0) {
            id = this.edgeNodeIds.size();
            this.edgeNodeIds.put(key, id);
        }
        return id;
    }

    private static long edgeKey(int from, int to) {
        return ((long) from << 32) | (to & 0xFFFFFFFFL);
    }

    private boolean isSegmentClear(Vec3 from, Vec3 to) {
        Vec3 movement = to.subtract(from);
        if (this.collisionView.isQuickClear(this.relativeBounds.move(from), movement)) return true;
        int segments = Math.max(1, (int) Math.ceil(movement.length() / SWEEP_SEGMENT_LENGTH));
        Vec3 cursor = from;
        for (int segment = 1; segment <= segments; segment++) {
            if (this.isCancelled()) return false;
            Vec3 end = segment == segments ? to : from.add(movement.scale((double) segment / segments));
            if (!this.collisionView.isClear(this.relativeBounds.move(cursor), end.subtract(cursor))) return false;
            cursor = end;
        }
        return true;
    }

    private Vec3 nodePosition(long key) {
        return key == this.startKey ? this.origin : nodeCenter(key);
    }

    private boolean withinBounds(int x, int y, int z) {
        return x >= this.minNode.getX() && x <= this.maxNode.getX()
                && y >= this.minNode.getY() && y <= this.maxNode.getY()
                && z >= this.minNode.getZ() && z <= this.maxNode.getZ();
    }

    private double heuristic(long key) {
        return this.nodePosition(key).distanceTo(this.target);
    }

    private static Vec3 nodeCenter(long key) {
        return new Vec3(BlockPos.getX(key) + 0.5D, BlockPos.getY(key) + 0.5D, BlockPos.getZ(key) + 0.5D);
    }

    private static int[][] createNeighborOffsets() {
        List<int[]> offsets = new ArrayList<>(26);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        offsets.add(new int[]{x, y, z});
                    }
                }
            }
        }
        return offsets.toArray(int[][]::new);
    }

    private final class Search {
        private final int spacing;
        private final int budget;
        private final double goalRadius;
        private final PathSearchNodes nodes = new PathSearchNodes(SEARCH_CAPACITY);
        private final PathSearchHeap open = new PathSearchHeap(SEARCH_CAPACITY);
        private final @Nullable IntArrayList closedOrder;
        private int bestId = PathSearchNodes.NONE;
        private double bestHeuristic;
        private boolean reached;
        private int visited;
        private boolean hitNodeLimit;
        private boolean hitBoundary;

        private Search(int spacing, int budget, boolean debug) {
            this.spacing = spacing;
            this.budget = budget;
            this.goalRadius = spacing;
            this.closedOrder = debug ? new IntArrayList() : null;
        }

        private boolean run(boolean tryDirectRoute) {
            double startHeuristic = heuristic(startKey);
            int startId = this.nodes.intern(startKey);
            this.nodes.setScore(startId, 0.0D);
            this.open.push(startId, HEURISTIC_WEIGHT * startHeuristic, startHeuristic);
            this.bestId = startId;
            this.bestHeuristic = startHeuristic;

            long targetKey = targetNode.asLong();
            boolean targetInBounds = withinBounds(targetNode.getX(), targetNode.getY(), targetNode.getZ());
            if (tryDirectRoute && targetKey != startKey && targetInBounds
                    && isSegmentClear(origin, nodePosition(targetKey))
                    && canFinishAtTarget(targetKey)) {
                int targetId = this.nodes.intern(targetKey);
                this.nodes.setParent(targetId, startId);
                this.nodes.setScore(targetId, origin.distanceTo(nodePosition(targetKey)));
                this.bestId = targetId;
                this.reached = true;
                this.close(startId);
                this.close(targetId);
                return !isCancelled();
            }

            while (!this.reached && !this.open.isEmpty() && this.visited < this.budget) {
                if (isCancelled()) {
                    return false;
                }

                int id = this.open.pop();
                if (this.nodes.isClosed(id)) {
                    continue;
                }
                long key = this.nodes.key(id);
                double knownScore = this.nodes.score(id);

                int parentId = this.nodes.parent(id);
                if (parentId != PathSearchNodes.NONE && !isEdgeClear(this.nodes.key(parentId), key)) {
                    Parent repair = this.repairParent(key);
                    if (isCancelled()) return false;
                    if (repair == null) {
                        this.nodes.forget(id);
                        continue;
                    }
                    this.nodes.setParent(id, repair.id());
                    this.nodes.setScore(id, repair.gScore());
                    if (repair.gScore() > knownScore) {
                        double h = heuristic(key);
                        this.open.push(id, repair.gScore() + HEURISTIC_WEIGHT * h, h);
                        continue;
                    }
                    knownScore = repair.gScore();
                }
                if (isCancelled()) return false;
                this.close(id);
                this.visited++;

                double currentHeuristic = heuristic(key);
                if (currentHeuristic < this.bestHeuristic) {
                    this.bestHeuristic = currentHeuristic;
                    this.bestId = id;
                }
                if (currentHeuristic <= this.goalRadius && canFinishAtTarget(key)) {
                    this.bestId = id;
                    this.reached = true;
                    break;
                }

                if (this.visited % GOAL_SWEEP_INTERVAL == 0 && !this.nodes.isClosedKey(targetKey) && targetInBounds
                        && isSegmentClear(nodePosition(key), nodePosition(targetKey))
                        && canFinishAtTarget(targetKey)) {
                    int targetId = this.nodes.intern(targetKey);
                    this.nodes.setParent(targetId, id);
                    this.nodes.setScore(targetId, knownScore + nodePosition(key).distanceTo(nodePosition(targetKey)));
                    this.close(targetId);
                    this.bestId = targetId;
                    this.reached = true;
                    break;
                }

                this.expand(id, key, knownScore);
            }
            this.hitNodeLimit = !this.reached && this.visited >= this.budget && !this.open.isEmpty();
            return !isCancelled();
        }

        private void expand(int id, long key, double knownScore) {
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            Vec3 position = nodePosition(key);
            int ancestorId = this.nodes.parent(id);
            long ancestor = ancestorId == PathSearchNodes.NONE ? NO_PARENT : this.nodes.key(ancestorId);
            for (int[] offset : NEIGHBOR_OFFSETS) {
                if (isCancelled()) {
                    return;
                }
                int nextX = x + offset[0] * this.spacing;
                int nextY = y + offset[1] * this.spacing;
                int nextZ = z + offset[2] * this.spacing;
                if (!withinBounds(nextX, nextY, nextZ)) {
                    this.hitBoundary = true;
                    continue;
                }

                long nextKey = BlockPos.asLong(nextX, nextY, nextZ);
                int nextId = this.nodes.find(nextKey);
                if ((nextId != PathSearchNodes.NONE && this.nodes.isClosed(nextId)) || !isNodeClear(nextKey)) {
                    continue;
                }

                Vec3 nextPosition = nodePosition(nextKey);
                double tentativeScore = knownScore + position.distanceTo(nextPosition);
                int nextParent = id;
                if (ancestorId != PathSearchNodes.NONE) {
                    double shortcutLength = nodePosition(ancestor).distanceTo(nextPosition);
                    double shortcutScore = this.nodes.score(ancestorId) + shortcutLength;
                    if (shortcutLength <= MAX_SHORTCUT_DISTANCE && shortcutScore <= tentativeScore
                            && !isKnownBlockedEdge(ancestor, nextKey)) {
                        tentativeScore = shortcutScore;
                        nextParent = ancestorId;
                    }
                }
                if (nextId != PathSearchNodes.NONE && tentativeScore >= this.nodes.score(nextId)) {
                    continue;
                }

                if (nextId == PathSearchNodes.NONE) {
                    nextId = this.nodes.intern(nextKey);
                }
                this.nodes.setParent(nextId, nextParent);
                this.nodes.setScore(nextId, tentativeScore);
                double nextHeuristic = heuristic(nextKey);
                this.open.push(nextId, tentativeScore + HEURISTIC_WEIGHT * nextHeuristic, nextHeuristic);
            }
        }

        @Nullable
        private Parent repairParent(long key) {
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            Vec3 position = nodePosition(key);
            Parent best = null;
            for (int[] offset : NEIGHBOR_OFFSETS) {
                if (isCancelled()) return null;
                long neighbor = BlockPos.asLong(
                        x + offset[0] * this.spacing,
                        y + offset[1] * this.spacing,
                        z + offset[2] * this.spacing
                );
                int neighborId = this.nodes.find(neighbor);
                if (neighborId == PathSearchNodes.NONE || !this.nodes.isClosed(neighborId)) continue;
                double score = this.nodes.score(neighborId) + nodePosition(neighbor).distanceTo(position);
                if ((best == null || score < best.gScore()) && isEdgeClear(neighbor, key)) {
                    best = new Parent(neighborId, score);
                }
            }
            return best;
        }

        private void close(int id) {
            if (this.nodes.close(id) && this.closedOrder != null) {
                this.closedOrder.add(id);
            }
        }

        private Path buildPath(boolean reachedRequestedTarget) {
            List<Node> path = new ArrayList<>();
            for (int id = this.bestId; id != PathSearchNodes.NONE; id = this.nodes.parent(id)) {
                long key = this.nodes.key(id);
                path.add(new Node(BlockPos.getX(key), BlockPos.getY(key), BlockPos.getZ(key)));
            }
            Collections.reverse(path);
            if (path.size() > 1) {
                path.remove(0);
            }
            return new Path(path, requestedTargetNode, reachedRequestedTarget);
        }

        private void publish(DragonPathSearchDebug.SearchSession debugSession,
                             boolean reachedRequestedTarget,
                             long startedNanos) {
            List<Vec3> closedPositions = new ArrayList<>();
            if (this.closedOrder != null) {
                for (int i = 0; i < this.closedOrder.size(); i++) {
                    closedPositions.add(nodeCenter(this.nodes.key(this.closedOrder.getInt(i))));
                }
            }
            List<Vec3> openPositions = new ArrayList<>();
            for (int id = 0; id < this.nodes.size(); id++) {
                if (!this.nodes.isClosed(id) && this.nodes.score(id) != Double.POSITIVE_INFINITY) {
                    openPositions.add(nodeCenter(this.nodes.key(id)));
                }
            }
            DragonPathSearchDebug.publishGridSearch(
                    debugSession,
                    DragonPathSearchDebug.SearchType.AIR,
                    origin,
                    requestedTarget,
                    closedPositions,
                    openPositions,
                    List.of(),
                    reachedRequestedTarget,
                    startedNanos
            );
        }
    }

    private record Parent(int id, double gScore) {
    }

    @FunctionalInterface
    interface CollisionView {
        boolean isClear(AABB startBox, Vec3 movement);

        default boolean isDestinationClear(AABB box) {
            return isClear(box, Vec3.ZERO);
        }

        default boolean isQuickClear(AABB startBox, Vec3 movement) {
            return false;
        }
    }

    private static final class SnapshotCollisionView implements CollisionView {
        private final ImmutableBlockSnapshot blocks;
        private final Predicate<BlockState> ignoredBlocks;
        private final Predicate<FluidState> blockingFluids;
        private final Predicate<FluidState> nodeBlockingFluids;
        private final FlightObstacleMap obstacles;

        private SnapshotCollisionView(ImmutableBlockSnapshot blocks,
                                      Predicate<BlockState> ignoredBlocks,
                                      Predicate<FluidState> blockingFluids,
                                      Predicate<FluidState> nodeBlockingFluids) {
            this.blocks = blocks;
            this.ignoredBlocks = ignoredBlocks;
            this.blockingFluids = blockingFluids;
            this.nodeBlockingFluids = nodeBlockingFluids;
            this.obstacles = new FlightObstacleMap(blocks, ignoredBlocks, blockingFluids);
        }

        @Override
        public boolean isClear(AABB startBox, Vec3 movement) {
            return !VoxelAabbSweeper.mayCollide(this.obstacles, startBox, movement)
                    || VoxelAabbSweeper.isClear(this.blocks, startBox, movement,
                    this.ignoredBlocks, movement.lengthSqr() == 0.0D ? this.nodeBlockingFluids : this.blockingFluids);
        }

        @Override
        public boolean isDestinationClear(AABB box) {
            return !VoxelAabbSweeper.mayCollide(this.obstacles, box, Vec3.ZERO)
                    || VoxelAabbSweeper.isClear(this.blocks, box, Vec3.ZERO, this.ignoredBlocks, this.blockingFluids);
        }

        @Override
        public boolean isQuickClear(AABB startBox, Vec3 movement) {
            return !VoxelAabbSweeper.mayCollide(this.obstacles, startBox, movement);
        }
    }
}
