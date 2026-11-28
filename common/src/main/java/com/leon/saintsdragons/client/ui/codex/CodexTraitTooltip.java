package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Predator;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Ferocity;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Sanguine;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Renewal;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Tenacious;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class CodexTraitTooltip {
    private CodexTraitTooltip() {
    }

    public static List<Component> build(DragonTraitDefinition trait) {
        Component name = Component.translatable(trait.translationKey());
        CodexTraitRarity rarity = CodexTraitRarity.from(trait);
        List<Component> lines = new ArrayList<>();
        lines.add(name.copy().withStyle(style -> style.withColor(rarity.color())));
        lines.add(rarity.label());
        boolean stackable = trait.roll() != null && trait.roll().stackable();
        lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait."
                + (stackable ? "stackable" : "unstackable"))
                .withStyle(stackable ? ChatFormatting.GREEN : ChatFormatting.RED));
        DragonStatModifiers modifiers = trait.modifiers();
        if (modifiers.maxHealth() != 1.0D) {
            if (modifiers.maxHealth() > 1.0D && modifiers.maxHealth() < 2.0D) {
                lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.max_health_bonus",
                        formatTraitNumber((modifiers.maxHealth() - 1.0D) * 100.0D)));
            } else {
                lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.max_health",
                        formatTraitNumber(modifiers.maxHealth())));
            }
        }
        if (modifiers.attackDamage() != 1.0D) {
            if (modifiers.abilityDamage().isEmpty() && modifiers.attackDamage() > 1.0D
                    && modifiers.attackDamage() < 2.0D) {
                lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.direct_damage_bonus",
                        formatTraitNumber((modifiers.attackDamage() - 1.0D) * 100.0D)));
            } else {
                String key = modifiers.abilityDamage().isEmpty() ? "damage" : "other_damage";
                lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait." + key,
                        formatTraitNumber(modifiers.attackDamage())));
            }
        }
        for (Map.Entry<String, Double> ability : new TreeMap<>(modifiers.abilityDamage()).entrySet()) {
            Component abilityName = Component.translatable("saintsdragons.trait.ability." + ability.getKey());
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.ability_damage",
                    abilityName, formatTraitNumber(ability.getValue())));
        }
        if (modifiers.elementalDamage() != 1.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.elemental_damage_bonus",
                    formatTraitNumber((modifiers.elementalDamage() - 1.0D) * 100.0D)));
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.elemental_damage_rules"));
        }
        if (modifiers.lowHealthPhysicalDamageBonus() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.low_health_physical_damage_bonus",
                    formatTraitNumber(modifiers.lowHealthPhysicalDamageBonus() * 100.0D),
                    formatTraitNumber(Predator.HEALTH_THRESHOLD * 100.0D)));
        }
        if (modifiers.criticalHitChance() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.ferocity",
                    formatTraitNumber(modifiers.criticalHitChance() * 100.0D),
                    formatTraitNumber(Ferocity.CRITICAL_DAMAGE_MULTIPLIER)));
        }
        if (modifiers.lifesteal() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.sanguine",
                    formatTraitNumber(modifiers.lifesteal() * 100.0D)));
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.sanguine_cap",
                    formatTraitNumber(Sanguine.MAX_HEALTH_PER_ATTACK * 100.0D)));
        }
        if (modifiers.armor() != null) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.armor",
                    formatTraitNumber(modifiers.armor())));
        }
        if (modifiers.armorBonus() != 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.armor_bonus",
                    formatTraitNumber(modifiers.armorBonus())));
        }
        if (modifiers.regenerationPerSecond() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.regeneration",
                    formatTraitNumber(modifiers.regenerationPerSecond() * 100.0D)));
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.regeneration_delay",
                    Renewal.COMBAT_DELAY_TICKS / 20));
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.regeneration_blocked"));
        }
        if (modifiers.criticalDamageReduction() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.critical_reduction",
                    formatTraitNumber(modifiers.criticalDamageReduction() * 100.0D),
                    formatTraitNumber(Tenacious.HEALTH_THRESHOLD * 100.0D)));
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.critical_reduction_rules"));
        }
        if (modifiers.armorToughnessBonus() > 0.0D) {
            lines.add(Component.translatable("saintsdragons.gui.draconic_codex.trait.armor_toughness_bonus",
                    formatTraitNumber(modifiers.armorToughnessBonus())));
        }
        return lines;
    }

    private static String formatTraitNumber(double value) {
        return String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

}
