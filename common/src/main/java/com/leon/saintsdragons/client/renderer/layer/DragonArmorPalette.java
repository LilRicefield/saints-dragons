package com.leon.saintsdragons.client.renderer.layer;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;

public enum DragonArmorPalette {
    RAEVYX(DyeColor.RED, 0x2d2222, 0x412121, 0x6b2020, 0x991616),
    VARASUCHUS(DyeColor.WHITE, 0xc4c4c4, 0xdfdfdf, 0xeeeeee, 0xffffff),
    VOLITANS(DyeColor.BLUE, 0x243555, 0x263a60, 0x274275, 0x2c4f91);

    private static final float NEUTRAL_SATURATION = 0.15F;
    private final int[] shades;
    private final int baseDye;
    private final float[] baseHsb;

    DragonArmorPalette(DyeColor dye, int... shades) {
        this.shades = shades;
        float[] channels = dye.getTextureDiffuseColors();
        baseDye = (int) (channels[0] * 255.0F) << 16
                | (int) (channels[1] * 255.0F) << 8
                | (int) (channels[2] * 255.0F);
        baseHsb = toHsb(baseDye);
    }

    public int shadeCount() {
        return shades.length;
    }

    public int itemColor(ItemStack stack, int layer) {
        return layer >= 1 && layer <= shades.length ? color(layer - 1, dyeColor(stack)) : -1;
    }

    public static int dyeColor(ItemStack stack) {
        return stack.getItem() instanceof DyeableLeatherItem dyeable && dyeable.hasCustomColor(stack)
                ? dyeable.getColor(stack) & 0xffffff : -1;
    }

    boolean usesPaintedColors(int dye) {
        return dye == -1 || dye == baseDye;
    }

    int shadeIndex(int rgb) {
        for (int i = 0; i < shades.length; i++) {
            if (shades[i] == rgb) return i;
        }
        return -1;
    }

    public int color(int shade, int dye) {
        int painted = shades[shade];
        if (usesPaintedColors(dye)) return painted;

        float[] original = toHsb(painted);
        float[] chosen = toHsb(dye);
        // Grayscale paint contributes only value. A colored base also contributes hue and saturation.
        boolean neutralBase = baseHsb[1] <= NEUTRAL_SATURATION;
        float hue = neutralBase ? chosen[0] : original[0] + chosen[0] - baseHsb[0];
        float saturation = chosen[1] <= NEUTRAL_SATURATION ? 0.0F
                : neutralBase ? chosen[1] : Math.min(1.0F, original[1] * chosen[1] / baseHsb[1]);
        float brightness = Math.min(1.0F, original[2] * chosen[2] / (neutralBase ? 1.0F : baseHsb[2]));
        return Color.HSBtoRGB(hue, saturation, brightness) & 0xffffff;
    }

    private static float[] toHsb(int rgb) {
        return Color.RGBtoHSB((rgb >>> 16) & 0xff, (rgb >>> 8) & 0xff, rgb & 0xff, null);
    }
}
