package com.leon.saintsdragons.common.config;

import com.leon.saintsdragons.platform.ConfigHelper;

import java.util.EnumMap;

/** Independent encounter settings for each species, shared by the server and both config screens. */
public enum BiomeSpawnConfig {
    CINDERVANE("cindervane", false),
    HAKUGUMA("hakuguma", true),
    ATROXIIA("atroxiia", true),
    SYLVESTRIA("sylvestria", true),
    RAEVYX("raevyx", true, Habitat.STORM),
    STEGONAUT("stegonaut", true, Habitat.LUSH_CAVE),
    VOLITANS("volitans", true, Habitat.OCEAN);

    public final String id;
    public final boolean nightDefault;
    public final Habitat habitat;
    private final EnumMap<Option, ConfigHelper.IntValue> options = new EnumMap<>(Option.class);
    private ConfigHelper.BooleanValue spawningEnabled = () -> true;
    private ConfigHelper.BooleanValue allowNightSpawning;
    private ConfigHelper.BooleanValue habitatOnly = () -> true;
    private static ConfigHelper.BooleanValue hakugumaRoost = () -> true;

    BiomeSpawnConfig(String id, boolean nightDefault) {
        this(id, nightDefault, null);
    }

    BiomeSpawnConfig(String id, boolean nightDefault, Habitat habitat) {
        this.id = id;
        this.nightDefault = nightDefault;
        this.habitat = habitat;
        this.allowNightSpawning = () -> nightDefault;
    }

    public enum Habitat {
        STORM("stormsOnly", "storms_only",
                "Only spawn during natural thunderstorms. When disabled, Raevyx spawns on open ground in its biomes in any weather."),
        LUSH_CAVE("cavesOnly", "caves_only",
                "Only spawn on cave floors in lush caves. When disabled, Stegonauts spawn on dry ground in jungles and plains."),
        OCEAN("underwaterOnly", "underwater_only",
                "Only spawn underwater in oceans at least three blocks deep. When disabled, Volitans spawns on dry ground along beaches, shores, swamps and plains.");

        public final String key;
        public final String label;
        private final String comment;

        Habitat(String key, String label, String comment) {
            this.key = key;
            this.label = "config.saintsdragons.spawn." + label;
            this.comment = comment;
        }
    }

    public enum Option {
        SPAWN_CHANCE("spawnChance", "site_chance", 25, 0, 100,
                "Percent chance per eligible site. Pack members share the leader's roll."),
        SELECTION_WEIGHT("selectionWeight", "selection_weight", 6, 0, 5000,
                "Relative weight for which species goes first when several are due together and room is short. Zero stops this species from spawning."),
        MIN_GROUP_SIZE("minGroupSize", "min_group", 1, 1, 10,
                "Minimum intended group size, subject to space and population limits."),
        MAX_GROUP_SIZE("maxGroupSize", "max_group", 1, 1, 10,
                "Maximum intended group size."),
        POPULATION_CAP("populationCap", "population_cap", 2, 0, 32,
                "Limit for wild dragons of this species within 128 blocks of the player. Zero prevents new spawns. "
                        + "All species also share a fixed limit of 10 wild dragons within 192 blocks."),
        INTERVAL("spawnIntervalSeconds", "interval", 60, 5, 600,
                "Seconds between spawn passes for this species."),
        ATTEMPTS("attemptsPerPlayer", "attempts", 16, 1, 64,
                "Maximum sites checked per player per pass."),
        MIN_DISTANCE("minimumSpawnDistance", "min_distance", 40, 1, 128,
                "Minimum distance from any player in blocks."),
        MAX_DISTANCE("maximumSpawnDistance", "max_distance", 96, 1, 128,
                "Maximum search distance in blocks. Raised to the minimum if smaller."),
        HOME_RADIUS("homeProtectionRadius", "home_radius", 128, 0, 512,
                "Keep this many blocks away from online players' respawn points. Zero disables this check.");

        public final String key;
        public final String label;
        public final int min;
        public final int max;
        private final int defaultValue;
        private final String comment;

        Option(String key, String label, int defaultValue, int min, int max, String comment) {
            this.key = key;
            this.label = "config.saintsdragons.spawn." + label;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.comment = comment;
        }
    }

    public int defaultValue(Option option) {
        return switch (this) {
            case CINDERVANE -> switch (option) {
                case SELECTION_WEIGHT -> 8;
                case MIN_GROUP_SIZE -> 2;
                case MAX_GROUP_SIZE -> 3;
                case POPULATION_CAP -> 4;
                default -> option.defaultValue;
            };
            case RAEVYX -> switch (option) {
                case SPAWN_CHANCE -> 10;
                case POPULATION_CAP -> 1;
                default -> option.defaultValue;
            };
            case STEGONAUT -> switch (option) {
                case SELECTION_WEIGHT -> 7;
                case MAX_GROUP_SIZE -> 4;
                case POPULATION_CAP -> 4;
                case MIN_DISTANCE -> 24;
                case MAX_DISTANCE -> 48;
                default -> option.defaultValue;
            };
            default -> option.defaultValue;
        };
    }

    public ConfigHelper.BooleanValue spawningEnabled() { return spawningEnabled; }
    public ConfigHelper.BooleanValue allowNightSpawning() { return allowNightSpawning; }
    public ConfigHelper.BooleanValue habitatOnly() { return habitatOnly; }

    public Habitat activeHabitat() {
        return habitat != null && habitatOnly.get() ? habitat : null;
    }

    public static ConfigHelper.BooleanValue hakugumaRoost() { return hakugumaRoost; }

    public int get(Option option) {
        ConfigHelper.IntValue value = options.get(option);
        return value == null ? defaultValue(option) : value.get();
    }

    public void set(Option option, int input) {
        options.get(option).set(Math.max(option.min, Math.min(option.max, input)));
    }

    public void reset() {
        spawningEnabled.set(true);
        allowNightSpawning.set(nightDefault);
        if (this == HAKUGUMA) hakugumaRoost.set(true);
        if (habitat != null) habitatOnly.set(true);
        for (Option option : Option.values()) set(option, defaultValue(option));
        spawningEnabled.save();
    }

    void define(ConfigHelper.ConfigBuilder builder) {
        builder.push(id);
        builder.comment(this == HAKUGUMA ? "Enable roaming male Hakugumas." : "Enable natural encounters for this species.");
        spawningEnabled = builder.defineBoolean("spawningEnabled", true);
        if (this == HAKUGUMA) {
            builder.comment("Generate snow roosts with females and their young in new chunks independently of roaming males.");
            hakugumaRoost = builder.defineBoolean("roostEnabled", true);
        }
        if (habitat != null) {
            builder.comment(habitat.comment);
            habitatOnly = builder.defineBoolean(habitat.key, true);
        }
        builder.comment("Allow natural encounters at night as well as during the day.");
        allowNightSpawning = builder.defineBoolean("allowNightSpawning", nightDefault);
        for (Option option : Option.values()) {
            builder.comment(this == HAKUGUMA && option == Option.POPULATION_CAP
                    ? "Limit for wild male Hakugumas within 128 blocks. Females still count toward the shared limit of 10 wild dragons within 192 blocks."
                    : option.comment);
            options.put(option, builder.defineInt(option.key, defaultValue(option), option.min, option.max));
        }
        builder.pop();
    }
}
