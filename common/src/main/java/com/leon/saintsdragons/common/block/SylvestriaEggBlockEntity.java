package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class SylvestriaEggBlockEntity extends AbstractDragonEggBlockEntity {
    public SylvestriaEggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SYLVESTRIA_EGG.get(), pos, state);
    }
}
