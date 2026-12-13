package com.leon.saintsdragons.server.entity.interfaces;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public interface DragonArmorCarrier {
    Container getDragonArmorInventory();

    boolean canEquipDragonArmor(ItemStack stack);

    default ItemStack getDragonArmor() {
        return getDragonArmorInventory().getItem(0);
    }

    default boolean hasDragonArmor() {
        return !getDragonArmor().isEmpty();
    }
}
