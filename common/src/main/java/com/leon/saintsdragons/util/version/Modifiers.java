package com.leon.saintsdragons.util.version;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class Modifiers {
    public static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADDITION;
    public static final AttributeModifier.Operation MULTIPLY_BASE = AttributeModifier.Operation.MULTIPLY_BASE;
    public static final AttributeModifier.Operation MULTIPLY_TOTAL = AttributeModifier.Operation.MULTIPLY_TOTAL;

    private Modifiers() {
    }

    public static Key key(String path, UUID legacyId) {
        return new Key(legacyId, path);
    }

    public static Key keyOf(AttributeModifier modifier) {
        return new Key(modifier.getId(), modifier.getName());
    }

    public static AttributeModifier create(Key key, double amount, AttributeModifier.Operation operation) {
        return new AttributeModifier(key.id(), key.name(), amount, operation);
    }

    public static double amount(AttributeModifier modifier) {
        return modifier.getAmount();
    }

    public static AttributeModifier.Operation operation(AttributeModifier modifier) {
        return modifier.getOperation();
    }

    public static Collection<AttributeModifier> mainHandAttackDamage(ItemStack stack) {
        return stack.isEmpty() ? List.of()
                : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE);
    }

    @Nullable
    public static AttributeModifier get(AttributeInstance attribute, Key key) {
        return attribute.getModifier(key.id());
    }

    public static void remove(AttributeInstance attribute, Key key) {
        attribute.removeModifier(key.id());
    }

    public record Key(UUID id, String name) {
    }
}
