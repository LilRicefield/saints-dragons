package com.leon.saintsdragons.client.renderer.vfx.water;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.Collection;

/** A damped height field fixed to the world. Each water level propagates independently. */
final class WakeSurface {
    static final int SIZE = 8;
    static final int RESOLUTION = 3;
    static final int CELLS = SIZE * RESOLUTION;
    // One extra sample on each side gives the stencil continuous edges across tiles.
    static final int STRIDE = CELLS + 2;
    static final int MAX_TILES = 64;
    private static final int LIFETIME = 56;
    private final Long2ObjectLinkedOpenHashMap<Tile> tiles = new Long2ObjectLinkedOpenHashMap<>();
    private int tick;

    interface Water {
        /** Surface offset above the block bottom, or zero for a dry or covered block. */
        float height(int x, int y, int z);
    }

    Collection<Tile> tiles() {
        return tiles.values();
    }

    void clear() {
        tiles.clear();
    }

    void advance(Water water) {
        tick++;
        var iterator = tiles.values().iterator();
        while (iterator.hasNext()) {
            Tile tile = iterator.next();
            if (--tile.life <= 0) {
                iterator.remove();
                continue;
            }
            if (((tick + tile.x / SIZE + tile.z / SIZE) & 3) == 0) tile.refresh(water);
            tile.step();
        }
    }

    /** Displace a shallow bowl of water into a raised rim. The radial profile has zero net volume. */
    void push(Water water, double x, int y, double z, double radius, float strength) {
        int tx = Math.floorDiv(Mth.floor(x), SIZE);
        int tz = Math.floorDiv(Mth.floor(z), SIZE);
        // Reserve a margin for the outgoing wave, including all tiles touched by the footprint.
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int bx = (tx + dx) * SIZE;
                int bz = (tz + dz) * SIZE;
                long key = BlockPos.asLong(bx, y, bz);
                Tile tile = tiles.getAndMoveToLast(key);
                if (tile == null) {
                    if (tiles.size() >= MAX_TILES) tiles.removeFirst();
                    tile = new Tile(bx, y, bz);
                    tile.refresh(water);
                    tiles.put(key, tile);
                }
                tile.life = LIFETIME;
                if (x + radius >= bx && x - radius < bx + SIZE && z + radius >= bz && z - radius < bz + SIZE) {
                    tile.push(x - bx, z - bz, radius, strength);
                }
            }
        }
    }

    /** Publish all updates together so waves travel identically in either direction. */
    void finishTick() {
        for (Tile tile : tiles.values()) {
            int x = tile.x, y = tile.y, z = tile.z;
            Tile west = tiles.get(BlockPos.asLong(x - SIZE, y, z));
            Tile east = tiles.get(BlockPos.asLong(x + SIZE, y, z));
            Tile north = tiles.get(BlockPos.asLong(x, y, z - SIZE));
            Tile south = tiles.get(BlockPos.asLong(x, y, z + SIZE));
            Tile corner = tiles.get(BlockPos.asLong(x + SIZE, y, z + SIZE));
            float[] h = tile.height;
            for (int i = 1; i <= CELLS; i++) {
                int row = i * STRIDE;
                h[row] = west == null ? 0 : west.height[row + CELLS];
                h[row + CELLS + 1] = east == null ? 0 : east.height[row + 1];
                h[i] = north == null ? 0 : north.height[CELLS * STRIDE + i];
                h[(CELLS + 1) * STRIDE + i] = south == null ? 0 : south.height[STRIDE + i];
            }
            h[h.length - 1] = corner == null ? 0 : corner.height[STRIDE + 1];
        }
    }

    static final class Tile {
        final int x, y, z;
        final AABB bounds;
        final float[] water = new float[SIZE * SIZE];
        float[] height = new float[STRIDE * STRIDE];
        float[] previous = new float[STRIDE * STRIDE];
        int life;
        private boolean wet;

        Tile(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bounds = new AABB(x, y, z, x + SIZE, y + 1.4D, z + SIZE);
        }

        void refresh(Water surface) {
            wet = false;
            for (int i = 0; i < water.length; i++) {
                float top = surface.height(x + i % SIZE, y, z + i / SIZE);
                if (top == 0 && water[i] > 0) {
                    int start = index(i % SIZE * RESOLUTION, i / SIZE * RESOLUTION);
                    for (int row = 0; row < RESOLUTION; row++) {
                        for (int col = 0; col < RESOLUTION; col++) {
                            int n = start + row * STRIDE + col;
                            height[n] = previous[n] = 0;
                        }
                    }
                }
                water[i] = top;
                wet |= top > 0;
            }
        }

        static int index(int x, int z) {
            return (z + 1) * STRIDE + x + 1;
        }

        void step() {
            if (!wet) return;
            // Courant number squared is below the 2D stability limit of 0.5.
            for (int row = 0; row < CELLS; row++) {
                int base = row / RESOLUTION * SIZE;
                int n = index(0, row);
                for (int col = 0; col < CELLS; col++, n++) {
                    if (water[base + col / RESOLUTION] == 0) continue;
                    float h = height[n];
                    float laplacian = height[n - 1] + height[n + 1]
                            + height[n - STRIDE] + height[n + STRIDE] - 4 * h;
                    previous[n] = h + 0.89F * (h - previous[n]) + 0.38F * laplacian;
                }
            }
            float[] old = previous;
            previous = height;
            height = old;
        }

        void push(double centerX, double centerZ, double radius, float strength) {
            int minX = Math.max(0, Mth.ceil((centerX - radius) * RESOLUTION));
            int maxX = Math.min(CELLS - 1, Mth.floor((centerX + radius) * RESOLUTION));
            int minZ = Math.max(0, Mth.ceil((centerZ - radius) * RESOLUTION));
            int maxZ = Math.min(CELLS - 1, Mth.floor((centerZ + radius) * RESOLUTION));
            for (int row = minZ; row <= maxZ; row++) {
                double dz = row / (double) RESOLUTION - centerZ;
                for (int col = minX; col <= maxX; col++) {
                    if (water[row / RESOLUTION * SIZE + col / RESOLUTION] == 0) continue;
                    double dx = col / (double) RESOLUTION - centerX;
                    float r2 = (float) ((dx * dx + dz * dz) / (radius * radius));
                    if (r2 >= 1) continue;
                    int n = index(col, row);
                    float delta = strength * (1 - r2) * (1 - r2) * (4 * r2 - 1);
                    height[n] = Mth.clamp(height[n] + delta, -0.38F, 0.38F);
                }
            }
        }
    }
}
