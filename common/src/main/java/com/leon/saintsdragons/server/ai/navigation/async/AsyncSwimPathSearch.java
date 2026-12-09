package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AsyncSwimPathSearch {
    private static final int MAX_VISITED_NODES = 50000;
    private static final int SEARCH_CAPACITY = 1024;
    private static final double MAX_SHORTCUT_DISTANCE = 24.0D;
    private static final double SWEEP_SEGMENT_LENGTH = 4.0D;
    private static final double FOLLOW_SEGMENT_LENGTH = 2.0D;
    private static final double HEURISTIC_WEIGHT = 1.25D;
    private static final int GOAL_SWEEP_INTERVAL = 16;
    private static final double EPSILON = 1.0E-8D;
    private static final int[][] NEIGHBORS = createNeighborOffsets();

    private final boolean[] water;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final BlockPos minimum;
    private final int start;
    private final int goal;
    private final AABB relativeBounds;
    private final CollisionView collisions;
    private final BooleanSupplier cancelled;

    AsyncSwimPathSearch(boolean[] water, int sizeX, int sizeY, int sizeZ, BlockPos minimum,
                        int start, int goal, AABB relativeBounds, CollisionView collisions,
                        BooleanSupplier cancelled) {
        this.water = water;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.minimum = minimum;
        this.start = start;
        this.goal = goal;
        this.relativeBounds = relativeBounds;
        this.collisions = collisions;
        this.cancelled = cancelled;
    }

    @Nullable
    List<Vec3> findPath(@Nullable DragonPathSearchDebug.SearchSession debugSession) {
        return findPath(debugSession, System.nanoTime());
    }

    @Nullable
    List<Vec3> findPath(@Nullable DragonPathSearchDebug.SearchSession debugSession, long startedNanos) {
        return findResult(debugSession, startedNanos).path();
    }

    DragonPathResult<List<Vec3>> findResult(@Nullable DragonPathSearchDebug.SearchSession debugSession, long startedNanos) {
        return findResult(debugSession, startedNanos, true);
    }

    DragonPathResult<List<Vec3>> findResult(@Nullable DragonPathSearchDebug.SearchSession debugSession,
                                           long startedNanos, boolean completeRoute) {
        if (cancelled.getAsBoolean()) return DragonPathResult.empty(DragonPathOutcome.CANCELLED);
        if (!isWater(start) || !isWater(goal)) {
            if (debugSession != null) {
                DragonPathSearchDebug.publishGridSearch(debugSession, DragonPathSearchDebug.SearchType.SWIM,
                        toWorld(start), toWorld(goal), List.of(), List.of(), List.of(), false, startedNanos);
            }
            return DragonPathResult.empty(!isWater(start) ? DragonPathOutcome.INVALID_START
                    : completeRoute ? DragonPathOutcome.INVALID_TARGET : DragonPathOutcome.SEARCH_BOUNDARY);
        }
        PathSearchNodes nodes = new PathSearchNodes(SEARCH_CAPACITY);
        PathSearchHeap open = new PathSearchHeap(SEARCH_CAPACITY);
        Long2DoubleOpenHashMap edges = new Long2DoubleOpenHashMap();
        edges.defaultReturnValue(Double.NaN);
        IntArrayList closedOrder = debugSession == null ? null : new IntArrayList();
        List<Vec3> path = null;
        int startId = nodes.intern(start);

        if (isWater(start) && isWater(goal)) {
            double directCost = edgeCost(start, goal, edges);
            // A floor-hugging shortcut must still compete with routes through deeper water.
            if (Double.isFinite(directCost) && directCost <= lowerBound(start, goal) + EPSILON) {
                int goalId = nodes.intern(goal);
                if (start != goal) nodes.setParent(goalId, startId);
                close(nodes, closedOrder, startId);
                close(nodes, closedOrder, goalId);
                path = reconstructPath(nodes, goalId);
            } else {
                nodes.setScore(startId, 0.0D);
                double h = distance(start, goal);
                open.push(startId, HEURISTIC_WEIGHT * h, h);
            }
        }

        int visited = 0;
        int bestId = startId;
        double bestDistance = distance(start, goal);
        boolean boundary = false;
        while (path == null && !open.isEmpty() && visited < MAX_VISITED_NODES) {
            if (cancelled.getAsBoolean()) return new DragonPathResult<>(null, DragonPathOutcome.CANCELLED, visited);
            int nodeId = open.pop();
            if (nodes.isClosed(nodeId)) continue;
            int node = (int) nodes.key(nodeId);
            double score = nodes.score(nodeId);

            int parentId = nodes.parent(nodeId);
            if (parentId != PathSearchNodes.NONE) {
                double verifiedScore = nodes.score(parentId) + edgeCost((int) nodes.key(parentId), node, edges);
                if (!Double.isFinite(verifiedScore)) {
                    Parent repair = repairParent(node, nodes, edges);
                    if (repair == null) {
                        nodes.forget(nodeId);
                        continue;
                    }
                    nodes.setParent(nodeId, repair.id());
                    verifiedScore = repair.score();
                }
                nodes.setScore(nodeId, verifiedScore);
                if (verifiedScore > score + EPSILON) {
                    double h = distance(node, goal);
                    open.push(nodeId, verifiedScore + HEURISTIC_WEIGHT * h, h);
                    continue;
                }
                score = verifiedScore;
            } else if (!collisions.isClear(relativeBounds.move(toWorld(node)), Vec3.ZERO)) {
                break;
            }
            if (cancelled.getAsBoolean()) return new DragonPathResult<>(null, DragonPathOutcome.CANCELLED, visited);
            close(nodes, closedOrder, nodeId);
            visited++;
            double remaining = distance(node, goal);
            if (remaining < bestDistance) {
                bestId = nodeId;
                bestDistance = remaining;
            }
            int x = node % sizeX;
            int y = (node / sizeX) % sizeY;
            int z = node / (sizeX * sizeY);
            boundary |= x == 0 || x == sizeX - 1 || y == 0 || y == sizeY - 1 || z == 0 || z == sizeZ - 1;
            if (node == goal) {
                path = reconstructPath(nodes, nodeId);
                break;
            }

            if (visited % GOAL_SWEEP_INTERVAL == 0) {
                double finishCost = edgeCost(node, goal, edges);
                if (Double.isFinite(finishCost) && finishCost <= lowerBound(node, goal) + EPSILON) {
                    int goalId = nodes.intern(goal);
                    nodes.setParent(goalId, nodeId);
                    close(nodes, closedOrder, goalId);
                    path = reconstructPath(nodes, goalId);
                    break;
                }
            }

            int ancestorId = nodes.parent(nodeId);
            int ancestor = ancestorId == PathSearchNodes.NONE ? -1 : (int) nodes.key(ancestorId);
            for (int[] offset : NEIGHBORS) {
                if (cancelled.getAsBoolean()) return new DragonPathResult<>(null, DragonPathOutcome.CANCELLED, visited);
                int next = neighbor(node, offset);
                if (next < 0) continue;
                int nextId = nodes.find(next);
                if (nextId != PathSearchNodes.NONE && nodes.isClosed(nextId)) continue;
                int nextParentId = nodeId;
                double nextScore = score + estimatedCost(node, next, edges);
                if (ancestorId != PathSearchNodes.NONE && distance(ancestor, next) <= MAX_SHORTCUT_DISTANCE) {
                    double shortcutScore = nodes.score(ancestorId) + estimatedCost(ancestor, next, edges);
                    if (shortcutScore <= nextScore) {
                        nextParentId = ancestorId;
                        nextScore = shortcutScore;
                    }
                }
                if (nextId != PathSearchNodes.NONE && nextScore >= nodes.score(nextId)) continue;
                if (nextId == PathSearchNodes.NONE) nextId = nodes.intern(next);
                nodes.setParent(nextId, nextParentId);
                nodes.setScore(nextId, nextScore);
                double h = distance(next, goal);
                open.push(nextId, nextScore + HEURISTIC_WEIGHT * h, h);
            }
        }

        if (cancelled.getAsBoolean()) return new DragonPathResult<>(null, DragonPathOutcome.CANCELLED, visited);
        DragonPathOutcome outcome = path != null ? (completeRoute ? DragonPathOutcome.REACHED : DragonPathOutcome.SEARCH_BOUNDARY)
                : visited >= MAX_VISITED_NODES && !open.isEmpty() ? DragonPathOutcome.NODE_LIMIT
                : boundary ? DragonPathOutcome.SEARCH_BOUNDARY : DragonPathOutcome.BLOCKED;
        if (path == null && outcome.searchLimited() && bestId != startId
                && distance(start, goal) - bestDistance >= 1.0D) {
            path = reconstructPath(nodes, bestId);
        }
        if (debugSession != null) {
            List<Vec3> closedPositions = new ArrayList<>();
            for (int i = 0; i < closedOrder.size(); i++) {
                closedPositions.add(toWorld((int) nodes.key(closedOrder.getInt(i))));
            }
            List<Vec3> openPositions = new ArrayList<>();
            for (int id = 0; id < nodes.size(); id++) {
                if (!nodes.isClosed(id) && nodes.score(id) != Double.POSITIVE_INFINITY) {
                    openPositions.add(toWorld((int) nodes.key(id)));
                }
            }
            DragonPathSearchDebug.publishGridSearch(debugSession, DragonPathSearchDebug.SearchType.SWIM,
                    toWorld(start), toWorld(goal), closedPositions, openPositions,
                    List.of(), outcome == DragonPathOutcome.REACHED, startedNanos);
        }
        return new DragonPathResult<>(path, outcome, visited);
    }

    private static void close(PathSearchNodes nodes, @Nullable IntArrayList closedOrder, int id) {
        if (nodes.close(id) && closedOrder != null) closedOrder.add(id);
    }

    @Nullable
    private Parent repairParent(int node, PathSearchNodes nodes, Long2DoubleOpenHashMap edges) {
        Parent best = null;
        for (int[] offset : NEIGHBORS) {
            if (cancelled.getAsBoolean()) return null;
            int neighbor = neighbor(node, offset);
            if (neighbor < 0) continue;
            int neighborId = nodes.find(neighbor);
            if (neighborId == PathSearchNodes.NONE || !nodes.isClosed(neighborId)) continue;
            double score = nodes.score(neighborId) + edgeCost(neighbor, node, edges);
            if (Double.isFinite(score) && (best == null || score < best.score())) {
                best = new Parent(neighborId, score);
            }
        }
        return best;
    }

    private double estimatedCost(int from, int to, Long2DoubleOpenHashMap edges) {
        double cached = edges.get(edgeKey(from, to));
        return Double.isNaN(cached) ? lowerBound(from, to) : cached;
    }

    private double edgeCost(int from, int to, Long2DoubleOpenHashMap edges) {
        long key = edgeKey(from, to);
        double cached = edges.get(key);
        if (Double.isNaN(cached)) {
            cached = sweptEdgeCost(from, to);
            edges.put(key, cached);
        }
        return cached;
    }

    private static long edgeKey(int from, int to) {
        int low = Math.min(from, to);
        int high = Math.max(from, to);
        return ((long) low << 32) | (high & 0xFFFFFFFFL);
    }

    private double sweptEdgeCost(int from, int to) {
        double cost = waterSegmentCost(from, to);
        if (!Double.isFinite(cost)) return Double.POSITIVE_INFINITY;
        Vec3 origin = toWorld(from);
        Vec3 movement = toWorld(to).subtract(origin);
        int segments = Math.max(1, (int) Math.ceil(movement.length() / SWEEP_SEGMENT_LENGTH));
        Vec3 cursor = origin;
        for (int segment = 1; segment <= segments; segment++) {
            if (cancelled.getAsBoolean()) return Double.POSITIVE_INFINITY;
            Vec3 end = segment == segments ? toWorld(to) : origin.add(movement.scale((double) segment / segments));
            if (!collisions.isClear(relativeBounds.move(cursor), end.subtract(cursor))) {
                return Double.POSITIVE_INFINITY;
            }
            cursor = end;
        }
        return cost;
    }

    double waterSegmentCost(int from, int to) {
        if (!isWater(from) || !isWater(to)) return Double.POSITIVE_INFINITY;
        int x = x(from), y = y(from), z = z(from);
        int dx = x(to) - x, dy = y(to) - y, dz = z(to) - z;
        int sx = Integer.signum(dx), sy = Integer.signum(dy), sz = Integer.signum(dz);
        double stepX = dx == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dx);
        double stepY = dy == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dy);
        double stepZ = dz == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dz);
        double nextX = stepX * 0.5D, nextY = stepY * 0.5D, nextZ = stepZ * 0.5D;
        double length = distance(from, to);
        double cost = lowerBound(from, to);
        double progress = 0.0D;
        while (true) {
            if (cancelled.getAsBoolean()) return Double.POSITIVE_INFINITY;
            double next = Math.min(1.0D, Math.min(nextX, Math.min(nextY, nextZ)));
            if (y == 0 || !isWater(index(x, y - 1, z))) cost += 3.0D * length * (next - progress);
            if (next >= 1.0D) return cost;

            int axes = (nextX <= next + EPSILON ? 1 : 0)
                    | (nextY <= next + EPSILON ? 2 : 0)
                    | (nextZ <= next + EPSILON ? 4 : 0);
            // Check every cell touched at an edge/corner, including the side cells of diagonals.
            for (int subset = axes; subset > 0; subset = (subset - 1) & axes) {
                int nx = x + ((subset & 1) != 0 ? sx : 0);
                int ny = y + ((subset & 2) != 0 ? sy : 0);
                int nz = z + ((subset & 4) != 0 ? sz : 0);
                if (!withinBounds(nx, ny, nz) || !isWater(index(nx, ny, nz))) {
                    return Double.POSITIVE_INFINITY;
                }
            }
            if ((axes & 1) != 0) { x += sx; nextX += stepX; }
            if ((axes & 2) != 0) { y += sy; nextY += stepY; }
            if ((axes & 4) != 0) { z += sz; nextZ += stepZ; }
            progress = next;
        }
    }

    private int neighbor(int from, int[] offset) {
        int x = x(from), y = y(from), z = z(from);
        int nx = x + offset[0], ny = y + offset[1], nz = z + offset[2];
        if (!withinBounds(nx, ny, nz)) return -1;
        int next = index(nx, ny, nz);
        if (!isWater(next)
                || (offset[0] != 0 && !isWater(index(nx, y, z)))
                || (offset[1] != 0 && !isWater(index(x, ny, z)))
                || (offset[2] != 0 && !isWater(index(x, y, nz)))) return -1;
        return next;
    }

    private double lowerBound(int from, int to) {
        return distance(from, to) + Math.abs(y(to) - y(from)) * 1.25D;
    }

    private double distance(int from, int to) {
        int dx = x(to) - x(from), dy = y(to) - y(from), dz = z(to) - z(from);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private List<Vec3> reconstructPath(PathSearchNodes nodes, int endpointId) {
        List<Vec3> corners = new ArrayList<>();
        for (int id = endpointId; id != PathSearchNodes.NONE; id = nodes.parent(id)) {
            corners.add(toWorld((int) nodes.key(id)));
        }
        Collections.reverse(corners);
        // Keep the existing swim follower's local look-ahead checks short along straight segments.
        List<Vec3> path = new ArrayList<>();
        path.add(corners.get(0));
        for (int i = 1; i < corners.size(); i++) {
            Vec3 from = corners.get(i - 1), to = corners.get(i);
            int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) / FOLLOW_SEGMENT_LENGTH));
            for (int step = 1; step <= steps; step++) {
                path.add(step == steps ? to : from.lerp(to, (double) step / steps));
            }
        }
        return path;
    }

    private Vec3 toWorld(int node) {
        return new Vec3(minimum.getX() + x(node) + 0.5D, minimum.getY() + y(node) + 0.5D,
                minimum.getZ() + z(node) + 0.5D);
    }

    private int x(int node) { return node % sizeX; }
    private int y(int node) { return (node / sizeX) % sizeY; }
    private int z(int node) { return node / (sizeX * sizeY); }
    private int index(int x, int y, int z) { return x + y * sizeX + z * sizeX * sizeY; }
    private boolean isWater(int node) { return node >= 0 && node < water.length && water[node]; }
    private boolean withinBounds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sizeX && y < sizeY && z < sizeZ;
    }

    private static int[][] createNeighborOffsets() {
        List<int[]> offsets = new ArrayList<>(18);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    int distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    if (distance > 0 && distance <= 2) offsets.add(new int[]{x, y, z});
                }
            }
        }
        return offsets.toArray(int[][]::new);
    }

    private record Parent(int id, double score) { }

    @FunctionalInterface
    interface CollisionView {
        boolean isClear(AABB box, Vec3 movement);
    }
}
