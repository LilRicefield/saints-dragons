package com.leon.saintsdragons.fabric.config;

import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Option;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

@Config(name = "saintsdragons/server/spawning")
public final class SaintsDragonsFabricSpawnConfig implements ConfigData {
    @ConfigEntry.Gui.CollapsibleObject
    public Cindervane cindervane = new Cindervane();
    @ConfigEntry.Gui.CollapsibleObject
    public Hakuguma hakuguma = new Hakuguma();
    @ConfigEntry.Gui.CollapsibleObject
    public Atroxiia atroxiia = new Atroxiia();
    @ConfigEntry.Gui.CollapsibleObject
    public Sylvestria sylvestria = new Sylvestria();
    @ConfigEntry.Gui.CollapsibleObject
    public Raevyx raevyx = new Raevyx();
    @ConfigEntry.Gui.CollapsibleObject
    public Stegonaut stegonaut = new Stegonaut();
    @ConfigEntry.Gui.CollapsibleObject
    public Volitans volitans = new Volitans();

    public abstract static class Species {
        public boolean spawningEnabled = true;
        public boolean allowNightSpawning;
        public int spawnChance;
        public int selectionWeight;
        public int minGroupSize;
        public int maxGroupSize;
        public int populationCap;
        public int spawnIntervalSeconds;
        public int attemptsPerPlayer;
        public int minimumSpawnDistance;
        public int maximumSpawnDistance;
        public int homeProtectionRadius;

        protected Species(BiomeSpawnConfig species) {
            allowNightSpawning = species.nightDefault;
            spawnChance = species.defaultValue(Option.SPAWN_CHANCE);
            selectionWeight = species.defaultValue(Option.SELECTION_WEIGHT);
            minGroupSize = species.defaultValue(Option.MIN_GROUP_SIZE);
            maxGroupSize = species.defaultValue(Option.MAX_GROUP_SIZE);
            populationCap = species.defaultValue(Option.POPULATION_CAP);
            spawnIntervalSeconds = species.defaultValue(Option.INTERVAL);
            attemptsPerPlayer = species.defaultValue(Option.ATTEMPTS);
            minimumSpawnDistance = species.defaultValue(Option.MIN_DISTANCE);
            maximumSpawnDistance = species.defaultValue(Option.MAX_DISTANCE);
            homeProtectionRadius = species.defaultValue(Option.HOME_RADIUS);
        }
    }

    public static final class Cindervane extends Species {
        public Cindervane() { super(BiomeSpawnConfig.CINDERVANE); }
    }

    public static final class Hakuguma extends Species {
        public boolean roostEnabled = true;
        public Hakuguma() { super(BiomeSpawnConfig.HAKUGUMA); }
    }

    public static final class Atroxiia extends Species {
        public Atroxiia() { super(BiomeSpawnConfig.ATROXIIA); }
    }

    public static final class Sylvestria extends Species {
        public Sylvestria() { super(BiomeSpawnConfig.SYLVESTRIA); }
    }

    public static final class Raevyx extends Species {
        public boolean stormsOnly = true;
        public Raevyx() { super(BiomeSpawnConfig.RAEVYX); }
    }

    public static final class Stegonaut extends Species {
        public boolean cavesOnly = true;
        public Stegonaut() { super(BiomeSpawnConfig.STEGONAUT); }
    }

    public static final class Volitans extends Species {
        public boolean underwaterOnly = true;
        public Volitans() { super(BiomeSpawnConfig.VOLITANS); }
    }

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean ignivorusSpawningEnabled = SaintsDragonsConfig.IGNIVORUS_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean varasuchusSpawningEnabled = SaintsDragonsConfig.VARASUCHUS_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean nulljawSpawningEnabled = SaintsDragonsConfig.NULLJAW_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean moopSpawningEnabled = SaintsDragonsConfig.MOOP_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean barbedPagifSpawningEnabled = SaintsDragonsConfig.BARBED_PAGIF_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    public boolean mossbackSpawningEnabled = SaintsDragonsConfig.MOSSBACK_SPAWNING_ENABLED_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 5000)
    public int nulljawSpawnWeight = 4;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int nulljawMinGroupSize = 4;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int nulljawMaxGroupSize = 4;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 5000)
    public int moopSpawnWeight = SaintsDragonsConfig.MOOP_SPAWN_WEIGHT_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int moopMinGroupSize = SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int moopMaxGroupSize = SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 5000)
    public int barbedPagifSpawnWeight = SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int barbedPagifMinGroupSize = SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int barbedPagifMaxGroupSize = SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 5000)
    public int mossbackSpawnWeight = SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int mossbackMinGroupSize = SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE_DEFAULT;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int mossbackMaxGroupSize = SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE_DEFAULT;

}
