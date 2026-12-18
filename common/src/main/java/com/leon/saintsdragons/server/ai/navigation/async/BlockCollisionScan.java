package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class BlockCollisionScan {
    private static final double EPSILON = 1.0E-7D;

    @FunctionalInterface
    interface Sink {
        boolean accept(AABB obstacle);
    }

    private final CollisionGetter level;
    private final CollisionContext context;
    private final AABB box;
    private final Sink sink;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private BlockCollisionScan(CollisionGetter level, @Nullable Entity entity, AABB box, Sink sink) {
        this.level = level;
        this.context = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
        this.box = box;
        this.sink = sink;
        this.minX = Mth.floor(box.minX - EPSILON) - 1;
        this.minY = Mth.floor(box.minY - EPSILON) - 1;
        this.minZ = Mth.floor(box.minZ - EPSILON) - 1;
        this.maxX = Mth.floor(box.maxX + EPSILON) + 1;
        this.maxY = Mth.floor(box.maxY + EPSILON) + 1;
        this.maxZ = Mth.floor(box.maxZ + EPSILON) + 1;
    }

    static boolean scan(CollisionGetter level, @Nullable Entity entity, AABB box, Sink sink) {
        return new BlockCollisionScan(level, entity, box, sink).run();
    }

    private boolean run() {
        int bottom = Math.max(minY, level.getMinBuildHeight());
        int top = Math.min(maxY, level.getMaxBuildHeight() - 1);
        if (bottom > top) return true;
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            int x0 = Math.max(minX, chunkX << 4);
            int x1 = Math.min(maxX, (chunkX << 4) + 15);
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                int z0 = Math.max(minZ, chunkZ << 4);
                int z1 = Math.min(maxZ, (chunkZ << 4) + 15);
                BlockGetter chunk = level.getChunkForCollisions(chunkX, chunkZ);
                if (chunk == null) continue;
                if (chunk instanceof ChunkAccess access) {
                    if (!scanSections(access, x0, x1, z0, z1, bottom, top)) return false;
                } else {
                    for (int x = x0; x <= x1; x++) {
                        for (int z = z0; z <= z1; z++) {
                            for (int y = bottom; y <= top; y++) {
                                if (!visit(chunk.getBlockState(cursor.set(x, y, z)), x, y, z)) return false;
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    private boolean scanSections(ChunkAccess chunk, int x0, int x1, int z0, int z1, int bottom, int top) {
        for (int sectionY = bottom >> 4; sectionY <= top >> 4; sectionY++) {
            int index = chunk.getSectionIndexFromSectionY(sectionY);
            if (index < 0 || index >= chunk.getSectionsCount()) continue;
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir()) continue;
            int y0 = Math.max(bottom, sectionY << 4);
            int y1 = Math.min(top, (sectionY << 4) + 15);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (int y = y0; y <= y1; y++) {
                        if (!visit(section.getBlockState(x & 15, y & 15, z & 15), x, y, z)) return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean visit(BlockState state, int x, int y, int z) {
        if (state.isAir()) return true;
        int edges = (x == minX || x == maxX ? 1 : 0) + (y == minY || y == maxY ? 1 : 0) + (z == minZ || z == maxZ ? 1 : 0);
        if (edges == 3 || edges == 1 && !state.hasLargeCollisionShape()
                || edges == 2 && !state.is(Blocks.MOVING_PISTON)) return true;
        VoxelShape shape = state.getCollisionShape(level, cursor.set(x, y, z), context);
        if (shape == Shapes.block()) {
            return !box.intersects(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D)
                    || sink.accept(new AABB(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D));
        }
        if (shape.isEmpty()) return true;
        List<AABB> parts = shape.toAabbs();
        boolean touches = false;
        for (AABB part : parts) {
            if (box.intersects(part.minX + x, part.minY + y, part.minZ + z, part.maxX + x, part.maxY + y, part.maxZ + z)) {
                touches = true;
                break;
            }
        }
        if (!touches) return true;
        for (AABB part : parts) {
            if (!sink.accept(part.move(x, y, z))) return false;
        }
        return true;
    }
}
