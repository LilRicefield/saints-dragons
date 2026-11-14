package com.leon.saintsdragons.server.entity.npc.trade;

import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.data.IvyHouseSavedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public final class IvyWanderingTraderTrades {
    public static final VillagerTrades.ItemListing MAP = (trader, random) -> new MerchantOffer(
            new ItemStack(Items.EMERALD, 24), new ItemStack(Items.COMPASS),
            new ItemStack(ModItems.IVY_HOUSE_MAP.get()), 1, 1, 0.0F);

    private IvyWanderingTraderTrades() {
    }

    public static MerchantOffers visibleOffers(WanderingTrader trader, MerchantOffers offers) {
        if (!(trader.getTradingPlayer() instanceof ServerPlayer player)
                || offers.stream().noneMatch(offer -> offer.getResult().is(ModItems.IVY_HOUSE_MAP.get()))) {
            return offers;
        }
        IvyHouseSavedData data = IvyHouseSavedData.get(player.serverLevel());
        data.rememberRecruitment(player);
        if (data.canGenerate(player.getUUID())) return offers;
        MerchantOffers visible = new MerchantOffers();
        for (MerchantOffer offer : offers) {
            if (!offer.getResult().is(ModItems.IVY_HOUSE_MAP.get())) visible.add(offer);
        }
        return visible;
    }
}
