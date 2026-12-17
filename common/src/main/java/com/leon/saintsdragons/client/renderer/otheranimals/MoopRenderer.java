package com.leon.saintsdragons.client.renderer.otheranimals;

import com.leon.saintsdragons.client.model.otheranimals.MoopModel;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.component.SwimPose;
import com.leon.saintsdragons.server.entity.otheranimals.Moop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

public class MoopRenderer extends GeoEntityRenderer<Moop> {
    public MoopRenderer(EntityRendererProvider.Context context) {
        super(context, new MoopModel());
        this.shadowRadius = 0.25F;
    }

    @Override
    public void renderRecursively(PoseStack stack, Moop fihh, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer vertices, boolean reRender,
                                  float partialTick, int light, int overlay, float red, float green,
                                  float blue, float alpha) {
        // Scope the bend to this bone and its children, leaving the shared animated rig untouched
        boolean transformed = fihh.isInWaterOrBubble() && fihh.isAlive()
                && pushSwimPose(stack, bone, fihh.swimPose(), partialTick);
        super.renderRecursively(stack, fihh, bone, type, buffers, vertices, reRender, partialTick,
                light, overlay, red, green, blue, alpha);
        if (transformed) stack.popPose();
    }

    private static boolean pushSwimPose(PoseStack stack, GeoBone bone, SwimPose pose, float partialTick) {
        float turn = pose.turn(partialTick);
        boolean root = bone.getName().equals("root");
        float bend = switch (bone.getName()) {
            case "head" -> -10.0F * turn;
            case "body2" -> 16.0F * turn;
            case "tail" -> 12.0F * turn;
            default -> 0.0F;
        };
        if (!root && bend == 0.0F) return false;

        stack.pushPose();
        RenderUtils.translateToPivotPoint(stack, bone);
        if (root) {
            stack.mulPose(Axis.XP.rotationDegrees(pose.pitchDegrees(partialTick)));
            stack.mulPose(Axis.ZP.rotationDegrees(-12.0F * turn));
        } else {
            stack.mulPose(Axis.YP.rotationDegrees(bend));
        }
        RenderUtils.translateAwayFromPivotPoint(stack, bone);
        return true;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull Moop entity) {
        return SaintsDragonsCommon.rl("textures/entity/moop/moop.png");
    }
}
