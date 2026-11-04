package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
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
    private final Map<EdgeKey, Boolean> clearEdges = new HashMap<>();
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
        return this.clearEdges.computeIfAbsent(new EdgeKey(fromKey, toKey),
                ignored -> this.isSegmentClear(this.nodePosition(fromKey), this.nodePosition(toKey)));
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
        private final Long2LongOpenHashMap cameFrom = new Long2LongOpenHashMap();
        private final Long2DoubleOpenHashMap gScore = new Long2DoubleOpenHashMap();
        private final LongOpenHashSet closed = new LongOpenHashSet();
        private final @Nullable LongArrayList closedOrder;
        private long bestKey;
        private double bestHeuristic;
        private boolean reached;
        private int visited;
        private boolean hitNodeLimit;
        private boolean hitBoundary;

        private Search(int spacing, int budget, boolean debug) {
            this.spacing = spacing;
            this.budget = budget;
            this.goalRadius = spacing;
            this.closedOrder = debug ? new LongArrayList() : null;
            this.cameFrom.defaultReturnValue(NO_PARENT);
            this.gScore.defaultReturnValue(Double.POSITIVE_INFINITY);
        }

        private boolean run(boolean tryDirectRoute) {
            PriorityQueue<OpenNode> open = new PriorityQueue<>(
                    Comparator.comparingDouble(OpenNode::fScore)
                            .thenComparingDouble(OpenNode::hScore)
            );
            double startHeuristic = heuristic(startKey);
            this.gScore.put(startKey, 0.0D);
            open.add(new OpenNode(startKey, 0.0D, startHeuristic, HEURISTIC_WEIGHT * startHeuristic));
            this.bestKey = startKey;
            this.bestHeuristic = startHeuristic;

            long targetKey = targetNode.asLong();
            boolean targetInBounds = withinBounds(targetNode.getX(), targetNode.getY(), targetNode.getZ());
            if (tryDirectRoute && targetKey != startKey && targetInBounds
                    && isSegmentClear(origin, nodePosition(targetKey))
                    && canFinishAtTarget(targetKey)) {
                this.cameFrom.put(targetKey, startKey);
                this.gScore.put(targetKey, origin.distanceTo(nodePosition(targetKey)));
                this.bestKey = targetKey;
                this.reached = true;
                this.close(startKey);
                this.close(targetKey);
                return !isCancelled();
            }

            while (!this.reached && !open.isEmpty() && this.visited < this.budget) {
                if (isCancelled()) {
                    return false;
                }

                OpenNode current = open.poll();
                long key = current.key();
                double knownScore = this.gScore.get(key);
                if (Double.compare(current.gScore(), knownScore) != 0 || this.closed.contains(key)) {
                    continue;
                }

                long parentKey = this.cameFrom.get(key);
                if (parentKey != NO_PARENT && !isEdgeClear(parentKey, key)) {
                    Parent repair = this.repairParent(key);
                    if (isCancelled()) return false;
                    if (repair == null) {
                        this.cameFrom.remove(key);
                        this.gScore.remove(key);
                        continue;
                    }
                    this.cameFrom.put(key, repair.key());
                    this.gScore.put(key, repair.gScore());
                    if (repair.gScore() > knownScore) {
                        open.add(new OpenNode(key, repair.gScore(), current.hScore(),
                                repair.gScore() + HEURISTIC_WEIGHT * current.hScore()));
                        continue;
                    }
                    knownScore = repair.gScore();
                }
                if (isCancelled()) return false;
                this.close(key);
                this.visited++;

                double currentHeuristic = current.hScore();
                if (currentHeuristic < this.bestHeuristic) {
                    this.bestHeuristic = currentHeuristic;
                    this.bestKey = key;
                }
                if (currentHeuristic <= this.goalRadius && canFinishAtTarget(key)) {
                    this.bestKey = key;
                    this.reached = true;
                    break;
                }

                if (this.visited % GOAL_SWEEP_INTERVAL == 0 && !this.closed.contains(targetKey) && targetInBounds
                        && isSegmentClear(nodePosition(key), nodePosition(targetKey))
                        && canFinishAtTarget(targetKey)) {
                    this.cameFrom.put(targetKey, key);
                    this.gScore.put(targetKey, knownScore + nodePosition(key).distanceTo(nodePosition(targetKey)));
                    this.close(targetKey);
                    this.bestKey = targetKey;
                    this.reached = true;
                    break;
                }

                this.expand(key, knownScore, open);
            }
            this.hitNodeLimit = !this.reached && this.visited >= this.budget && !open.isEmpty();
            return !isCancelled();
        }

        private void expand(long key, double knownScore, PriorityQueue<OpenNode> open) {
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            Vec3 position = nodePosition(key);
            long ancestor = this.cameFrom.get(key);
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
                if (this.closed.contains(nextKey) || !isNodeClear(nextKey)) {
                    continue;
                }

                Vec3 nextPosition = nodePosition(nextKey);
                double tentativeScore = knownScore + position.distanceTo(nextPosition);
                long nextParent = key;
                if (ancestor != NO_PARENT) {
                    double shortcutLength = nodePosition(ancestor).distanceTo(nextPosition);
                    double shortcutScore = this.gScore.get(ancestor) + shortcutLength;
                    if (shortcutLength <= MAX_SHORTCUT_DISTANCE && shortcutScore <= tentativeScore
                            && !Boolean.FALSE.equals(clearEdges.get(new EdgeKey(ancestor, nextKey)))) {
                        tentativeScore = shortcutScore;
                        nextParent = ancestor;
                    }
                }
                if (tentativeScore >= this.gScore.get(nextKey)) {
                    continue;
                }

                this.cameFrom.put(nextKey, nextParent);
                this.gScore.put(nextKey, tentativeScore);
                double nextHeuristic = heuristic(nextKey);
                open.add(new OpenNode(
                        nextKey,
                        tentativeScore,
                        nextHeuristic,
                        tentativeScore + HEURISTIC_WEIGHT * nextHeuristic
                ));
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
                if (!this.closed.contains(neighbor)) continue;
                double score = this.gScore.get(neighbor) + nodePosition(neighbor).distanceTo(position);
                if ((best == null || score < best.gScore()) && isEdgeClear(neighbor, key)) {
                    best = new Parent(neighbor, score);
                }
            }
            return best;
        }

        private void close(long key) {
            if (this.closed.add(key) && this.closedOrder != null) {
                this.closedOrder.add(key);
            }
        }

        private Path buildPath(boolean reachedRequestedTarget) {
            List<Node> nodes = new ArrayList<>();
            long current = this.bestKey;
            while (true) {
                nodes.add(new Node(BlockPos.getX(current), BlockPos.getY(current), BlockPos.getZ(current)));
                long previous = this.cameFrom.get(current);
                if (previous == NO_PARENT) {
                    break;
                }
                current = previous;
            }
            Collections.reverse(nodes);
            if (nodes.size() > 1) {
                nodes.remove(0);
            }
            return new Path(nodes, requestedTargetNode, reachedRequestedTarget);
        }

        private void publish(DragonPathSearchDebug.SearchSession debugSession,
                             boolean reachedRequestedTarget,
                             long startedNanos) {
            List<Vec3> closedPositions = new ArrayList<>();
            if (this.closedOrder != null) {
                for (int i = 0; i < this.closedOrder.size(); i++) {
                    closedPositions.add(nodeCenter(this.closedOrder.getLong(i)));
                }
            }
            List<Vec3> openPositions = new ArrayList<>();
            LongIterator keys = this.gScore.keySet().iterator();
            while (keys.hasNext()) {
                long key = keys.nextLong();
                if (!this.closed.contains(key)) {
                    openPositions.add(nodeCenter(key));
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

    private record OpenNode(long key, double gScore, double hScore, double fScore) {
    }

    private record Parent(long key, double gScore) {
    }

    private record EdgeKey(long from, long to) {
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
