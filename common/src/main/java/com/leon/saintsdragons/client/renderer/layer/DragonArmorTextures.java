package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

final class DragonArmorTextures {
    final ResourceLocation original;
    final ResourceLocation fixedColors;
    final List<ResourceLocation> shadeMasks;
    private final DragonArmorPalette palette;

    DragonArmorTextures(String species, DragonArmorPalette palette) {
        this.palette = palette;
        original = SaintsDragonsCommon.rl("textures/entity/" + species + "/" + species + "_armor.png");
        String path = "generated/entity/" + species + "/armor_";
        fixedColors = SaintsDragonsCommon.rl(path + "fixed.png");
        shadeMasks = IntStream.range(0, palette.shadeCount())
                .mapToObj(shade -> SaintsDragonsCommon.rl(path + "shade_" + shade + ".png"))
                .toList();
    }

    void ensureLoaded() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        register(textures, fixedColors, -1);
        for (int shade = 0; shade < shadeMasks.size(); shade++) {
            register(textures, shadeMasks.get(shade), shade);
        }
    }

    private void register(TextureManager textures, ResourceLocation location, int shade) {
        if (textures.getTexture(location, null) == null) {
            textures.register(location, new Mask(original, palette, shade));
        }
    }

    private static final class Mask extends SimpleTexture {
        private final DragonArmorPalette palette;
        private final int shade;

        Mask(ResourceLocation original, DragonArmorPalette palette, int shade) {
            super(original);
            this.palette = palette;
            this.shade = shade;
        }

        @Override
        protected TextureImage getTextureImage(ResourceManager resources) {
            TextureImage texture = super.getTextureImage(resources);
            try {
                var image = texture.getImage();
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int pixel = image.getPixelRGBA(x, y);
                        int alpha = FastColor.ABGR32.alpha(pixel);
                        if (alpha == 0) continue;
                        int rgb = FastColor.ABGR32.red(pixel) << 16 | FastColor.ABGR32.green(pixel) << 8
                                | FastColor.ABGR32.blue(pixel);
                        if (palette.shadeIndex(rgb) != shade) {
                            image.setPixelRGBA(x, y, 0);
                        } else if (shade >= 0) {
                            image.setPixelRGBA(x, y, alpha << 24 | 0xffffff);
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
