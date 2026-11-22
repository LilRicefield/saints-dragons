package com.leon.saintsdragons.common.integration;

import com.leon.saintsdragons.common.block.DragonbloomSproutBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class JadeDragonbloomTooltipHelper {
    private static final String TAG_REMAINING_TICKS = "DragonbloomRemainingTicks";

    private JadeDragonbloomTooltipHelper() {
    }

    public static void appendServerData(CompoundTag tag, @Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof DragonbloomSproutBlockEntity sprout) {
            tag.putInt(TAG_REMAINING_TICKS, sprout.getRemainingGrowthTicks());
        }
    }

    public static @Nullable Component buildTimerLine(CompoundTag serverData) {
        if (!serverData.contains(TAG_REMAINING_TICKS)) {
            return null;
        }
        return Component.translatable("jade.saintsdragons.dragonbloom.timer",
                JadeEggTooltipHelper.formatTicks(serverData.getInt(TAG_REMAINING_TICKS)));
    }
}
