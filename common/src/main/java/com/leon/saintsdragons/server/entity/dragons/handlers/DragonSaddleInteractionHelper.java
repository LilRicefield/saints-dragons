package com.leon.saintsdragons.server.entity.dragons.handlers;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.interfaces.DragonArmorCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonChestCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSaddleCarrier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class DragonSaddleInteractionHelper {
    private DragonSaddleInteractionHelper() {
    }

    public static InteractionResult handle(
            RideableDragonBase dragon,
            DragonSaddleCarrier carrier,
            Player player,
            InteractionHand hand,
            ItemStack heldItem
    ) {
        if (hand != InteractionHand.MAIN_HAND || !dragon.isOwnedBy(player) || dragon.isBaby()) {
            return InteractionResult.PASS;
        }

        if (dragon instanceof DragonArmorCarrier armorCarrier && heldItem.getItem() instanceof DyeItem dye) {
            ItemStack armor = armorCarrier.getDragonArmor();
            if (armor.getItem() instanceof DyeableLeatherItem) {
                if (!dragon.level().isClientSide) {
                    ItemStack dyed = DyeableLeatherItem.dyeArmor(armor, List.of(dye));
                    armorCarrier.getDragonArmorInventory().setItem(0, dyed);
                    consumeOne(player, heldItem);
                    dragon.playSound(SoundEvents.DYE_USE, 1.0F, 1.0F);
                    DragonAdvancements.FASHION_OVER_FUNCTION.award(player);
                }
                return InteractionResult.sidedSuccess(dragon.level().isClientSide);
            }
        }

        if (heldItem.is(Items.SADDLE) && !carrier.hasSaddle()) {
            if (!dragon.level().isClientSide) {
                carrier.setSaddle(true);
                consumeOne(player, heldItem);
                dragon.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 1.0F);
                DragonAdvancements.SADDLE_UP.award(player);
            }
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        if (dragon instanceof DragonBannerCarrier bannerCarrier && heldItem.getItem() instanceof BannerItem) {
            if (!dragon.level().isClientSide && bannerCarrier.getDragonBanner().isEmpty()) {
                bannerCarrier.getDragonBannerInventory().setItem(0, heldItem.copyWithCount(1));
                consumeOne(player, heldItem);
                dragon.playSound(SoundEvents.UI_LOOM_TAKE_RESULT, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        if (dragon instanceof DragonArmorCarrier armorCarrier && armorCarrier.canEquipDragonArmor(heldItem)) {
            if (!dragon.level().isClientSide && !armorCarrier.hasDragonArmor()) {
                armorCarrier.getDragonArmorInventory().setItem(0, heldItem.copyWithCount(1));
                consumeOne(player, heldItem);
                dragon.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.0F);
                DragonAdvancements.BARDING_UP.award(player);
            }
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        if (dragon instanceof DragonChestCarrier chestCarrier && heldItem.is(Items.CHEST) && !chestCarrier.hasAttachedChest()) {
            if (!carrier.hasSaddle()) {
                sendMessage(player, "entity.saintsdragons.all.chest_requires_saddle", dragon.getName());
                return InteractionResult.sidedSuccess(dragon.level().isClientSide);
            }
            if (!dragon.level().isClientSide) {
                chestCarrier.setAttachedChest(true);
                consumeOne(player, heldItem);
                dragon.playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
                DragonAdvancements.PACK_ANIMAL.award(player);
            }
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        if (!player.isCrouching() && !carrier.hasSaddle()) {
            if (player instanceof ServerPlayer serverPlayer) carrier.openEquipmentInventory(serverPlayer);
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        return InteractionResult.PASS;
    }

    private static void consumeOne(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    private static void sendMessage(Player player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(Component.translatable(key, args), true);
        }
    }
}
