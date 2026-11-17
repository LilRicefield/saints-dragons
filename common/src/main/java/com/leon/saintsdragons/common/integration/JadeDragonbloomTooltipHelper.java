package com.leon.saintsdragons.common.integration;

import com.leon.saintsdragons.common.block.DragonbloomBlockEntity;
import com.leon.saintsdragons.common.registry.ModBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

public final class JadeDragonbloomTooltipHelper {
    public static final String TAG_REMAINING_TICKS = "DragonbloomRemainingTicks";
    public static final String TAG_READY = "DragonbloomReady";

    private JadeDragonbloomTooltipHelper() {
    }

    public static void appendServerData(CompoundTag tag, @Nullable DragonbloomBlockEntity dragonbloom) {
        if (dragonbloom == null) {
            return;
        }
        if (dragonbloom.getBlockState().is(ModBlocks.DRAGONBLOOM_BLOSSOMED.get())) {
            tag.putBoolean(TAG_READY, true);
        } else if (dragonbloom.getBlockState().is(ModBlocks.DRAGONBLOOM_UNBLOSSOMED.get())) {
            tag.putInt(TAG_REMAINING_TICKS, dragonbloom.getRemainingGrowthTicks());
        }
    }

    @Nullable
    public static Component buildTimerLine(CompoundTag serverData) {
        if (serverData.getBoolean(TAG_READY)) {
            return Component.translatable("jade.saintsdragons.dragonbloom.ready");
        }
        if (!serverData.contains(TAG_REMAINING_TICKS)) {
            return null;
        }
        return Component.translatable("jade.saintsdragons.dragonbloom.timer",
                JadeEggTooltipHelper.formatTicks(serverData.getInt(TAG_REMAINING_TICKS)));
    }
}
