package com.leon.saintsdragons.client.renderer.membrane;

import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;

public abstract class MembraneGeoEntityRenderer<T extends RideableDragonBase> extends DragonGeoEntityRenderer<T> {
    private static final int SHADOW_DETAIL = 2;
    private static final float NEAR_BLOCKS = 32;
    private static final float FAR_BLOCKS = 96;
    private BakedGeoModel boundModel;
    private MembraneDefinition boundDefinition;
    private MembraneMesh mesh;
    private Frame frame;

    protected MembraneGeoEntityRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    @Nullable
    protected abstract ResourceLocation getMembraneResource(T entity);

    protected boolean drawsMembraneInLayers() {
        return true;
    }

    @Override
    public void actuallyRender(PoseStack poseStack, T entity, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                               float partialTick, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        ResourceLocation resource = getMembraneResource(entity);
        MembraneDefinition definition = resource == null ? null : MembraneResources.get(resource);
        if (definition != null && (model != boundModel || definition != boundDefinition)) {
            boundModel = model;
            boundDefinition = definition;
            mesh = null;
            if (definition != null) {
                try {
                    mesh = new MembraneMesh(model, definition);
                } catch (IllegalArgumentException exception) {
                    SaintsDragonsCommon.LOGGER.warn("Unable to bind membrane {}; using original model planes", resource, exception);
                }
            }
        }
        Frame previous = frame;
        Frame active = mesh == null || definition == null ? null : new Frame(mesh, !isReRender || drawsMembraneInLayers());
        frame = active;
        try {
            super.actuallyRender(poseStack, entity, model, renderType, bufferSource, buffer, isReRender,
                    partialTick, packedLight, packedOverlay, red, green, blue, alpha);
            if (active != null && active.valid && active.draws) {
                active.mesh.render(bufferSource.getBuffer(active.renderType), active.bothSides,
                        packedLight, packedOverlay, red, green, blue, alpha);
            }
        } finally {
            frame = previous;
        }
    }

    @Override
    public void renderRecursively(PoseStack poseStack, T entity, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                  float partialTick, int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        if (frame != null && !frame.prepared) {
            frame.prepared = true;
            if (frame.draws) {
                Matrix4f root = new Matrix4f(poseStack.last().pose());
                boolean shadowPass = ShaderPassCompatibility.isIrisShadowPass();
                boolean preview = EntityPreviewRenderContext.isRendering();
                frame.valid = frame.mesh.prepare(root, preview ? 0 : shadowPass ? SHADOW_DETAIL : detailAt(root));
                ResourceLocation texture = getTextureLocation(entity);
                frame.bothSides = renderType == RenderType.entityCutoutNoCull(texture) && !shadowPass;
                frame.renderType = frame.bothSides ? RenderType.entityCutout(texture) : renderType;
            } else {
                frame.valid = true;
            }
        }
        super.renderRecursively(poseStack, entity, bone, renderType, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer, int packedLight,
                           int packedOverlay, float red, float green, float blue, float alpha) {
        if (frame == null || !frame.valid || !frame.mesh.replaces(cube)) {
            super.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }

    private static int detailAt(Matrix4f root) {
        float distance = root.m30() * root.m30() + root.m31() * root.m31() + root.m32() * root.m32();
        return distance < NEAR_BLOCKS * NEAR_BLOCKS ? 0 : distance < FAR_BLOCKS * FAR_BLOCKS ? 1 : 2;
    }

    private static final class Frame {
        final MembraneMesh mesh;
        final boolean draws;
        boolean prepared;
        boolean valid;
        boolean bothSides;
        RenderType renderType;

        Frame(MembraneMesh mesh, boolean draws) {
            this.mesh = mesh;
            this.draws = draws;
        }
    }
}
