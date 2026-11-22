package com.leon.saintsdragons.client.renderer.block;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.block.DragonFeedingBowlBlock;
import com.leon.saintsdragons.common.block.DragonFeedingBowlBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class DragonFeedingBowlRenderer implements BlockEntityRenderer<DragonFeedingBowlBlockEntity> {
    public static final ResourceLocation FOOD_MODEL = SaintsDragonsCommon.rl("block/dragon_feeding_bowl_food");
    private static final float FOOD_BASE_Y = 9.0F / 16.0F;
    private static final float FULL_FOOD_HEIGHT = 7.0F;

    private final BlockRenderDispatcher blocks;

    public DragonFeedingBowlRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(DragonFeedingBowlBlockEntity bowl, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        var state = bowl.getBlockState();
        int meals = state.getValue(DragonFeedingBowlBlock.MEALS);
        if (meals == 0) return;

        // The lowest pixel sits inside the tray. Only the six pixels above its lip fill with meals.
        float height = 1.0F + meals / (float) DragonFeedingBowlBlock.MEALS_PER_PIXEL;
        var model = blocks.getBlockModelShaper().getModelManager().getModel(FOOD_MODEL);
        poses.pushPose();
        poses.translate(0.0F, FOOD_BASE_Y, 0.0F);
        poses.scale(1.0F, height / FULL_FOOD_HEIGHT, 1.0F);
        poses.translate(0.0F, -FOOD_BASE_Y, 0.0F);
        blocks.getModelRenderer().renderModel(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                state, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        poses.popPose();
    }
}
