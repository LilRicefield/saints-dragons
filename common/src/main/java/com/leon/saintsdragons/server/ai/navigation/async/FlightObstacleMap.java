package com.leon.saintsdragons.server.ai.navigation.async;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.material.FluidState;

final class FlightObstacleMap {
    private static final int SECTION_WORDS = 64;
    private static final long[] EMPTY = new long[0];
    private static final long[] FULL = new long[0];

    private final ImmutableBlockSnapshot snapshot;
    private final Predicate<BlockState> ignoredBlocks;
    private final Predicate<FluidState> blockingFluids;
    private final Long2ObjectOpenHashMap<long[]> sections = new Long2ObjectOpenHashMap<>();

    FlightObstacleMap(ImmutableBlockSnapshot snapshot,
                      Predicate<BlockState> ignoredBlocks,
                      Predicate<FluidState> blockingFluids) {
        this.snapshot = snapshot;
        this.ignoredBlocks = ignoredBlocks;
        this.blockingFluids = blockingFluids;
    }

    boolean any(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            return false;
        }
        for (int sectionX = minX >> 4; sectionX <= maxX >> 4; sectionX++) {
            int fromX = Math.max(minX, sectionX << 4) & 15;
            int toX = Math.min(maxX, (sectionX << 4) + 15) & 15;
            long rowMask = ((1L << (toX - fromX + 1)) - 1L) << fromX;
            for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
                int fromY = Math.max(minY, sectionY << 4) & 15;
                int toY = Math.min(maxY, (sectionY << 4) + 15) & 15;
                for (int sectionZ = minZ >> 4; sectionZ <= maxZ >> 4; sectionZ++) {
                    long[] bits = this.section(sectionX, sectionY, sectionZ);
                    if (bits == EMPTY) {
                        continue;
                    }
                    if (bits == FULL) {
                        return true;
                    }
                    int fromZ = Math.max(minZ, sectionZ << 4) & 15;
                    int toZ = Math.min(maxZ, (sectionZ << 4) + 15) & 15;
                    for (int y = fromY; y <= toY; y++) {
                        for (int z = fromZ; z <= toZ; z++) {
                            int row = (y << 4) | z;
                            if (((bits[row >> 2] >>> ((row & 3) << 4)) & rowMask) != 0L) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private long[] section(int sectionX, int sectionY, int sectionZ) {
        long key = SectionPos.asLong(sectionX, sectionY, sectionZ);
        long[] bits = this.sections.get(key);
        if (bits == null) {
            bits = this.build(sectionX, sectionY, sectionZ);
            this.sections.put(key, bits);
        }
        return bits;
    }

    private long[] build(int sectionX, int sectionY, int sectionZ) {
        PalettedContainer<BlockState> states = this.snapshot.section(sectionX, sectionY, sectionZ);
        if (states == null) {
            return FULL;
        }
        boolean inside = this.snapshot.containsSection(sectionX, sectionY, sectionZ);
        if (inside && !states.maybeHas(this::mayObstruct)) {
            return EMPTY;
        }
        long[] bits = new long[SECTION_WORDS];
        boolean occupied = false;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    cursor.set(
                            SectionPos.sectionToBlockCoord(sectionX) + x,
                            SectionPos.sectionToBlockCoord(sectionY) + y,
                            SectionPos.sectionToBlockCoord(sectionZ) + z
                    );
                    BlockState state = inside ? states.get(x, y, z) : this.snapshot.getBlockState(cursor);
                    if (!this.obstructs(cursor, state)) {
                        continue;
                    }
                    int row = (y << 4) | z;
                    bits[row >> 2] |= 1L << (((row & 3) << 4) + x);
                    occupied = true;
                }
            }
        }
        return occupied ? bits : EMPTY;
    }

    private boolean mayObstruct(BlockState state) {
        return !this.ignoredBlocks.test(state)
                && (this.snapshot.mayCollide(state) || this.blockingFluids.test(state.getFluidState()));
    }

    private boolean obstructs(BlockPos pos, BlockState state) {
        if (this.ignoredBlocks.test(state)) {
            return false;
        }
        if (this.blockingFluids.test(state.getFluidState())) {
            return true;
        }
        if (!state.getBlock().hasDynamicShape()) {
            return this.snapshot.mayCollide(state);
        }
        return !this.snapshot.collisionBoxes(pos).isEmpty();
    }
}
