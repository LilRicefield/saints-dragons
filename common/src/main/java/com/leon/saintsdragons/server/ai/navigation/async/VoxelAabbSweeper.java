package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Continuous swept-AABB collision queries for both live and snapshotted voxel worlds. */
public final class VoxelAabbSweeper {
    private static final double EPSILON = 1.0E-7D;

    private VoxelAabbSweeper() {
    }

    public static boolean isClear(CollisionGetter level, Entity entity, AABB startBox, Vec3 movement) {
        AABB broadPhase = sweptBounds(startBox, movement);
        return isClear(startBox, movement, level.getEntityCollisions(entity, broadPhase))
                && BlockCollisionScan.scan(level, entity, broadPhase,
                        obstacle -> !collidesDuringSweep(startBox, movement, obstacle));
    }

    public static boolean isClear(CollisionGetter level,
                                  Entity entity,
                                  AABB startBox,
                                  Vec3 movement,
                                  Predicate<FluidState> blockingFluids) {
        return isClear(level, entity, startBox, movement)
                && isFluidClear(level, startBox, movement, blockingFluids);
    }

    static boolean touchesFluid(CollisionGetter level, AABB box) {
        return !isFluidClear(level, box.deflate(1.0E-3D), Vec3.ZERO, fluid -> true);
    }

    static boolean isClear(ImmutableBlockSnapshot snapshot, AABB startBox, Vec3 movement) {
        return isClear(snapshot, startBox, movement, null, null);
    }

    static boolean isClear(ImmutableBlockSnapshot snapshot,
                           AABB startBox,
                           Vec3 movement,
                           Predicate<BlockState> ignoredBlocks) {
        return isClear(snapshot, startBox, movement, ignoredBlocks, null);
    }

    static boolean isClear(ImmutableBlockSnapshot snapshot,
                           AABB startBox,
                           Vec3 movement,
                           @Nullable Predicate<BlockState> ignoredBlocks,
                           @Nullable Predicate<FluidState> blockingFluids) {
        return scanSnapshot(snapshot, startBox, movement, ignoredBlocks, blockingFluids, null);
    }

    static boolean isGroundClear(ImmutableBlockSnapshot snapshot, AABB startBox, Vec3 movement,
                                 Predicate<BlockPos> hasObstacle) {
        return scanSnapshot(snapshot, startBox, movement, null, null, hasObstacle);
    }

    private static boolean scanSnapshot(ImmutableBlockSnapshot snapshot, AABB startBox, Vec3 movement,
                                        @Nullable Predicate<BlockState> ignoredBlocks,
                                        @Nullable Predicate<FluidState> blockingFluids,
                                        @Nullable Predicate<BlockPos> hasObstacle) {
        AABB broadPhase = sweptBounds(startBox, movement);
        int minX = Mth.floor(broadPhase.minX + EPSILON);
        int minY = Mth.floor(broadPhase.minY + EPSILON);
        int minZ = Mth.floor(broadPhase.minZ + EPSILON);
        int maxX = Mth.floor(broadPhase.maxX - EPSILON);
        int maxY = Mth.floor(broadPhase.maxY - EPSILON);
        int maxZ = Mth.floor(broadPhase.maxZ - EPSILON);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        FluidSweep fluids = blockingFluids == null ? null : new FluidSweep(startBox, movement, blockingFluids);
        boolean needsState = ignoredBlocks != null || fluids != null;

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    if (hasObstacle != null && !hasObstacle.test(cursor)) {
                        continue;
                    }
                    BlockState state = needsState ? snapshot.getBlockState(cursor) : null;
                    if (ignoredBlocks != null && ignoredBlocks.test(state)) {
                        continue;
                    }
                    List<AABB> boxes = snapshot.collisionBoxes(cursor);
                    for (int i = 0; i < boxes.size(); i++) {
                        if (collidesDuringSweep(startBox, movement, boxes.get(i))) {
                            return false;
                        }
                    }
                    if (fluids != null && !fluids.include(snapshot, cursor, state.getFluidState())) {
                        return false;
                    }
                }
            }
        }
        return fluids == null || fluids.isClear();
    }

    static boolean mayCollide(FlightObstacleMap obstacles, AABB startBox, Vec3 movement) {
        AABB broadPhase = sweptBounds(startBox, movement);
        return obstacles.any(
                Mth.floor(broadPhase.minX + EPSILON),
                Mth.floor(broadPhase.minY + EPSILON),
                Mth.floor(broadPhase.minZ + EPSILON),
                Mth.floor(broadPhase.maxX - EPSILON),
                Mth.floor(broadPhase.maxY - EPSILON),
                Mth.floor(broadPhase.maxZ - EPSILON)
        );
    }

    private static boolean isFluidClear(CollisionGetter level,
                                        AABB startBox,
                                        Vec3 movement,
                                        Predicate<FluidState> blockingFluids) {
        AABB broadPhase = sweptBounds(startBox, movement);
        int minX = Mth.floor(broadPhase.minX + EPSILON);
        int minY = Math.max(level.getMinBuildHeight(), Mth.floor(broadPhase.minY + EPSILON));
        int minZ = Mth.floor(broadPhase.minZ + EPSILON);
        int maxX = Mth.floor(broadPhase.maxX - EPSILON);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(broadPhase.maxY - EPSILON));
        int maxZ = Mth.floor(broadPhase.maxZ - EPSILON);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int chunkX = Integer.MIN_VALUE;
        int chunkZ = Integer.MIN_VALUE;
        BlockGetter chunk = null;
        FluidSweep fluids = new FluidSweep(startBox, movement, blockingFluids);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (SectionPos.blockToSectionCoord(x) != chunkX || SectionPos.blockToSectionCoord(z) != chunkZ) {
                    chunkX = SectionPos.blockToSectionCoord(x);
                    chunkZ = SectionPos.blockToSectionCoord(z);
                    chunk = level.getChunkForCollisions(chunkX, chunkZ);
                }
                if (chunk == null) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    if (!fluids.include(chunk, cursor, chunk.getFluidState(cursor))) {
                        return false;
                    }
                }
            }
        }
        return fluids.isClear();
    }

    private static final class FluidSweep {
        private final AABB moving;
        private final Vec3 movement;
        private final Predicate<FluidState> blockingFluids;
        private Map<Fluid, FluidContacts> contacts;

        private FluidSweep(AABB moving, Vec3 movement, Predicate<FluidState> blockingFluids) {
            this.moving = moving;
            this.movement = movement;
            this.blockingFluids = blockingFluids;
        }

        private boolean include(BlockGetter level, BlockPos pos, FluidState fluid) {
            if (fluid.isEmpty() || !blockingFluids.test(fluid)) return true;
            AABB surface = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0D,
                    pos.getY() + fluid.getHeight(level, pos), pos.getZ() + 1.0D);
            if (!collidesDuringSweep(moving, movement, surface)) return true;
            if (movement.lengthSqr() <= EPSILON * EPSILON) return false;

            double entry = Math.max(entryTime(moving.minX, moving.maxX, surface.minX, surface.maxX, movement.x),
                    Math.max(entryTime(moving.minY, moving.maxY, surface.minY, surface.maxY, movement.y),
                            entryTime(moving.minZ, moving.maxZ, surface.minZ, surface.maxZ, movement.z)));
            double exit = Math.min(exitTime(moving.minX, moving.maxX, surface.minX, surface.maxX, movement.x),
                    Math.min(exitTime(moving.minY, moving.maxY, surface.minY, surface.maxY, movement.y),
                            exitTime(moving.minZ, moving.maxZ, surface.minZ, surface.maxZ, movement.z)));
            Fluid kind = fluid.is(FluidTags.WATER) ? Fluids.WATER
                    : fluid.is(FluidTags.LAVA) ? Fluids.LAVA : fluid.getType();
            if (contacts == null) contacts = new HashMap<>();
            FluidContacts contact = contacts.computeIfAbsent(kind, ignored -> new FluidContacts());
            contact.initiallyInside |= moving.intersects(surface);
            contact.intervals.add(new FluidInterval(Math.max(0.0D, entry), Math.min(1.0D, exit)));
            return true;
        }

        private boolean isClear() {
            if (contacts == null) return true;
            for (FluidContacts contact : contacts.values()) {
                if (!contact.initiallyInside) return false;
                contact.intervals.sort(Comparator.comparingDouble(FluidInterval::entry));
                double coveredUntil = 0.0D;
                for (FluidInterval interval : contact.intervals) {
                    if (interval.entry() > coveredUntil + EPSILON) return false;
                    coveredUntil = Math.max(coveredUntil, interval.exit());
                }
            }
            return true;
        }
    }

    private static final class FluidContacts {
        private boolean initiallyInside;
        private final List<FluidInterval> intervals = new ArrayList<>();
    }

    private record FluidInterval(double entry, double exit) {
    }

    static boolean isClear(AABB startBox, Vec3 movement, Iterable<VoxelShape> collisionShapes) {
        for (VoxelShape shape : collisionShapes) {
            for (AABB obstacle : shape.toAabbs()) {
                if (collidesDuringSweep(startBox, movement, obstacle)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static AABB sweptBounds(AABB startBox, Vec3 movement) {
        return startBox.minmax(startBox.move(movement)).inflate(EPSILON);
    }

    private static boolean collidesDuringSweep(AABB moving, Vec3 movement, AABB obstacle) {
        if (moving.intersects(obstacle)) {
            return true;
        }
        if (separatedOnStaticAxis(moving.minX, moving.maxX, obstacle.minX, obstacle.maxX, movement.x)
                || separatedOnStaticAxis(moving.minY, moving.maxY, obstacle.minY, obstacle.maxY, movement.y)
                || separatedOnStaticAxis(moving.minZ, moving.maxZ, obstacle.minZ, obstacle.maxZ, movement.z)) {
            return false;
        }

        double entry = Math.max(
                entryTime(moving.minX, moving.maxX, obstacle.minX, obstacle.maxX, movement.x),
                Math.max(
                        entryTime(moving.minY, moving.maxY, obstacle.minY, obstacle.maxY, movement.y),
                        entryTime(moving.minZ, moving.maxZ, obstacle.minZ, obstacle.maxZ, movement.z)
                )
        );
        double exit = Math.min(
                exitTime(moving.minX, moving.maxX, obstacle.minX, obstacle.maxX, movement.x),
                Math.min(
                        exitTime(moving.minY, moving.maxY, obstacle.minY, obstacle.maxY, movement.y),
                        exitTime(moving.minZ, moving.maxZ, obstacle.minZ, obstacle.maxZ, movement.z)
                )
        );

        // Touching while moving away (exit == 0), or only touching at the destination
        // (entry == 1), is not penetration and therefore is not a collision.
        return entry <= exit + EPSILON
                && exit > EPSILON
                && entry < 1.0D - EPSILON;
    }

    private static boolean separatedOnStaticAxis(double movingMin,
                                                  double movingMax,
                                                  double obstacleMin,
                                                  double obstacleMax,
                                                  double velocity) {
        return Math.abs(velocity) <= EPSILON
                && (movingMax <= obstacleMin + EPSILON || movingMin >= obstacleMax - EPSILON);
    }

    private static double entryTime(double movingMin,
                                    double movingMax,
                                    double obstacleMin,
                                    double obstacleMax,
                                    double velocity) {
        if (Math.abs(velocity) <= EPSILON) {
            return Double.NEGATIVE_INFINITY;
        }
        double first = (obstacleMin - movingMax) / velocity;
        double second = (obstacleMax - movingMin) / velocity;
        return Math.min(first, second);
    }

    private static double exitTime(double movingMin,
                                   double movingMax,
                                   double obstacleMin,
                                   double obstacleMax,
                                   double velocity) {
        if (Math.abs(velocity) <= EPSILON) {
            return Double.POSITIVE_INFINITY;
        }
        double first = (obstacleMin - movingMax) / velocity;
        double second = (obstacleMax - movingMin) / velocity;
        return Math.max(first, second);
    }
}
