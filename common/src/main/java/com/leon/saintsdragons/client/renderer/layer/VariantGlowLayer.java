package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public class VariantGlowLayer<T extends DragonEntity> extends DragonRepaintLayer<T> {
    private final VariantGlowTextures textures;

    public VariantGlowLayer(GeoRenderer<T> renderer) {
        this(renderer, "_always_emissive.png");
    }

    protected VariantGlowLayer(GeoRenderer<T> renderer, String suffix) {
        super(renderer);
        textures = new VariantGlowTextures(Minecraft.getInstance().getResourceManager(), suffix);
    }

    protected float getGlowAlpha(T dragon, float partialTick) {
        return dragon.isBaby() ? 0.0F : 1.0F;
    }

    @Nullable
    protected ResourceLocation getFallbackTexture(T dragon) {
        return null;
    }

    @Override
    public void render(PoseStack poseStack, T dragon, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        float alpha = getGlowAlpha(dragon, partialTick);
        if (alpha <= 0.0F) {
            return;
        }
        ResourceLocation mask = dragon.isBaby() ? null
                : textures.get(dragon.getCustomAdultTextureResource(false), dragon.isFemale());
        ResourceLocation texture = mask != null ? mask : getFallbackTexture(dragon);
        if (texture == null) {
            return;
        }
        repaint(paintedFaces(model, texture), RenderType.entityTranslucent(texture), poseStack, dragon, model, buffers,
                partialTick, LightTexture.FULL_BRIGHT, 0xffffff, alpha);
    }
}
