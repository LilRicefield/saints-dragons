package com.leon.saintsdragons.util.version;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public final class ItemData {
    private ItemData() {
    }

    /** Compare item type and stack data, ignoring count. */
    public static boolean sameItemAndData(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameTags(first, second);
    }

    @Nullable
    public static CompoundTag read(ItemStack stack) {
        return stack.getTag();
    }

    public static CompoundTag copy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.copy();
    }

    public static void replace(ItemStack stack, CompoundTag tag) {
        stack.setTag(tag.isEmpty() ? null : tag);
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> editor) {
        CompoundTag tag = stack.getOrCreateTag();
        editor.accept(tag);
        if (tag.isEmpty()) {
            stack.setTag(null);
        }
    }

    public static boolean hasCustomName(ItemStack stack) {
        return stack.hasCustomHoverName();
    }

    public static void setCustomName(ItemStack stack, Component name) {
        stack.setHoverName(name);
    }

    @Nullable
    public static Integer mapId(ItemStack stack) {
        return MapItem.getMapId(stack);
    }

    public static void setMapId(ItemStack stack, int id) {
        stack.getOrCreateTag().putInt("map", id);
    }

    public static CompoundTag save(ItemStack stack, RegistryAccess registries) {
        return stack.save(new CompoundTag());
    }

    public static ItemStack load(CompoundTag tag, RegistryAccess registries) {
        return ItemStack.of(tag);
    }

    public static ListTag saveContainer(SimpleContainer container, RegistryAccess registries) {
        return container.createTag();
    }

    public static void loadContainer(SimpleContainer container, ListTag items, RegistryAccess registries) {
        container.fromTag(items);
    }
}
