package com.leon.saintsdragons.common.particle.raevyx;

public record RaevyxVfxColor(float red, float green, float blue) {
    public static final int DEFAULT = 0xFF0000;
    public static final int NIGHT_GOLD = 0xFFBF26;

    public static RaevyxVfxColor fromRgb(int rgb) {
        return new RaevyxVfxColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
    }
}
