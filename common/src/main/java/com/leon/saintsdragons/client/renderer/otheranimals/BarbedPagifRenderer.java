package com.leon.saintsdragons.client.renderer.otheranimals;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.otheranimals.BarbedPagif;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

public class BarbedPagifRenderer extends GeoEntityRenderer<BarbedPagif> {
    private static final ResourceLocation[] TEXTURES = {
            SaintsDragonsCommon.rl("textures/entity/barbed_pagif/barbed_pagif_temprate.png"),
            SaintsDragonsCommon.rl("textures/entity/barbed_pagif/barbed_pagif_warm.png"),
            SaintsDragonsCommon.rl("textures/entity/barbed_pagif/barbed_pagif_warm_2.png")
    };

    public BarbedPagifRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(SaintsDragonsCommon.rl("barbed_pagif/barbed_pagif")));
        shadowRadius = 0.4F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull BarbedPagif fish) {
        return TEXTURES[fish.getVariant()];
    }

    @Override
    public void renderRecursively(PoseStack stack, BarbedPagif fish, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer vertices, boolean reRender,
                                  float partialTick, int light, int overlay, float red, float green,
                                  float blue, float alpha) {
        var pose = fish.swimPose();
        float turn = pose.turn(partialTick);
        float drag = pose.tailDragDegrees(partialTick);
        boolean root = bone.getName().equals("main");
        float bend = switch (bone.getName()) {
            case "head" -> -8 * turn;
            case "body" -> 0.65F * drag;
            case "tail_seg_1Controller" -> 1.2F * drag;
            case "tail_seg_2Controller" -> 1.7F * drag;
            case "barbController" -> 2.0F * drag;
            default -> 0;
        };
        boolean transform = fish.isAlive() && (root || bend != 0);
        if (transform) {
            stack.pushPose();
            RenderUtils.translateToPivotPoint(stack, bone);
            if (root) {
                stack.mulPose(Axis.XP.rotationDegrees(pose.pitchDegrees(partialTick)));
                stack.mulPose(Axis.ZP.rotationDegrees(fish.isInWaterOrBubble() ? -12 * turn : 90));
            } else {
                stack.mulPose(Axis.YP.rotationDegrees(bend));
            }
            RenderUtils.translateAwayFromPivotPoint(stack, bone);
        }
        super.renderRecursively(stack, fish, bone, type, buffers, vertices, reRender, partialTick,
                light, overlay, red, green, blue, alpha);
        if (transform) stack.popPose();
    }
}
