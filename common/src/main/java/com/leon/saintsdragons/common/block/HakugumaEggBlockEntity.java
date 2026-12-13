package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class HakugumaEggBlockEntity extends AbstractDragonEggBlockEntity {
    public HakugumaEggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HAKUGUMA_EGG.get(), pos, state);
    }
}
