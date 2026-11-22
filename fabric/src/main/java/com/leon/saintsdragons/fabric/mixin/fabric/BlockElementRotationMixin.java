package com.leon.saintsdragons.fabric.mixin.fabric;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public abstract class BlockElementRotationMixin {
    // The standard angle keeps the JSON valid for 1.20.1. The opt-in angle preserves the authored tilt.
    @Inject(method = "getAngle", at = @At("RETURN"), cancellable = true)
    private void saintsdragons$readModelAngle(JsonObject rotation, CallbackInfoReturnable<Float> callback) {
        if (!rotation.has("saintsdragons:angle") || GsonHelper.getAsBoolean(rotation, "rescale", false)) {
            return;
        }
        float angle = GsonHelper.getAsFloat(rotation, "saintsdragons:angle");
        if (Math.abs(angle) <= 45.0F) {
            callback.setReturnValue(angle);
        }
    }
}
