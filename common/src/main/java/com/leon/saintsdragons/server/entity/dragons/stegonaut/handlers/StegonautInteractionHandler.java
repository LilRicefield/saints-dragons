package com.leon.saintsdragons.server.entity.dragons.stegonaut.handlers;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.component.DragonBabyComponent;
import com.leon.saintsdragons.server.entity.dragons.handlers.AbstractDragonInteractionHandler;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonBreedingInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonSaddleInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class StegonautInteractionHandler extends AbstractDragonInteractionHandler<Stegonaut> {
    public StegonautInteractionHandler(Stegonaut dragon) {
        super(dragon);
    }

    @Override
    protected Item getBinderItem() {
        return ModItems.STEGONAUT_BINDER.get();
    }

    @Override
    protected InteractionResult handleUntamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        if (heldItem.is(ModItems.RAW_DRAGONBLOOM.get())) {
            return handleSeedChewing(player, heldItem);
        }

        var baby = dragon.getBabyComponent();

        if (!dragon.isFood(heldItem)) {
            return InteractionResult.PASS;
        }

        if (dragon.isBaby() && baby != null) {
            DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.STEGONAUT_ID);
            boolean hearty = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            double tamingChance = hearty
                    ? config.extraDoubles().getOrDefault("taming_chance_hearty", 1.0)
                    : config.extraDoubles().getOrDefault("taming_chance_base", 1.0);
            return baby.tryHandleBabyFoodTaming(
                    player,
                    heldItem,
                    "entity.saintsdragons.stegonaut",
                    true,
                    true,
                    22,
                    hearty,
                    () -> {
                        dragon.triggerHitboxAnimation("interaction", "eat");
                        dragon.playEatMovingSound();
                    },
                    ticks -> {
                    },
                    tamingChance,
                    () -> {
                        dragon.tame(player);
                        dragon.setPackLeaderUuid(null);
                        dragon.setOrderedToSit(true);
                        dragon.setCommand(1);
                        player.displayClientMessage(
                                Component.translatable("entity.saintsdragons.stegonaut.tamed", dragon.getName()),
                                true
                        );
                        awardTamingAdvancement(player);
                    }
            );
        }

        if (!dragon.level().isClientSide) {
            if (!player.getAbilities().instabuild) {
                heldItem.shrink(1);
            }

            dragon.triggerHitboxAnimation("interaction", "eat");
            dragon.playEatMovingSound();

            DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.STEGONAUT_ID);
            boolean hearty = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            double tamingChance = hearty
                    ? config.extraDoubles().getOrDefault("taming_chance_hearty", 1.0)
                    : config.extraDoubles().getOrDefault("taming_chance_base", 1.0);
            if (DragonTamingChance.rollPercent(dragon.getRandom(), tamingChance)) {
                dragon.tame(player);
                dragon.setPackLeaderUuid(null);
                dragon.setOrderedToSit(true);
                dragon.setCommand(1);
                dragon.level().broadcastEntityEvent(dragon, (byte) 7);
                player.displayClientMessage(
                        Component.translatable("entity.saintsdragons.stegonaut.tamed", dragon.getName()),
                        true
                );
                awardTamingAdvancement(player);
            } else {
                dragon.level().broadcastEntityEvent(dragon, (byte) 6);
            }
        }

        return InteractionResult.sidedSuccess(dragon.level().isClientSide);
    }

    @Override
    protected InteractionResult handleTamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        if (heldItem.is(ModItems.RAW_DRAGONBLOOM.get())) {
            return handleSeedChewing(player, heldItem);
        }

        boolean isOwner = dragon.isOwnedBy(player);
        InteractionResult growthStuntResult = tryHandleGrowthStuntingFood(
                player,
                heldItem,
                "entity.saintsdragons.stegonaut",
                dragon.canFeed(),
                44,
                () -> {
                    dragon.triggerHitboxAnimation("interaction", "eat");
                    dragon.playEatMovingSound();
                },
                dragon::setFeedingCooldown
        );
        if (growthStuntResult != InteractionResult.PASS) {
            return growthStuntResult;
        }

        if (dragon.canReceiveFoodFrom(player) && player.isCrouching() && dragon.isFood(heldItem)) {
            return handleBreeding(player, heldItem);
        }

        if (dragon.canReceiveFoodFrom(player) && dragon.isFood(heldItem)) {
            return handleFeeding(player, heldItem);
        }

        InteractionResult equipmentResult = DragonSaddleInteractionHelper.handle(
                dragon,
                dragon,
                player,
                hand,
                heldItem
        );
        if (equipmentResult != InteractionResult.PASS) {
            return equipmentResult;
        }

        if (isOwner) {
            if (player.isCrouching() && dragon.canOwnerCommand(player) && hand == InteractionHand.MAIN_HAND) {
                return handleCommandCycling(player);
            }

            if (!player.isCrouching() && hand == InteractionHand.MAIN_HAND) {
                return handleMounting(player);
            }
        }

        return InteractionResult.PASS;
    }

    private InteractionResult handleSeedChewing(Player player, ItemStack heldItem) {
        boolean client = dragon.level().isClientSide;
        if (!client && dragon.tryStartSeedChewing()) {
            consumeHeldItem(player, heldItem);
        }
        return InteractionResult.sidedSuccess(client);
    }

    private InteractionResult handleMounting(Player player) {
        return handleStandardMounting(player);
    }

    private InteractionResult handleBreeding(Player player, ItemStack heldItem) {
        return DragonBreedingInteractionHelper.handleBreeding(
                dragon,
                player,
                heldItem,
                dragon::canFeed,
                "entity.saintsdragons.dragon.still_eating",
                0,
                () -> {
                    dragon.triggerHitboxAnimation("interaction", "eat");
                    dragon.playEatMovingSound();
                },
                dragon::setFeedingCooldown
        );
    }

    private InteractionResult handleFeeding(Player player, ItemStack heldItem) {
        var baby = dragon.getBabyComponent();
        if (!dragon.level().isClientSide) {
            if (!player.getAbilities().instabuild) {
                heldItem.shrink(1);
            }

            dragon.triggerHitboxAnimation("interaction", "eat");
            dragon.playEatMovingSound();

            boolean hearty = heldItem.is(ModItems.HEARTY_DRAGON_MEAL.get());
            boolean wasHungry = dragon.isHungry();

            if (dragon.isBaby()) {
                if (baby != null) {
                    baby.applyBabyGrowth(player, hearty, "entity.saintsdragons.stegonaut", 2400, DragonBabyComponent.HEARTY_MEAL_GROWTH_TICKS);
                }
            } else {
                float healAmount = hearty ? HeartyDragonMealItem.getDragonHealAmount(dragon) : 8.0f;
                float newHealth = Math.min(dragon.getHealth() + healAmount, dragon.getMaxHealth());
                dragon.setHealth(newHealth);
                dragon.applyFeedingHunger(hearty);
                dragon.level().broadcastEntityEvent(dragon, (byte) 6);
                dragon.level().broadcastEntityEvent(dragon, (byte) 7);

                String messageKey = newHealth >= dragon.getMaxHealth()
                        ? (wasHungry ? "entity.saintsdragons.dragon.feeding" : "entity.saintsdragons.stegonaut.fed")
                        : "entity.saintsdragons.stegonaut.fed_partial";
                player.displayClientMessage(Component.translatable(messageKey, dragon.getName()), true);
            }
        }

        return InteractionResult.sidedSuccess(dragon.level().isClientSide);
    }

    private void awardTamingAdvancement(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            var advancement = serverPlayer.server.getAdvancements()
                    .getAdvancement(SaintsDragonsCommon.rl("tame_stegonaut"));
            if (advancement != null) {
                serverPlayer.getAdvancements().award(advancement, "tame_stegonaut");
            }
        }
    }
}
