package com.leon.saintsdragons.common.config.dragon.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class RaevyxAbilityNames {
    public static final String VOLTFANG = "voltfang";
    public static final String THUNDERLANCE = "thunderlance";
    public static final String STORMS_WRATH = "storms_wrath";
    public static final String EARTH_SPLITTER = "earth_splitter";
    public static final String THUNDERFALL = "thunderfall";
    public static final String IMPALER = "impaler";
    public static final String FLASHSTEP = "flashstep";
    public static final String TEMPEST_ASCENDANT = "tempest_ascendant";

    public static final Map<String, String> LEGACY_ABILITIES = Map.of(
            "bite", VOLTFANG,
            "lightning_beam", THUNDERLANCE,
            "roar", STORMS_WRATH,
            "ground_rend", EARTH_SPLITTER,
            "dive_impact", THUNDERFALL,
            "horn_gore", IMPALER,
            "dash", FLASHSTEP,
            "summon_storm", TEMPEST_ASCENDANT);

    private static final Map<String, String> LEGACY_EXTRAS = Map.of(
            "beam_drain_per_tick", "thunderlance_drain_per_tick",
            "beam_regen_per_tick", "thunderlance_regen_per_tick",
            "summon_storm_cooldown_ticks", "tempest_ascendant_cooldown_ticks",
            "summon_storm_supercharge_ticks", "tempest_ascendant_supercharge_ticks",
            "summon_storm_supercharge_damage_multiplier", "tempest_ascendant_supercharge_damage_multiplier",
            "summon_storm_duration_ticks", "tempest_ascendant_duration_ticks");

    private RaevyxAbilityNames() {
    }

    public static boolean migrateConfig(JsonObject json) {
        boolean changed = migrateSection(json, "abilities", LEGACY_ABILITIES);
        changed |= migrateSection(json, "extra", LEGACY_EXTRAS);
        return changed;
    }

    private static boolean migrateSection(JsonObject json, String section, Map<String, String> aliases) {
        if (!json.has(section) || !json.get(section).isJsonObject()) {
            return false;
        }
        JsonObject values = json.getAsJsonObject(section);
        boolean changed = false;
        for (Map.Entry<String, String> alias : aliases.entrySet()) {
            JsonElement previous = values.remove(alias.getKey());
            if (previous == null) {
                continue;
            }
            changed = true;
            if (!values.has(alias.getValue())) {
                values.add(alias.getValue(), previous);
            } else if (previous.isJsonObject() && values.get(alias.getValue()).isJsonObject()) {
                JsonObject current = values.getAsJsonObject(alias.getValue());
                previous.getAsJsonObject().entrySet().forEach(entry -> {
                    if (!current.has(entry.getKey())) {
                        current.add(entry.getKey(), entry.getValue());
                    }
                });
            }
        }
        return changed;
    }
}
