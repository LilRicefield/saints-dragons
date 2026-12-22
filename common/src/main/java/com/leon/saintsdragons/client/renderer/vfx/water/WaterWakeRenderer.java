package com.leon.saintsdragons.client.renderer.vfx.water;

import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static com.leon.saintsdragons.client.renderer.vfx.water.WakeSurface.*;

/** One world-space pass for all waves and droplets, independent of entity visibility. */
public abstract class WaterWakeRenderer extends RenderType {
    private static final ResourceLocation TEXTURE = SaintsDragonsCommon.rl("dynamic/flight_wake");
    private static final RenderType VANILLA = wakeType("saintsdragons_water_wake", RENDERTYPE_BEACON_BEAM_SHADER);
    private static final RenderType SHADERS = wakeType("saintsdragons_water_wake_lit", RENDERTYPE_ENTITY_TRANSLUCENT_SHADER);
    private static final WakeAtlas ATLAS = new WakeAtlas();
    private static DynamicTexture texture;
    private static MultiBufferSource.BufferSource fabulousBuffers;

    private WaterWakeRenderer(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                              boolean crumbling, boolean sorting, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, crumbling, sorting, setup, clear);
    }

    private static RenderType wakeType(String name, ShaderStateShard shader) {
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 65536, false, false,
                CompositeState.builder()
                        .setShaderState(shader)
                        .setTextureState(new TextureStateShard(TEXTURE, true, false))
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        // Fabulous sorts separate targets by depth. Blend onto the water itself
                        // so color-only ripples don't inherit the depth of the seabed.
                        .setOutputState(TRANSLUCENT_TARGET)
                        .createCompositeState(false));
    }

    static void clear(Minecraft client) {
        fabulousBuffers = null;
        if (texture != null) {
            client.getTextureManager().release(TEXTURE);
            texture = null;
        }
    }

    private static MultiBufferSource.BufferSource wakeBuffers(Minecraft client) {
        if (!Minecraft.useShaderTransparency()) return client.renderBuffers().bufferSource();

        // Oculus and Iris can ignore endBatch(type) on the shared entity buffer even with packs off.
        // Fabulous needs the wake drawn before it composites the water target.
        if (fabulousBuffers == null) {
            fabulousBuffers = MultiBufferSource.immediate(new BufferBuilder(VANILLA.bufferSize()));
        }
        return fabulousBuffers;
    }

    public static void render(PoseStack stack, Camera camera, @Nullable Frustum frustum, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        var level = client.level;
        if (!DragonFlightWakes.active(level) || ShaderPassCompatibility.isIrisShadowPass()) return;
        if (texture == null) {
            texture = new DynamicTexture(WakeAtlas.WIDTH, WakeAtlas.HEIGHT, true);
            client.getTextureManager().register(TEXTURE, texture);
            WakeAtlas.writeDrop(texture.getPixels());
        }
        NativeImage pixels = texture.getPixels();
        boolean shaders = ShaderPassCompatibility.isShaderPackInUse();
        RenderType type = shaders ? SHADERS : VANILLA;
        Vec3 eye = camera.getPosition();
        var buffers = wakeBuffers(client);
        VertexWriter vertices = VertexWriter.of(buffers.getBuffer(type));
        PoseStack.Pose pose = stack.last();
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        int slots = 0;
        for (Tile tile : DragonFlightWakes.SURFACE.tiles()) {
            if (frustum != null && !frustum.isVisible(tile.bounds)) continue;
            sample.set(tile.x + SIZE / 2, tile.y + 1, tile.z + SIZE / 2);
            double distance = eye.distanceToSqr(sample.getX(), sample.getY(), sample.getZ());
            if (distance >= DragonFlightWakes.RANGE * DragonFlightWakes.RANGE || !level.hasChunkAt(sample)) continue;
            if (!ATLAS.prepare(tile, partialTick)) continue;
            ATLAS.writeTile(pixels, slots, tile, BiomeColors.getAverageWaterColor(level, sample));
            // The vanilla beam shader preserves faint opacity. Shader packs light the entity pass themselves.
            float light = shaders ? 1 : 0.24F + 0.76F * level.getMaxLocalRawBrightness(sample) / 15.0F;
            float fade = (float) Mth.clampedMap(distance, 64 * 64, DragonFlightWakes.RANGE * DragonFlightWakes.RANGE,
                    1, 0) * Math.min(1, tile.life / 10.0F);
            drawTile(vertices, pose, eye, tile, ATLAS, slots++, light, fade, LevelRenderer.getLightColor(level, sample),
                    distance > 48 * 48 ? RESOLUTION : 1);
        }
        for (var drop : DragonFlightWakes.SPRAY) {
            sample.set(drop.x, drop.y + 1, drop.z);
            if (!level.hasChunkAt(sample)) continue;
            float light = shaders ? 1 : 0.24F + 0.76F * level.getMaxLocalRawBrightness(sample) / 15.0F;
            drawDrop(vertices, pose, camera, drop, partialTick, light, LevelRenderer.getLightColor(level, sample));
        }
        if (slots > 0 || !DragonFlightWakes.SPRAY.isEmpty()) {
            texture.bind();
            pixels.upload(0, 0, 0, 0, 0, WakeAtlas.WIDTH, WakeAtlas.uploadHeight(slots), true, false, false, false);
        }
        buffers.endBatch(type);
    }

    static void drawTile(VertexWriter vertices, PoseStack.Pose pose, Vec3 eye, Tile tile, WakeAtlas atlas, int slot,
                         float light, float fade, int packedLight, int step) {
        float dx = (float) (tile.x - eye.x);
        float dz = (float) (tile.z - eye.z);
        float size = (float) step / RESOLUTION;
        for (int row = 0; row < CELLS; row += step) {
            int base = row / RESOLUTION * SIZE;
            float v0 = WakeAtlas.v(slot, row);
            float v1 = WakeAtlas.v(slot, row + step);
            for (int col = 0; col < CELLS; col += step) {
                float water = tile.water[base + col / RESOLUTION];
                int n = Tile.index(col, row);
                if (water == 0 || !atlas.visible(n, step)) continue;
                float x = dx + (float) col / RESOLUTION;
                float z = dz + (float) row / RESOLUTION;
                float y = (float) (tile.y - eye.y) + water + 0.015F;
                float u0 = WakeAtlas.u(slot, col);
                float u1 = WakeAtlas.u(slot, col + step);
                vertex(vertices, pose, x, y + atlas.lift(n), z, u0, v0, light, fade, packedLight);
                vertex(vertices, pose, x, y + atlas.lift(n + STRIDE * step), z + size, u0, v1, light, fade, packedLight);
                vertex(vertices, pose, x + size, y + atlas.lift(n + STRIDE * step + step), z + size, u1, v1, light, fade, packedLight);
                vertex(vertices, pose, x + size, y + atlas.lift(n + step), z, u1, v0, light, fade, packedLight);
            }
        }
    }

    private static void vertex(VertexWriter vertices, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, float light, float fade, int packedLight) {
        // Some packs use flat vertex colors. All variation within a quad comes from the texture.
        vertices.vertex(pose.pose(), x, y, z).color(light, light, light, fade).uv(u, v)
                .overlay(OverlayTexture.NO_OVERLAY).light(packedLight).normal(pose.normal(), 0, 1, 0).end();
    }

    private static void drawDrop(VertexWriter vertices, PoseStack.Pose pose, Camera camera, DragonFlightWakes.Drop drop,
                                 float partial, float light, int packedLight) {
        float t = drop.age + partial;
        float fade = 1 - t / drop.duration;
        Vec3 eye = camera.getPosition();
        float x = (float) (drop.x + drop.vx * t - eye.x);
        float y = (float) (drop.heightAt(t) - eye.y);
        float z = (float) (drop.z + drop.vz * t - eye.z);
        float width = 0.025F + 0.03F * fade;
        var left = camera.getLeftVector();
        var up = camera.getUpVector();
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? width : -width;
            float top = i == 0 || i == 3 ? 2 * width : -2 * width;
            float u = (side > 0 ? 0.5F : WakeAtlas.DROP - 0.5F) / WakeAtlas.WIDTH;
            float v = (top > 0 ? 0.5F : WakeAtlas.DROP - 0.5F) / WakeAtlas.HEIGHT;
            vertex(vertices, pose, x + left.x() * side + up.x() * top, y + left.y() * side + up.y() * top,
                    z + left.z() * side + up.z() * top, u, v, light, fade, packedLight);
        }
    }
}
