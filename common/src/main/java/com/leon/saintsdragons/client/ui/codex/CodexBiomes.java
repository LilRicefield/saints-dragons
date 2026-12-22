package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.common.world.DragonBiomeMatcher;
import com.leon.saintsdragons.common.world.DragonSpawnRegistry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.biome.Biome;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class CodexBiomes {
    // Roosts
    private static final Map<ResourceLocation, TagKey<Biome>> ROOSTS = Map.of(
            SaintsDragonsCommon.rl("ignivorus"), ModTags.Biomes.HAS_IGNIVORUS_ROOST,
            SaintsDragonsCommon.rl("varasuchus"), ModTags.Biomes.HAS_VARASUCHUS_ROOST,
            SaintsDragonsCommon.rl("hakuguma"), ModTags.Biomes.HAS_HAKUGUMA_ROOST);

    private Set<BiomeSpawnConfig> habitatOnly;
    private boolean dirty;
    private String lastSpecies;
    private Set<ResourceLocation> lastIds = Set.of();
    private List<Row> rows = List.of();

    record Row(ResourceLocation id, List<FormattedCharSequence> lines) {
    }

    void updateHabitats(Set<BiomeSpawnConfig> habitatOnly) {
        this.habitatOnly = habitatOnly;
        // A /reload can rebind tags in place
        dirty = true;
    }

    List<Row> rows(String species, Font font, int width) {
        var level = Minecraft.getInstance().level;
        if (level == null || habitatOnly == null) {
            return List.of(new Row(null, font.split(Component.translatable("saintsdragons.gui.draconic_codex.loading"), width)));
        }
        if (!dirty && species.equals(lastSpecies)) return rows;
        var registry = level.registryAccess().registryOrThrow(Registries.BIOME);
        var ids = resolve(registry, DragonCodexRegistry.speciesId(species), habitatOnly);
        dirty = false;
        if (!species.equals(lastSpecies) || !ids.equals(lastIds)) {
            lastSpecies = species;
            lastIds = ids;
            rows = ids.stream()
                    .map(id -> Map.entry(id, name(id)))
                    .sorted(Comparator.comparing((Map.Entry<ResourceLocation, Component> e) -> e.getValue().getString(),
                            String.CASE_INSENSITIVE_ORDER).thenComparing(Map.Entry::getKey))
                    .map(e -> new Row(e.getKey(), font.split(e.getValue(), width)))
                    .toList();
        }
        return rows;
    }

    static Set<ResourceLocation> resolve(Registry<Biome> registry, ResourceLocation species,
                                         Set<BiomeSpawnConfig> habitatOnly) {
        Set<ResourceLocation> ids = new HashSet<>();
        for (var entry : DragonSpawnRegistry.getAll()) {
            if (!entry.id().equals(species)) continue;
            var settings = entry.settings();
            var habitat = settings != null && habitatOnly.contains(settings) ? settings.habitat : null;
            collect(registry, DragonBiomeMatcher.spawnTag(entry.biomeTag(), habitat), ids);
        }
        var roost = ROOSTS.get(species);
        if (roost != null) collect(registry, roost, ids);
        return ids;
    }

    private static void collect(Registry<Biome> registry, TagKey<Biome> tag, Set<ResourceLocation> ids) {
        for (var biome : registry.getTagOrEmpty(tag)) {
            if (DragonBiomeMatcher.isAllowed(biome, tag)) {
                biome.unwrapKey().ifPresent(key -> ids.add(key.location()));
            }
        }
    }

    static Component name(ResourceLocation id) {
        StringBuilder fallback = new StringBuilder();
        for (String word : id.getPath().split("[_./-]+")) {
            if (word.isEmpty()) continue;
            if (!fallback.isEmpty()) fallback.append(' ');
            fallback.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return Component.translatableWithFallback(Util.makeDescriptionId("biome", id), fallback.toString());
    }
}
