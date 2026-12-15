package com.leon.saintsdragons.server.entity.part;

import net.minecraft.world.entity.Entity;

public interface DragonPartProvider {
    Entity[] dragonParts();

    void updateDragonParts();

    default void removeDragonParts() {
    }
}
