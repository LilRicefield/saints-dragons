package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum CodexTraitRarity {
    COMMON("common", 0xA3A9B0),
    UNCOMMON("uncommon", 0x55C878),
    RARE("rare", 0x4D9FFF),
    EPIC("epic", 0xB46CFF),
    LEGENDARY("legendary", 0xFFB83F),
    MYTHIC("mythic", 0xE8D5FF);

    private final String key;
    private final int color;

    CodexTraitRarity(String key, int color) {
        this.key = key;
        this.color = color;
    }

    public int color() {
        return color;
    }

    public Component label() {
        return Component.translatable("saintsdragons.gui.draconic_codex.trait.rarity." + key)
                .withStyle(style -> style.withColor(color));
    }

    public static CodexTraitRarity forTier(int tier) {
        return switch (tier) {
            case 2 -> UNCOMMON;
            case 3 -> RARE;
            case 4 -> EPIC;
            case 5 -> LEGENDARY;
            default -> COMMON;
        };
    }

    public static CodexTraitRarity from(DragonTraitDefinition trait) {
        if (trait.id().equals(DragonTraitRegistry.ANCIENT)) {
            return MYTHIC;
        }
        if (trait.roll() != null) {
            ResourceLocation family = trait.roll().family();
            for (int tier = 1; tier <= 5; tier++) {
                if (trait.id().equals(new ResourceLocation(family.getNamespace(), family.getPath() + "_" + tier))) {
                    return forTier(tier);
                }
            }
        }
        return COMMON;
    }
}
