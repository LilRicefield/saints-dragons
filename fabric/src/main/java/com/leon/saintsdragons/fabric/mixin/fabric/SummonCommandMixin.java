package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.variant.DragonVariantAccess;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SummonCommand.class)
public abstract class SummonCommandMixin {
    @Inject(method = "createEntity", at = @At("HEAD"))
    private static void saintsdragons$validateVariant(CommandSourceStack source,
            Holder.Reference<EntityType<?>> type, Vec3 position, CompoundTag tag, boolean initialize,
            CallbackInfoReturnable<Entity> cir) throws CommandSyntaxException {
        DragonVariantAccess.validateSummon(BuiltInRegistries.ENTITY_TYPE.getKey(type.value()), tag);
    }
}
