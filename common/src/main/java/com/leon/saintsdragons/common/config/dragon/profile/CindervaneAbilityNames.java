package com.leon.saintsdragons.common.config.dragon.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class CindervaneAbilityNames {
    public static final Map<String, String> LEGACY_ABILITIES = Map.of(
            "double_bite", "twin_fang",
            "slash_grab_hit1", "raking_talons_hit1",
            "slash_grab_hit2", "raking_talons_hit2",
            "fire_body", "kindle",
            "fire_body_explosion", "martyrfall");

    private static final Map<String, String> LEGACY_EXTRAS = Map.of(
            "fire_body_explosion_damage", "martyrfall_damage",
            "fire_body_self_damage_on_crash", "martyrfall_self_damage_on_crash",
            "slash_grab_mount_tick", "raking_talons_mount_tick",
            "slash_grab_hit_tick", "raking_talons_hit_tick",
            "slash_grab_dismount_tick", "raking_talons_dismount_tick",
            "slash_grab_max_target_width", "raking_talons_max_target_width",
            "slash_grab_max_target_height", "raking_talons_max_target_height");

    private CindervaneAbilityNames() {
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
