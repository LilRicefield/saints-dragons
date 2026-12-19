package com.leon.saintsdragons.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class DragonArmorItem extends Item implements DyeableLeatherItem {
    private final int armorPoints;

    public DragonArmorItem(Properties properties, int armorPoints) {
        super(properties.stacksTo(1));
        this.armorPoints = armorPoints;
    }

    public int armorPoints() {
        return armorPoints;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.saintsdragons.dragon_armor.points", armorPoints));
        tooltip.add(Component.translatable("item.saintsdragons.dragon_armor.dyeable").withStyle(ChatFormatting.GRAY));
    }
}
