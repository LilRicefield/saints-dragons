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
        return female && masks.female() != null ? masks.female() : masks.shared();
    }

    private Masks load(ResourceLocation skin) {
        String path = skin.getPath();
        String stem = path.substring(0, path.length() - ".png".length());
        return new Masks(ifPresent(skin.withPath(stem + suffix)), ifPresent(skin.withPath(stem + "_female" + suffix)));
    }

    @Nullable
    private ResourceLocation ifPresent(ResourceLocation mask) {
        return resources.getResource(mask).isPresent() ? mask : null;
    }

    private record Masks(@Nullable ResourceLocation shared, @Nullable ResourceLocation female) {}
}
