package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.base.DragonPartEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class ProjectileDragonPartMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void saintsdragons$passOwnMountParts(Entity target, CallbackInfoReturnable<Boolean> callback) {
        if (target instanceof DragonPartEntity part && part.ridesWith(((Projectile) (Object) this).getOwner())) {
            callback.setReturnValue(false);
        }
    }
}
