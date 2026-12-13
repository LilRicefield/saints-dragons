package com.leon.saintsdragons.client.renderer.raevyx;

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

final class RaevyxArmorTextures extends SimpleTexture {
    static final ResourceLocation ORIGINAL = SaintsDragonsCommon.rl("textures/entity/raevyx/raevyx_armor.png");
    static final ResourceLocation FIXED_COLORS = SaintsDragonsCommon.rl("generated/entity/raevyx/armor_fixed.png");
    static final List<ResourceLocation> SHADE_MASKS = IntStream.range(0, RaevyxArmorPalette.SHADE_COUNT)
            .mapToObj(shade -> SaintsDragonsCommon.rl("generated/entity/raevyx/armor_shade_" + shade + ".png"))
            .toList();

    private final int shade;

    private RaevyxArmorTextures(int shade) {
        super(ORIGINAL);
        this.shade = shade;
    }

    static void ensureLoaded() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        register(textures, FIXED_COLORS, -1);
        for (int shade = 0; shade < SHADE_MASKS.size(); shade++) {
            register(textures, SHADE_MASKS.get(shade), shade);
        }
    }

    private static void register(TextureManager textures, ResourceLocation location, int shade) {
        if (textures.getTexture(location, null) == null) {
            textures.register(location, new RaevyxArmorTextures(shade));
        }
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
                    if (RaevyxArmorPalette.shadeIndex(rgb) != shade) {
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
