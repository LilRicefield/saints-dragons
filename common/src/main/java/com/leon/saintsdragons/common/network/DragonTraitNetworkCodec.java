package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DragonTraitNetworkCodec {
    private DragonTraitNetworkCodec() {
    }

    public static void write(FriendlyByteBuf buffer, DragonTraitDefinition trait) {
        buffer.writeResourceLocation(trait.id());
        DragonStatModifiers modifiers = trait.modifiers();
        buffer.writeDouble(modifiers.maxHealth());
        buffer.writeDouble(modifiers.attackDamage());
        buffer.writeBoolean(modifiers.armor() != null);
        if (modifiers.armor() != null) {
            buffer.writeDouble(modifiers.armor());
        }
        buffer.writeDouble(modifiers.armorBonus());
        buffer.writeDouble(modifiers.regenerationPerSecond());
        buffer.writeDouble(modifiers.criticalDamageReduction());
        buffer.writeDouble(modifiers.armorToughnessBonus());
        buffer.writeDouble(modifiers.elementalDamage());
        buffer.writeDouble(modifiers.lowHealthPhysicalDamageBonus());
        buffer.writeDouble(modifiers.criticalHitChance());
        buffer.writeDouble(modifiers.lifesteal());
        buffer.writeVarInt(modifiers.abilityDamage().size());
        for (Map.Entry<String, Double> damage : modifiers.abilityDamage().entrySet()) {
            buffer.writeUtf(damage.getKey(), 128);
            buffer.writeDouble(damage.getValue());
        }
        DragonTraitDefinition.Roll roll = trait.roll();
        buffer.writeBoolean(roll != null);
        if (roll != null) {
            buffer.writeResourceLocation(roll.family());
            buffer.writeVarInt(roll.weight());
            buffer.writeBoolean(DragonTraitRegistry.isStackable(roll.family()));
        }
    }

    public static DragonTraitDefinition read(FriendlyByteBuf buffer) {
        ResourceLocation id = buffer.readResourceLocation();
        double health = buffer.readDouble();
        double damage = buffer.readDouble();
        Double armor = buffer.readBoolean() ? buffer.readDouble() : null;
        double armorBonus = buffer.readDouble();
        double regeneration = buffer.readDouble();
        double criticalReduction = buffer.readDouble();
        double toughness = buffer.readDouble();
        double elementalDamage = buffer.readDouble();
        double lowHealthPhysicalDamageBonus = buffer.readDouble();
        double criticalHitChance = buffer.readDouble();
        double lifesteal = buffer.readDouble();
        int abilityCount = buffer.readVarInt();
        if (abilityCount < 0 || abilityCount > 256) {
            throw new IllegalArgumentException("Invalid dragon trait ability count");
        }
        Map<String, Double> abilities = new LinkedHashMap<>();
        for (int i = 0; i < abilityCount; i++) {
            abilities.put(buffer.readUtf(128), buffer.readDouble());
        }
        DragonTraitDefinition.Roll roll = buffer.readBoolean()
                ? new DragonTraitDefinition.Roll(buffer.readResourceLocation(), buffer.readVarInt(), buffer.readBoolean())
                : null;
        return new DragonTraitDefinition(id, new DragonStatModifiers(health, damage, abilities, armor,
                armorBonus, regeneration, criticalReduction, toughness, elementalDamage, lowHealthPhysicalDamageBonus,
                criticalHitChance, lifesteal), roll);
    }
}
