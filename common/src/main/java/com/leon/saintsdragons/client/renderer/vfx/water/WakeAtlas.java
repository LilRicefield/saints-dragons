package com.leon.saintsdragons.client.renderer.vfx.water;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Mth;

import static com.leon.saintsdragons.client.renderer.vfx.water.WakeSurface.*;

/** One reusable image for the visible surface patches and a soft spray sprite. */
final class WakeAtlas {
    private static final int COLUMNS = 8;
    private static final int TEXELS = 3;
    private static final float MIN_HEIGHT = 0.0035F;
    // Both ends are sampled at texel centers, so linear filtering never reaches the next patch.
    private static final int PATCH = CELLS * TEXELS + 1;
    static final int DROP = 16;
    static final int WIDTH = PATCH * COLUMNS;
    static final int HEIGHT = uploadHeight(MAX_TILES);

    private final float[] heights = new float[STRIDE * STRIDE];

    static int uploadHeight(int count) {
        return DROP + (count + COLUMNS - 1) / COLUMNS * PATCH;
    }

    static float u(int slot, int col) {
        return (slot % COLUMNS * PATCH + col * TEXELS + 0.5F) / WIDTH;
    }

    static float v(int slot, int row) {
        return (DROP + slot / COLUMNS * PATCH + row * TEXELS + 0.5F) / HEIGHT;
    }

    static void writeDrop(NativeImage pixels) {
        for (int y = 0; y < DROP; y++) {
            for (int x = 0; x < DROP; x++) {
                float dx = 2.0F * x / (DROP - 1) - 1;
                float dy = 2.0F * y / (DROP - 1) - 1;
                float alpha = Mth.clamp(1 - dx * dx - dy * dy, 0, 1);
                pixels.setPixelRGBA(x, y, ((int) (255 * alpha * alpha) << 24) | 0xFFFFFF);
            }
        }
    }

    /** Geometry and texture use the same sub-tick sample. Skip undisturbed tiles entirely. */
    boolean prepare(Tile tile, float partial) {
        boolean active = false;
        for (int row = 0; row <= CELLS; row++) {
            int n = Tile.index(0, row);
            for (int col = 0; col <= CELLS; col++, n++) {
                float h = Mth.lerp(partial, tile.previous[n], tile.height[n]);
                heights[n] = h;
                active |= Math.abs(h) > MIN_HEIGHT;
            }
        }
        return active;
    }

    boolean visible(int start, int step) {
        // A far quad covers a whole block. A wave can pass through its interior between corners.
        for (int row = 0; row <= step; row++) {
            for (int col = 0; col <= step; col++) {
                if (Math.abs(heights[start + row * STRIDE + col]) > MIN_HEIGHT) return true;
            }
        }
        return false;
    }

    float lift(int index) {
        return Mth.clamp(heights[index] * 0.75F, 0, 0.12F);
    }

    void writeTile(NativeImage pixels, int slot, Tile tile, int waterColor) {
        int left = slot % COLUMNS * PATCH;
        int top = DROP + slot / COLUMNS * PATCH;
        int worldX = tile.x * RESOLUTION * TEXELS;
        int worldZ = tile.z * RESOLUTION * TEXELS;
        for (int z = 0; z < PATCH; z++) {
            int row = Math.min(z / TEXELS, CELLS - 1);
            float tz = (float) (z - row * TEXELS) / TEXELS;
            for (int x = 0; x < PATCH; x++) {
                int col = Math.min(x / TEXELS, CELLS - 1);
                float tx = (float) (x - col * TEXELS) / TEXELS;
                int n = Tile.index(col, row);
                float north = Mth.lerp(tx, heights[n], heights[n + 1]);
                float south = Mth.lerp(tx, heights[n + STRIDE], heights[n + STRIDE + 1]);
                float h = Mth.lerp(tz, north, south);
                pixels.setPixelRGBA(left + x, top + z, color(h, worldX + x, worldZ + z, waterColor));
            }
        }
    }

    private static int color(float h, int x, int z, int waterColor) {
        float alpha = Math.min(0.85F, (Math.abs(h) - MIN_HEIGHT) * 13);
        if (alpha <= 0) return 0;
        int red = waterColor >> 16 & 255;
        int green = waterColor >> 8 & 255;
        int blue = waterColor & 255;
        if (h < 0) {
            return rgba(red * 0.14F, green * 0.24F, blue * 0.26F, alpha * 0.64F);
        }
        // Anchor the foam to world texels even when culling changes the atlas slot.
        int hash = (x * 73428767 ^ z * 912931) * 1274126177;
        float threshold = 0.010F + (hash >>> 24) * 0.00017F;
        float foam = Mth.clamp((h - threshold) * 75, 0, 1);
        return rgba(Mth.lerp(foam, red * 0.5F + 36, 248),
                Mth.lerp(foam, green * 0.4F + 149, 255),
                Mth.lerp(foam, blue * 0.4F + 146, 255), alpha * (0.72F + 0.28F * foam));
    }

    // NativeImage expects ABGR in a packed integer.
    private static int rgba(float red, float green, float blue, float alpha) {
        return (int) (alpha * 255) << 24 | (int) blue << 16 | (int) green << 8 | (int) red;
    }
}
