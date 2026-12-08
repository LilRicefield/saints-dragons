package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.Taming;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.dragons.handlers.AbstractDragonInteractionHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HakugumaInteractionHandler extends AbstractDragonInteractionHandler<Hakuguma> {
    private static final String LANG = "entity.saintsdragons.hakuguma.";

    public HakugumaInteractionHandler(Hakuguma dragon) {
        super(dragon);
    }

    @Override
    protected Item getBinderItem() {
        return ModItems.HAKUGUMA_BINDER.get();
    }

    @Override
    protected InteractionResult handleUntamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        if (!dragon.isFood(heldItem)) {
            return InteractionResult.PASS;
        }
        if (dragon.isTamingStunned() && !dragon.isReadyForTamingFeed()) {
            sendStatusMessage(player, LANG + "taming_dazed");
            return InteractionResult.CONSUME;
        }
        if (!dragon.canFeed()) {
            sendStatusMessage(player, LANG + "still_eating");
            return InteractionResult.CONSUME;
        }
        if (!dragon.isReadyForTamingFeed() && dragon.getHealth() > dragon.getTamingThreshold() + 1.0F) {
            sendStatusMessage(player, LANG + "taming_need_weakened", dragon.getName(),
                    Math.round(dragon.getTamingThreshold()));
            return InteractionResult.CONSUME;
        }

        boolean client = dragon.level().isClientSide;
        if (!client) {
            boolean heartyMeal = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            consumeHeldItem(player, heldItem);
            dragon.startEating();
            dragon.applyFeedingHunger(heartyMeal);
            dragon.enterTamingStun();

            double tameChance = dragon.getConfiguredExtra(heartyMeal ? "taming_chance_hearty" : "taming_chance_base",
                    heartyMeal ? Taming.CHANCE_HEARTY : Taming.CHANCE_BASE);
            if (DragonTamingChance.rollPercent(dragon.getRandom(), tameChance)) {
                dragon.tame(player);
                if (heartyMeal) {
                    dragon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Taming.REGENERATION_TICKS, 1));
                }
                dragon.setOrderedToSit(true);
                dragon.setCommand(1);
                dragon.level().broadcastEntityEvent(dragon, (byte) 7);
                awardTamingAdvancement(player);
                dragon.resetTamingFailures();
                dragon.clearTamingRecovery();
            } else {
                dragon.setTamingRecoveryTarget(dragon.getMaxHealth());
                dragon.incrementTamingFailures();
                dragon.level().broadcastEntityEvent(dragon, (byte) 6);
                sendStatusMessage(player, LANG + "taming_failed");
            }
        }
        return InteractionResult.sidedSuccess(client);
    }

    @Override
    protected InteractionResult handleTamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        if (HakugumaHarvestHandler.isShears(heldItem)) {
            return dragon.shearTuft(player, hand);
        }
        if (dragon.canReceiveFoodFrom(player) && dragon.isFood(heldItem)) {
            return handleFeeding(player, heldItem);
        }
        if (!dragon.isOwnedBy(player) || player.isSpectator() || hand != InteractionHand.MAIN_HAND || !heldItem.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (dragon.canOwnerCommand(player)) {
            return dragon.isVehicle() ? InteractionResult.sidedSuccess(dragon.level().isClientSide) : handleCommandCycling(player);
        }
        if (player.isPassenger()) {
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }
        return handleStandardMounting(player);
    }

    @Override
    protected InteractionResult handleCommandCycling(Player player) {
        if (!dragon.level().isClientSide) {
            dragon.getAIMovement().stopAndClearAllMovement();
        }
        return super.handleCommandCycling(player);
    }

    private InteractionResult handleFeeding(Player player, ItemStack heldItem) {
        if (!dragon.canFeed()) {
            sendStatusMessage(player, LANG + "still_eating");
            return InteractionResult.CONSUME;
        }
        if (!dragon.level().isClientSide) {
            boolean heartyMeal = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            boolean wasHungry = dragon.isHungry();
            consumeHeldItem(player, heldItem);
            dragon.startEating();
            dragon.heal(heartyMeal ? HeartyDragonMealItem.getDragonHealAmount(dragon) : Taming.FEED_HEAL);
            dragon.applyFeedingHunger(heartyMeal);
            dragon.level().broadcastEntityEvent(dragon, (byte) 6);
            dragon.level().broadcastEntityEvent(dragon, (byte) 7);

            String messageKey = dragon.getHealth() >= dragon.getMaxHealth()
                    ? (wasHungry ? "entity.saintsdragons.dragon.feeding" : LANG + "fed")
                    : LANG + "fed_partial";
            sendStatusMessage(player, messageKey);
        }
        return InteractionResult.sidedSuccess(dragon.level().isClientSide);
    }

    private void awardTamingAdvancement(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        var advancement = serverPlayer.server.getAdvancements().getAdvancement(SaintsDragonsCommon.rl("tame_hakuguma"));
        if (advancement != null) {
            serverPlayer.getAdvancements().award(advancement, "tame_hakuguma");
        }
    }
}
