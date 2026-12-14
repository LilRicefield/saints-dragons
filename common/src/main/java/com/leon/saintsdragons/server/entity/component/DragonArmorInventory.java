package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.item.DragonArmorItem;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.version.Modifiers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class DragonArmorInventory extends SimpleContainer {
    private static final Modifiers.Key ARMOR_MODIFIER_KEY = Modifiers.key("dragon_armor", UUID.fromString("43350cf0-65fe-4f01-ab20-17e52cb1a677"));
    private final Predicate<ItemStack> accepts;

    public DragonArmorInventory(DragonEntity dragon, Predicate<ItemStack> accepts, Consumer<ItemStack> syncEquipped) {
        super(1);
        this.accepts = accepts;
        addListener(container -> {
            if (dragon.level().isClientSide) return;
            ItemStack stack = container.getItem(0);
            var attribute = dragon.getAttribute(Attributes.ARMOR);
            if (attribute != null) {
                double points = stack.getItem() instanceof DragonArmorItem armor ? armor.armorPoints() : 0.0D;
                var previous = Modifiers.get(attribute, ARMOR_MODIFIER_KEY);
                if (previous == null || Modifiers.amount(previous) != points) {
                    if (previous != null) Modifiers.remove(attribute, ARMOR_MODIFIER_KEY);
                    if (points > 0.0D) {
                        attribute.addTransientModifier(Modifiers.create(ARMOR_MODIFIER_KEY, points, Modifiers.ADD));
                    }
                }
            }
            syncEquipped.accept(stack);
        });
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && accepts.test(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
