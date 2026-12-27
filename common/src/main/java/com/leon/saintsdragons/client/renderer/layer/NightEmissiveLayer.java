package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoRenderer;

public class NightEmissiveLayer<T extends DragonEntity> extends VariantGlowLayer<T> {
    private static final long DUSK_START = 12000L;
    private static final long NIGHT_FULL = 13000L;
    private static final long NIGHT_FADE = 22500L;
    private static final long DAWN_END = 23500L;

    public NightEmissiveLayer(GeoRenderer<T> renderer) {
        super(renderer, "_emissive.png");
    }

    @Override
    protected float getGlowAlpha(T dragon, float partialTick) {
        float alpha = dragon.isBaby() ? 0.0F : getNightAlpha(dragon);
        return alpha <= 0.01F ? 0.0F : alpha;
    }

    @Override
    @Nullable
    protected ResourceLocation getFallbackTexture(T dragon) {
        if (dragon.hasCustomTextureVariant() && !allowCustomTextureVariantEmissive(dragon) && !isVariantSkinMissing(dragon)) {
            return null;
        }
        return getEmissiveTexture(dragon);
    }

    @Nullable
    protected ResourceLocation getEmissiveTexture(T animatable) {
        return null;
    }

    protected boolean allowCustomTextureVariantEmissive(T animatable) {
        return false;
    }

    private static float getNightAlpha(DragonEntity animatable) {
        long dayTime = animatable.level().getDayTime() % 24000L;
        if (dayTime < DUSK_START || dayTime > DAWN_END) {
            return 0.0F;
        }
        if (dayTime < NIGHT_FULL) {
            return Mth.clamp((dayTime - DUSK_START) / (float) (NIGHT_FULL - DUSK_START), 0.0F, 1.0F);
        }
        if (dayTime > NIGHT_FADE) {
            return Mth.clamp((DAWN_END - dayTime) / (float) (DAWN_END - NIGHT_FADE), 0.0F, 1.0F);
        }
        return 1.0F;
    }
}
