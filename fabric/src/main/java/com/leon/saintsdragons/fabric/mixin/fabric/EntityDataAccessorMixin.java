package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.variant.DragonVariantAccess;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.commands.data.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityDataAccessor.class)
public abstract class EntityDataAccessorMixin {
    @Shadow @Final private Entity entity;

    @Inject(method = "setData", at = @At("HEAD"))
    private void saintsdragons$validateVariant(CompoundTag tag, CallbackInfo ci) throws CommandSyntaxException {
        DragonVariantAccess.validateEntityData(entity, tag);
    }
}
