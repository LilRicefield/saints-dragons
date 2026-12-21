package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.client.input.DragonPartInteractionTargeting;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Minecraft.class)
public abstract class DragonPartInteractionMixin {
    @WrapMethod(method = "startUseItem")
    private void saintsdragons$useThroughDragonParts(Operation<Void> original) {
        Minecraft client = (Minecraft) (Object) this;
        HitResult hit = client.hitResult;
        HitResult target = DragonPartInteractionTargeting.pick(client);
        if (target == hit || target == null) {
            original.call();
            return;
        }

        // Fabric callbacks and item handlers may read the client fields directly.
        Entity crosshair = client.crosshairPickEntity;
        try {
            client.hitResult = target;
            client.crosshairPickEntity = target instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
            original.call();
        } finally {
            client.hitResult = hit;
            client.crosshairPickEntity = crosshair;
        }
    }
}
