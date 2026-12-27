package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

final class DragonArmorTextures {
    private static final long UNUSED_MILLIS = 10_000L;
    private static final Map<ResourceLocation, DyedArmor> LOADED = new HashMap<>();
    final ResourceLocation original;
    private final DragonArmorPalette palette;
    private final Function<Integer, ResourceLocation> dyedLocation;

    DragonArmorTextures(String species, DragonArmorPalette palette) {
        this.palette = palette;
        original = SaintsDragonsCommon.rl("textures/entity/" + species + "/" + species + "_armor.png");
        dyedLocation = Util.memoize(dye -> SaintsDragonsCommon.rl(
                "generated/entity/" + species + "/armor_" + Integer.toHexString(dye) + ".png"));
    }

    ResourceLocation forDye(int dye) {
        if (palette.usesPaintedColors(dye)) {
            return original;
        }
        ResourceLocation location = dyedLocation.apply(dye);
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        DyedArmor armor = LOADED.get(location);
        if (armor == null || textures.getTexture(location, null) == null) {
            releaseUnused(textures);
            armor = new DyedArmor(original, palette, dye);
            LOADED.put(location, armor);
            textures.register(location, armor);
        }
        armor.lastUsed = Util.getMillis();
        return location;
    }

    private static void releaseUnused(TextureManager textures) {
        long now = Util.getMillis();
        LOADED.entrySet().removeIf(entry -> {
            DyedArmor armor = entry.getValue();
            if (now - armor.lastUsed < UNUSED_MILLIS) {
                return false;
            }
            if (textures.getTexture(entry.getKey(), null) == armor) {
                textures.release(entry.getKey());
            }
            return true;
        });
    }

    private static final class DyedArmor extends SimpleTexture {
        private final DragonArmorPalette palette;
        private final int dye;
        private long lastUsed;

        DyedArmor(ResourceLocation original, DragonArmorPalette palette, int dye) {
            super(original);
            this.palette = palette;
            this.dye = dye;
        }

        @Override
        protected TextureImage getTextureImage(ResourceManager resources) {
            TextureImage texture = super.getTextureImage(resources);
            int[] colors = IntStream.range(0, palette.shadeCount()).map(shade -> palette.color(shade, dye)).toArray();
            try {
                var image = texture.getImage();
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int pixel = image.getPixelRGBA(x, y);
                        int alpha = FastColor.ABGR32.alpha(pixel);
                        if (alpha == 0) continue;
                        int rgb = FastColor.ABGR32.red(pixel) << 16 | FastColor.ABGR32.green(pixel) << 8
                                | FastColor.ABGR32.blue(pixel);
                        int shade = palette.shadeIndex(rgb);
                        if (shade >= 0) {
                            int color = colors[shade];
                            image.setPixelRGBA(x, y, FastColor.ABGR32.color(alpha,
                                    color & 0xff, color >> 8 & 0xff, color >> 16 & 0xff));
                        }
                    }
                }
            } catch (IOException ignored) {
                // SimpleTexture reports the original load error
            }
            return texture;
        }

    }
}
