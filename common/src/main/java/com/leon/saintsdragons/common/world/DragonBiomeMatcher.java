package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Predicate;

public final class DragonBiomeMatcher {
    private DragonBiomeMatcher() {
    }

    public static boolean isAllowed(Holder<Biome> biome, TagKey<Biome> biomeTag) {
        return biome != null && isAllowed(biome::is, biomeTag);
    }

    public static boolean isAllowed(Predicate<TagKey<Biome>> hasTag, TagKey<Biome> biomeTag) {
        if (hasTag == null || biomeTag == null || !hasTag.test(biomeTag)) return false;
        if (ModTags.Biomes.HAS_CINDERVANE.equals(biomeTag)) return !hasTag.test(ModTags.Biomes.CINDERVANE_COLD_BIOMES);
        return !ModTags.Biomes.HAS_SYLVESTRIA.equals(biomeTag)
                || hasTag.test(BiomeTags.IS_OVERWORLD) && !hasTag.test(ModTags.Biomes.SYLVESTRIA_COLD_BIOMES);
    }
}
