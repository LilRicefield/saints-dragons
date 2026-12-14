package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum CodexTraitRarity {
    COMMON("common", 0xA3A9B0),
    UNCOMMON("uncommon", 0x17A812),
    RARE("rare", 0x1A6CEB),
    EPIC("epic", 0xCF3DED),
    LEGENDARY("legendary", 0xF89F15),
    MYTHIC("mythic", 0xDA0E0E);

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
            case 6 -> MYTHIC;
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
                if (trait.id().equals(Ids.of(family.getNamespace(), family.getPath() + "_" + tier))) {
                    return forTier(tier);
                }
            }
        }
        return COMMON;
    }
}
