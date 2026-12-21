package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Option;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.registry.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class DragonSpawnRegistry {
    private static final List<DragonSpawnEntry> ENTRIES = new ArrayList<>(createEntries());
    private static final List<Consumer<DragonSpawnEntry>> LISTENERS = new ArrayList<>();

    private DragonSpawnRegistry() {
    }

    public static synchronized List<DragonSpawnEntry> getAll() {
        return List.copyOf(ENTRIES);
    }

    public static synchronized void register(DragonSpawnEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (ENTRIES.stream().anyMatch(existing -> existing.id().equals(entry.id()))) {
            throw new IllegalArgumentException("Duplicate dragon spawn entry: " + entry.id());
        }
        ENTRIES.add(entry);
        for (Consumer<DragonSpawnEntry> listener : List.copyOf(LISTENERS)) {
            listener.accept(entry);
        }
    }

    public static synchronized void addRegistrationListener(Consumer<DragonSpawnEntry> listener) {
        Objects.requireNonNull(listener, "listener");
        LISTENERS.add(listener);
        for (DragonSpawnEntry entry : List.copyOf(ENTRIES)) {
            listener.accept(entry);
        }
    }

    private static List<DragonSpawnEntry> createEntries() {
        List<DragonSpawnEntry> entries = new ArrayList<>();

        addTimed(entries, BiomeSpawnConfig.RAEVYX, ModEntities.RAEVYX, ModTags.Biomes.HAS_RAEVYX);

        addTimed(entries, BiomeSpawnConfig.STEGONAUT, ModEntities.STEGONAUT, ModTags.Biomes.HAS_STEGONAUT);

        addTimed(entries, BiomeSpawnConfig.CINDERVANE, ModEntities.CINDERVANE, ModTags.Biomes.HAS_CINDERVANE);

        addTimed(entries, BiomeSpawnConfig.HAKUGUMA, ModEntities.HAKUGUMA, ModTags.Biomes.HAS_HAKUGUMA);

        addTimed(entries, BiomeSpawnConfig.ATROXIIA, ModEntities.ATROXIIA, ModTags.Biomes.HAS_ATROXIIA);

        addTimed(entries, BiomeSpawnConfig.VOLITANS, ModEntities.VOLITANS, ModTags.Biomes.HAS_VOLITANS_FALLBACK);

        add(entries,
                SaintsDragonsCommon.rl("nulljaw"),
                ModEntities.NULLJAW,
                ModTags.Biomes.HAS_NULLJAW,
                MobCategory.MONSTER,
                () -> SaintsDragonsConfig.isNulljawSpawningEnabled()
                        ? SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE.get());

        addTimed(entries, BiomeSpawnConfig.SYLVESTRIA, ModEntities.SYLVESTRIA, ModTags.Biomes.HAS_SYLVESTRIA);

        return List.copyOf(entries);
    }

    private static void addTimed(List<DragonSpawnEntry> entries, BiomeSpawnConfig settings,
                                 Supplier<? extends EntityType<?>> type, TagKey<Biome> biomeTag) {
        entries.add(new DragonSpawnEntry(SaintsDragonsCommon.rl(settings.id), type, biomeTag, MobCategory.CREATURE,
                () -> settings.spawningEnabled().get() ? settings.get(Option.SELECTION_WEIGHT) : 0,
                () -> settings.get(Option.MIN_GROUP_SIZE), () -> settings.get(Option.MAX_GROUP_SIZE), settings));
    }

    private static void add(List<DragonSpawnEntry> entries,
                            ResourceLocation id,
                            Supplier<? extends EntityType<?>> entityType,
                            TagKey<Biome> biomeTag,
                            MobCategory category,
                            IntSupplier weight,
                            IntSupplier minGroupSize,
                            IntSupplier maxGroupSize) {
        entries.add(new DragonSpawnEntry(
                id,
                entityType,
                biomeTag,
                category,
                weight,
                minGroupSize,
                maxGroupSize
        ));
    }

    public record DragonSpawnEntry(
            ResourceLocation id,
            Supplier<? extends EntityType<?>> entityType,
            TagKey<Biome> biomeTag,
            MobCategory category,
            IntSupplier weight,
            IntSupplier minGroupSize,
            IntSupplier maxGroupSize,
            BiomeSpawnConfig settings
    ) {
        public DragonSpawnEntry(ResourceLocation id, Supplier<? extends EntityType<?>> entityType,
                                TagKey<Biome> biomeTag, MobCategory category, IntSupplier weight,
                                IntSupplier minGroupSize, IntSupplier maxGroupSize) {
            this(id, entityType, biomeTag, category, weight, minGroupSize, maxGroupSize, null);
        }

        public DragonSpawnEntry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(entityType, "entityType");
            Objects.requireNonNull(biomeTag, "biomeTag");
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(weight, "weight");
            Objects.requireNonNull(minGroupSize, "minGroupSize");
            Objects.requireNonNull(maxGroupSize, "maxGroupSize");
        }
    }
}
