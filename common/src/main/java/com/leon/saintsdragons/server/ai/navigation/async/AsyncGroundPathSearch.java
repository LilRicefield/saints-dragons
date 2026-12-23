package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundPath;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.GroundPathGeometry;
import com.leon.saintsdragons.server.entity.dragons.util.DragonDestructionManager;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AsyncGroundPathSearch {
    private static final int MAX_VISITED_NODES = 5000;
    private static final int SEARCH_CAPACITY = 1024;
    private static final double SQRT_TWO = Math.sqrt(2.0D);
    private static final double SUPPORT_EPSILON = GroundPathGeometry.SUPPORT_EPSILON;
    private static final double MAX_SUPPORT_GAP = GroundPathGeometry.MAX_SUPPORT_GAP;
    private static final double TREE_NODE_MALUS = 4.0D;
    private static final int[][] CARDINAL_DIRECTIONS = {
            {1, 0},
            {-1, 0},
            {0, 1},
            {0, -1}
    };
    private static final int[][] DIAGONAL_DIRECTIONS = {
            {1, 1},
            {1, -1},
            {-1, 1},
            {-1, -1}
    };

    private final TerrainView terrain;
    private final Vec3 origin;
    private final Vec3 planningTarget;
    private final Vec3 requestedTarget;
    private final AABB relativeBounds;
    private final BlockPos rawStartNode;
    private final BlockPos goalNode;
    private final BlockPos minNode;
    private final BlockPos maxNode;
    private final double pathOffset;
    private final int maxStepUp;
    private final double maxStepHeight;
    private final int maxDropDown;
    private final int goalAccuracy;
    private final @Nullable DragonGroundRequest.Arrival arrival;
    private final double maxRange;
    private final boolean allowWater;
    private final double waterMalus;
    private boolean surfaceOnly;
    private int maxWaterDrop;
    private boolean dryArrival;
    private final boolean completeRoute;
    private final BooleanSupplier cancelled;
    private final Long2ObjectOpenHashMap<NodeEvaluation> nodeEvaluations = new Long2ObjectOpenHashMap<>();

    AsyncGroundPathSearch(ImmutableBlockSnapshot snapshot,
                          Vec3 origin,
                          Vec3 planningTarget,
                          Vec3 requestedTarget,
                          AABB relativeBounds,
                          BlockPos minNode,
                          BlockPos maxNode,
                          int footprintSize,
                          int maxStepUp,
                          double maxStepHeight,
                          int maxDropDown,
                          int goalAccuracy,
                          @Nullable DragonGroundRequest.Arrival arrival,
                          double maxRange,
                          boolean allowWater,
                          double waterMalus,
                          boolean canPassThroughTrees,
                          Map<BlockPathTypes, Float> pathMalus,
                          BooleanSupplier cancelled) {
        this(
                new SnapshotTerrainView(snapshot, canPassThroughTrees, pathMalus),
                origin,
                planningTarget,
                requestedTarget,
                relativeBounds,
                minNode,
                maxNode,
                footprintSize,
                maxStepUp,
                maxStepHeight,
                maxDropDown,
                goalAccuracy,
                arrival,
                maxRange,
                allowWater,
                waterMalus,
                cancelled
        );
    }

    AsyncGroundPathSearch(TerrainView terrain,
                          Vec3 origin,
                          Vec3 planningTarget,
                          Vec3 requestedTarget,
                          AABB relativeBounds,
                          BlockPos minNode,
                          BlockPos maxNode,
                          int footprintSize,
                          int maxStepUp,
                          double maxStepHeight,
                          int maxDropDown,
                          int goalAccuracy,
                          @Nullable DragonGroundRequest.Arrival arrival,
                          double maxRange,
                          boolean allowWater,
                          double waterMalus,
                          BooleanSupplier cancelled) {
        this.terrain = terrain;
        this.origin = origin;
        this.planningTarget = planningTarget;
        this.requestedTarget = requestedTarget;
        this.relativeBounds = relativeBounds;
        this.minNode = minNode;
        this.maxNode = maxNode;
        this.pathOffset = footprintSize * 0.5D;
        int footprintOffset = footprintSize / 2;
        this.rawStartNode = new BlockPos(
                BlockPos.containing(origin).getX() - footprintOffset,
                BlockPos.containing(origin).getY(),
                BlockPos.containing(origin).getZ() - footprintOffset
        );
        BlockPos targetPos = BlockPos.containing(planningTarget);
        this.goalNode = new BlockPos(
                targetPos.getX() - footprintOffset,
                targetPos.getY(),
                targetPos.getZ() - footprintOffset
        );
        this.maxStepUp = Math.max(0, maxStepUp);
        this.maxStepHeight = Math.max(0.0D, maxStepHeight);
        this.maxDropDown = Math.max(1, maxDropDown);
        this.goalAccuracy = Math.max(0, goalAccuracy);
        this.arrival = arrival;
        this.maxRange = Math.max(1.0D, maxRange);
        this.allowWater = allowWater;
        this.waterMalus = Math.max(0.0D, waterMalus);
        this.completeRoute = planningTarget.distanceToSqr(requestedTarget) < 1.0E-8D;
        this.cancelled = cancelled;
    }

    @Nullable
    Path findPath(@Nullable DragonPathSearchDebug.SearchSession debugSession) {
        return findResult(debugSession).path();
    }

    AsyncGroundPathSearch surfaceOnly(boolean surfaceOnly, boolean dryArrival) {
        this.surfaceOnly = surfaceOnly;
        this.dryArrival = dryArrival;
        return this;
    }

    AsyncGroundPathSearch waterDrop(int maxWaterDrop) {
        this.maxWaterDrop = maxWaterDrop;
        return this;
    }

    DragonPathResult<Path> findResult(@Nullable DragonPathSearchDebug.SearchSession debugSession) {
        long startedNanos = System.nanoTime();
        BlockPos startNode = resolveStartNode();
        if (this.cancelled.getAsBoolean()) {
            return DragonPathResult.empty(DragonPathOutcome.CANCELLED);
        }
        if (startNode == null) {
            publishDebug(debugSession, null, null, false, startedNanos);
            return DragonPathResult.empty(DragonPathOutcome.INVALID_START);
        }

        long startKey = startNode.asLong();
        PathSearchNodes nodes = new PathSearchNodes(SEARCH_CAPACITY);
        PathSearchHeap open = new PathSearchHeap(SEARCH_CAPACITY);
        IntArrayList closedOrder = debugSession == null ? null : new IntArrayList();

        double startHeuristic = heuristic(startNode);
        int startId = nodes.intern(startKey);
        nodes.setScore(startId, 0.0D);
        open.push(startId, startHeuristic, startHeuristic);
        int bestId = startId;
        double bestHeuristic = startHeuristic;
        int frontierId = PathSearchNodes.NONE;
        double frontierScore = Double.POSITIVE_INFINITY;
        boolean reached = isGoal(startNode);
        int visited = 0;

        while (!open.isEmpty() && visited < MAX_VISITED_NODES && !reached) {
            if (this.cancelled.getAsBoolean()) {
                return new DragonPathResult<>(null, DragonPathOutcome.CANCELLED, visited);
            }

            int currentId = open.pop();
            if (!nodes.close(currentId)) {
                continue;
            }
            if (closedOrder != null) {
                closedOrder.add(currentId);
            }
            visited++;

            double knownScore = nodes.score(currentId);
            long currentKey = nodes.key(currentId);
            BlockPos currentPos = BlockPos.of(currentKey);
            double currentHeuristic = heuristic(currentPos);
            if (isSearchBoundary(currentPos) && currentPos.distSqr(startNode) >= 16.0D
                    && knownScore + currentHeuristic < frontierScore) {
                frontierId = currentId;
                frontierScore = knownScore + currentHeuristic;
            }
            if (currentHeuristic < bestHeuristic) {
                bestHeuristic = currentHeuristic;
                bestId = currentId;
            }
            if (isGoal(currentPos)) {
                bestId = currentId;
                reached = true;
                break;
            }

            expand(startKey, currentId, currentKey, currentPos, knownScore, nodes, open);
        }

        boolean frontier = !reached && frontierId != PathSearchNodes.NONE && startHeuristic - bestHeuristic < 2.0D;
        if (frontier) {
            bestId = frontierId;
        }
        DragonPathOutcome outcome = reached && this.completeRoute ? DragonPathOutcome.REACHED
                : reached ? DragonPathOutcome.SEARCH_BOUNDARY
                : visited >= MAX_VISITED_NODES && !open.isEmpty() ? DragonPathOutcome.NODE_LIMIT
                : frontierId != PathSearchNodes.NONE ? DragonPathOutcome.SEARCH_BOUNDARY : DragonPathOutcome.BLOCKED;
        if (!reached && bestId == startId) {
            publishDebug(debugSession, nodes, closedOrder, false, startedNanos);
            return new DragonPathResult<>(null, outcome, visited);
        }

        boolean reachedRequestedTarget = reached && this.completeRoute;
        Path path = buildPath(nodes, bestId, reachedRequestedTarget, frontier);
        publishDebug(debugSession, nodes, closedOrder, reachedRequestedTarget, startedNanos);
        return new DragonPathResult<>(path, outcome, visited);
    }

    private void expand(long startKey,
                        int currentId,
                        long currentKey,
                        BlockPos currentPos,
                        double knownScore,
                        PathSearchNodes nodes,
                        PathSearchHeap open) {
        BlockPos[] sides = new BlockPos[CARDINAL_DIRECTIONS.length];
        for (int i = 0; i < CARDINAL_DIRECTIONS.length; i++) {
            if (this.cancelled.getAsBoolean()) {
                return;
            }
            int[] direction = CARDINAL_DIRECTIONS[i];
            sides[i] = resolveNeighbor(startKey, currentKey, currentPos, direction[0], direction[1]);
            if (sides[i] != null) {
                visitNeighbor(startKey, currentId, currentKey, currentPos, sides[i], false, knownScore, nodes, open);
            }
        }
        for (int[] direction : DIAGONAL_DIRECTIONS) {
            if (this.cancelled.getAsBoolean()) {
                return;
            }
            BlockPos firstSide = sides[direction[0] > 0 ? 0 : 1];
            BlockPos secondSide = sides[direction[1] > 0 ? 2 : 3];
            if (firstSide == null || secondSide == null) {
                continue;
            }
            BlockPos neighbor = resolveNeighbor(startKey, currentKey, currentPos, direction[0], direction[1]);
            if (neighbor == null || firstSide.getY() != neighbor.getY() || secondSide.getY() != neighbor.getY()) {
                continue;
            }
            visitNeighbor(startKey, currentId, currentKey, currentPos, neighbor, true, knownScore, nodes, open);
        }
    }

    private void visitNeighbor(long startKey,
                               int currentId,
                               long currentKey,
                               BlockPos currentPos,
                               BlockPos neighbor,
                               boolean diagonal,
                               double knownScore,
                               PathSearchNodes nodes,
                               PathSearchHeap open) {
        long neighborKey = neighbor.asLong();
        int neighborId = nodes.find(neighborKey);
        if (neighborId != PathSearchNodes.NONE && nodes.isClosed(neighborId)) {
            return;
        }
        NodeEvaluation evaluation = evaluateNode(neighbor);
        double verticalDifference = standingEntityPosition(neighbor, evaluation).y
                - (currentKey == startKey
                ? this.origin.y
                : standingEntityPosition(currentPos, evaluateNode(currentPos)).y);
        double stepCost = diagonal ? SQRT_TWO : 1.0D;
        if (verticalDifference > 0.0D) {
            stepCost += verticalDifference * 0.75D;
        } else if (verticalDifference < 0.0D) {
            stepCost += -verticalDifference * 0.15D;
        }
        stepCost += evaluation.malus();

        double tentativeScore = knownScore + stepCost;
        if (neighborId != PathSearchNodes.NONE && tentativeScore >= nodes.score(neighborId)) {
            return;
        }

        if (neighborId == PathSearchNodes.NONE) {
            neighborId = nodes.intern(neighborKey);
        }
        nodes.setParent(neighborId, currentId);
        nodes.setScore(neighborId, tentativeScore);
        double nextHeuristic = heuristic(neighbor);
        open.push(neighborId, tentativeScore + nextHeuristic, nextHeuristic);
    }

    private @Nullable BlockPos resolveStartNode() {
        BlockPos start = resolveStartColumn(this.rawStartNode);
        if (start != null) {
            return start;
        }

        // Snapping a wide body to the grid can put it inside a wall even when its
        // actual position is clear. Connect to the closest reachable nearby node.
        BlockPos closest = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (this.cancelled.getAsBoolean()) {
                    return null;
                }
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos candidate = resolveStartColumn(this.rawStartNode.offset(dx, 0, dz));
                if (candidate == null) {
                    continue;
                }
                double distance = this.origin.distanceToSqr(
                        standingEntityPosition(candidate, evaluateNode(candidate)));
                if (distance < closestDistance) {
                    closest = candidate;
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }

    private @Nullable BlockPos resolveStartColumn(BlockPos column) {
        if (isUsableStartNode(column)) {
            return column;
        }
        for (int up = 1; up <= this.maxStepUp; up++) {
            BlockPos candidate = column.above(up);
            if (isUsableStartNode(candidate)) {
                return candidate;
            }
        }
        for (int down = 1; down <= this.maxDropDown; down++) {
            BlockPos candidate = column.below(down);
            if (isUsableStartNode(candidate)) {
                return candidate;
            }
        }
        for (int down = this.maxDropDown + 1; down <= this.maxWaterDrop; down++) {
            BlockPos candidate = column.below(down);
            if (evaluateNode(candidate).water() && isUsableStartNode(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean isUsableStartNode(BlockPos candidate) {
        return withinBounds(candidate)
                && withinRange(candidate)
                && evaluateNode(candidate).usable()
                && isTransitionClear(this.origin, standingEntityPosition(candidate, evaluateNode(candidate)));
    }

    private @Nullable BlockPos resolveNeighbor(long startKey,
                                               long currentKey,
                                               BlockPos current,
                                               int dx,
                                               int dz) {
        BlockPos candidate = new BlockPos(current.getX() + dx, current.getY(), current.getZ() + dz);
        if (isUsableTransition(startKey, currentKey, current, candidate)) {
            return candidate;
        }
        for (int up = 1; up <= this.maxStepUp; up++) {
            candidate = new BlockPos(current.getX() + dx, current.getY() + up, current.getZ() + dz);
            if (isUsableTransition(startKey, currentKey, current, candidate)) {
                return candidate;
            }
        }
        for (int down = 1; down <= this.maxDropDown; down++) {
            candidate = new BlockPos(current.getX() + dx, current.getY() - down, current.getZ() + dz);
            if (isUsableTransition(startKey, currentKey, current, candidate)) {
                return candidate;
            }
        }
        for (int down = this.maxDropDown + 1; down <= this.maxWaterDrop; down++) {
            candidate = new BlockPos(current.getX() + dx, current.getY() - down, current.getZ() + dz);
            if (evaluateNode(candidate).water() && isUsableTransition(startKey, currentKey, current, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean isUsableTransition(long startKey,
                                       long currentKey,
                                       BlockPos current,
                                       BlockPos candidate) {
        return withinBounds(candidate)
                && withinRange(candidate)
                && isTransitionClear(startKey, currentKey, current, candidate);
    }

    private boolean isTransitionClear(long startKey,
                                      long currentKey,
                                      BlockPos current,
                                      BlockPos candidate) {
        NodeEvaluation candidateEvaluation = evaluateNode(candidate);
        if (!candidateEvaluation.usable()) {
            return false;
        }
        Vec3 from = currentKey == startKey
                ? this.origin
                : standingEntityPosition(current, evaluateNode(current));
        Vec3 to = standingEntityPosition(candidate, candidateEvaluation);
        return isTransitionClear(from, to);
    }

    private boolean isTransitionClear(Vec3 from, Vec3 to) {
        AABB startBox = this.relativeBounds.move(from);
        double dy = to.y - from.y;
        Vec3 horizontal = new Vec3(to.x - from.x, 0.0D, to.z - from.z);

        if (dy > 1.0E-7D) {
            if (dy > this.maxStepHeight + SUPPORT_EPSILON) {
                return false;
            }
            Vec3 lift = new Vec3(0.0D, dy, 0.0D);
            return this.terrain.isClear(startBox, lift)
                    && this.terrain.isClear(startBox.move(lift), horizontal);
        }
        if (dy < -1.0E-7D) {
            return this.terrain.isClear(startBox, horizontal)
                    && this.terrain.isClear(startBox.move(horizontal), new Vec3(0.0D, dy, 0.0D));
        }
        return this.terrain.isClear(startBox, horizontal);
    }

    private NodeEvaluation evaluateNode(BlockPos node) {
        long key = node.asLong();
        NodeEvaluation cached = this.nodeEvaluations.get(key);
        if (cached == null) {
            cached = evaluateUncached(node);
            this.nodeEvaluations.put(key, cached);
        }
        return cached;
    }

    private NodeEvaluation evaluateUncached(BlockPos node) {
        AABB nominalBody = bodyAt(node);
        boolean nominalWater = this.terrain.intersectsWater(nominalBody)
                || this.surfaceOnly && this.terrain.intersectsWater(nominalBody.move(0, -0.5D, 0));
        if (nominalWater && !this.allowWater) {
            return NodeEvaluation.BLOCKED;
        }
        double supportHeight = nominalWater
                ? Double.NEGATIVE_INFINITY
                : this.terrain.supportHeight(nominalBody);
        if (!nominalWater && !Double.isFinite(supportHeight) && !this.terrain.isClimbable(nominalBody)) {
            return NodeEvaluation.BLOCKED;
        }
        double standingOffset = Double.isFinite(supportHeight)
                ? supportHeight - nominalBody.minY
                : 0.0D;
        AABB body = standingOffset == 0.0D ? nominalBody : nominalBody.move(0.0D, standingOffset, 0.0D);
        if (!this.terrain.isClear(body, Vec3.ZERO) || this.terrain.intersectsLava(body)) {
            return NodeEvaluation.BLOCKED;
        }
        boolean water = nominalWater || (standingOffset != 0.0D && this.terrain.intersectsWater(body));
        if (water && this.surfaceOnly && this.terrain.intersectsWater(new AABB(
                body.minX, body.minY + 1.01D, body.minZ,
                body.maxX, Math.max(body.maxY, body.minY + 1.1D), body.maxZ))) {
            return NodeEvaluation.BLOCKED;
        }
        if (water && !this.allowWater) {
            return NodeEvaluation.BLOCKED;
        }
        double malus = this.terrain.malus(body) + (water ? this.waterMalus : 0.0D);
        if (!Double.isFinite(malus)) {
            return NodeEvaluation.BLOCKED;
        }
        return new NodeEvaluation(true, water, malus, standingOffset);
    }

    private boolean isGoal(BlockPos node) {
        if (this.completeRoute && this.dryArrival && evaluateNode(node).water()) return false;
        if (this.arrival != null && this.completeRoute) {
            NodeEvaluation evaluation = evaluateNode(node);
            return evaluation.usable()
                    && this.arrival.reached(standingEntityPosition(node, evaluation), this.requestedTarget);
        }
        int dx = Math.abs(node.getX() - this.goalNode.getX());
        int dz = Math.abs(node.getZ() - this.goalNode.getZ());
        int dy = Math.abs(node.getY() - this.goalNode.getY());
        return Math.max(dx, dz) <= this.goalAccuracy
                && dy <= Math.max(1, this.goalAccuracy);
    }

    private boolean withinBounds(BlockPos node) {
        return node.getX() >= this.minNode.getX() && node.getX() <= this.maxNode.getX()
                && node.getY() >= this.minNode.getY() && node.getY() <= this.maxNode.getY()
                && node.getZ() >= this.minNode.getZ() && node.getZ() <= this.maxNode.getZ();
    }

    private boolean withinRange(BlockPos node) {
        double dx = node.getX() - this.rawStartNode.getX();
        double dy = node.getY() - this.rawStartNode.getY();
        double dz = node.getZ() - this.rawStartNode.getZ();
        return dx * dx + dy * dy + dz * dz <= this.maxRange * this.maxRange;
    }

    private double heuristic(BlockPos node) {
        int dx = Math.abs(node.getX() - this.goalNode.getX());
        int dz = Math.abs(node.getZ() - this.goalNode.getZ());
        int diagonal = Math.min(dx, dz);
        int straight = Math.max(dx, dz) - diagonal;
        int dy = Math.abs(node.getY() - this.goalNode.getY());
        return diagonal * SQRT_TWO + straight + dy * 0.75D;
    }

    private boolean isSearchBoundary(BlockPos node) {
        return node.getX() == this.minNode.getX() || node.getX() == this.maxNode.getX()
                || node.getZ() == this.minNode.getZ() || node.getZ() == this.maxNode.getZ()
                || !withinRange(node.east()) || !withinRange(node.west())
                || !withinRange(node.north()) || !withinRange(node.south());
    }

    private Path buildPath(PathSearchNodes searchNodes, int endId, boolean reached, boolean frontier) {
        List<Node> nodes = new ArrayList<>();
        int current = endId;
        while (current != PathSearchNodes.NONE) {
            BlockPos pos = BlockPos.of(searchNodes.key(current));
            Node node = new Node(pos.getX(), pos.getY(), pos.getZ());
            NodeEvaluation evaluation = evaluateNode(pos);
            node.type = evaluation.water() ? BlockPathTypes.WATER : BlockPathTypes.WALKABLE;
            node.costMalus = (float) evaluation.malus();
            nodes.add(node);
            current = searchNodes.parent(current);
        }
        Collections.reverse(nodes);
        return new DragonGroundPath(nodes, BlockPos.containing(this.requestedTarget), reached, frontier);
    }

    private void publishDebug(@Nullable DragonPathSearchDebug.SearchSession debugSession,
                              @Nullable PathSearchNodes nodes,
                              @Nullable IntArrayList closedOrder,
                              boolean reached,
                              long startedNanos) {
        if (debugSession == null || this.cancelled.getAsBoolean()) {
            return;
        }
        List<Vec3> closedPositions = new ArrayList<>();
        List<Vec3> openPositions = new ArrayList<>();
        if (nodes != null && closedOrder != null) {
            for (int i = 0; i < closedOrder.size(); i++) {
                closedPositions.add(entityPosition(BlockPos.of(nodes.key(closedOrder.getInt(i)))));
            }
            for (int id = 0; id < nodes.size(); id++) {
                if (!nodes.isClosed(id) && nodes.score(id) != Double.POSITIVE_INFINITY) {
                    openPositions.add(entityPosition(BlockPos.of(nodes.key(id))));
                }
            }
        }
        DragonPathSearchDebug.publishGridSearch(
                debugSession,
                DragonPathSearchDebug.SearchType.GROUND,
                this.origin,
                this.requestedTarget,
                closedPositions,
                openPositions,
                List.of(),
                reached,
                startedNanos
        );
    }

    private Vec3 entityPosition(BlockPos node) {
        return new Vec3(node.getX() + this.pathOffset, node.getY(), node.getZ() + this.pathOffset);
    }

    private Vec3 standingEntityPosition(BlockPos node, NodeEvaluation evaluation) {
        return entityPosition(node).add(0.0D, evaluation.standingOffset(), 0.0D);
    }

    private AABB bodyAt(BlockPos node) {
        return this.relativeBounds.move(entityPosition(node));
    }

    interface TerrainView {
        boolean isClear(AABB startBox, Vec3 movement);

        double supportHeight(AABB body);

        boolean intersectsWater(AABB body);

        boolean intersectsLava(AABB body);

        boolean isClimbable(AABB body);

        double malus(AABB body);
    }

    private static final class SnapshotTerrainView implements TerrainView {
        private static final int KNOWN = 1;
        private static final int WATER = 1 << 1;
        private static final int LAVA = 1 << 2;
        private static final int LADDER = 1 << 3;
        private static final int TREE = 1 << 4;
        private static final int COLLISION = 1 << 5;

        private final ImmutableBlockSnapshot snapshot;
        private final boolean canPassThroughTrees;
        private final Map<BlockPathTypes, Float> pathMalus;
        // Ground searches usually touch only a few heights. Allocate one 16x16 layer
        // at a time and classify individual blocks lazily for this dragon's snapshot.
        private final Long2ObjectOpenHashMap<byte[]> layers = new Long2ObjectOpenHashMap<>();
        private final Long2FloatOpenHashMap penalties = new Long2FloatOpenHashMap();
        private final Predicate<BlockPos> hasObstacle = pos -> (blockFlags(pos) & (COLLISION | LADDER)) == COLLISION;
        private @Nullable AABB lastBody;
        private int lastFlags;

        private SnapshotTerrainView(ImmutableBlockSnapshot snapshot,
                                    boolean canPassThroughTrees,
                                    Map<BlockPathTypes, Float> pathMalus) {
            this.snapshot = snapshot;
            this.canPassThroughTrees = canPassThroughTrees;
            this.pathMalus = Map.copyOf(pathMalus);
            this.penalties.defaultReturnValue(-1.0F);
        }

        private int blockFlags(BlockPos pos) {
            int x = pos.getX();
            int z = pos.getZ();
            long key = BlockPos.asLong(x >> 4, pos.getY(), z >> 4);
            byte[] layer = layers.get(key);
            if (layer == null) {
                layer = new byte[16 * 16];
                layers.put(key, layer);
            }
            int index = (z & 15) << 4 | (x & 15);
            if (layer[index] == 0) {
                layer[index] = classify(pos);
            }
            return layer[index];
        }

        private byte classify(BlockPos pos) {
            BlockState state = snapshot.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            int flags = KNOWN;
            if (fluid.is(FluidTags.WATER)) flags |= WATER;
            if (fluid.is(FluidTags.LAVA)) flags |= LAVA;
            if (state.is(Blocks.LADDER)) flags |= LADDER;
            if (canPassThroughTrees && DragonDestructionManager.isPassivelyBreakableTreeBlock(state)) {
                flags |= TREE;
            } else if (snapshot.hasCollision(pos, state)) {
                flags |= COLLISION;
            }
            return (byte) flags;
        }

        @Override
        public boolean isClear(AABB startBox, Vec3 movement) {
            return VoxelAabbSweeper.isGroundClear(snapshot, startBox, movement, hasObstacle);
        }

        @Override
        public double supportHeight(AABB body) {
            int minX = floorInside(body.minX);
            int maxX = floorInside(body.maxX - SUPPORT_EPSILON);
            int minY = floorInside(body.minY - MAX_SUPPORT_GAP);
            int maxY = floorInside(body.minY + SUPPORT_EPSILON);
            int minZ = floorInside(body.minZ);
            int maxZ = floorInside(body.maxZ - SUPPORT_EPSILON);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            double highestSupport = Double.NEGATIVE_INFINITY;
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        cursor.set(x, y, z);
                        // Ladders can support a body even though they don't obstruct a sweep.
                        if ((blockFlags(cursor) & COLLISION) == 0) {
                            continue;
                        }
                        List<AABB> boxes = snapshot.collisionBoxes(cursor);
                        for (int i = 0; i < boxes.size(); i++) {
                            highestSupport = Math.max(highestSupport,
                                    GroundPathGeometry.supportHeight(body, boxes.get(i)));
                        }
                    }
                }
            }
            return highestSupport;
        }

        @Override
        public boolean intersectsWater(AABB body) {
            return (bodyFlags(body) & WATER) != 0;
        }

        @Override
        public boolean intersectsLava(AABB body) {
            return (bodyFlags(body) & LAVA) != 0;
        }

        @Override
        public boolean isClimbable(AABB body) {
            return (bodyFlags(body) & LADDER) != 0;
        }

        @Override
        public double malus(AABB body) {
            double result = (bodyFlags(body) & TREE) != 0 ? TREE_NODE_MALUS : 0.0D;
            int minX = floorInside(body.minX);
            int maxX = floorInside(body.maxX - SUPPORT_EPSILON);
            int y = floorInside(body.minY + SUPPORT_EPSILON);
            int minZ = floorInside(body.minZ);
            int maxZ = floorInside(body.maxZ - SUPPORT_EPSILON);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    float penalty = blockPenalty(cursor);
                    if (penalty == Float.POSITIVE_INFINITY) return Double.POSITIVE_INFINITY;
                    result = Math.max(result, penalty);
                }
            }
            return result;
        }

        private float blockPenalty(BlockPos.MutableBlockPos pos) {
            // The vanilla evaluator can move its cursor and depends on neighboring blocks.
            long key = pos.asLong();
            float penalty = penalties.get(key);
            if (penalty >= 0.0F) return penalty;

            int flags = blockFlags(pos);
            penalty = 0.0F;
            if ((flags & TREE) == 0) {
                BlockPathTypes type = (flags & LADDER) != 0
                        ? BlockPathTypes.WALKABLE : WalkNodeEvaluator.getBlockPathTypeStatic(snapshot, pos);
                if (type != BlockPathTypes.WATER && type != BlockPathTypes.WATER_BORDER && type != BlockPathTypes.LAVA) {
                    penalty = pathMalus.getOrDefault(type, 0.0F);
                    if (penalty < 0.0F) penalty = Float.POSITIVE_INFINITY;
                }
            }
            penalties.put(key, penalty);
            return penalty;
        }

        private int bodyFlags(AABB body) {
            // One scan covers fluids, ladders and passable trees for the same immutable box.
            if (body == lastBody) return lastFlags;
            int flags = 0;
            int minX = floorInside(body.minX);
            int maxX = floorInside(body.maxX - SUPPORT_EPSILON);
            int minY = floorInside(body.minY + SUPPORT_EPSILON);
            int maxY = floorInside(body.maxY - SUPPORT_EPSILON);
            int minZ = floorInside(body.minZ);
            int maxZ = floorInside(body.maxZ - SUPPORT_EPSILON);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        cursor.set(x, y, z);
                        flags |= blockFlags(cursor);
                    }
                }
            }
            lastBody = body;
            lastFlags = flags;
            return flags;
        }

        private static int floorInside(double coordinate) {
            return (int) Math.floor(coordinate);
        }

    }

    private record NodeEvaluation(boolean usable,
                                  boolean water,
                                  double malus,
                                  double standingOffset) {
        private static final NodeEvaluation BLOCKED = new NodeEvaluation(false, false, 0.0D, 0.0D);
    }
}
