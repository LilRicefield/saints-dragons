package com.leon.saintsdragons.common.config.dragon;

import java.util.Map;

public final class DragonElementalDamage {
    private DragonElementalDamage() {
    }

    public record Profile(Map<String, DragonElement> elements, Map<String, String> aliases) {
        public static final Profile NONE = new Profile(Map.of());

        public Profile(Map<String, DragonElement> elements) {
            this(elements, Map.of());
        }

        public Profile {
            elements = Map.copyOf(elements);
            aliases = Map.copyOf(aliases);
        }

        public String canonicalAbility(String ability) {
            int separator = ability.indexOf('.');
            String name = separator < 0 ? ability : ability.substring(0, separator);
            String canonical = aliases.getOrDefault(name, name);
            return separator < 0 ? canonical : canonical + ability.substring(separator);
        }

        public boolean hasElementalAttacks() {
            return elements.values().stream().anyMatch(DragonElement::isElemental);
        }

        public DragonElement element(String ability) {
            return elements.getOrDefault(canonicalAbility(ability), DragonElement.PHYSICAL);
        }

        public DragonElement element(String ability, String component) {
            return element(ability + "." + component);
        }
    }

    public static float scale(double damage, double abilityMultiplier, double elementalMultiplier, DragonElement element) {
        return (float) (damage * abilityMultiplier * (element.isElemental() ? elementalMultiplier : 1.0D));
    }
}
