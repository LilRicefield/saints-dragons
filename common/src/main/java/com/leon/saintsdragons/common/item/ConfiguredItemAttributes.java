package com.leon.saintsdragons.common.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.leon.saintsdragons.util.version.Modifiers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;


public final class ConfiguredItemAttributes {
    public static Multimap<Attribute, AttributeModifier> weapon(
            Multimap<Attribute, AttributeModifier> base,
            EquipmentSlot slot,
            double attackDamage,
            double attackSpeed
    ) {
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }

        Modifiers.Key damageKey = modifierKey(base, Attributes.ATTACK_DAMAGE, "attack damage");
        Modifiers.Key speedKey = modifierKey(base, Attributes.ATTACK_SPEED, "attack speed");
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        base.entries().stream()
                .filter(entry -> entry.getKey() != Attributes.ATTACK_DAMAGE && entry.getKey() != Attributes.ATTACK_SPEED)
                .forEach(entry -> builder.put(entry.getKey(), entry.getValue()));
        builder.put(Attributes.ATTACK_DAMAGE, Modifiers.create(damageKey, attackDamage - 1.0D, Modifiers.ADD));
        builder.put(Attributes.ATTACK_SPEED, Modifiers.create(speedKey, attackSpeed - 4.0D, Modifiers.ADD));
        return builder.build();
    }

    public static Multimap<Attribute, AttributeModifier> armor(
            Multimap<Attribute, AttributeModifier> base,
            double armor,
            double toughness,
            double knockbackResistance
    ) {
        Modifiers.Key slotKey = base.get(Attributes.ARMOR).stream()
                .findFirst()
                .map(Modifiers::keyOf)
                .orElseThrow(() -> new IllegalStateException("Armor item is missing its slot modifier"));

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        base.entries().stream()
                .filter(entry -> entry.getKey() != Attributes.ARMOR
                        && entry.getKey() != Attributes.ARMOR_TOUGHNESS
                        && entry.getKey() != Attributes.KNOCKBACK_RESISTANCE)
                .forEach(entry -> builder.put(entry.getKey(), entry.getValue()));
        builder.put(Attributes.ARMOR, Modifiers.create(slotKey, armor, Modifiers.ADD));
        builder.put(Attributes.ARMOR_TOUGHNESS, Modifiers.create(slotKey, toughness, Modifiers.ADD));
        if (knockbackResistance != 0.0D) {
            builder.put(Attributes.KNOCKBACK_RESISTANCE, Modifiers.create(slotKey, knockbackResistance, Modifiers.ADD));
        }
        return builder.build();
    }

    private static Modifiers.Key modifierKey(Multimap<Attribute, AttributeModifier> base,
                                             Attribute attribute,
                                             String description) {
        return base.get(attribute).stream()
                .findFirst()
                .map(Modifiers::keyOf)
                .orElseThrow(() -> new IllegalStateException("Weapon is missing its " + description + " modifier"));
    }

    private ConfiguredItemAttributes() {
    }
}
