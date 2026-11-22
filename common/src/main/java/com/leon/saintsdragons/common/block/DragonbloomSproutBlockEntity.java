package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public final class DragonbloomSproutBlockEntity extends BlockEntity {
    private static final int GROWTH_TICKS = 20 * 60 * 20;
    private long bloomsAt;

    public DragonbloomSproutBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGONBLOOM_SPROUT.get(), pos, state);
    }

    public int getRemainingGrowthTicks() {
        return level == null || bloomsAt == 0L
                ? GROWTH_TICKS
                : (int) Math.min(GROWTH_TICKS, Math.max(0L, bloomsAt - level.getGameTime()));
    }

    void tick(Level level, BlockPos pos) {
        long now = level.getGameTime();
        if (bloomsAt == 0L) {
            bloomsAt = now + GROWTH_TICKS;
            setChanged();
        } else if (now >= bloomsAt) {
            level.setBlockAndUpdate(pos, ModBlocks.DRAGONBLOOM.get().defaultBlockState());
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        bloomsAt = tag.getLong("BloomsAt");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("BloomsAt", bloomsAt);
    }
}
