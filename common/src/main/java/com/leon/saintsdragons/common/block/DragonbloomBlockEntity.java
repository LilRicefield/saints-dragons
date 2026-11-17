package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public final class DragonbloomBlockEntity extends BlockEntity {
    private static final long GROWTH_TICKS = 24000L;
    private long bloomAt = -1L;

    public DragonbloomBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGONBLOOM.get(), pos, state);
    }

    public int getRemainingGrowthTicks() {
        if (level == null || bloomAt < 0L) {
            return (int) GROWTH_TICKS;
        }
        return (int) Math.max(0L, Math.min(GROWTH_TICKS, bloomAt - level.getGameTime()));
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide || !state.is(ModBlocks.DRAGONBLOOM_UNBLOSSOMED.get())) {
            return;
        }
        if (bloomAt < 0L) {
            bloomAt = level.getGameTime() + GROWTH_TICKS;
            setChanged();
        } else if (level.getGameTime() >= bloomAt) {
            level.setBlock(pos, ModBlocks.DRAGONBLOOM_BLOSSOMED.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("BloomAt", bloomAt);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        bloomAt = tag.contains("BloomAt") ? tag.getLong("BloomAt") : -1L;
    }
}
