package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.Animation;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.Taming;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.component.DragonBabyComponent;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.dragons.handlers.AbstractDragonInteractionHandler;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonBreedingInteractionHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HakugumaInteractionHandler extends AbstractDragonInteractionHandler<Hakuguma> {
    private static final String PREFIX = "entity.saintsdragons.hakuguma";
    private static final String LANG = PREFIX + ".";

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
        if (dragon.isBaby()) {
            var baby = dragon.getBabyComponent();
            if (baby == null) return InteractionResult.PASS;
            boolean heartyMeal = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            return baby.tryHandleBabyFoodTaming(player, heldItem, PREFIX, true, dragon.canFeed(),
                    Animation.EAT_TICKS, heartyMeal, dragon::playEatingFeedback, dragon::setFeedingCooldown,
                    tamingChance(heartyMeal), () -> tameAndSit(player));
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

            if (DragonTamingChance.rollPercent(dragon.getRandom(), tamingChance(heartyMeal))) {
                tameAndSit(player);
                if (heartyMeal) {
                    dragon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Taming.REGENERATION_TICKS, 1));
                }
                dragon.level().broadcastEntityEvent(dragon, (byte) 7);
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

    private double tamingChance(boolean heartyMeal) {
        return dragon.getConfiguredExtra(heartyMeal ? "taming_chance_hearty" : "taming_chance_base",
                heartyMeal ? Taming.CHANCE_HEARTY : Taming.CHANCE_BASE);
    }

    private void tameAndSit(Player player) {
        dragon.tame(player);
        dragon.setOrderedToSit(true);
        dragon.setCommand(1);
        awardTamingAdvancement(player);
    }

    @Override
    protected InteractionResult handleTamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        if (HakugumaHarvestHandler.isShears(heldItem)) {
            return dragon.shearTuft(player, hand);
        }
        if (dragon.isBaby()) {
            InteractionResult result = tryHandleGrowthStuntingFood(player, heldItem, PREFIX, dragon.canFeed(),
                    Animation.EAT_TICKS, dragon::playEatingFeedback, dragon::setFeedingCooldown);
            if (result != InteractionResult.PASS) return result;
        }
        if (dragon.canReceiveFoodFrom(player) && dragon.isFood(heldItem)) {
            if (!dragon.isBaby() && player.isCrouching()) {
                return DragonBreedingInteractionHelper.handleBreeding(dragon, player, heldItem, dragon::canFeed,
                        LANG + "still_eating", Animation.EAT_TICKS, dragon::playEatingFeedback, dragon::setFeedingCooldown);
            }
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
            var baby = dragon.getBabyComponent();
            if (dragon.isBaby() && baby != null) {
                baby.applyBabyGrowth(player, heartyMeal, PREFIX, 2400, DragonBabyComponent.HEARTY_MEAL_GROWTH_TICKS);
                return InteractionResult.CONSUME;
            }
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
