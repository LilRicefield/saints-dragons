package com.leon.saintsdragons.client.renderer.layer.ignivorus;

import com.leon.saintsdragons.client.renderer.layer.VariantGlowLayer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusSkyfallAbility;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoRenderer;

public class IgnivorusGlowLayer extends VariantGlowLayer<Ignivorus> {
    private static final ResourceLocation GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/ignivorus/ignivorus_glow.png");
    private static final ResourceLocation FEMALE_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/ignivorus/ignivorus_glow_female.png");
    private static final ResourceLocation CRIMSON_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/ignivorus/crimson_ignivorus_glow.png");
    private static final ResourceLocation IVORY_GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/ignivorus/ignivorus_ivory_glow.png");

    public IgnivorusGlowLayer(GeoRenderer<Ignivorus> renderer) {
        super(renderer, "_glow.png");
    }

    @Override
    protected float getGlowAlpha(Ignivorus animatable, float partialTick) {
        boolean isBreathingFire = animatable.isBreathingFire();
        boolean isChargingFireball = animatable.isChargingFireball();
        float skyfallGlow = skyfallGlow(animatable.getSkyfallElapsedTicks(partialTick));

        if (!isBreathingFire && !isChargingFireball && skyfallGlow <= 0.0F) {
            return 0.0F;
        }

        float ticks = animatable.tickCount + partialTick;
        float alpha;

        if (isChargingFireball) {
            int chargeLevel = animatable.getFireballChargeLevel();
            float chargeIntensity = chargeLevel / 3.0f;
            float pulseSpeed = 0.15f + (chargeLevel * 0.1f);
            float pulse = 0.5f + 0.5f * Mth.sin(ticks * pulseSpeed);
            alpha = chargeIntensity * (0.4f + 0.6f * pulse);
            if (chargeLevel == 3) {
                float rapidPulse = 0.8f + 0.2f * Mth.sin(ticks * 0.8f);
                alpha = Math.min(1.0f, alpha * rapidPulse * 1.2f);
            }
        } else if (isBreathingFire) {
            float pulse = 0.5f + 0.5f * Mth.sin(ticks * 0.2f);
            float streamProgress = animatable.getFireBreathProgress() / 40.0f;
            alpha = Mth.clamp(streamProgress, 0.0f, 1.0f) * (0.35f + 0.65f * pulse);
        } else {
            alpha = 0.0F;
        }
        alpha = Math.max(alpha, skyfallGlow);

        return alpha <= 0.01F ? 0.0F : alpha;
    }

    private static float skyfallGlow(float elapsed) {
        if (elapsed < 0.0F) return 0.0F;
        float afterExplosion = elapsed - IgnivorusSkyfallAbility.SKYFALL_EXPLOSION_TICK;
        if (afterExplosion < 0.0F) {
            float buildup = Mth.clamp(1.0F + afterExplosion / 60.0F, 0.0F, 1.0F);
            return buildup * buildup * (3.0F - 2.0F * buildup);
        }
        float fade = Mth.clamp((120.0F - afterExplosion) / 30.0F, 0.0F, 1.0F);
        fade = fade * fade * (3.0F - 2.0F * fade);
        float pulse = 0.5F + 0.5F * Mth.cos(afterExplosion * Mth.TWO_PI / 30.0F);
        return (0.08F + 0.92F * pulse) * fade;
    }

    @Override
    protected ResourceLocation getFallbackTexture(Ignivorus animatable) {
        if (animatable.getTextureVariant() == Ignivorus.VARIANT_IVORY) {
            return IVORY_GLOW_TEXTURE;
        }
        if (animatable.getTextureVariant() == Ignivorus.VARIANT_CRIMSON) {
            return CRIMSON_GLOW_TEXTURE;
        }
        return animatable.isFemale() ? FEMALE_GLOW_TEXTURE : GLOW_TEXTURE;
    }
}
