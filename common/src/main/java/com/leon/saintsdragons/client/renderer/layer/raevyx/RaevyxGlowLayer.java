package com.leon.saintsdragons.client.renderer.layer.raevyx;

import com.leon.saintsdragons.client.renderer.layer.VariantGlowLayer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoRenderer;

public class RaevyxGlowLayer extends VariantGlowLayer<Raevyx> {
    private static final ResourceLocation GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/raevyx/raevyx_glow.png");
    private static final ResourceLocation FEMALE_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/raevyx/raevyx_female_glow.png");
    private static final ResourceLocation NIGHT_GOLD_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/raevyx/raevyx_night_gold_glow.png");
    private static final ResourceLocation NIGHT_GOLD_FEMALE_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/raevyx/raevyx_night_gold_female_glow.png");

    public RaevyxGlowLayer(GeoRenderer<Raevyx> renderer) {
        super(renderer, "_glow.png");
    }

    @Override
    protected float getGlowAlpha(Raevyx animatable, float partialTick) {
        if (!animatable.isBeamGlowActive()) {
            return 0.0F;
        }

        float ticks = animatable.tickCount + partialTick;
        return 0.5F + 0.5F * Mth.sin(ticks * 0.12F);
    }

    @Override
    protected ResourceLocation getFallbackTexture(Raevyx animatable) {
        if (animatable.getTextureVariant() == Raevyx.VARIANT_NIGHT_GOLD) {
            return animatable.isFemale() ? NIGHT_GOLD_FEMALE_GLOW_TEXTURE : NIGHT_GOLD_GLOW_TEXTURE;
        }
        return animatable.isFemale() ? FEMALE_GLOW_TEXTURE : GLOW_TEXTURE;
    }
}
