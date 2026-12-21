package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.version.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;

public final class DragonBannerInventory extends SimpleContainer {
    private final DragonEntity dragon;
    private final EntityDataAccessor<ItemStack> syncedBanner;
    private final String saveKey;

    public DragonBannerInventory(DragonEntity dragon, EntityDataAccessor<ItemStack> syncedBanner, String saveKey) {
        super(1);
        this.dragon = dragon;
        this.syncedBanner = syncedBanner;
        this.saveKey = saveKey;
        if (!dragon.level().isClientSide) {
            addListener(container -> {
                ItemStack banner = container.getItem(0);
                if (!ItemStack.matches(dragon.getEntityData().get(syncedBanner), banner)) {
                    dragon.getEntityData().set(syncedBanner, banner.copy());
                }
            });
        }
    }

    public ItemStack equipped() {
        return dragon.level().isClientSide ? dragon.getEntityData().get(syncedBanner) : getItem(0);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && stack.getItem() instanceof BannerItem;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    public void save(CompoundTag tag) {
        ItemStack banner = getItem(0);
        if (!banner.isEmpty()) tag.put(saveKey, ItemData.save(banner, dragon.level().registryAccess()));
    }

    public void load(CompoundTag tag) {
        ItemStack banner = ItemData.load(tag.getCompound(saveKey), dragon.level().registryAccess());
        setItem(0, canPlaceItem(0, banner) ? banner.copyWithCount(1) : ItemStack.EMPTY);
    }
}
