package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.client.input.ControlChordKeyMapping;
import com.leon.saintsdragons.client.input.DragonRideInputHandler;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(KeyMapping.class)
public abstract class FlexKeyMappingMixin {
    // Vanilla's lookup holds just one mapping per key. Either binding can win a rebuild.
    @ModifyVariable(method = "set", at = @At("STORE"), ordinal = 0)
    private static KeyMapping saintsdragons$routeFlexState(KeyMapping mapped, InputConstants.Key key, boolean down) {
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() != InputConstants.KEY_4) return mapped;
        KeyMapping flex = DragonRideInputHandler.DRAGON_FLEX;
        if (!flex.isDefault()) return mapped;
        // Release Flex even when Ctrl was released first or the rider dismounted.
        if (!down) flex.setDown(false);
        return saintsdragons$routeFour(mapped, flex, down);
    }

    @ModifyVariable(method = "click", at = @At("STORE"), ordinal = 0)
    private static KeyMapping saintsdragons$routeFlexClick(KeyMapping mapped, InputConstants.Key key) {
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() != InputConstants.KEY_4) return mapped;
        KeyMapping flex = DragonRideInputHandler.DRAGON_FLEX;
        return flex.isDefault() ? saintsdragons$routeFour(mapped, flex, true) : mapped;
    }

    @Unique
    private static KeyMapping saintsdragons$routeFour(KeyMapping mapped, KeyMapping flex, boolean down) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.options == null) return mapped;
        if (down && client.player != null && client.player.getVehicle() instanceof RideableDragonBase dragon
                && dragon.canBeControlledBy(client.player) && ControlChordKeyMapping.isControlDown()) {
            return flex;
        }
        if (mapped != flex) return mapped;
        for (KeyMapping slot : client.options.keyHotbarSlots) {
            if (slot.matches(InputConstants.KEY_4, -1)) return slot;
        }
        return null;
    }
}
