package com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.component.DragonBabyComponent;
import com.leon.saintsdragons.server.entity.dragons.handlers.AbstractDragonInteractionHandler;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonBreedingInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonSaddleInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;


public class VarasuchusInteractionHandler extends AbstractDragonInteractionHandler<Varasuchus> {

    public VarasuchusInteractionHandler(Varasuchus dragon) {
        super(dragon);
    }

    @Override
    protected InteractionResult handleUntamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.VARASUCHUS_ID);
        boolean legacyTaming = config.extraBoolean("legacy_taming", false);

        if (dragon.isSleeping() || dragon.isSleepingEntering() || dragon.isSleepingExiting()) {
            sendStatusMessage(player, "entity.saintsdragons.varasuchus.sleeping");
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }

        if (dragon.isBaby()) {
            return handleBabyTaming(player, heldItem, config);
        }

        if (isVarasuchusFood(heldItem)) {
            if (legacyTaming) {
                return handleLegacyTaming(player, heldItem);
            } else if (dragon.getHealth() < dragon.getMaxHealth()) {
                return handleFeeding(player, heldItem, true);
            }
        }

        if (!legacyTaming && hand == InteractionHand.MAIN_HAND && heldItem.isEmpty() && !player.isCrouching()) {
            boolean started = dragon.beginUntamedRide(player);
            return started ? InteractionResult.sidedSuccess(dragon.level().isClientSide) : InteractionResult.PASS;
        }

        return InteractionResult.PASS;
    }

    private InteractionResult handleLegacyTaming(Player player, ItemStack food) {
        if (!dragon.canFeed()) {
            if (!dragon.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.translatable("entity.saintsdragons.varasuchus.still_eating", dragon.getName()),
                        true
                );
            }
            return InteractionResult.CONSUME;
        }

        if (!dragon.level().isClientSide) {
            if (!player.getAbilities().instabuild) {
                food.shrink(1);
            }

            dragon.triggerHitboxAnimation("interaction", "eat");
            playEatSound();
            dragon.setFeedingCooldown(40);

            boolean heartyMeal = food.is(ModItems.HEARTY_DRAGON_MEAL.get());
            float healAmount = heartyMeal ? 35.0F : 5.0F;
            float newHealth = Math.min(dragon.getHealth() + healAmount, dragon.getMaxHealth());
            dragon.setHealth(newHealth);
            dragon.applyFeedingHunger(heartyMeal);

            if (heartyMeal) {
                dragon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            }

            // Taming chance logic
            DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.VARASUCHUS_ID);
            double tameChance = getTamingChance(food, config);
            boolean success = DragonTamingChance.rollPercent(dragon.getRandom(), tameChance);

            if (success) {
                dragon.tame(player);
                dragon.setOrderedToSit(true);
                dragon.setCommand(1);
                dragon.level().broadcastEntityEvent(dragon, (byte) 7);  // Hearts
                DragonAdvancements.TAME_VARASUCHUS.award(player);
            } else {
                dragon.level().broadcastEntityEvent(dragon, (byte) 6);  // Smoke
            }
        }

        return InteractionResult.sidedSuccess(dragon.level().isClientSide);
    }

    @Override
    protected InteractionResult handleTamedInteraction(Player player, InteractionHand hand, ItemStack heldItem) {
        boolean isOwner = dragon.isOwnedBy(player);
        InteractionResult growthStuntResult = tryHandleGrowthStuntingFood(
                player,
                heldItem,
                "entity.saintsdragons.varasuchus",
                dragon.canFeed(),
                50,
                () -> {
                    dragon.triggerHitboxAnimation("interaction", "eat");
                    playEatSound();
                },
                dragon::setFeedingCooldown
        );
        if (growthStuntResult != InteractionResult.PASS) {
            return growthStuntResult;
        }

        if (dragon.canReceiveFoodFrom(player) && isVarasuchusFood(heldItem)) {
            if (player.isCrouching()) {
                return handleBreeding(player, heldItem);
            }
            return handleFeeding(player, heldItem, false);
        }

        if (!isOwner) {
            return InteractionResult.PASS;
        }

        InteractionResult equipment = DragonSaddleInteractionHelper.handle(dragon, dragon, player, hand, heldItem);
        if (equipment != InteractionResult.PASS) return equipment;

        if (dragon.canOwnerCommand(player) && !isVarasuchusFood(heldItem) && hand == InteractionHand.MAIN_HAND) {
            return handleCommandCycling(player);
        }

        if (hand == InteractionHand.MAIN_HAND && !isVarasuchusFood(heldItem) && !player.isCrouching()) {
            return handleMounting(player);
        }

        return InteractionResult.PASS;
    }

    private InteractionResult handleBreeding(Player player, ItemStack food) {
        var baby = dragon.getBabyComponent();

        if (baby != null && !baby.ensureCanFeed(player, "entity.saintsdragons.varasuchus", dragon.canFeed())) {
            return InteractionResult.CONSUME;
        }

        return DragonBreedingInteractionHelper.handleBreeding(
                dragon,
                player,
                food,
                dragon::canFeed,
                "entity.saintsdragons.varasuchus.still_eating",
                61,
                () -> {
                    dragon.triggerHitboxAnimation("interaction", "eat");
                    playEatSound();
                },
                dragon::setFeedingCooldown
        );
    }

    private InteractionResult handleFeeding(Player player, ItemStack food, boolean untamed) {
        var baby = dragon.getBabyComponent();
        if (baby != null && !baby.ensureCanFeed(player, "entity.saintsdragons.varasuchus", dragon.canFeed())) {
            return InteractionResult.CONSUME;
        }

        if (!dragon.level().isClientSide) {
            if (!player.getAbilities().instabuild) {
                food.shrink(1);
            }

            dragon.triggerHitboxAnimation("interaction", "eat");
            playEatSound();
            dragon.setFeedingCooldown(50);

            boolean heartyMeal = food.is(ModItems.HEARTY_DRAGON_MEAL.get());
            boolean wasHungry = dragon.isHungry();
            if (dragon.isBaby()) {
                if (baby != null) {
                    baby.applyBabyGrowth(player, heartyMeal, "entity.saintsdragons.varasuchus", 2400, DragonBabyComponent.HEARTY_MEAL_GROWTH_TICKS);
                }
            } else {
                float healAmount;
                if (heartyMeal) {
                    healAmount = HeartyDragonMealItem.getDragonHealAmount(dragon);
                } else {
                    healAmount = untamed ? 5.0F : 10.0F;
                }

                float newHealth = Math.min(dragon.getHealth() + healAmount, dragon.getMaxHealth());
                dragon.setHealth(newHealth);
                dragon.applyFeedingHunger(heartyMeal);

                if (heartyMeal) {
                    HeartyDragonMealItem.applyDragonRegeneration(dragon);
                }

                dragon.level().broadcastEntityEvent(dragon, (byte) 7);

                if (!dragon.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                    boolean fullyHealed = newHealth >= dragon.getMaxHealth();
                    String messageKey;
                    if (fullyHealed) {
                        messageKey = wasHungry ? "entity.saintsdragons.dragon.feeding" : "entity.saintsdragons.varasuchus.fed";
                    } else {
                        messageKey = "entity.saintsdragons.varasuchus.fed_partial";
                    }
                    serverPlayer.displayClientMessage(
                            Component.translatable(
                                    messageKey,
                                    dragon.getName()
                            ),
                            true
                    );
                }
            }
        }

        return InteractionResult.sidedSuccess(dragon.level().isClientSide);
    }

    private InteractionResult handleBabyTaming(Player player, ItemStack food, DragonAttributeConfig config) {
        var baby = dragon.getBabyComponent();
        boolean heartyMeal = food.is(ModItems.HEARTY_DRAGON_MEAL.get());
        boolean validFood = isVarasuchusFood(food);
        if (baby == null) {
            return validFood ? InteractionResult.sidedSuccess(dragon.level().isClientSide) : InteractionResult.PASS;
        }

        double tameChance = getTamingChance(food, config);
        return baby.tryHandleBabyFoodTaming(
                player,
                food,
                "entity.saintsdragons.varasuchus",
                validFood,
                dragon.canFeed(),
                50,
                heartyMeal,
                () -> {
                    dragon.triggerHitboxAnimation("interaction", "eat");
                    playEatSound();
                },
                dragon::setFeedingCooldown,
                tameChance,
                () -> {
                    dragon.tame(player);
                    dragon.setOrderedToSit(true);
                    dragon.setCommand(1);
                    DragonAdvancements.TAME_VARASUCHUS.award(player);
                }
        );
    }

    private void playEatSound() {
        dragon.playEatMovingSound();
    }

    private InteractionResult handleMounting(Player player) {
        return handleStandardMounting(player);
    }

    private boolean isVarasuchusFood(ItemStack itemstack) {
        return dragon.isFood(itemstack);
    }

    private double getTamingChance(ItemStack food, DragonAttributeConfig config) {
        if (food.is(ModItems.HEARTY_DRAGON_MEAL.get())) {
            return Math.min(100.0D, config.extraDouble("taming_chance", VarasuchusStatProfile.InteractionHandler.FALLBACK_TAMING_CHANCE) * 2.0D);
        }
        if (food.is(Items.TROPICAL_FISH)) {
            return config.extraDouble("taming_chance_tropical", VarasuchusStatProfile.InteractionHandler.FALLBACK_TAMING_CHANCE_TROPICAL);
        }
        if (food.is(Items.BEEF)) {
            return config.extraDouble("taming_chance_beef", VarasuchusStatProfile.InteractionHandler.FALLBACK_TAMING_CHANCE_BEEF);
        }
        return config.extraDouble("taming_chance", VarasuchusStatProfile.InteractionHandler.FALLBACK_TAMING_CHANCE);
    }


    @Override
    protected Item getBinderItem() {
        return ModItems.VARASUCHUS_BINDER.get();
    }
}
