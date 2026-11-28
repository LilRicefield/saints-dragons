package com.leon.saintsdragons.common.config.dragon.profile;

public final class DragonTraitStatProfile {
    private DragonTraitStatProfile() {
    }

    public static final class TierRoll {
        public static final int I_WEIGHT = 650;
        public static final int II_WEIGHT = 250;
        public static final int III_WEIGHT = 80;
        public static final int IV_WEIGHT = 18;
        public static final int V_WEIGHT = 2;

        private TierRoll() {
        }
    }

    public static final class Reroll {
        public static final int I_WEIGHT = 40;
        public static final int II_WEIGHT = 30;
        public static final int III_WEIGHT = 20;
        public static final int IV_WEIGHT = 8;
        public static final int V_WEIGHT = 2;

        private Reroll() {
        }
    }

    public static final class Fortitude {
        public static final double I_TOUGHNESS_BONUS = 5.0D;
        public static final double II_TOUGHNESS_BONUS = 10.0D;
        public static final double III_TOUGHNESS_BONUS = 15.0D;
        public static final double IV_TOUGHNESS_BONUS = 20.0D;
        public static final double V_TOUGHNESS_BONUS = 25.0D;

        private Fortitude() {
        }
    }

    public static final class Tenacious {
        public static final float HEALTH_THRESHOLD = 0.25F;
        public static final double I_DAMAGE_REDUCTION = 0.05D;
        public static final double II_DAMAGE_REDUCTION = 0.10D;
        public static final double III_DAMAGE_REDUCTION = 0.15D;
        public static final int I_ROLL_WEIGHT = TierRoll.I_WEIGHT;
        public static final int II_ROLL_WEIGHT = TierRoll.II_WEIGHT;
        public static final int III_ROLL_WEIGHT = TierRoll.III_WEIGHT + TierRoll.IV_WEIGHT + TierRoll.V_WEIGHT;

        private Tenacious() {
        }
    }

    public static final class Ravager {
        public static final double I_DAMAGE_MULTIPLIER = 1.04D;
        public static final double II_DAMAGE_MULTIPLIER = 1.08D;
        public static final double III_DAMAGE_MULTIPLIER = 1.12D;
        public static final double IV_DAMAGE_MULTIPLIER = 1.16D;
        public static final double V_DAMAGE_MULTIPLIER = 1.20D;

        private Ravager() {
        }
    }

    public static final class Ferocity {
        public static final double CHANCE_PER_TIER = 0.02D;
        public static final float CRITICAL_DAMAGE_MULTIPLIER = 1.5F;

        private Ferocity() {
        }
    }

    public static final class Sanguine {
        public static final double LIFESTEAL_PER_TIER = 0.01D;
        public static final double MAX_HEALTH_PER_ATTACK = 0.02D;

        private Sanguine() {
        }
    }

    public static final class Predator {
        public static final double HEALTH_THRESHOLD = 0.30D;
        public static final double I_DAMAGE_BONUS = 0.03D;
        public static final double II_DAMAGE_BONUS = 0.06D;
        public static final double III_DAMAGE_BONUS = 0.09D;
        public static final double IV_DAMAGE_BONUS = 0.12D;
        public static final double V_DAMAGE_BONUS = 0.15D;

        private Predator() {
        }
    }

    public static final class Resonance {
        public static final double I_DAMAGE_MULTIPLIER = 1.06D;
        public static final double II_DAMAGE_MULTIPLIER = 1.12D;
        public static final double III_DAMAGE_MULTIPLIER = 1.18D;
        public static final double IV_DAMAGE_MULTIPLIER = 1.24D;
        public static final double V_DAMAGE_MULTIPLIER = 1.30D;

        private Resonance() {
        }
    }

    public static final class Renewal {
        public static final double I_REGENERATION_PER_SECOND = 0.001D;
        public static final double II_REGENERATION_PER_SECOND = 0.002D;
        public static final double III_REGENERATION_PER_SECOND = 0.003D;
        public static final double IV_REGENERATION_PER_SECOND = 0.004D;
        public static final double V_REGENERATION_PER_SECOND = 0.005D;
        public static final int COMBAT_DELAY_TICKS = 20 * 12;
        public static final int HEAL_INTERVAL_TICKS = 20;

        private Renewal() {
        }
    }

    public static final class Ironhide {
        public static final double I_ARMOR_BONUS = 5.0D;
        public static final double II_ARMOR_BONUS = 10.0D;
        public static final double III_ARMOR_BONUS = 15.0D;
        public static final double IV_ARMOR_BONUS = 20.0D;
        public static final double V_ARMOR_BONUS = 25.0D;
        public static final int I_ROLL_WEIGHT = TierRoll.I_WEIGHT;
        public static final int II_ROLL_WEIGHT = TierRoll.II_WEIGHT;
        public static final int III_ROLL_WEIGHT = TierRoll.III_WEIGHT;
        public static final int IV_ROLL_WEIGHT = TierRoll.IV_WEIGHT;
        public static final int V_ROLL_WEIGHT = TierRoll.V_WEIGHT;

        private Ironhide() {
        }
    }

    public static final class Sentinel {
        public static final double I_HEALTH_MULTIPLIER = 1.05D;
        public static final double II_HEALTH_MULTIPLIER = 1.10D;
        public static final double III_HEALTH_MULTIPLIER = 1.15D;
        public static final double IV_HEALTH_MULTIPLIER = 1.20D;
        public static final double V_HEALTH_MULTIPLIER = 1.25D;
        public static final int I_ROLL_WEIGHT = TierRoll.I_WEIGHT;
        public static final int II_ROLL_WEIGHT = TierRoll.II_WEIGHT;
        public static final int III_ROLL_WEIGHT = TierRoll.III_WEIGHT;
        public static final int IV_ROLL_WEIGHT = TierRoll.IV_WEIGHT;
        public static final int V_ROLL_WEIGHT = TierRoll.V_WEIGHT;

        private Sentinel() {
        }
    }
}
