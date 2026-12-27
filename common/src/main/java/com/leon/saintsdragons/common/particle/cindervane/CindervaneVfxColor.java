package com.leon.saintsdragons.common.particle.cindervane;

import net.minecraft.util.Mth;

public record CindervaneVfxColor(float red, float green, float blue) {
    public static final int DEFAULT = 0xFF7A14;
    public static final int ALBINO_BLUE = 0x147AFF;

    public static CindervaneVfxColor fromRgb(int rgb) {
        return new CindervaneVfxColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
    }

    public CindervaneVfxColor shade(Shade shade) {
        return new CindervaneVfxColor(shade.apply(red), shade.apply(green), shade.apply(blue));
    }

    public enum Shade {
        FIRE(1.0F, 0.48F, 0.08F),
        DARK_FIRE(0.75F, 0.25F, 0.035F),
        SPEC(1.0F, 0.78F, 0.28F),
        EMBER(1.0F, 0.48F, 0.055F),
        EMITTER(1.0F, 0.72F, 0.16F),
        STAR(1.0F, 0.78F, 0.30F),
        BURST(1.0F, 0.65F, 0.18F);

        private static final float MIDDLE = 0x7A / 255.0F;
        private static final float LOW = 0x14 / 255.0F;

        private final float high;
        private final float middle;
        private final float low;

        Shade(float high, float middle, float low) {
            this.high = high;
            this.middle = middle;
            this.low = low;
        }

        private float apply(float channel) {
            return channel >= MIDDLE
                    ? Mth.map(channel, MIDDLE, 1.0F, middle, high)
                    : Math.max(0.0F, Mth.map(channel, LOW, MIDDLE, low, middle));
        }
    }
}
