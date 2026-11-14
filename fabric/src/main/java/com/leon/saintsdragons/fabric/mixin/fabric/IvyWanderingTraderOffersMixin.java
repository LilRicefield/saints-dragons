package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.npc.trade.IvyWanderingTraderTrades;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public abstract class IvyWanderingTraderOffersMixin {
    @Shadow
    protected MerchantOffers offers;

    @Inject(method = "getOffers", at = @At("RETURN"), cancellable = true)
    private void saintsdragons$filterIvyMapOffer(CallbackInfoReturnable<MerchantOffers> cir) {
        if ((Object) this instanceof WanderingTrader trader) {
            cir.setReturnValue(IvyWanderingTraderTrades.visibleOffers(trader, cir.getReturnValue()));
        }
    }

    @Redirect(method = "addAdditionalSaveData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/npc/AbstractVillager;getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;"))
    private MerchantOffers saintsdragons$saveAllOffers(AbstractVillager villager) {
        if (offers == null) villager.getOffers();
        return offers;
    }
}
