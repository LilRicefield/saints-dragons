package com.leon.saintsdragons.server.entity.interfaces;

import com.leon.saintsdragons.server.entity.component.DragonBannerInventory;
import net.minecraft.world.item.ItemStack;

public interface DragonBannerCarrier {
    DragonBannerInventory getDragonBannerInventory();

    default ItemStack getDragonBanner() {
        return getDragonBannerInventory().equipped();
    }
}
