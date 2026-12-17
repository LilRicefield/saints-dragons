package com.leon.saintsdragons.client.renderer.vfx.water;

import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import static com.leon.saintsdragons.client.renderer.vfx.water.WakeSurface.*;

/** One world-space pass for all waves and droplets, independent of entity visibility. */
public abstract class WaterWakeRenderer extends RenderType {
    private static final RenderType WAKE = create("saintsdragons_water_wake", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .setOutputState(PARTICLES_TARGET)
                    .createCompositeState(false));

    private WaterWakeRenderer(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                              boolean crumbling, boolean sorting, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, crumbling, sorting, setup, clear);
    }

    public static void render(PoseStack stack, Camera camera, @Nullable Frustum frustum, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        var level = client.level;
        if (!DragonFlightWakes.active(level) || ShaderPassCompatibility.isIrisShadowPass()) return;
        Vec3 eye = camera.getPosition();
        var buffers = client.renderBuffers().bufferSource();
        VertexWriter vertices = VertexWriter.of(buffers.getBuffer(WAKE));
        Matrix4f pose = stack.last().pose();
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (Tile tile : DragonFlightWakes.SURFACE.tiles()) {
            if (frustum != null && !frustum.isVisible(tile.bounds)) continue;
            sample.set(tile.x + SIZE / 2, tile.y + 1, tile.z + SIZE / 2);
            double distance = eye.distanceToSqr(sample.getX(), sample.getY(), sample.getZ());
            if (distance >= DragonFlightWakes.RANGE * DragonFlightWakes.RANGE || !level.hasChunkAt(sample)) continue;
            float light = 0.24F + 0.76F * level.getMaxLocalRawBrightness(sample) / 15.0F;
            float fade = (float) Mth.clampedMap(distance, 64 * 64, DragonFlightWakes.RANGE * DragonFlightWakes.RANGE,
                    1, 0) * Math.min(1, tile.life / 10.0F);
            drawTile(vertices, pose, eye, tile, partialTick, light, fade, distance > 48 * 48 ? RESOLUTION : 1);
        }
        for (var drop : DragonFlightWakes.SPRAY) {
            sample.set(drop.x, drop.y + 1, drop.z);
            if (!level.hasChunkAt(sample)) continue;
            float light = 0.24F + 0.76F * level.getMaxLocalRawBrightness(sample) / 15.0F;
            drawDrop(vertices, pose, camera, drop, partialTick, light);
        }
        buffers.endBatch(WAKE);
    }

    private static void drawTile(VertexWriter vertices, Matrix4f pose, Vec3 eye, Tile tile, float partial,
                                 float light, float fade, int step) {
        float dx = (float) (tile.x - eye.x);
        float dz = (float) (tile.z - eye.z);
        float size = (float) step / RESOLUTION;
        for (int row = 0; row < CELLS; row += step) {
            int base = row / RESOLUTION * SIZE;
            for (int col = 0; col < CELLS; col += step) {
                float water = tile.water[base + col / RESOLUTION];
                if (water == 0) continue;
                int n = Tile.index(col, row);
                float a = sample(tile, n, partial);
                float b = sample(tile, n + STRIDE * step, partial);
                float c = sample(tile, n + STRIDE * step + step, partial);
                float d = sample(tile, n + step, partial);
                if (Math.max(Math.max(Math.abs(a), Math.abs(b)), Math.max(Math.abs(c), Math.abs(d))) < 0.0035F) continue;
                float x = dx + (float) col / RESOLUTION;
                float z = dz + (float) row / RESOLUTION;
                float y = (float) (tile.y - eye.y) + water + 0.015F;
                int u = tile.x * RESOLUTION + col;
                int v = tile.z * RESOLUTION + row;
                vertex(vertices, pose, x, y, z, a, u, v, light, fade);
                vertex(vertices, pose, x, y, z + size, b, u, v + step, light, fade);
                vertex(vertices, pose, x + size, y, z + size, c, u + step, v + step, light, fade);
                vertex(vertices, pose, x + size, y, z, d, u + step, v, light, fade);
            }
        }
    }

    private static float sample(Tile tile, int n, float partial) {
        return Mth.lerp(partial, tile.previous[n], tile.height[n]);
    }

    private static void vertex(VertexWriter vertices, Matrix4f pose, float x, float y, float z, float h,
                               int u, int v, float light, float fade) {
        // The original surface stays intact. Shade troughs in place and lift only the crests.
        float alpha = fade * Math.min(0.85F, Math.max(0, Math.abs(h) - 0.0015F) * 13);
        if (h <= 0) {
            vertices.vertex(pose, x, y, z).color(0.02F, 0.11F * light, 0.21F * light, alpha * 0.64F).end();
            return;
        }
        // The same world vertex gets the same foam fleck across frames and tile boundaries.
        int hash = (u * 73428767 ^ v * 912931) * 1274126177;
        float threshold = 0.010F + (hash >>> 24) * 0.00017F;
        float foam = Mth.clamp((h - threshold) * 75, 0, 1);
        vertices.vertex(pose, x, y + Math.min(0.35F, h * 1.7F), z)
                .color((0.26F + 0.71F * foam) * light, (0.78F + 0.22F * foam) * light,
                        (0.93F + 0.07F * foam) * light, alpha * (0.72F + 0.28F * foam)).end();
    }

    private static void drawDrop(VertexWriter vertices, Matrix4f pose, Camera camera, DragonFlightWakes.Drop drop,
                                 float partial, float light) {
        float t = drop.age + partial;
        float fade = 1 - t / drop.duration;
        Vec3 eye = camera.getPosition();
        float x = (float) (drop.x + drop.vx * t - eye.x);
        float y = (float) (drop.y - eye.y) + 0.02F * t * (drop.duration - t);
        float z = (float) (drop.z + drop.vz * t - eye.z);
        float width = 0.025F + 0.03F * fade;
        var left = camera.getLeftVector();
        var up = camera.getUpVector();
        vertices.vertex(pose, x + left.x() * width, y + left.y() * width, z + left.z() * width)
                .color(light, light, light, fade).end();
        vertices.vertex(pose, x + up.x() * width * 2, y + up.y() * width * 2, z + up.z() * width * 2)
                .color(light, light, light, fade * 0.5F).end();
        vertices.vertex(pose, x - left.x() * width, y - left.y() * width, z - left.z() * width)
                .color(light, light, light, fade).end();
        vertices.vertex(pose, x - up.x() * width * 2, y - up.y() * width * 2, z - up.z() * width * 2)
                .color(light, light, light, 0.0F).end();
    }
}
