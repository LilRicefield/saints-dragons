package com.leon.saintsdragons.common.config.dragon;

public enum DragonElement {
    PHYSICAL,
    LIGHTNING,
    FIRE,
    POISON,
    WATER,
    ICE;

    public boolean isElemental() {
        return this != PHYSICAL;
    }
}
