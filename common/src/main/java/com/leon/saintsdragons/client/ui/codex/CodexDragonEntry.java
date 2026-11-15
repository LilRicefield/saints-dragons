package com.leon.saintsdragons.client.ui.codex;

import java.util.UUID;
import java.util.List;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;


public record CodexDragonEntry(UUID entityId, String displayName, double currentHealth, double maxHealth,
                               double armor, double hunger, double happiness, int variantId, String variantResourceId, byte genderId,
                               boolean genderKnown, String dragonType, boolean isBaby,
                               boolean brushingAvailable, int brushingProgressPercent,
                               int hornRegrowthPercent, int mossRegrowthPercent,
                               double posX, double posY, double posZ, String biomeId, List<DragonTraitDefinition> traits) {
    public CodexDragonEntry {
        traits = List.copyOf(traits);
    }

    public boolean supportsBrushing() {
        return care().brushing();
    }

    public DragonCodexRegistry.Care care() {
        var definition = DragonCodexRegistry.get(dragonType);
        return definition == null ? DragonCodexRegistry.Care.NONE : definition.care();
    }
}
