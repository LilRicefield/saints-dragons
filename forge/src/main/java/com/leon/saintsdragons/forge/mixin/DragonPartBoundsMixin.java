package com.leon.saintsdragons.forge.mixin;

import com.leon.saintsdragons.forge.entity.part.ForgeDragonPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public abstract class DragonPartBoundsMixin {
    // The setter is final. Observe its argument without allocating a callback on every entity move.
    @ModifyVariable(method = "setBoundingBox", at = @At("HEAD"), argsOnly = true)
    private AABB saintsdragons$partBoundsChanged(AABB box) {
        if ((Object) this instanceof ForgeDragonPart part) part.invalidateEnvelope();
        return box;
    }
}
