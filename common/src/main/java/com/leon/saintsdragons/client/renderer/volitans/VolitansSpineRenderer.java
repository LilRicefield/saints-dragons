package com.leon.saintsdragons.client.renderer.volitans;

import com.leon.saintsdragons.client.model.volitans.VolitansSpineModel;
import com.leon.saintsdragons.server.entity.effect.volitans.VolitansSpineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class VolitansSpineRenderer extends GeoEntityRenderer<VolitansSpineEntity> {
    public VolitansSpineRenderer(EntityRendererProvider.Context context) {
        super(context, new VolitansSpineModel());
        this.shadowRadius = 0.15F;
    }

    @Override
    protected void applyRotations(VolitansSpineEntity entity, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());

        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.translate(0.0D, -0.25D, 0.0D);
    }
}
