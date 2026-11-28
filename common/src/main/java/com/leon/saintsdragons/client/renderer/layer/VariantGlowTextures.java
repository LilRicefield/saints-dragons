package com.leon.saintsdragons.client.renderer.layer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

final class VariantGlowTextures {
    private final ResourceProvider resources;
    private final String suffix;
    private final Map<ResourceLocation, Masks> bySkin = new HashMap<>();

    VariantGlowTextures(ResourceProvider resources, String suffix) {
        this.resources = resources;
        this.suffix = suffix;
    }

    @Nullable
    ResourceLocation get(ResourceLocation skin, boolean female) {
        Masks masks = bySkin.computeIfAbsent(skin, this::load);
        ResourceLocation specific = female ? masks.female() : masks.male();
        return specific != null ? specific : masks.shared();
    }

    private Masks load(ResourceLocation skin) {
        String path = skin.getPath();
        String stem = path.substring(0, path.length() - ".png".length());
        String maskPath = stem + suffix;
        String maskStem = maskPath.substring(0, maskPath.length() - ".png".length());
        ResourceLocation female = ifPresent(skin.withPath(maskStem + "_female.png"));
        if (female == null) {
            // Older packs place "_female" before the layer name.
            female = ifPresent(skin.withPath(stem + "_female" + suffix));
        }
        return new Masks(ifPresent(skin.withPath(maskPath)), ifPresent(skin.withPath(maskStem + "_male.png")), female);
    }

    @Nullable
    private ResourceLocation ifPresent(ResourceLocation mask) {
        return resources.getResource(mask).isPresent() ? mask : null;
    }

    private record Masks(@Nullable ResourceLocation shared, @Nullable ResourceLocation male,
                         @Nullable ResourceLocation female) {}
}
