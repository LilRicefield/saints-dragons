package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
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

        add(entries,
                SaintsDragonsCommon.rl("raevyx"),
                ModEntities.RAEVYX,
                ModTags.Biomes.HAS_RAEVYX,
                MobCategory.CREATURE,
                () -> !SaintsDragonsConfig.isRaevyxSpawningEnabled()
                        || SaintsDragonsConfig.isRaevyxCustomSpawningEnabled()
                        ? 0 : SaintsDragonsConfig.RAEVYX_SPAWN_WEIGHT.get(),
                () -> SaintsDragonsConfig.RAEVYX_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.RAEVYX_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("stegonaut"),
                ModEntities.STEGONAUT,
                ModTags.Biomes.HAS_STEGONAUT,
                MobCategory.CREATURE,
                () -> !SaintsDragonsConfig.isStegonautSpawningEnabled()
                        || SaintsDragonsConfig.isStegonautCustomSpawningEnabled()
                        ? 0 : SaintsDragonsConfig.STEGONAUT_SPAWN_WEIGHT.get(),
                () -> SaintsDragonsConfig.STEGONAUT_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.STEGONAUT_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("cindervane"),
                ModEntities.CINDERVANE,
                ModTags.Biomes.HAS_CINDERVANE,
                MobCategory.CREATURE,
                () -> SaintsDragonsConfig.isCindervaneSpawningEnabled()
                        ? SaintsDragonsConfig.CINDERVANE_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.CINDERVANE_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.CINDERVANE_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("hakuguma"),
                ModEntities.HAKUGUMA,
                ModTags.Biomes.HAS_HAKUGUMA,
                MobCategory.CREATURE,
                () -> SaintsDragonsConfig.isHakugumaSpawningEnabled()
                        ? SaintsDragonsConfig.HAKUGUMA_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.HAKUGUMA_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.HAKUGUMA_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("atroxiia"),
                ModEntities.ATROXIIA,
                ModTags.Biomes.HAS_ATROXIIA,
                MobCategory.CREATURE,
                () -> SaintsDragonsConfig.isAtroxiiaSpawningEnabled()
                        ? SaintsDragonsConfig.ATROXIIA_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.ATROXIIA_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.ATROXIIA_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("volitans"),
                ModEntities.VOLITANS,
                ModTags.Biomes.HAS_VOLITANS_FALLBACK,
                MobCategory.CREATURE,
                () -> !SaintsDragonsConfig.isVolitansSpawningEnabled()
                        || SaintsDragonsConfig.isVolitansCustomSpawningEnabled()
                        ? 0 : SaintsDragonsConfig.VOLITANS_SPAWN_WEIGHT.get(),
                () -> SaintsDragonsConfig.VOLITANS_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.VOLITANS_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("nulljaw"),
                ModEntities.NULLJAW,
                ModTags.Biomes.HAS_NULLJAW,
                MobCategory.MONSTER,
                () -> SaintsDragonsConfig.isNulljawSpawningEnabled()
                        ? SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE.get());

        add(entries,
                SaintsDragonsCommon.rl("sylvestria"),
                ModEntities.SYLVESTRIA,
                ModTags.Biomes.HAS_SYLVESTRIA,
                MobCategory.CREATURE,
                () -> SaintsDragonsConfig.isSylvestriaSpawningEnabled()
                        ? SaintsDragonsConfig.SYLVESTRIA_SPAWN_WEIGHT.get() : 0,
                () -> SaintsDragonsConfig.SYLVESTRIA_MIN_GROUP_SIZE.get(),
                () -> SaintsDragonsConfig.SYLVESTRIA_MAX_GROUP_SIZE.get());

        return List.copyOf(entries);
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
            IntSupplier maxGroupSize
    ) {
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
