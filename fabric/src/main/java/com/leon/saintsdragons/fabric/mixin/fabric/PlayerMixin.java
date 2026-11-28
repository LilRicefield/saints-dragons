package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.ability.DragonAttack;
import net.minecraft.world.damagesource.DamageSource;
import com.leon.saintsdragons.common.item.tools.DragonMeleeHitContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.common.item.tools.DragonheartSwordItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void saintsdragons$beforeDragonAttackHealthDamage(DamageSource source, float damage, CallbackInfo callback) {
        DragonAttack.beforeHealthDamage((Player) (Object) this, source);
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void saintsdragons$afterDragonAttackHealthDamage(DamageSource source, float damage, CallbackInfo callback) {
        DragonAttack.afterHealthDamage((Player) (Object) this, source);
    }
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void saintsdragons$checkDragonDismount(CallbackInfoReturnable<Boolean> callback) {
        Player player = (Player) (Object) this;
        if (player.getVehicle() instanceof RideableDragonBase dragon
                && dragon.getControllingPassenger() == player
                && !dragon.canRiderShiftDismount()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void saintsdragons$beginDirectMeleeHit(Entity target, CallbackInfo callback) {
        DragonMeleeHitContext.begin((Player) (Object) this, target);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void saintsdragons$endDirectMeleeHit(Entity target, CallbackInfo callback) {
        DragonMeleeHitContext.end((Player) (Object) this, target);
    }

    @ModifyConstant(method = "attack", constant = @Constant(floatValue = 1.5F))
    private float saintsdragons$applyWeaponCriticalDamage(float vanillaMultiplier) {
        Player player = (Player) (Object) this;
        if (player.getMainHandItem().getItem() instanceof DragonheartSwordItem sword) {
            return vanillaMultiplier + sword.getCriticalDamageBonus();
        }
        return vanillaMultiplier;
    }
}
