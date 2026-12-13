package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.server.entity.dragons.util.DragonBreedingRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

public abstract class AbstractColdDragonEggBlock<E extends AbstractDragonEggBlockEntity>
        extends AbstractTimedDragonEggBlock<E> {
    private static final VoxelShape SHAPE = box(5.0D, 0.0D, 5.0D, 11.0D, 8.0D, 11.0D);

    protected AbstractColdDragonEggBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HATCH, 0));
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level,
                                        @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canProgressHatching(ServerLevel level, BlockPos pos, BlockState state, E eggEntity) {
        return !isHatchingPaused(level, pos, state, eggEntity);
    }

    @Override
    public boolean isHatchingPaused(Level level, BlockPos pos, BlockState state, AbstractDragonEggBlockEntity eggEntity) {
        return !DragonBreedingRules.isColdOverworld(level, pos);
    }
}
