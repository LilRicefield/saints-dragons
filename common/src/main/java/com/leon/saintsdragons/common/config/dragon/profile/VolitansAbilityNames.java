package com.leon.saintsdragons.common.config.dragon.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class VolitansAbilityNames {
    public static final Map<String, String> LEGACY_ABILITIES = Map.of(
            "water_breath", "torrent",
            "poison_breath", "miasma",
            "poison_ball", "venom_globules",
            "burrow", "earthbreach",
            "ultimate", "venomfall");

    private static final Map<String, String> LEGACY_EXTRAS = Map.of(
            "poison_breath_poison_duration_ticks", "miasma_poison_duration_ticks",
            "poison_breath_poison_level", "miasma_poison_level",
            "poison_ball_poison_duration_ticks", "venom_globules_poison_duration_ticks",
            "poison_ball_poison_level", "venom_globules_poison_level");

    private VolitansAbilityNames() {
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
