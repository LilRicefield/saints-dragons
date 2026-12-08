package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.component.DragonGroomingComponent;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

public final class HakugumaHarvestHandler {
    private static final String TUFT_REGROWTH_KEY = "HakugumaTuftRegrowthTicks";
    private final Hakuguma dragon;
    private int tuftRegrowthTicks;

    public HakugumaHarvestHandler(Hakuguma dragon) {
        this.dragon = dragon;
    }

    public static boolean isShears(ItemStack stack) {
        return stack.getItem() instanceof ShearsItem;
    }

    public InteractionResult shear(Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isOwnedBy(player) || dragon.isBaby() || dragon.isVehicle() || dragon.isPassenger()
                || dragon.getActiveAbility() != null || !hasTuft()) return InteractionResult.CONSUME;

        tuftRegrowthTicks = DragonGroomingComponent.SCALE_REGROWTH_TICKS;
        dragon.spawnAtLocation(new ItemStack(ModItems.HAKUGUMA_TUFT.get(), HakugumaStatProfile.Harvesting.TUFT_COUNT));
        dragon.level().playSound(null, dragon.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            tool.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
        }
        updateCodex();
        return InteractionResult.CONSUME;
    }

    public void tick() {
        if (tuftRegrowthTicks > 0 && --tuftRegrowthTicks == 0) updateCodex();
    }

    public boolean hasTuft() {
        return tuftRegrowthTicks <= 0;
    }

    public int tuftRegrowthPercent() {
        return Mth.clamp((DragonGroomingComponent.SCALE_REGROWTH_TICKS - tuftRegrowthTicks) * 100
                / DragonGroomingComponent.SCALE_REGROWTH_TICKS, 0, 100);
    }

    public void save(CompoundTag tag) {
        tag.putInt(TUFT_REGROWTH_KEY, tuftRegrowthTicks);
    }

    public void load(CompoundTag tag) {
        tuftRegrowthTicks = Mth.clamp(tag.getInt(TUFT_REGROWTH_KEY), 0, DragonGroomingComponent.SCALE_REGROWTH_TICKS);
    }

    private void updateCodex() {
        if (dragon.level() instanceof ServerLevel level && dragon.getOwnerUUID() != null) {
            DragonCodexSavedData.get(level).updateDragonStats(dragon.getOwnerUUID(), dragon);
        }
    }
}
