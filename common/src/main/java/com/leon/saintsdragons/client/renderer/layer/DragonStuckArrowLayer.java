package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.part.DragonCollisionState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.projectile.Arrow;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DragonStuckArrowLayer<T extends DragonEntity> extends GeoRenderLayer<T> {
    private static final float EMBED = 0.1F;
    private record Placement(Matrix4f pose, Matrix3f normal) {}
    private final List<Placement> placements = new ArrayList<>();
    private Map<String, List<DragonCollisionState.Impact>> arrows = Map.of();

    public DragonStuckArrowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void preRender(PoseStack poseStack, T dragon, BakedGeoModel model, RenderType renderType,
                          MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                          int packedLight, int packedOverlay) {
        placements.clear();
        arrows = dragon.canCarryStuckArrows() ? dragon.getStuckArrows().byBone() : Map.of();
    }

    @Override
    public void renderForBone(PoseStack poseStack, T dragon, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                              int packedLight, int packedOverlay) {
        if (arrows.isEmpty() || bone.isHidden()) return;
        List<DragonCollisionState.Impact> stuck = arrows.get(bone.getName());
        if (stuck == null) return;
        for (DragonCollisionState.Impact impact : stuck) {
            poseStack.pushPose();
            Vector3f point = impact.point();
            Vector3f direction = impact.direction();
            poseStack.translate(point.x, point.y, point.z);
            float scale = (float) Math.cbrt(Math.abs(poseStack.last().pose().determinant3x3()));
            if (scale > 1.0E-3F) {
                poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, direction.x, direction.y, direction.z));
                poseStack.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
                poseStack.translate(0.0F, 0.0F, EMBED);
                placements.add(new Placement(new Matrix4f(poseStack.last().pose()), new Matrix3f(poseStack.last().normal())));
            }
            poseStack.popPose();
        }
    }

    @Override
    public void render(PoseStack poseStack, T dragon, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (placements.isEmpty()) return;
        Arrow arrow = new Arrow(dragon.level(), 0.0D, 0.0D, 0.0D);
        EntityRenderer<? super Arrow> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(arrow);
        for (Placement placement : placements) {
            poseStack.pushPose();
            poseStack.last().pose().set(placement.pose());
            poseStack.last().normal().set(placement.normal());
            renderer.render(arrow, 0.0F, partialTick, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
        placements.clear();
        if (renderType != null) bufferSource.getBuffer(renderType);
    }
}
