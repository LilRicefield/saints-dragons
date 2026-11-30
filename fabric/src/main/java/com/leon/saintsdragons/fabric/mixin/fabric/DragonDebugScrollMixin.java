package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.client.debug.DragonDebugClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class DragonDebugScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void saintsdragons$scrollDebugPage(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (window == Minecraft.getInstance().getWindow().getWindow() && DragonDebugClient.scroll(vertical)) ci.cancel();
    }
}
