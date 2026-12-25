package com.leon.saintsdragons.common.config;

import com.leon.saintsdragons.platform.ConfigHelper;
import com.leon.saintsdragons.platform.Services;

public final class SaintsDragonsConfig {
    public static final String CONFIG_FOLDER = "saintsdragons";
    public static final String CLIENT_CONFIG_FOLDER = CONFIG_FOLDER + "/client";
    public static final String SERVER_CONFIG_FOLDER = CONFIG_FOLDER + "/server";
    public static final String CLIENT_COMMON_CONFIG_FILE = CLIENT_CONFIG_FOLDER + "/clientcommon.toml";
    public static final String DRAGON_RIDER_CAMERA_CONFIG_FOLDER = CLIENT_CONFIG_FOLDER + "/dragon_rider_camera";
    public static final String SPAWNING_CONFIG_FILE = SERVER_CONFIG_FOLDER + "/spawning.toml";
    public static final String SERVER_CONFIG_FILE = SERVER_CONFIG_FOLDER + "/servercommon.toml";
    public static final String DRAGON_ATTRIBUTES_CONFIG_FILE = SERVER_CONFIG_FOLDER + "/attributes.toml";
    public static final String DRAGON_ATTRIBUTES_CONFIG_FOLDER = SERVER_CONFIG_FOLDER + "/dragon_attributes";

    public static final int SPAWN_WEIGHT_MAX = 5000;
    public static final int NULLJAW_SPAWN_WEIGHT_DEFAULT = 4;
    public static final int NULLJAW_MIN_GROUP_SIZE_DEFAULT = 4;
    public static final int NULLJAW_MAX_GROUP_SIZE_DEFAULT = 4;

    public static final int MOOP_SPAWN_WEIGHT_DEFAULT = 4;
    public static final int MOOP_MIN_GROUP_SIZE_DEFAULT = 1;
    public static final int MOOP_MAX_GROUP_SIZE_DEFAULT = 1;
    public static final int BARBED_PAGIF_SPAWN_WEIGHT_DEFAULT = 2;
    public static final int BARBED_PAGIF_MIN_GROUP_SIZE_DEFAULT = 1;
    public static final int BARBED_PAGIF_MAX_GROUP_SIZE_DEFAULT = 2;

    public static final int MOSSBACK_SPAWN_WEIGHT_DEFAULT = 10;
    public static final int MOSSBACK_MIN_GROUP_SIZE_DEFAULT = 1;
    public static final int MOSSBACK_MAX_GROUP_SIZE_DEFAULT = 2;
    public static final boolean IGNIVORUS_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean VARASUCHUS_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean NULLJAW_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean MOOP_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean BARBED_PAGIF_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean MOSSBACK_SPAWNING_ENABLED_DEFAULT = true;
    public static final boolean DRAGON_GRIEFING_ENABLED_DEFAULT = true;
    public static final boolean FIRE_DRAGON_BLOCK_IGNITION_ENABLED_DEFAULT = true;
    public static final boolean SCREEN_SHAKE_ENABLED_DEFAULT = true;
    public static final boolean BARREL_ROLL_ENABLED_DEFAULT = true;
    public static final boolean STEGONAUT_BUFFS_ENABLED_DEFAULT = true;
    public static final boolean DRAGON_BREEDING_ENABLED_DEFAULT = true;
    public static final boolean HUNGER_DECAY_ENABLED_DEFAULT = true;
    public static final boolean HAPPINESS_DECAY_ENABLED_DEFAULT = true;
    public static final boolean WIKI_REMINDER_ENABLED_DEFAULT = true;
    public static final int IVY_RESTOCK_INTERVAL_DEFAULT = 24000;

    public static ConfigHelper.IntValue NULLJAW_SPAWN_WEIGHT;
    public static ConfigHelper.IntValue NULLJAW_MIN_GROUP_SIZE;
    public static ConfigHelper.IntValue NULLJAW_MAX_GROUP_SIZE;

    public static ConfigHelper.IntValue MOOP_SPAWN_WEIGHT;
    public static ConfigHelper.IntValue MOOP_MIN_GROUP_SIZE;
    public static ConfigHelper.IntValue MOOP_MAX_GROUP_SIZE;
    public static ConfigHelper.IntValue BARBED_PAGIF_SPAWN_WEIGHT;
    public static ConfigHelper.IntValue BARBED_PAGIF_MIN_GROUP_SIZE;
    public static ConfigHelper.IntValue BARBED_PAGIF_MAX_GROUP_SIZE;

    public static ConfigHelper.IntValue MOSSBACK_SPAWN_WEIGHT;
    public static ConfigHelper.IntValue MOSSBACK_MIN_GROUP_SIZE;
    public static ConfigHelper.IntValue MOSSBACK_MAX_GROUP_SIZE;

    public static ConfigHelper.BooleanValue IGNIVORUS_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue VARASUCHUS_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue NULLJAW_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue MOOP_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue BARBED_PAGIF_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue MOSSBACK_SPAWNING_ENABLED;
    public static ConfigHelper.BooleanValue DRAGON_GRIEFING_ENABLED;
    public static ConfigHelper.BooleanValue FIRE_DRAGON_BLOCK_IGNITION_ENABLED;
    public static ConfigHelper.BooleanValue SCREEN_SHAKE_ENABLED;
    public static ConfigHelper.BooleanValue BARREL_ROLL_ENABLED;
    public static ConfigHelper.BooleanValue STEGONAUT_BUFFS_ENABLED;
    public static ConfigHelper.BooleanValue DRAGON_BREEDING_ENABLED;
    public static ConfigHelper.BooleanValue HUNGER_DECAY_ENABLED;
    public static ConfigHelper.BooleanValue HAPPINESS_DECAY_ENABLED;
    public static ConfigHelper.BooleanValue WIKI_REMINDER_ENABLED;
    public static ConfigHelper.IntValue IVY_RESTOCK_INTERVAL;

    private static volatile boolean initialized = false;

    public static void bootstrap() {
        if (!initialized) {
            synchronized (SaintsDragonsConfig.class) {
                if (!initialized) {
                    initializeConfig();
                    initialized = true;
                }
            }
        }
    }

    private static void initializeConfig() {
        ConfigHelper.ConfigBuilder builder = Services.PLATFORM.getConfigHelper()
                .commonBuilder(SPAWNING_CONFIG_FILE);

        builder.push("spawning");
        builder.comment("Entity spawn configuration - control how often Saint's Dragons creatures spawn");
        builder.comment("Spawn weights determine relative selection among eligible species.");
        builder.comment("Final spawn frequency also depends on each entity's spawn predicate and placement checks.");
        builder.comment("Natural wild dragon spawns are also filtered by shared density rules to stop creature-category dragons from piling up.");
        builder.comment("Each species has an automatic spawning toggle. Disabling it does not remove existing entities or block spawn eggs, commands, or breeding.");
        builder.comment("Disabling Ignivorus, Varasuchus, or Ivy also stops their structures in newly generated chunks. Existing structures are not modified.");
        builder.comment("Restart the client for singleplayer, or the server for multiplayer, after changing a spawning toggle.");
        builder.comment("Ignivorus structure spawn settings");
        IGNIVORUS_SPAWNING_ENABLED = builder.defineBoolean("ignivorusSpawningEnabled", IGNIVORUS_SPAWNING_ENABLED_DEFAULT);

        builder.comment("Varasuchus structure spawn settings");
        VARASUCHUS_SPAWNING_ENABLED = builder.defineBoolean("varasuchusSpawningEnabled", VARASUCHUS_SPAWNING_ENABLED_DEFAULT);

        builder.comment("Nulljaw spawn settings (End-floating dragon)");
        NULLJAW_SPAWNING_ENABLED = builder.defineBoolean("nulljawSpawningEnabled", NULLJAW_SPAWNING_ENABLED_DEFAULT);
        NULLJAW_SPAWN_WEIGHT = builder.defineInt("nulljawSpawnWeight", NULLJAW_SPAWN_WEIGHT_DEFAULT, 0, SPAWN_WEIGHT_MAX);
        NULLJAW_MIN_GROUP_SIZE = builder.defineInt("nulljawMinGroupSize", NULLJAW_MIN_GROUP_SIZE_DEFAULT, 1, 10);
        NULLJAW_MAX_GROUP_SIZE = builder.defineInt("nulljawMaxGroupSize", NULLJAW_MAX_GROUP_SIZE_DEFAULT, 1, 10);

        builder.comment("Moop spawn settings");
        MOOP_SPAWNING_ENABLED = builder.defineBoolean("moopSpawningEnabled", MOOP_SPAWNING_ENABLED_DEFAULT);
        MOOP_SPAWN_WEIGHT = builder.defineInt("moopSpawnWeight", MOOP_SPAWN_WEIGHT_DEFAULT, 0, SPAWN_WEIGHT_MAX);
        MOOP_MIN_GROUP_SIZE = builder.defineInt("moopMinGroupSize", MOOP_MIN_GROUP_SIZE_DEFAULT, 1, 10);
        MOOP_MAX_GROUP_SIZE = builder.defineInt("moopMaxGroupSize", MOOP_MAX_GROUP_SIZE_DEFAULT, 1, 10);

        builder.comment("Barbed Pagif spawn settings");
        BARBED_PAGIF_SPAWNING_ENABLED = builder.defineBoolean("barbedPagifSpawningEnabled", BARBED_PAGIF_SPAWNING_ENABLED_DEFAULT);
        BARBED_PAGIF_SPAWN_WEIGHT = builder.defineInt("barbedPagifSpawnWeight", BARBED_PAGIF_SPAWN_WEIGHT_DEFAULT, 0, SPAWN_WEIGHT_MAX);
        BARBED_PAGIF_MIN_GROUP_SIZE = builder.defineInt("barbedPagifMinGroupSize", BARBED_PAGIF_MIN_GROUP_SIZE_DEFAULT, 1, 10);
        BARBED_PAGIF_MAX_GROUP_SIZE = builder.defineInt("barbedPagifMaxGroupSize", BARBED_PAGIF_MAX_GROUP_SIZE_DEFAULT, 1, 10);

        builder.comment("Mossback spawn settings");
        MOSSBACK_SPAWNING_ENABLED = builder.defineBoolean("mossbackSpawningEnabled", MOSSBACK_SPAWNING_ENABLED_DEFAULT);
        MOSSBACK_SPAWN_WEIGHT = builder.defineInt("mossbackSpawnWeight", MOSSBACK_SPAWN_WEIGHT_DEFAULT, 0, SPAWN_WEIGHT_MAX);
        MOSSBACK_MIN_GROUP_SIZE = builder.defineInt("mossbackMinGroupSize", MOSSBACK_MIN_GROUP_SIZE_DEFAULT, 1, 10);
        MOSSBACK_MAX_GROUP_SIZE = builder.defineInt("mossbackMaxGroupSize", MOSSBACK_MAX_GROUP_SIZE_DEFAULT, 1, 10);

        builder.pop();
        for (BiomeSpawnConfig species : BiomeSpawnConfig.values()) species.define(builder);
        builder.build();

        ConfigHelper.ConfigBuilder serverBuilder = Services.PLATFORM.getConfigHelper()
                .commonBuilder(SERVER_CONFIG_FILE);

        serverBuilder.push("gameplay");
        serverBuilder.comment("Extra Saint's Dragons griefing toggle layered on top of the vanilla mobGriefing gamerule.");
        serverBuilder.comment("If false, dragon-caused block destruction is disabled even when mobGriefing is true.");
        DRAGON_GRIEFING_ENABLED = serverBuilder.defineBoolean("dragonGriefingEnabled", DRAGON_GRIEFING_ENABLED_DEFAULT);
        serverBuilder.comment("Whether Ignivorus and Cindervane attacks may place fire blocks. Also requires dragonGriefingEnabled and the vanilla mobGriefing gamerule.");
        FIRE_DRAGON_BLOCK_IGNITION_ENABLED = serverBuilder.defineBoolean("fireDragonBlockIgnitionEnabled", FIRE_DRAGON_BLOCK_IGNITION_ENABLED_DEFAULT);
        serverBuilder.comment("Global toggle for dragon and ability-driven screen shake effects.");
        SCREEN_SHAKE_ENABLED = serverBuilder.defineBoolean("screenShakeEnabled", SCREEN_SHAKE_ENABLED_DEFAULT);
        serverBuilder.comment("Global toggle for rider-triggered barrel roll on flying dragons.");
        BARREL_ROLL_ENABLED = serverBuilder.defineBoolean("barrelRollEnabled", BARREL_ROLL_ENABLED_DEFAULT);
        serverBuilder.comment("Global toggle for Stegonaut passive aura buffs and portable binder buffs.");
        STEGONAUT_BUFFS_ENABLED = serverBuilder.defineBoolean("stegonautBuffsEnabled", STEGONAUT_BUFFS_ENABLED_DEFAULT);
        serverBuilder.comment("Server-authoritative toggle for dragon breeding. If false, players cannot ready dragons for breeding and dragons cannot produce eggs.");
        DRAGON_BREEDING_ENABLED = serverBuilder.defineBoolean("dragonBreedingEnabled", DRAGON_BREEDING_ENABLED_DEFAULT);
        serverBuilder.comment("Global toggle for tame dragon hunger decay.");
        HUNGER_DECAY_ENABLED = serverBuilder.defineBoolean("hungerDecayEnabled", HUNGER_DECAY_ENABLED_DEFAULT);
        serverBuilder.comment("Global toggle for tame dragon happiness decay.");
        HAPPINESS_DECAY_ENABLED = serverBuilder.defineBoolean("happinessDecayEnabled", HAPPINESS_DECAY_ENABLED_DEFAULT);
        serverBuilder.comment("Whether players receive the one-time Saint's Dragons wiki reminder when joining a world.");
        WIKI_REMINDER_ENABLED = serverBuilder.defineBoolean("wikiReminderEnabled", WIKI_REMINDER_ENABLED_DEFAULT);
        serverBuilder.pop();

        serverBuilder.push("ivy");
        serverBuilder.comment("Ticks between Ivy's trade restocks (20 ticks = 1 second, 24000 = 20 minutes).");
        IVY_RESTOCK_INTERVAL = serverBuilder.defineInt("ivyRestockInterval", IVY_RESTOCK_INTERVAL_DEFAULT, 20, 72000);
        serverBuilder.pop();

        serverBuilder.build();
    }

    public static int getIvyRestockInterval() {
        return IVY_RESTOCK_INTERVAL == null ? IVY_RESTOCK_INTERVAL_DEFAULT : IVY_RESTOCK_INTERVAL.get();
    }

    public static boolean isDragonBreedingEnabled() {
        return DRAGON_BREEDING_ENABLED == null || DRAGON_BREEDING_ENABLED.get();
    }

    public static boolean isFireDragonBlockIgnitionEnabled() {
        return FIRE_DRAGON_BLOCK_IGNITION_ENABLED == null || FIRE_DRAGON_BLOCK_IGNITION_ENABLED.get();
    }

    public static boolean isWikiReminderEnabled() {
        return WIKI_REMINDER_ENABLED == null || WIKI_REMINDER_ENABLED.get();
    }

    public static boolean isIgnivorusSpawningEnabled() {
        return IGNIVORUS_SPAWNING_ENABLED == null || IGNIVORUS_SPAWNING_ENABLED.get();
    }

    public static boolean isVarasuchusSpawningEnabled() {
        return VARASUCHUS_SPAWNING_ENABLED == null || VARASUCHUS_SPAWNING_ENABLED.get();
    }

    public static boolean isNulljawSpawningEnabled() {
        return NULLJAW_SPAWNING_ENABLED == null || NULLJAW_SPAWNING_ENABLED.get();
    }

    public static boolean isMoopSpawningEnabled() {
        return MOOP_SPAWNING_ENABLED == null || MOOP_SPAWNING_ENABLED.get();
    }

    public static boolean isBarbedPagifSpawningEnabled() {
        return BARBED_PAGIF_SPAWNING_ENABLED == null || BARBED_PAGIF_SPAWNING_ENABLED.get();
    }

    public static boolean isMossbackSpawningEnabled() {
        return MOSSBACK_SPAWNING_ENABLED == null || MOSSBACK_SPAWNING_ENABLED.get();
    }

    private SaintsDragonsConfig() {
    }
}
