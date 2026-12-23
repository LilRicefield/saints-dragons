package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.ability.DragonAttack;
import com.leon.saintsdragons.common.item.DragonlordArmorSetBonus;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.effect.FeatherFlareStun;
import net.minecraft.world.entity.Mob;
import com.leon.saintsdragons.common.item.tools.DragonMeleeHitContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow @Nullable protected Player lastHurtByPlayer;
    @Shadow protected int lastHurtByPlayerTime;

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void saintsdragons$beforeDragonAttackHealthDamage(DamageSource source, float damage, CallbackInfo callback) {
        DragonAttack.beforeHealthDamage((LivingEntity) (Object) this, source);
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void saintsdragons$afterDragonAttackHealthDamage(DamageSource source, float damage, CallbackInfo callback) {
        DragonAttack.afterHealthDamage((LivingEntity) (Object) this, source);
    }
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void saintsdragons$restrictStunnedMobMovement(CallbackInfo callback) {
        if ((Object) this instanceof Mob mob && FeatherFlareStun.isStunned(mob)) {
            FeatherFlareStun.restrictMovement(mob);
        }
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float saintsdragons$modifyDirectMeleeDamage(float damage, DamageSource source) {
        return DragonMeleeHitContext.modifyDamage((LivingEntity) (Object) this, source, damage);
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isDeadOrDying()Z", ordinal = 1))
    private void saintsdragons$creditDragonOwner(DamageSource source, float damage,
                                                 CallbackInfoReturnable<Boolean> callback) {
        if (source.getEntity() instanceof DragonEntity dragon && dragon.isTame()) {
            lastHurtByPlayerTime = 100;
            lastHurtByPlayer = dragon.getOwner() instanceof Player owner ? owner : null;
        }
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void saintsdragons$observeDirectMeleeResult(DamageSource source, float damage,
                                                        CallbackInfoReturnable<Boolean> callback) {
        DragonMeleeHitContext.observeResult((LivingEntity) (Object) this, source, callback.getReturnValue());
    }

    @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
    private void saintsdragons$keepDragonlordFlightActive(CallbackInfo callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof ServerPlayer player
                && DragonlordArmorSetBonus.isFlightActive(player)
                && player.isFallFlying()
                && !player.onGround()
                && !player.isPassenger()
                && !player.hasEffect(MobEffects.LEVITATION)) {
            callback.cancel();
        }
    }
}
