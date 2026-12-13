package com.leon.saintsdragons.client.renderer.raevyx;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;

public final class RaevyxArmorPalette {
    private static final int[] PAINTED_SHADES = {0x2d2222, 0x412121, 0x6b2020, 0x991616};
    public static final int SHADE_COUNT = PAINTED_SHADES.length;
    private static final int RED_DYE = redDyeColor();
    private static final float[] RED_HSB = toHsb(RED_DYE);
    private static final float NEUTRAL_SATURATION = 0.15F;

    private RaevyxArmorPalette() {
    }

    public static int dyeColor(ItemStack stack) {
        return stack.getItem() instanceof DyeableLeatherItem dyeable && dyeable.hasCustomColor(stack)
                ? dyeable.getColor(stack) & 0xffffff : -1;
    }

    static boolean usesPaintedColors(int dye) {
        return dye == -1 || dye == RED_DYE;
    }

    static int shadeIndex(int rgb) {
        for (int i = 0; i < SHADE_COUNT; i++) {
            if (PAINTED_SHADES[i] == rgb) return i;
        }
        return -1;
    }

    public static int color(int shade, int dye) {
        int painted = PAINTED_SHADES[shade];
        if (usesPaintedColors(dye)) return painted;

        float[] original = toHsb(painted);
        float[] chosen = toHsb(dye);
        float hue = original[0] + chosen[0] - RED_HSB[0];
        float saturation = chosen[1] <= NEUTRAL_SATURATION
                ? 0.0F : Math.min(1.0F, original[1] * chosen[1] / RED_HSB[1]);
        float brightness = Math.min(1.0F, original[2] * chosen[2] / RED_HSB[2]);
        return Color.HSBtoRGB(hue, saturation, brightness) & 0xffffff;
    }

    private static int redDyeColor() {
        float[] channels = DyeColor.RED.getTextureDiffuseColors();
        return (int) (channels[0] * 255.0F) << 16
                | (int) (channels[1] * 255.0F) << 8
                | (int) (channels[2] * 255.0F);
    }

    private static float[] toHsb(int rgb) {
        return Color.RGBtoHSB((rgb >>> 16) & 0xff, (rgb >>> 8) & 0xff, rgb & 0xff, null);
    }
}
