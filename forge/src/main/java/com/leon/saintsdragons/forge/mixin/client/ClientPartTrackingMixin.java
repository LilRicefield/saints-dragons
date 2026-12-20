package com.leon.saintsdragons.forge.mixin.client;

import com.leon.saintsdragons.forge.entity.part.ForgePartIndex;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$EntityCallbacks")
public abstract class ClientPartTrackingMixin {
    // Invalidate on the actual part map writes, including same-size ID replacements.
    @Inject(method = {"onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V"},
            at = {
                @At(value = "INVOKE", shift = At.Shift.AFTER, remap = false,
                        target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;put(ILjava/lang/Object;)Ljava/lang/Object;"),
                @At(value = "INVOKE", shift = At.Shift.AFTER, remap = false,
                        target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;remove(I)Ljava/lang/Object;")
            }, require = 2)
    private void saintsdragons$partsChanged(Entity entity, CallbackInfo ci) {
        ((ForgePartIndex.Holder) entity.level()).saintsdragons$invalidatePartIndex();
    }
}
