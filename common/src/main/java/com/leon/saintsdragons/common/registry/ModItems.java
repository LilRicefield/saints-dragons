package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.common.item.*;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.item.tools.DragonheartWeaponTier;
import com.leon.saintsdragons.common.item.tools.ConfiguredWorldrootItems;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.platform.RegistryHelper;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.entity.dragons.Mossback;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.function.Supplier;

public class ModItems {
    public static final RegistryHelper.RegistryWrapper<Item> REGISTER =
            Services.PLATFORM.getRegistryHelper()
                    .create(Registries.ITEM, () -> BuiltInRegistries.ITEM, SaintsDragonsCommon.MOD_ID);

    public static final Supplier<Item> RAEVYX_ARMOR_SET = REGISTER.register("raevyx_armor_set",
            () -> new DragonArmorItem(new Item.Properties(), 20));
    public static final Supplier<Item> VARASUCHUS_ARMOR_SET = REGISTER.register("varasuchus_armor_set",
            () -> new DragonArmorItem(new Item.Properties(), 20));
    public static final Supplier<Item> VOLITANS_ARMOR_SET = REGISTER.register("volitans_armor_set",
            () -> new DragonArmorItem(new Item.Properties(), 20));

    public static final Supplier<Item> RAEVYX_SPAWN_EGG =
            REGISTER.register("raevyx_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.RAEVYX,
                            0x000000, 0x8B0000,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> STEGONAUT_SPAWN_EGG =
            REGISTER.register("stegonaut_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.STEGONAUT,
                            0x9E8B70, 0x7148AC,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> HAKUGUMA_SPAWN_EGG =
            REGISTER.register("hakuguma_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.HAKUGUMA,
                            0xE5DED2, 0x96733E,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> CINDERVANE_SPAWN_EGG =
            REGISTER.register("cindervane_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.CINDERVANE,
                            0xF88017, 0x414F49,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> SYLVESTRIA_SPAWN_EGG =
            REGISTER.register("sylvestria_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.SYLVESTRIA,
                            0x647A42, 0xE2D5A8,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> VARASUCHUS_SPAWN_EGG =
            REGISTER.register("varasuchus_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.VARASUCHUS,
                            0x849B59, 0xE8CE74,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IGNIVORUS_SPAWN_EGG =
            REGISTER.register("ignivorus_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.IGNIVORUS,
                            0x0A0A0A, 0x5A5A5A,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> VOLITANS_SPAWN_EGG =
            REGISTER.register("volitans_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.VOLITANS,
                            0x2E6B7A, 0x9AD0D9,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> NULLJAW_SPAWN_EGG =
            REGISTER.register("nulljaw_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.NULLJAW,
                            0x121118, 0x7E8BA6,
                            new Item.Properties()
                    ));
    public static final Supplier<Item> ATROXIIA_SPAWN_EGG =
            REGISTER.register("atroxiia_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.ATROXIIA,
                            0xFFFFFF, 0x808080,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> MOOP_SPAWN_EGG =
            REGISTER.register("moop_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.MOOP,
                            0x8CC7C8, 0xF2E5B8,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> BARBED_PAGIF_SPAWN_EGG =
            REGISTER.register("barbed_pagif_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.BARBED_PAGIF,
                            0x286957, 0xA7DFB1,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> MOSSBACK_SPAWN_EGG =
            REGISTER.register("mossback_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.MOSSBACK,
                            0x4F6F3A, 0xB7C46A,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> LATCHER_SPAWN_EGG =
            REGISTER.register("latcher_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.LATCHER,
                            0x000000, 0xFFFFFF,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> WINGED_SPAWN_EGG =
            REGISTER.register("winged_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.WINGED,
                            0x000000, 0xFFFFFF,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> WHETTLED_SPAWN_EGG =
            REGISTER.register("whettled_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.WHETTLED,
                            0x000000, 0xFFFFFF,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> DRACONIAN_SWARM_SPAWN_EGG =
            REGISTER.register("draconian_swarm_spawn_egg",
                    () -> Services.PLATFORM.createDraconianSwarmSpawnEgg(
                            ModEntities.LATCHER,
                            0x000000, 0xFFFFFF,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> DRACONIAN_FLESH =
            REGISTER.register("draconian_flesh", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGONBLOOM =
            REGISTER.register("dragonbloom", () -> new DragonbloomItem(new Item.Properties().rarity(Rarity.RARE)));

    public static final Supplier<Item> RAW_DRAGONBLOOM =
            REGISTER.register("raw_dragonbloom", () -> new RawDragonbloomItem(new Item.Properties().rarity(Rarity.RARE)));

    public static final Supplier<Item> DRAGONBLOOM_SEED =
            REGISTER.register("dragonbloom_seed",
                    () -> new ItemNameBlockItem(ModBlocks.DRAGONBLOOM_UNBLOOMED.get(), new Item.Properties()));

    public static final Supplier<Item> DRAGON_SEAL_STONE =
            REGISTER.register("dragon_seal_stone", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGON_BINDER_CORE =
            REGISTER.register("dragon_binder_core", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> RAW_WORLDROOT =
            REGISTER.register("raw_worldroot", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGONHEART_CHUNK =
            REGISTER.register("dragonheart_chunk", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGONHEART_ALLOY =
            REGISTER.register("dragonheart_alloy", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_INGOT =
            REGISTER.register("worldroot_ingot", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_SWORD =
            REGISTER.register("worldroot_sword",
                    () -> new ConfiguredWorldrootItems.Sword(new Item.Properties()));

    public static final Supplier<Item> DRAGON_ARMOR_TEMPLATE =
            REGISTER.register("dragon_armor_template",() -> new Item (new Item.Properties()));

    public static final Supplier<Item> BLOOD_TEMPEST_KATANA =
            REGISTER.register("blood_tempest_katana",
                    () -> Services.PLATFORM.createDragonheartSword(
                            DragonheartWeaponTier.CHUNK, 3, -1.0F, 5.0D, 0.8F,
                            new Item.Properties().rarity(Rarity.RARE)));

    public static final Supplier<Item> DRAGONLORD_SWORD =
            REGISTER.register("dragonlord_sword",
                    () -> Services.PLATFORM.createDragonheartSword(
                            DragonheartWeaponTier.ALLOY, 5, -2.6F, 7.0D, 0.0F,
                            new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final Supplier<Item> WORLDROOT_PICKAXE =
            REGISTER.register("worldroot_pickaxe",
                    () -> new ConfiguredWorldrootItems.Pickaxe(new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_AXE =
            REGISTER.register("worldroot_axe",
                    () -> new ConfiguredWorldrootItems.Axe(new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_SHOVEL =
            REGISTER.register("worldroot_shovel",
                    () -> new ConfiguredWorldrootItems.Shovel(new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_HOE =
            REGISTER.register("worldroot_hoe",
                    () -> new ConfiguredWorldrootItems.Hoe(new Item.Properties()));

    public static final Supplier<Item> IVY_THE_MERCHANT_SPAWN_EGG =
            REGISTER.register("ivy_the_merchant_spawn_egg",
                    () -> Services.PLATFORM.createSpawnEgg(
                            ModEntities.IVY_THE_DRAGON_MERCHANT,
                            0x6B5B4B, 0xC2A27A,
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IVY_HOUSE_MAP =
            REGISTER.register("ivy_house_map",
                    () -> new IvyHouseMapItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final Supplier<Item> IVY_OCTOPUS_PLUSHIE =
            REGISTER.register("ivy_octopus_plushie",
                    () -> new IvyOctopusPlushieItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .rarity(Rarity.RARE)
                    ));

    // Block Items
    public static final Supplier<Item> DRACONIAN_PELLUCIDA =
            REGISTER.register("draconian_pellucida",
                    () -> new BlockItem(ModBlocks.DRACONIAN_PELLUCIDA.get(), new Item.Properties()));

    public static final Supplier<Item> DRACONIAN_NUCLEUS =
            REGISTER.register("draconian_nucleus",
                    () -> new BlockItem(ModBlocks.DRACONIAN_NUCLEUS.get(), new Item.Properties()));

    public static final Supplier<Item> DRACONIC_CRUCIBLE =
            REGISTER.register("draconic_crucible",
                    () -> new BlockItem(ModBlocks.DRACONIC_CRUCIBLE.get(), new Item.Properties()));

    public static final Supplier<Item> DRAGON_FEEDING_BOWL =
            REGISTER.register("dragon_feeding_bowl",
                    () -> new BlockItem(ModBlocks.DRAGON_FEEDING_BOWL.get(), new Item.Properties()));

    public static final Supplier<Item> DRAGONHEART_ORE =
            REGISTER.register("dragonheart_ore",
                    () -> new BlockItem(ModBlocks.DRAGONHEART_ORE.get(), new Item.Properties()));

    public static final Supplier<Item> DRAGONHEART_ALLOY_BLOCK =
            REGISTER.register("dragonheart_alloy_block",
                    () -> new BlockItem(ModBlocks.DRAGONHEART_ALLOY_BLOCK.get(), new Item.Properties()));

    public static final Supplier<Item> DRAGONHEART_BLOCK =
            REGISTER.register("dragonheart_block",
                    () -> new BlockItem(ModBlocks.DRAGONHEART_BLOCK.get(), new Item.Properties()));

    public static final Supplier<Item> DEEPSLATE_WORLDROOT_ORE =
            REGISTER.register("deepslate_worldroot_ore",
                    () -> new BlockItem(ModBlocks.DEEPSLATE_WORLDROOT_ORE.get(), new Item.Properties()));

    public static final Supplier<Item> WORLDROOT_BLOCK =
            REGISTER.register("worldroot_block",
                    () -> new BlockItem(ModBlocks.WORLDROOT_BLOCK.get(), new Item.Properties()));

    public static final Supplier<Item> RAW_WORLDROOT_BLOCK =
            REGISTER.register("raw_worldroot_block",
                    () -> new BlockItem(ModBlocks.RAW_WORLDROOT_BLOCK.get(), new Item.Properties()));

    public static final Supplier<Item> IGNIVORUS_INCUBATOR_BLOCK =
            REGISTER.register("ignivorus_incubator_block",
                    () -> new BlockItem(ModBlocks.IGNIVORUS_INCUBATOR_BLOCK.get(), new Item.Properties()));

    public static final Supplier<Item> RAEVYX_EGG =
            REGISTER.register("raevyx_egg",
                    () -> new DragonEggBlockItem(ModBlocks.RAEVYX_EGG.get()));
    public static final Supplier<Item> RAEVYX_SCALE_BLOCK =
            REGISTER.register("raevyx_scale_block",
                    () -> new BlockItem(ModBlocks.RAEVYX_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> IGNIVORUS_EGG =
            REGISTER.register("ignivorus_egg",
                    () -> new DragonEggBlockItem(ModBlocks.IGNIVORUS_EGG.get()));
    public static final Supplier<Item> IGNIVORUS_SCALE_BLOCK =
            REGISTER.register("ignivorus_scale_block",
                    () -> new BlockItem(ModBlocks.IGNIVORUS_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> CINDERVANE_EGG =
            REGISTER.register("cindervane_egg",
                    () -> new DragonEggBlockItem(ModBlocks.CINDERVANE_EGG.get()));
    public static final Supplier<Item> CIDNERVANE_SCALE_BLOCK =
            REGISTER.register("cindervane_scale_block",
                    () -> new BlockItem(ModBlocks.CINDERVANE_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> VARASUCHUS_EGG =
            REGISTER.register("varasuchus_egg",
                    () -> new DragonEggBlockItem(ModBlocks.VARASUCHUS_EGG.get()));
    public static final Supplier<Item> VARASUCHUS_SCALE_BLOCK =
            REGISTER.register("varasuchus_scale_block",
                    () -> new BlockItem(ModBlocks.VARASUCHUS_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> STEGONAUT_EGG =
            REGISTER.register("stegonaut_egg",
                    () -> new DragonEggBlockItem(ModBlocks.STEGONAUT_EGG.get()));
    public static final Supplier<Item> STEGONAUT_SCALE_BLOCK =
            REGISTER.register("stegonaut_scale_block",
                    () -> new BlockItem(ModBlocks.STEGONAUT_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> VOLITANS_EGG =
            REGISTER.register("volitans_egg",
                    () -> new DragonEggBlockItem(ModBlocks.VOLITANS_EGG.get()));
    public static final Supplier<Item> VOLITANS_SCALE_BLOCK =
            REGISTER.register("volitans_scale_block",
                    () -> new BlockItem(ModBlocks.VOLITANS_SCALE_BLOCK.get(),
                            new Item.Properties()));

    public static final Supplier<Item> ATROXIIA_EGG =
            REGISTER.register("atroxiia_egg",
                    () -> new DragonEggBlockItem(ModBlocks.ATROXIIA_EGG.get()));
    public static final Supplier<Item> SYLVESTRIA_EGG =
            REGISTER.register("sylvestria_egg",
                    () -> new DragonEggBlockItem(ModBlocks.SYLVESTRIA_EGG.get()));
    public static final Supplier<Item> HAKUGUMA_EGG =
            REGISTER.register("hakuguma_egg",
                    () -> new DragonEggBlockItem(ModBlocks.HAKUGUMA_EGG.get()));
    public static final Supplier<Item> HAKUGUMA_SCALE_BLOCK =
            REGISTER.register("hakuguma_scale_block",
                    () -> new BlockItem(ModBlocks.HAKUGUMA_SCALE_BLOCK.get(),
                            new Item.Properties()));
    public static final Supplier<Item> ATROXIIA_SCALE_BLOCK =
            REGISTER.register("atroxiia_scale_block",
                    () -> new BlockItem(ModBlocks.ATROXIIA_SCALE_BLOCK.get(),
                            new Item.Properties()));


    public static final Supplier<Item> DRACONIC_CODEX =
            REGISTER.register("draconic_codex",
                    () -> new DraconicCodexItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    //it's unused but important
    public static final Supplier<Item> DRAGON_ENCOUNTER_ICON =
            REGISTER.register("dragon_encounter_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRACONIAN_NUCLEUS_PARTICLE_ICON =
            REGISTER.register("draconian_nucleus_particle_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGON_BINDER_ICON =
            REGISTER.register("dragon_binder_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGON_SCALE_ICON =
            REGISTER.register("dragon_scale_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> WATER_SPLASH_ICON =
            REGISTER.register("water_splash_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> BLOOD_TEMPEST_ARMOR_SET_ICON =
            REGISTER.register("blood_tempest_armor_set_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGONLORD_ARMOR_SET_ICON =
            REGISTER.register("dragonlord_armor_set_icon",
                    () -> new Item(new Item.Properties()));

    public static final Supplier<Item> DRAGON_BRUSH =
            REGISTER.register("dragon_brush",
                    () -> new DragonBrushItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(256)
                    ));
    public static final Supplier<Item> CREATIVE_DRAGON_GENDER_WAND =
            REGISTER.register("creative_dragon_gender_wand", () -> new CreativeDragonToolItem(
                    new Item.Properties().stacksTo(1), CreativeDragonToolItem.Action.GENDER));
    public static final Supplier<Item> CREATIVE_DRAGON_TAME_MEAL =
            REGISTER.register("creative_dragon_tame_meal", () -> new CreativeDragonToolItem(
                    new Item.Properties().stacksTo(1), CreativeDragonToolItem.Action.TAME));
    public static final Supplier<Item> CREATIVE_DRAGON_VARIANT_BRUSH =
            REGISTER.register("creative_dragon_variant_brush", () -> new CreativeDragonToolItem(
                    new Item.Properties().stacksTo(1), CreativeDragonToolItem.Action.VARIANT));
    //end

    public static final Supplier<Item> GOLDEN_DRAGON_BRUSH =
            REGISTER.register("golden_dragon_brush",
                    () -> new DragonBrushItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(256)
                    ));

    public static final Supplier<Item> SCALE_PLUCKER =
            REGISTER.register("scale_plucker",
                    () -> new Item(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(64)
                    ));

    public static final Supplier<Item> RAW_MOOP =
            REGISTER.register("raw_moop",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(2)
                                            .saturationMod(0.1F)
                                            .build())
                    ));

    public static final Supplier<Item> COOKED_MOOP =
            REGISTER.register("cooked_moop",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(5)
                                            .saturationMod(0.6F)
                                            .build())
                    ));

    public static final Supplier<Item> BUCKET_OF_MOOP =
            REGISTER.register("bucket_of_moop",
                    () -> Services.PLATFORM.createMobBucket(
                            ModEntities.MOOP,
                            Fluids.WATER,
                            SoundEvents.BUCKET_EMPTY_FISH,
                            new Item.Properties()
                                    .stacksTo(1)
                    ));

    public static final Supplier<Item> RAW_PAGIF =
            REGISTER.register("raw_pagif",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(3)
                                            .saturationMod(0.2F)
                                            .effect(new MobEffectInstance(MobEffects.POISON, 200), 1.0F)
                                            .build())
                    ));

    public static final Supplier<Item> COOKED_PAGIF =
            REGISTER.register("cooked_pagif",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(10)
                                            .saturationMod(0.8F)
                                            .build())
                    ));

    public static final Supplier<Item> BUCKET_OF_PAGIF =
            REGISTER.register("bucket_of_pagif",
                    () -> Services.PLATFORM.createMobBucket(
                            ModEntities.BARBED_PAGIF,
                            Fluids.WATER,
                            SoundEvents.BUCKET_EMPTY_FISH,
                            new Item.Properties()
                                    .stacksTo(1)
                    ));

    public static final Supplier<Item> MOSSBACK =
            REGISTER.register("mossback",
                    () -> new MossbackItem(
                            new Item.Properties()
                                    .stacksTo(16)
                    ));

    public static final Supplier<Item> RAW_MOSSBACK =
            REGISTER.register("raw_mossback",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(4)
                                            .saturationMod(0.3F)
                                            .effect(Mossback.createToxinEffect(MobEffects.POISON), 1.0F)
                                            .effect(Mossback.createToxinEffect(MobEffects.CONFUSION), 1.0F)
                                            .effect(Mossback.createToxinEffect(MobEffects.BLINDNESS), 1.0F)
                                            .build())
                    ));

    public static final Supplier<Item> COOKED_MOSSBACK =
            REGISTER.register("cooked_mossback",
                    () -> new Item(
                            new Item.Properties()
                                    .food(new FoodProperties.Builder()
                                            .nutrition(8)
                                            .saturationMod(0.5F)
                                            .build())
                    ));

    public static final Supplier<Item> RAW_ATROXIIA_FLESH =
            registerMeat("raw_atroxiia_flesh", 3, 0.3F);

    public static final Supplier<Item> COOKED_ATROXIIA_FLESH =
            registerMeat("cooked_atroxiia_flesh", 8, 0.8F);

    public static final Supplier<Item> RAW_CINDERVANE_MEAT =
            registerMeat("raw_cindervane_meat", 2, 0.3F);

    public static final Supplier<Item> COOKED_CINDERVANE_MEAT =
            registerMeat("cooked_cindervane_meat", 6, 0.6F);

    public static final Supplier<Item> RAW_HAKUGUMA_MEAT =
            registerMeat("raw_hakuguma_meat", 3, 0.3F);

    public static final Supplier<Item> COOKED_HAKUGUMA_MEAT =
            registerMeat("cooked_hakuguma_meat", 8, 0.9F);

    public static final Supplier<Item> RAW_IGNIVORUS_MEAT =
            registerMeat("raw_ignivorus_meat", 4, 0.3F);

    public static final Supplier<Item> COOKED_IGNIVORUS_MEAT =
            registerMeat("cooked_ignivorus_meat", 10, 0.9F);

    public static final Supplier<Item> RAW_NULLJAW_MEAT =
            registerMeat("raw_nulljaw_meat", 2, 0.2F);

    public static final Supplier<Item> COOKED_NULLJAW_MEAT =
            registerMeat("cooked_nulljaw_meat", 5, 0.6F);

    public static final Supplier<Item> RAW_RAEVYX_MEAT =
            registerMeat("raw_raevyx_meat", 3, 0.3F);

    public static final Supplier<Item> COOKED_RAEVYX_MEAT =
            registerMeat("cooked_raevyx_meat", 8, 0.8F);

    public static final Supplier<Item> RAW_STEGONAUT_MEAT =
            registerMeat("raw_stegonaut_meat", 3, 0.3F);

    public static final Supplier<Item> COOKED_STEGONAUT_MEAT =
            registerMeat("cooked_stegonaut_meat", 8, 0.8F);

    public static final Supplier<Item> RAW_SYLVESTRIA_MEAT =
            registerMeat("raw_sylvestria_meat", 3, 0.3F);

    public static final Supplier<Item> COOKED_SYLVESTRIA_MEAT =
            registerMeat("cooked_sylvestria_meat", 7, 0.7F);

    public static final Supplier<Item> RAW_VARASUCHUS_RIBS =
            registerMeat("raw_varasuchus_ribs", 4, 0.3F);

    public static final Supplier<Item> COOKED_VARASUCHUS_RIBS =
            registerMeat("cooked_varasuchus_ribs", 9, 0.8F);

    public static final Supplier<Item> RAW_VOLITANS_MEAT =
            registerMeat("raw_volitans_meat", 3, 0.3F);

    public static final Supplier<Item> COOKED_VOLITANS_MEAT =
            registerMeat("cooked_volitans_meat", 7, 0.7F);

    public static final Supplier<Item> RAEVYX_SCALE =
            REGISTER.register("raevyx_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> RAEVYX_WING_HIDE =
            REGISTER.register("raevyx_wing_hide",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> RAEVYX_WINGTALON =
            REGISTER.register("raevyx_wingtalon",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> CINDERVANE_SCALE =
            REGISTER.register("cindervane_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> SEARING_COAL =
            REGISTER.register("searing_coal",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> ANCIENT_DRAGONITE_FRAGMENT =
            REGISTER.register("ancient_dragonite_fragment",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IGNIVORUS_SCALE =
            REGISTER.register("ignivorus_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IGNIVORUS_WING_HIDE =
            REGISTER.register("ignivorus_wing_hide",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IGNIVORUS_HEART =
            REGISTER.register("ignivorus_heart",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> IGNIVORUS_TOOTH =
            REGISTER.register("ignivorus_tooth",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> VARASUCHUS_SCALE =
            REGISTER.register("varasuchus_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> VOLITANS_SCALE =
            REGISTER.register("volitans_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> VOLITANS_SPINE =
            REGISTER.register("volitans_spine",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> SYLVESTRIA_HORN =
            REGISTER.register("sylvestria_horn", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> SYLVESTRIA_MOSS =
            REGISTER.register("sylvestria_moss", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> SYLVESTRIA_BINDER =
            REGISTER.register("sylvestria_binder",
                    () -> new SylvestriaBinderItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> ARROW_OF_VENOM =
            REGISTER.register("arrow_of_venom",
                    () -> new ArrowOfVenomItem(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> STEGONAUT_SCALE =
            REGISTER.register("stegonaut_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> ATROXIIA_SCALE =
            REGISTER.register("atroxiia_scale",
                    () -> new Item(
                            new Item.Properties()
                    ));

    public static final Supplier<Item> STEGONAUT_BINDER =
            REGISTER.register("stegonaut_binder",
                    () -> new StegonautBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> ATROXIIA_BINDER =
            REGISTER.register("atroxiia_binder",
                    () -> new AtroxiiaBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> HAKUGUMA_BINDER =
            REGISTER.register("hakuguma_binder",
                    () -> new HakugumaBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> HAKUGUMA_SCALE =
            REGISTER.register("hakuguma_scale", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> HAKUGUMA_TUFT =
            REGISTER.register("hakuguma_tuft", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> RAEVYX_BINDER =
            REGISTER.register("raevyx_binder",
                    () -> new RaevyxBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> CINDERVANE_BINDER =
            REGISTER.register("cindervane_binder",
                    () -> new CindervaneBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> VARASUCHUS_BINDER =
            REGISTER.register("varasuchus_binder",
                    () -> new VarasuchusBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));
    public static final Supplier<Item> IGNIVORUS_BINDER =
            REGISTER.register("ignivorus_binder",
                    () -> new IgnivorusBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));
    public static final Supplier<Item> VOLITANS_BINDER =
            REGISTER.register("volitans_binder",
                    () -> new VolitansBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> NULLJAW_BINDER =
            REGISTER.register("nulljaw_binder",
                    () -> new NulljawBinderItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> HEARTY_DRAGON_MEAL =
            REGISTER.register("hearty_dragon_meal",
                    () -> new HeartyDragonMealItem(
                            new Item.Properties()
                                    .stacksTo(16)
                                    .food(new FoodProperties.Builder()
                                            .nutrition(10)
                                            .saturationMod(1.2f)
                                            .build())
                    ));
    public static final Supplier<Item> DRACONIAN_CONTROLLER =
            REGISTER.register("draconian_controller",
                    () -> new DraconianControllerItem(
                            new Item.Properties()
                                    .stacksTo(1)
                                    .durability(0)
                    ));

    public static final Supplier<Item> BLEEDING_BOLT_MUSIC_DISC =
            REGISTER.register("bleeding_bolt_music_disc",
                    () -> new RecordItem(
                            1,
                            ModSounds.BLEEDING_BOLT.get(),
                            new Item.Properties()
                                    .stacksTo(1)
                                    .rarity(Rarity.RARE),
                            20 * 104
                    ));
    public static final Supplier<Item> MOSSBACK_MUSIC_MUSIC_DISC =
            REGISTER.register("mossback_music_music_disc",
                    () -> new RecordItem(
                            1,
                            ModSounds.MOSSBACK_MUSIC.get(),
                            new Item.Properties()
                                    .stacksTo(1)
                                    .rarity(Rarity.COMMON), 20 * 42
                    ));

    private static Supplier<Item> registerMeat(String name, int nutrition, float saturation) {
        return REGISTER.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder()
                        .nutrition(nutrition)
                        .saturationMod(saturation)
                        .meat()
                        .build())));
    }

    public static boolean isDragonBrush(ItemStack stack) {
        return stack.is(ModTags.Items.DRAGON_BRUSHES);
    }

    public static boolean isScalePlucker(ItemStack stack) {
        return stack.is(SCALE_PLUCKER.get());
    }

    public static void register() {
        ModArmors.init();
        ModPotionItems.init();
        REGISTER.register();
    }
}
