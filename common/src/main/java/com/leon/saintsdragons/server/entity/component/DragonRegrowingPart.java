package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class DragonRegrowingPart {
    private final DragonEntity dragon;
    private final String saveKey;
    private final Predicate<ItemStack> tool;
    private final Supplier<Item> drop;
    private final IntSupplier count;
    private final SoundEvent sound;
    private final Consumer<Boolean> grownChanged;
    private int regrowthTicks;

    public DragonRegrowingPart(DragonEntity dragon, String saveKey, Predicate<ItemStack> tool, Supplier<Item> drop,
                               IntSupplier count, SoundEvent sound, Consumer<Boolean> grownChanged) {
        this.dragon = dragon;
        this.saveKey = saveKey;
        this.tool = tool;
        this.drop = drop;
        this.count = count;
        this.sound = sound;
        this.grownChanged = grownChanged;
    }

    public static boolean isShears(ItemStack stack) {
        return stack.getItem() instanceof ShearsItem;
    }

    public static boolean isAxe(ItemStack stack) {
        return stack.is(ItemTags.AXES) || stack.getItem() instanceof AxeItem;
    }

    public boolean accepts(ItemStack stack) {
        return tool.test(stack);
    }

    public boolean isGrown() {
        return regrowthTicks <= 0;
    }

    public InteractionResult harvest(Player player, InteractionHand hand) {
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isOwnedBy(player) || dragon.isBaby() || dragon.isVehicle() || dragon.isPassenger()
                || dragon.getActiveAbility() != null || !isGrown()) return InteractionResult.CONSUME;
        regrowthTicks = DragonGroomingComponent.SCALE_REGROWTH_TICKS;
        grownChanged.accept(false);
        dragon.spawnAtLocation(new ItemStack(drop.get(), count.getAsInt()));
        dragon.level().playSound(null, dragon.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            player.getItemInHand(hand).hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
        }
        updateCodex();
        return InteractionResult.CONSUME;
    }

    public void tick() {
        if (regrowthTicks > 0 && --regrowthTicks == 0) {
            grownChanged.accept(true);
            updateCodex();
        }
    }

    public int regrowthPercent() {
        return Mth.clamp((DragonGroomingComponent.SCALE_REGROWTH_TICKS - regrowthTicks) * 100
                / DragonGroomingComponent.SCALE_REGROWTH_TICKS, 0, 100);
    }

    public void save(CompoundTag tag) {
        tag.putInt(saveKey, regrowthTicks);
    }

    public void load(CompoundTag tag) {
        regrowthTicks = Mth.clamp(tag.getInt(saveKey), 0, DragonGroomingComponent.SCALE_REGROWTH_TICKS);
        grownChanged.accept(isGrown());
    }

    private void updateCodex() {
        if (dragon.level() instanceof ServerLevel level && dragon.getOwnerUUID() != null) {
            DragonCodexSavedData.get(level).updateDragonStats(dragon.getOwnerUUID(), dragon);
        }
    }
}
