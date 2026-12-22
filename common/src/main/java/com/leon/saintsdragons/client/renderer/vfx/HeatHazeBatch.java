package com.leon.saintsdragons.client.renderer.vfx;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Render-thread scratch space shared by the visible breath streams in one frame. */
public final class HeatHazeBatch {
    static final int LIMIT = 96;
    static final float MAX_SCREEN_AREA = 2.0f;
    static final class Patch {
        float x, y, z, rx, ry, opacity;
    }

    final Patch[] patches = new Patch[LIMIT];
    int count;
    float left, bottom, right, top;
    private float area;
    private int streamStart;
    private final Vector4f clip = new Vector4f();
    private final Matrix4f viewProjection = new Matrix4f();
    private Vec3 eye;
    private float scaleX, scaleY;
    private long section;
    private double x, y, z;
    private float radius, weight;

    HeatHazeBatch() {
        for (int i = 0; i < LIMIT; i++) patches[i] = new Patch();
        clear();
    }

    void clear() {
        count = 0;
        area = 0;
        left = bottom = 1;
        right = top = -1;
        weight = 0;
    }

    void begin(Vec3 eye, Matrix4f view, Matrix4f projection) {
        this.eye = eye;
        viewProjection.set(projection).mul(view);
        scaleX = Math.abs(projection.m00());
        scaleY = Math.abs(projection.m11());
        streamStart = count;
        weight = 0;
    }

    // Main flames are emitted chronologically. Combine one tick's flames into a
    // single soft patch, keeping groups stable as the stream travels and turns.
    public void sample(long birthTick, Vec3 center, float size, float fade) {
        if (count == LIMIT) return;
        if (section != birthTick) finishSection();
        if (weight == 0) {
            section = birthTick;
            x = y = z = radius = 0;
        }
        x += (center.x - eye.x) * fade;
        y += (center.y - eye.y) * fade;
        z += (center.z - eye.z) * fade;
        radius += size * fade;
        weight += fade;
    }

    public void finishSection() {
        float total = weight;
        weight = 0;
        if (total < 0.1f || count == LIMIT) return;
        clip.set((float) (x / total), (float) (y / total), (float) (z / total), 1);
        viewProjection.transform(clip);
        if (!(clip.w > 0 && clip.w < 160 && Math.abs(clip.z) <= clip.w)) return;
        float cx = clip.x / clip.w, cy = clip.y / clip.w;
        float rx = radius / total * scaleX / clip.w, ry = radius / total * scaleY / clip.w;
        if (Math.abs(cx) >= 1 + rx || Math.abs(cy) >= 1 + ry) return;
        // Fade out before the camera enters the fire. Bound the total shaded
        // area even when looking straight down multiple overlapping streams.
        float opacity = Math.min(1, total / 20) * Mth.clamp((160 - clip.w) / 48, 0, 1)
                * Mth.clamp((1.2f - ry) / 0.65f, 0, 1);
        if (count > streamStart) {
            Patch last = patches[count - 1];
            // Looking down the stream can project dozens of sections onto the same pixels.
            float dx = (cx - last.x) / rx, dy = (cy - last.y) / ry;
            if (last.opacity >= opacity * 0.8f && last.ry >= ry * 0.83f && dx * dx + dy * dy < 0.09f) return;
        }
        float nextArea = area + rx * ry;
        opacity *= Mth.clamp((MAX_SCREEN_AREA - nextArea) * 2, 0, 1);
        if (opacity < 0.02f) return;
        Patch patch = patches[count++];
        patch.x = cx;
        patch.y = cy;
        patch.z = clip.z / clip.w;
        patch.rx = rx;
        patch.ry = ry;
        patch.opacity = opacity;
        area = nextArea;
        left = Math.min(left, cx - rx);
        bottom = Math.min(bottom, cy - ry);
        right = Math.max(right, cx + rx);
        top = Math.max(top, cy + ry);
    }
}
