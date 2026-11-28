package com.leon.saintsdragons.common.config.dragon;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

public record DragonStatModifiers(double maxHealth, double attackDamage,
                                  Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                                  double regenerationPerSecond, double criticalDamageReduction, double armorToughnessBonus,
                                  double elementalDamage, double lowHealthPhysicalDamageBonus,
                                  double criticalHitChance, double lifesteal) {
    public static final DragonStatModifiers NONE = new DragonStatModifiers(1.0D, 1.0D, Map.of(), null);

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor) {
        this(maxHealth, attackDamage, abilityDamage, armor, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, 0.0D, 0.0D, 0.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                               double regenerationPerSecond) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, regenerationPerSecond, 0.0D, 0.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                               double regenerationPerSecond, double criticalDamageReduction) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, regenerationPerSecond, criticalDamageReduction, 0.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                               double regenerationPerSecond, double criticalDamageReduction, double armorToughnessBonus) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, regenerationPerSecond,
                criticalDamageReduction, armorToughnessBonus, 1.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                               double regenerationPerSecond, double criticalDamageReduction, double armorToughnessBonus,
                               double elementalDamage) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, regenerationPerSecond,
                criticalDamageReduction, armorToughnessBonus, elementalDamage, 0.0D);
    }

    public DragonStatModifiers(double maxHealth, double attackDamage,
                               Map<String, Double> abilityDamage, @Nullable Double armor, double armorBonus,
                               double regenerationPerSecond, double criticalDamageReduction, double armorToughnessBonus,
                               double elementalDamage, double lowHealthPhysicalDamageBonus) {
        this(maxHealth, attackDamage, abilityDamage, armor, armorBonus, regenerationPerSecond,
                criticalDamageReduction, armorToughnessBonus, elementalDamage, lowHealthPhysicalDamageBonus, 0.0D, 0.0D);
    }

    public DragonStatModifiers {
        abilityDamage = Map.copyOf(abilityDamage);
        if (!Double.isFinite(maxHealth) || maxHealth <= 0.0D
                || !Double.isFinite(attackDamage) || attackDamage < 0.0D
                || abilityDamage.entrySet().stream().anyMatch(entry -> entry.getKey().isBlank()
                || !Double.isFinite(entry.getValue()) || entry.getValue() < 0.0D)
                || armor != null && (!Double.isFinite(armor) || armor < 0.0D)
                || !Double.isFinite(armorBonus) || armorBonus < 0.0D
                || !Double.isFinite(regenerationPerSecond) || regenerationPerSecond < 0.0D
                || !Double.isFinite(criticalDamageReduction) || criticalDamageReduction < 0.0D
                || criticalDamageReduction >= 1.0D
                || !Double.isFinite(armorToughnessBonus) || armorToughnessBonus < 0.0D
                || !Double.isFinite(elementalDamage) || elementalDamage < 0.0D
                || !Double.isFinite(lowHealthPhysicalDamageBonus) || lowHealthPhysicalDamageBonus < 0.0D
                || !Double.isFinite(criticalHitChance) || criticalHitChance < 0.0D || criticalHitChance > 1.0D
                || !Double.isFinite(lifesteal) || lifesteal < 0.0D || lifesteal > 1.0D) {
            throw new IllegalArgumentException("Invalid dragon stat modifiers");
        }
    }

    public double damage(String ability) {
        return abilityDamage.getOrDefault(ability, attackDamage);
    }

    public DragonStatModifiers remapAbilities(UnaryOperator<String> canonicalName) {
        if (abilityDamage.isEmpty()) {
            return this;
        }
        Map<String, Double> normalized = new LinkedHashMap<>();
        abilityDamage.forEach((key, value) -> {
            if (key.equals(canonicalName.apply(key))) {
                normalized.put(key, value);
            }
        });
        abilityDamage.forEach((key, value) -> normalized.putIfAbsent(canonicalName.apply(key), value));
        return normalized.equals(abilityDamage) ? this : new DragonStatModifiers(maxHealth, attackDamage, normalized,
                armor, armorBonus, regenerationPerSecond, criticalDamageReduction, armorToughnessBonus,
                elementalDamage, lowHealthPhysicalDamageBonus, criticalHitChance, lifesteal);
    }

    public DragonStatModifiers combine(DragonStatModifiers other) {
        Map<String, Double> abilities = new LinkedHashMap<>();
        TreeSet<String> keys = new TreeSet<>(abilityDamage.keySet());
        keys.addAll(other.abilityDamage.keySet());
        for (String key : keys) {
            abilities.put(key, damage(key) * other.damage(key));
        }
        return new DragonStatModifiers(maxHealth * other.maxHealth, attackDamage * other.attackDamage,
                abilities, other.armor != null ? other.armor : armor, armorBonus + other.armorBonus,
                regenerationPerSecond + other.regenerationPerSecond,
                1.0D - (1.0D - criticalDamageReduction) * (1.0D - other.criticalDamageReduction),
                armorToughnessBonus + other.armorToughnessBonus, elementalDamage * other.elementalDamage,
                lowHealthPhysicalDamageBonus + other.lowHealthPhysicalDamageBonus,
                Math.min(1.0D, criticalHitChance + other.criticalHitChance), Math.max(lifesteal, other.lifesteal));
    }

    public DragonStatModifiers stack(DragonStatModifiers other) {
        Map<String, Double> abilities = new LinkedHashMap<>();
        TreeSet<String> keys = new TreeSet<>(abilityDamage.keySet());
        keys.addAll(other.abilityDamage.keySet());
        for (String key : keys) {
            abilities.put(key, damage(key) + other.damage(key) - 1.0D);
        }
        return new DragonStatModifiers(maxHealth + other.maxHealth - 1.0D,
                attackDamage + other.attackDamage - 1.0D, abilities, other.armor != null ? other.armor : armor,
                armorBonus + other.armorBonus, regenerationPerSecond + other.regenerationPerSecond,
                1.0D - (1.0D - criticalDamageReduction) * (1.0D - other.criticalDamageReduction),
                armorToughnessBonus + other.armorToughnessBonus, elementalDamage + other.elementalDamage - 1.0D,
                lowHealthPhysicalDamageBonus + other.lowHealthPhysicalDamageBonus,
                Math.min(1.0D, criticalHitChance + other.criticalHitChance), Math.max(lifesteal, other.lifesteal));
    }

    public static DragonStatModifiers parse(JsonObject input) {
        JsonObject multipliers = input.has("multipliers")
                ? GsonHelper.getAsJsonObject(input, "multipliers") : new JsonObject();
        Map<String, Double> abilities = new LinkedHashMap<>();
        if (multipliers.has("ability_damage")) {
            GsonHelper.getAsJsonObject(multipliers, "ability_damage").entrySet()
                    .forEach(entry -> abilities.put(entry.getKey(), entry.getValue().getAsDouble()));
        }
        return new DragonStatModifiers(GsonHelper.getAsDouble(multipliers, "max_health", 1.0D),
                GsonHelper.getAsDouble(multipliers, "attack_damage", 1.0D), abilities,
                input.has("armor") ? GsonHelper.getAsDouble(input, "armor") : null,
                GsonHelper.getAsDouble(input, "armor_bonus", 0.0D),
                GsonHelper.getAsDouble(input, "regeneration_per_second", 0.0D),
                GsonHelper.getAsDouble(input, "critical_damage_reduction", 0.0D),
                GsonHelper.getAsDouble(input, "armor_toughness_bonus", 0.0D),
                GsonHelper.getAsDouble(multipliers, "elemental_damage", 1.0D),
                GsonHelper.getAsDouble(input, "low_health_physical_damage_bonus", 0.0D),
                GsonHelper.getAsDouble(input, "critical_hit_chance", 0.0D),
                GsonHelper.getAsDouble(input, "lifesteal", 0.0D));
    }
}
