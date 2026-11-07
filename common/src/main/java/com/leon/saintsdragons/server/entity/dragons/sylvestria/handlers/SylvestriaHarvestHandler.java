package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.component.DragonGroomingComponent;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

public final class SylvestriaHarvestHandler {
    private final Sylvestria dragon;
    private int hornRegrowthTicks;
    private int mossRegrowthTicks;

    public SylvestriaHarvestHandler(Sylvestria dragon) {
        this.dragon = dragon;
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        boolean axe = tool.is(ItemTags.AXES) || tool.getItem() instanceof AxeItem;
        boolean shears = tool.getItem() instanceof ShearsItem;
        if (!axe && !shears) return InteractionResult.PASS;
        if (!dragon.isAlive() || dragon.isDying() || player.isSpectator()) return InteractionResult.PASS;
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isTame()) {
            dragon.getWildHandler().onHarvestAttempt(player);
            return InteractionResult.CONSUME;
        }
        if (!dragon.isOwnedBy(player) || dragon.isBaby() || dragon.isVehicle() || dragon.isPassenger()
                || dragon.getActiveAbility() != null) return InteractionResult.CONSUME;
        if (axe ? !dragon.hasHorns() : !dragon.hasMoss()) return InteractionResult.CONSUME;

        int count = axe ? SylvestriaStatProfile.Harvesting.HORN_COUNT
                : dragon.isFemale() ? SylvestriaStatProfile.Harvesting.FEMALE_MOSS_COUNT
                : SylvestriaStatProfile.Harvesting.MALE_MOSS_COUNT;
        if (axe) {
            hornRegrowthTicks = DragonGroomingComponent.SCALE_REGROWTH_TICKS;
            dragon.setHasHorns(false);
        } else {
            mossRegrowthTicks = DragonGroomingComponent.SCALE_REGROWTH_TICKS;
            dragon.setHasMoss(false);
        }
        dragon.spawnAtLocation(new ItemStack(axe ? ModItems.SYLVESTRIA_HORN.get() : ModItems.SYLVESTRIA_MOSS.get(), count));
        dragon.level().playSound(null, dragon.blockPosition(), axe ? SoundEvents.AXE_STRIP : SoundEvents.SHEEP_SHEAR,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            tool.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
        }
        updateCodex();
        return InteractionResult.CONSUME;
    }

    public void tick() {
        boolean regrown = false;
        if (hornRegrowthTicks > 0 && --hornRegrowthTicks == 0) {
            dragon.setHasHorns(true);
            regrown = true;
        }
        if (mossRegrowthTicks > 0 && --mossRegrowthTicks == 0) {
            dragon.setHasMoss(true);
            regrown = true;
        }
        if (regrown) updateCodex();
    }

    public int hornRegrowthPercent() {
        return regrowthPercent(hornRegrowthTicks);
    }

    public int mossRegrowthPercent() {
        return regrowthPercent(mossRegrowthTicks);
    }

    private static int regrowthPercent(int ticks) {
        return Mth.clamp((DragonGroomingComponent.SCALE_REGROWTH_TICKS - ticks) * 100
                / DragonGroomingComponent.SCALE_REGROWTH_TICKS, 0, 100);
    }

    public void save(CompoundTag tag) {
        tag.putInt("SylvestriaHornRegrowthTicks", hornRegrowthTicks);
        tag.putInt("SylvestriaMossRegrowthTicks", mossRegrowthTicks);
    }

    public void load(CompoundTag tag) {
        hornRegrowthTicks = Mth.clamp(tag.getInt("SylvestriaHornRegrowthTicks"),
                0, DragonGroomingComponent.SCALE_REGROWTH_TICKS);
        mossRegrowthTicks = Mth.clamp(tag.getInt("SylvestriaMossRegrowthTicks"),
                0, DragonGroomingComponent.SCALE_REGROWTH_TICKS);
        dragon.setHasHorns(hornRegrowthTicks == 0);
        dragon.setHasMoss(mossRegrowthTicks == 0);
    }

    private void updateCodex() {
        if (dragon.level() instanceof ServerLevel level && dragon.getOwnerUUID() != null) {
            DragonCodexSavedData.get(level).updateDragonStats(dragon.getOwnerUUID(), dragon);
        }
    }
}
