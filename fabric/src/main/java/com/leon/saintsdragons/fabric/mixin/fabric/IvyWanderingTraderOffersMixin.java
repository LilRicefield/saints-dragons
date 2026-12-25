package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.npc.trade.IvyWanderingTraderTrades;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public abstract class IvyWanderingTraderOffersMixin {
    @Unique
    private boolean saintsdragons$savingOffers;

    @Inject(method = "getOffers", at = @At("RETURN"), cancellable = true)
    private void saintsdragons$filterIvyMapOffer(CallbackInfoReturnable<MerchantOffers> cir) {
        if (!saintsdragons$savingOffers && (Object) this instanceof WanderingTrader trader) {
            cir.setReturnValue(IvyWanderingTraderTrades.visibleOffers(trader, cir.getReturnValue()));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void saintsdragons$beginSavingOffers(CompoundTag tag, CallbackInfo ci) {
        saintsdragons$savingOffers = true;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void saintsdragons$endSavingOffers(CompoundTag tag, CallbackInfo ci) {
        saintsdragons$savingOffers = false;
    }
}
