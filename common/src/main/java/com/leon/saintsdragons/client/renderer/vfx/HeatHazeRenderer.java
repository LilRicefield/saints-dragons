package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

public final class HeatHazeRenderer {
    public static final ResourceLocation SHADER = SaintsDragonsCommon.rl("breath_heat");
    private static final HeatHazeBatch BATCH = new HeatHazeBatch();
    private static ShaderInstance shader;
    private static int scene, width, height;
    private static int idleTicks;

    private HeatHazeRenderer() {}

    public static void setShader(@Nullable ShaderInstance instance) {
        shader = instance;
        BATCH.clear();
    }

    public static void tick(Minecraft client) {
        if (scene != 0 && (client.level == null || ++idleTicks > 200)) {
            TextureUtil.releaseTextureId(scene);
            scene = 0;
        }
    }

    public static @Nullable HeatHazeBatch beginStream(Camera camera) {
        if (shader == null || !RenderSystem.isOnRenderThread()
                || ShaderPassCompatibility.isShaderPackInUse() || BATCH.count == HeatHazeBatch.LIMIT) return null;
        // ParticleEngine has the exact camera transform here, including banking and view bob.
        BATCH.begin(camera.getPosition(), RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix());
        return BATCH;
    }

    /** Both loaders call this immediately after translucent particles. */
    public static void render() {
        if (!Minecraft.useShaderTransparency()) renderBatch();
    }

    public static void renderAfterLevel() {
        if (Minecraft.useShaderTransparency()) renderBatch();
    }

    private static void renderBatch() {
        if (BATCH.count == 0) return;
        try {
            var target = Minecraft.getInstance().getMainRenderTarget();
            if (target.width <= 0 || target.height <= 0 || target.frameBufferId != GlStateManager.getBoundFramebuffer()
                    || target.frameBufferId != GlStateManager._getInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)) return;
            draw(target.width, target.height);
        } finally {
            BATCH.clear();
        }
    }

    private static void draw(int w, int h) {
        var previousShader = RenderSystem.getShader();
        int previousSampler = RenderSystem.getShaderTexture(0);
        int previousUnit = GlStateManager._getActiveTexture();
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int previousTexture = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            capture(w, h);
            RenderSystem.setShaderTexture(0, scene);
            RenderSystem.setShader(() -> shader);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.colorMask(true, true, true, false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var tessellator = Tesselator.getInstance();
            var buffer = tessellator.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            var vertices = VertexWriter.of(buffer);
            for (int i = 0; i < BATCH.count; i++) {
                var patch = BATCH.patches[i];
                corner(vertices, patch, -1, -1);
                corner(vertices, patch, 1, -1);
                corner(vertices, patch, 1, 1);
                corner(vertices, patch, -1, 1);
            }
            tessellator.end();
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> previousShader);
            RenderSystem.setShaderTexture(0, previousSampler);
            RenderSystem.bindTexture(previousTexture);
            RenderSystem.activeTexture(previousUnit);
        }
    }

    private static void corner(VertexWriter vertices, HeatHazeBatch.Patch patch, int u, int v) {
        vertices.vertex(patch.x + u * patch.rx, patch.y + v * patch.ry, patch.z)
                .uv(u, v).color(1f, 1f, 1f, patch.opacity).end();
    }

    // One GPU-local copy for every stream combined. Include the largest shader
    // displacement plus a texel for linear filtering, even at the viewport edge.
    private static void capture(int w, int h) {
        idleTicks = 0;
        if (scene == 0 || width != w || height != h) {
            if (scene == 0) scene = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(scene, w, h);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            width = w;
            height = h;
        }
        RenderSystem.bindTexture(scene);
        int x = Math.max(0, (int) ((BATCH.left + 1) * w * 0.5f) - 8);
        int y = Math.max(0, (int) ((BATCH.bottom + 1) * h * 0.5f) - 8);
        int endX = Math.min(w, (int) ((BATCH.right + 1) * w * 0.5f) + 9);
        int endY = Math.min(h, (int) ((BATCH.top + 1) * h * 0.5f) + 9);
        GlStateManager._glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x, y, x, y, endX - x, endY - y);
    }
}
