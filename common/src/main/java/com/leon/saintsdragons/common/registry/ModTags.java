package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    private ModTags() {
    }

    public static final class EntityTypes {
        public static final TagKey<EntityType<?>> DRAGONS = tag("dragons");
        public static final TagKey<EntityType<?>> RIDEABLE_DRAGONS = tag("rideable_dragons");
        public static final TagKey<EntityType<?>> TAMEABLE_DRAGONS = tag("tameable_dragons");
        public static final TagKey<EntityType<?>> FLYING_DRAGONS = tag("flying_dragons");
        public static final TagKey<EntityType<?>> GROUNDED_DRAGONS = tag("grounded_dragons");
        public static final TagKey<EntityType<?>> SWIMMING_DRAGONS = tag("swimming_dragons");
        public static final TagKey<EntityType<?>> CARNIVORE_HUNT_PREY = tag("hunt_prey/carnivore");
        public static final TagKey<EntityType<?>> PISCIVORE_HUNT_PREY = tag("hunt_prey/piscivore");
        public static final TagKey<EntityType<?>> CINDERVANE_HUNT_PREY = tag("hunt_prey/cindervane");
        public static final TagKey<EntityType<?>> IGNIVORUS_HUNT_PREY = tag("hunt_prey/ignivorus");
        public static final TagKey<EntityType<?>> RAEVYX_HUNT_PREY = tag("hunt_prey/raevyx");
        public static final TagKey<EntityType<?>> VARASUCHUS_HUNT_PREY = tag("hunt_prey/varasuchus");
        public static final TagKey<EntityType<?>> VOLITANS_HUNT_PREY = tag("hunt_prey/volitans");
        public static final TagKey<EntityType<?>> SYLVESTRIA_HUNT_PREY = tag("hunt_prey/sylvestria");
        public static final TagKey<EntityType<?>> ATROXIIA_HUNT_PREY = tag("hunt_prey/atroxiia");
        public static final TagKey<EntityType<?>> HAKUGUMA_HUNT_PREY = tag("hunt_prey/hakuguma");
        public static final TagKey<EntityType<?>> SYLVESTRIA_THREATS = tag("threats/sylvestria");
        public static final TagKey<EntityType<?>> IMMUNE_TO_ELECTRICITY = tag("immune_to/electricity");
        public static final TagKey<EntityType<?>> IMMUNE_TO_FIRE = tag("immune_to/fire");
        public static final TagKey<EntityType<?>> IMMUNE_TO_POISON = tag("immune_to/poison");

        private EntityTypes() {
        }

        private static TagKey<EntityType<?>> tag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, SaintsDragonsCommon.rl(name));
        }
    }

    public static final class Items {
        public static final TagKey<Item> DRAGON_FOODS = tag("dragon_foods");
        public static final TagKey<Item> DRAGON_EGGS = tag("dragon_eggs");
        public static final TagKey<Item> ATROXIIA_EGGS = tag("eggs/atroxiia");
        public static final TagKey<Item> SYLVESTRIA_EGGS = tag("eggs/sylvestria");
        public static final TagKey<Item> HAKUGUMA_EGGS = tag("eggs/hakuguma");
        public static final TagKey<Item> CINDERVANE_EGGS = tag("eggs/cindervane");
        public static final TagKey<Item> IGNIVORUS_EGGS = tag("eggs/ignivorus");
        public static final TagKey<Item> RAEVYX_EGGS = tag("eggs/raevyx");
        public static final TagKey<Item> STEGONAUT_EGGS = tag("eggs/stegonaut");
        public static final TagKey<Item> VARASUCHUS_EGGS = tag("eggs/varasuchus");
        public static final TagKey<Item> VOLITANS_EGGS = tag("eggs/volitans");
        public static final TagKey<Item> DRAGON_BINDERS = tag("dragon_binders");
        public static final TagKey<Item> DRAGON_BRUSHES = tag("dragon_brushes");
        public static final TagKey<Item> DRAGON_PARTS = tag("dragon_parts");
        public static final TagKey<Item> DRAGON_DROPS = tag("dragon_drops");
        public static final TagKey<Item> DRAGON_SPAWN_EGGS = tag("dragon_spawn_eggs");
        public static final TagKey<Item> WORLDROOT_TOOLS = tag("worldroot_tools");
        public static final TagKey<Item> ATROXIIA_FOODS = tag("foods/atroxiia");
        public static final TagKey<Item> CINDERVANE_FOODS = tag("foods/cindervane");
        public static final TagKey<Item> HAKUGUMA_FOODS = tag("foods/hakuguma");
        public static final TagKey<Item> IGNIVORUS_FOODS = tag("foods/ignivorus");
        public static final TagKey<Item> NULLJAW_FOODS = tag("foods/nulljaw");
        public static final TagKey<Item> RAEVYX_FOODS = tag("foods/raevyx");
        public static final TagKey<Item> STEGONAUT_FOODS = tag("foods/stegonaut");
        public static final TagKey<Item> VARASUCHUS_FOODS = tag("foods/varasuchus");
        public static final TagKey<Item> VOLITANS_FOODS = tag("foods/volitans");
        public static final TagKey<Item> SYLVESTRIA_FOODS = tag("foods/sylvestria");
        public static final TagKey<Item> HEARTY_DRAGON_MEAL_EGGS = tag("hearty_dragon_meal/eggs");
        public static final TagKey<Item> HEARTY_DRAGON_MEAL_RAW_FISHES = tag("hearty_dragon_meal/raw_fishes");
        public static final TagKey<Item> DRACONIC_CRUCIBLE_FUEL_LEVEL_1 =
                tag("draconic_crucible/fuels/level_1");
        public static final TagKey<Item> DRACONIC_CRUCIBLE_FUEL_LEVEL_2 =
                tag("draconic_crucible/fuels/level_2");
        public static final TagKey<Item> DRACONIC_CRUCIBLE_FUEL_LEVEL_3 =
                tag("draconic_crucible/fuels/level_3");
        public static final TagKey<Item> DRACONIC_CRUCIBLE_VANILLA_SMELTING_BLACKLIST =
                tag("draconic_crucible/vanilla_smelting_blacklist");

        private Items() {
        }

        private static TagKey<Item> tag(String name) {
            return TagKey.create(Registries.ITEM, SaintsDragonsCommon.rl(name));
        }
    }

    public static final class Blocks {
        public static final TagKey<Block> DRAGON_EGGS = tag("dragon_eggs");
        public static final TagKey<Block> ATROXIIA_EGGS = tag("eggs/atroxiia");
        public static final TagKey<Block> SYLVESTRIA_EGGS = tag("eggs/sylvestria");
        public static final TagKey<Block> HAKUGUMA_EGGS = tag("eggs/hakuguma");
        public static final TagKey<Block> CINDERVANE_EGGS = tag("eggs/cindervane");
        public static final TagKey<Block> IGNIVORUS_EGGS = tag("eggs/ignivorus");
        public static final TagKey<Block> RAEVYX_EGGS = tag("eggs/raevyx");
        public static final TagKey<Block> STEGONAUT_EGGS = tag("eggs/stegonaut");
        public static final TagKey<Block> VARASUCHUS_EGGS = tag("eggs/varasuchus");
        public static final TagKey<Block> VOLITANS_EGGS = tag("eggs/volitans");

        private Blocks() {
        }

        private static TagKey<Block> tag(String name) {
            return TagKey.create(Registries.BLOCK, SaintsDragonsCommon.rl(name));
        }
    }

    public static final class Biomes {
        public static final TagKey<Biome> HAS_ATROXIIA = tag("has_atroxiia");
        public static final TagKey<Biome> ATROXIIA_EXCLUDED_BIOMES = tag("atroxiia_excluded_biomes");
        public static final TagKey<Biome> HAS_CINDERVANE = tag("has_cindervane");
        public static final TagKey<Biome> CINDERVANE_COLD_BIOMES = tag("cindervane_cold_biomes");
        public static final TagKey<Biome> HAS_SYLVESTRIA = tag("has_sylvestria");
        public static final TagKey<Biome> SYLVESTRIA_COLD_BIOMES = tag("sylvestria_cold_biomes");
        public static final TagKey<Biome> COLD_DRAGON_SPAWN_BIOMES = tag("cold_dragon_spawn_biomes");
        public static final TagKey<Biome> COLD_DRAGON_BREEDING_BIOMES = tag("cold_dragon_breeding_biomes");
        public static final TagKey<Biome> HAS_IVY_HOUSE = tag("has_ivy_house");
        public static final TagKey<Biome> HAS_NULLJAW = tag("has_nulljaw");
        public static final TagKey<Biome> HAS_DRACONIAN_NUCLEUS = tag("has_draconian_nucleus");
        public static final TagKey<Biome> HAS_RAEVYX = tag("has_raevyx");
        public static final TagKey<Biome> HAS_STEGONAUT = tag("has_stegonaut");
        public static final TagKey<Biome> HAS_STEGONAUT_CAVES = tag("has_stegonaut_caves");
        public static final TagKey<Biome> HAS_VOLITANS = tag("has_volitans");
        public static final TagKey<Biome> HAS_VOLITANS_FALLBACK = tag("has_volitans_fallback");
        public static final TagKey<Biome> HAS_MOOP = tag("has_moop");
        public static final TagKey<Biome> BARBED_PAGIF_WARM = tag("barbed_pagif_warm");
        public static final TagKey<Biome> HAS_BARBED_PAGIF = tag("has_barbed_pagif");
        public static final TagKey<Biome> HAS_MOSSBACK = tag("has_mossback");
        public static final TagKey<Biome> HAS_DRAGONHEART_ORE = tag("has_dragonheart_ore");
        public static final TagKey<Biome> HAS_DRAGONBLOOM = tag("has_dragonbloom");
        public static final TagKey<Biome> HAS_IGNIVORUS_ROOST = tag("has_igni_roost");
        public static final TagKey<Biome> HAS_VARASUCHUS_ROOST = tag("has_varasuchus_roost");
        public static final TagKey<Biome> HAS_HAKUGUMA = tag("has_hakuguma");
        public static final TagKey<Biome> HAS_HAKUGUMA_ROOST = tag("has_hakuguma_roost");

        private Biomes() {
        }

        private static TagKey<Biome> tag(String name) {
            return TagKey.create(Registries.BIOME, SaintsDragonsCommon.rl(name));
        }
    }
}
