package com.leon.saintsdragons.common.config.dragon;

import java.util.Map;

public final class DragonElementalDamage {
    private DragonElementalDamage() {
    }

    public record Profile(Map<String, DragonElement> elements) {
        public static final Profile NONE = new Profile(Map.of());

        public Profile {
            elements = Map.copyOf(elements);
        }

        public boolean hasElementalAttacks() {
            return elements.values().stream().anyMatch(DragonElement::isElemental);
        }

        public DragonElement element(String ability) {
            return elements.getOrDefault(ability, DragonElement.PHYSICAL);
        }

        public DragonElement element(String ability, String component) {
            return element(ability + "." + component);
        }
    }

    public static float scale(double damage, double abilityMultiplier, double elementalMultiplier, DragonElement element) {
        return (float) (damage * abilityMultiplier * (element.isElemental() ? elementalMultiplier : 1.0D));
    }
}
