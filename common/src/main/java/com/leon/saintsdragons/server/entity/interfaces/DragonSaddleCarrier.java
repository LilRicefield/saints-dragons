package com.leon.saintsdragons.server.entity.interfaces;

import net.minecraft.server.level.ServerPlayer;

public interface DragonSaddleCarrier {
    boolean hasSaddle();

    void setSaddle(boolean saddled);

    void openEquipmentInventory(ServerPlayer player);

    default boolean canRemoveSaddle() {
        return !(this instanceof DragonChestCarrier chestCarrier) || !chestCarrier.hasAttachedChest();
    }
}
