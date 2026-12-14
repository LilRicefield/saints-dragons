package com.leon.saintsdragons.util.version;

import net.minecraft.resources.ResourceLocation;

public final class Ids {
    private Ids() {
    }

    public static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    public static ResourceLocation parse(String text) {
        return new ResourceLocation(text);
    }
}
