package com.leon.saintsdragons.common.config.dragon.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class VarasuchusAbilityNames {
    private static final Map<String, String> LEGACY_ABILITIES = Map.of(
            "bite_phase1", "bite",
            "bite_phase2", "savage_bite",
            "tail_attack", "tail_lash",
            "dash_tail_swipe", "tailrush",
            "dash_claw", "savage_rush",
            "horn_gore_phase1", "horn_thrust",
            "horn_gore_phase2", "horn_thrust_unshackled");

    private static final String RETIRED_CLAW_ATTACK = "claw_attack";

    private VarasuchusAbilityNames() {
    }

    public static boolean migrateConfig(JsonObject json) {
        if (!json.has("abilities") || !json.get("abilities").isJsonObject()) {
            return false;
        }
        JsonObject abilities = json.getAsJsonObject("abilities");
        boolean changed = abilities.remove(RETIRED_CLAW_ATTACK) != null;
        for (Map.Entry<String, String> alias : LEGACY_ABILITIES.entrySet()) {
            JsonElement previous = abilities.remove(alias.getKey());
            if (previous == null) {
                continue;
            }
            changed = true;
            if (!abilities.has(alias.getValue())) {
                abilities.add(alias.getValue(), previous);
            } else if (previous.isJsonObject() && abilities.get(alias.getValue()).isJsonObject()) {
                JsonObject current = abilities.getAsJsonObject(alias.getValue());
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
