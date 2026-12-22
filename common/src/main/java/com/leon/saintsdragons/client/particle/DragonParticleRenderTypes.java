package com.leon.saintsdragons.client.particle;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import org.joml.Matrix4f;

import java.util.function.Supplier;

public final class DragonParticleRenderTypes {
    /**
     * Standard alpha blending with depth testing, but without writing the
     * particle quad into the depth buffer. This lets overlapping glow layers
     * remain independently visible while still being hidden by world geometry.
     */
    public static final ParticleRenderType TRANSLUCENT_NO_DEPTH_WRITE = translucent(
            DragonParticleShaders::getImpactGlowShader, "SAINTS_DRAGONS_TRANSLUCENT_NO_DEPTH_WRITE");
    public static final ParticleRenderType VANILLA_NO_DEPTH_WRITE = translucent(
            GameRenderer::getParticleShader, "SAINTS_DRAGONS_VANILLA_NO_DEPTH_WRITE");

    public static ParticleRenderType translucent() {
        return Minecraft.useShaderTransparency() ? VANILLA_NO_DEPTH_WRITE : TRANSLUCENT_NO_DEPTH_WRITE;
    }

    public static ParticleRenderType vanillaTranslucent() {
        return VANILLA_NO_DEPTH_WRITE;
    }

    private static ParticleRenderType translucent(Supplier<ShaderInstance> shader, String name) {
        return new ParticleRenderType() {
            @Override
            public void begin(BufferBuilder buffer, TextureManager textureManager) {
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(false);
                RenderSystem.disableCull();
                RenderSystem.setShader(shader);
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }

            @Override
            public void end(Tesselator tesselator) {
                if (Minecraft.useShaderTransparency()) {
                    drawWithFabulousDepth(tesselator.getBuilder().end(), shader.get());
                } else {
                    tesselator.end();
                }
                RenderSystem.depthMask(true);
                RenderSystem.enableCull();
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    private static void drawWithFabulousDepth(BufferBuilder.RenderedBuffer rendered, ShaderInstance shader) {
        ShaderInstance depthShader = GameRenderer.getParticleShader();
        if (rendered.isEmpty() || shader == null || depthShader == null) {
            rendered.release();
            return;
        }
        VertexBuffer vertices = rendered.drawState().format().getImmediateDrawVertexBuffer();
        vertices.bind();
        vertices.upload(rendered);
        Matrix4f modelView = RenderSystem.getModelViewMatrix();
        Matrix4f projection = RenderSystem.getProjectionMatrix();
        vertices.drawWithShader(modelView, projection, shader);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.depthMask(true);
        vertices.drawWithShader(modelView, projection, depthShader);
        RenderSystem.colorMask(true, true, true, true);
    }

    private DragonParticleRenderTypes() {
    }
}
