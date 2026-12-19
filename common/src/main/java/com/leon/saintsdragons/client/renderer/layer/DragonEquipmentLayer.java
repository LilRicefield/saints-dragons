package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class DragonEquipmentLayer<T extends DragonEntity> extends GeoRenderLayer<T> {
    private final Predicate<T> visible;
    private final ResourceLocation texture;
    private final ToIntFunction<T> tint;

    public DragonEquipmentLayer(GeoRenderer<T> renderer, Predicate<T> visible, ResourceLocation texture) {
        this(renderer, visible, texture, ignored -> 0xffffff);
    }

    public DragonEquipmentLayer(GeoRenderer<T> renderer, Predicate<T> visible, ResourceLocation texture,
                                ToIntFunction<T> tint) {
        super(renderer);
        this.visible = visible;
        this.texture = texture;
        this.tint = tint;
    }

    @Override
    public void render(
            @NotNull PoseStack poseStack,
            T animatable,
            BakedGeoModel bakedModel,
            @NotNull RenderType renderType,
            @NotNull MultiBufferSource bufferSource,
            @NotNull VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        if (!visible.test(animatable)) {
            return;
        }

        draw(getRenderer(), poseStack, animatable, bakedModel, bufferSource, partialTick, packedLight,
                texture, tint.applyAsInt(animatable));
    }

    static <T extends DragonEntity> void draw(GeoRenderer<T> renderer, PoseStack poseStack, T animatable,
                                              BakedGeoModel bakedModel, MultiBufferSource bufferSource,
                                              float partialTick, int packedLight, ResourceLocation texture, int rgb) {
        RenderType equipmentRenderType = RenderType.entityCutoutNoCull(texture);
        VertexConsumer equipmentBuffer = bufferSource.getBuffer(equipmentRenderType);
        renderer.reRender(
                bakedModel,
                poseStack,
                bufferSource,
                animatable,
                equipmentRenderType,
                equipmentBuffer,
                partialTick,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                ((rgb >> 16) & 0xff) / 255.0F,
                ((rgb >> 8) & 0xff) / 255.0F,
                (rgb & 0xff) / 255.0F,
                1.0F
        );
    }
}
