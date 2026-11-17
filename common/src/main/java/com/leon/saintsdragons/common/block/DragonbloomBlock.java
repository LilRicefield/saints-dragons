package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DragonbloomBlock extends SporeBlossomBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);
    private final boolean blossomed;

    public DragonbloomBlock(Properties properties, boolean blossomed) {
        super(properties);
        this.blossomed = blossomed;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level,
                                       @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(blossomed ? ModItems.DRAGONBLOOM_BLOSSOMED.get() : ModItems.DRAGONBLOOM_UNBLOSSOMED.get());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new DragonbloomBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            @NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide || blossomed || type != ModBlockEntities.DRAGONBLOOM.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof DragonbloomBlockEntity dragonbloom) {
                dragonbloom.tick(tickLevel, pos, tickState);
            }
        };
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (blossomed && random.nextInt(3) == 0) {
            level.addParticle(ModParticles.DRAGONBLOOM_GLOW.get(), pos.getX() + 0.25D + random.nextDouble() * 0.5D,
                    pos.getY() + 0.15D, pos.getZ() + 0.25D + random.nextDouble() * 0.5D,
                    (random.nextDouble() - 0.5D) * 0.004D, -0.008D, (random.nextDouble() - 0.5D) * 0.004D);
        }
    }
}
