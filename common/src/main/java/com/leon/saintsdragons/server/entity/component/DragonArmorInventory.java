package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.item.DragonArmorItem;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class DragonArmorInventory extends SimpleContainer {
    private static final UUID MODIFIER_ID = UUID.fromString("43350cf0-65fe-4f01-ab20-17e52cb1a677");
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
                var previous = attribute.getModifier(MODIFIER_ID);
                if (previous != null && previous.getAmount() != points) attribute.removeModifier(MODIFIER_ID);
                if (points > 0.0D && (previous == null || previous.getAmount() != points)) {
                    attribute.addTransientModifier(new AttributeModifier(
                            MODIFIER_ID, "Equipped dragon armor", points, AttributeModifier.Operation.ADDITION));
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
