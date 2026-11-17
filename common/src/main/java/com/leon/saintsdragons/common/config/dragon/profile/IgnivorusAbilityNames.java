package com.leon.saintsdragons.common.config.dragon.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class IgnivorusAbilityNames {
    public static final Map<String, String> LEGACY_ABILITIES = Map.of(
            "bite", "flaming_bite",
            "fire_breath", "infernal_breath",
            "magma_pillar", "magma_upheaval",
            "fireball", "pyroclast",
            "leap_slam", "leaping_body_slam",
            "ultimate", "skyfall",
            "bulldoze", "cataclysmic_charge");

    private static final Map<String, String> LEGACY_EXTRAS = Map.of(
            "fire_breath_drain_per_tick", "infernal_breath_drain_per_tick",
            "fire_breath_regen_per_tick", "infernal_breath_regen_per_tick",
            "ultimate_penalty_health", "skyfall_penalty_health",
            "ultimate_trigger_health_fraction", "titans_ascension_trigger_health_fraction");

    private IgnivorusAbilityNames() {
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
