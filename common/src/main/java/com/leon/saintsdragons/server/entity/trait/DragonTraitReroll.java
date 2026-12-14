package com.leon.saintsdragons.server.entity.trait;

import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Reroll;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class DragonTraitReroll {
    public enum Status {
        SUCCESS,
        INVALID_PLAYER,
        INVALID_DRAGON,
        NOT_OWNER,
        OUT_OF_REACH,
        MISSING_CODEX,
        MISSING_DRAGONBLOOM,
        INVALID_SLOT,
        LOCKED_SLOT,
        INVALID_TRAIT,
        STALE_TRAIT,
        NO_CANDIDATES
    }

    public record Result(Status status, @Nullable ResourceLocation previousTrait,
                         @Nullable ResourceLocation replacementTrait) {
        public static Result failure(Status status) {
            return new Result(status, null, null);
        }
    }

    public record Options(Status status, @Nullable ResourceLocation currentTrait, List<ResourceLocation> families,
                          int rolledIndex) {
        public Options {
            families = List.copyOf(families);
        }
    }

    private static final double MAX_DISTANCE_SQUARED = 8.0D * 8.0D;

    private DragonTraitReroll() {
    }

    public static Status validate(ServerPlayer player, DragonEntity dragon) {
        if (!player.server.isSameThread() || !player.isAlive() || player.isSpectator()) {
            return Status.INVALID_PLAYER;
        }
        if (dragon.level() != player.level() || !dragon.isAlive() || dragon.isDying() || dragon.isRemoved()) {
            return Status.INVALID_DRAGON;
        }
        if (!dragon.isTame() || !dragon.isOwnedBy(player)) {
            return Status.NOT_OWNER;
        }
        if (dragon.getBoundingBox().distanceToSqr(player.getEyePosition()) > MAX_DISTANCE_SQUARED) {
            return Status.OUT_OF_REACH;
        }
        if (findItem(player, ModItems.DRACONIC_CODEX.get()).isEmpty()) {
            return Status.MISSING_CODEX;
        }
        return findItem(player, ModItems.DRAGONBLOOM.get()).isEmpty() ? Status.MISSING_DRAGONBLOOM : Status.SUCCESS;
    }

    public static Result attempt(ServerPlayer player, DragonEntity dragon, int slot, ResourceLocation expectedTrait) {
        Status status = validate(player, dragon);
        if (status != Status.SUCCESS) {
            return Result.failure(status);
        }
        ItemStack flower = findItem(player, ModItems.DRAGONBLOOM.get());
        if (flower.isEmpty()) {
            return Result.failure(Status.MISSING_DRAGONBLOOM);
        }
        Result result = dragon.rerollTraitSlot(slot, expectedTrait);
        if (result.status() == Status.SUCCESS) {
            flower.shrink(1);
            dragon.playEatingFeedback();
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return result;
    }

    public static List<ResourceLocation> eligibleFamilies(ResourceLocation currentTrait, Set<ResourceLocation> excludedFamilies) {
        return eligibleFamilies(currentTrait, excludedFamilies, DragonElementalDamage.Profile.NONE);
    }

    public static List<ResourceLocation> eligibleFamilies(ResourceLocation currentTrait, Set<ResourceLocation> excludedFamilies,
                                                         DragonElementalDamage.Profile profile) {
        int tier = DragonTraitRegistry.tier(currentTrait);
        if (tier == 0) {
            return List.of();
        }
        ResourceLocation currentFamily = DragonTraitRegistry.family(currentTrait);
        return DragonTraitRegistry.rollableFamilies().stream()
                .filter(family -> !family.equals(currentFamily) && !excludedFamilies.contains(family))
                .filter(family -> DragonTraitRegistry.rollableTiers(family, profile).contains(tier))
                .toList();
    }

    @Nullable
    public static DragonTraitDefinition roll(RandomSource random, ResourceLocation currentTrait,
                                             Set<ResourceLocation> excludedFamilies) {
        return roll(random, currentTrait, excludedFamilies, DragonElementalDamage.Profile.NONE);
    }

    @Nullable
    public static DragonTraitDefinition roll(RandomSource random, ResourceLocation currentTrait,
                                             Set<ResourceLocation> excludedFamilies, DragonElementalDamage.Profile profile) {
        List<ResourceLocation> families = eligibleFamilies(currentTrait, excludedFamilies, profile);
        if (families.isEmpty()) {
            return null;
        }
        ResourceLocation family = families.get(random.nextInt(families.size()));
        int desiredTier = Math.max(DragonTraitRegistry.tier(currentTrait), rollTier(random));
        int tier = DragonTraitRegistry.rollableTiers(family, profile).stream()
                .filter(candidate -> candidate <= desiredTier).mapToInt(Integer::intValue).max().orElseThrow();
        return DragonTraitRegistry.get(Ids.of(family.getNamespace(), family.getPath() + "_" + tier));
    }

    private static int rollTier(RandomSource random) {
        int[] weights = {Reroll.I_WEIGHT, Reroll.II_WEIGHT, Reroll.III_WEIGHT, Reroll.IV_WEIGHT, Reroll.V_WEIGHT};
        int total = 0;
        for (int weight : weights) {
            if (weight < 0) {
                throw new IllegalStateException("Dragon trait reroll weights must not be negative");
            }
            total += weight;
        }
        if (total <= 0) {
            throw new IllegalStateException("Dragon trait reroll weights must have a positive total");
        }
        int draw = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            draw -= weights[i];
            if (draw < 0) {
                return i + 1;
            }
        }
        throw new IllegalStateException("Invalid dragon trait reroll draw");
    }

    private static ItemStack findItem(ServerPlayer player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item) && !stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
