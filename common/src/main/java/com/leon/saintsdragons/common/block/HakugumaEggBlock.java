package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public final class HakugumaEggBlock extends AbstractColdDragonEggBlock<HakugumaEggBlockEntity> {
    public HakugumaEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected DragonAdvancements getHatchAdvancement() {
        return DragonAdvancements.HATCH_HAKUGUMA;
    }

    @Override
    protected ResourceLocation getDragonConfigId() {
        return DragonAttributeConfigLoader.HAKUGUMA_ID;
    }

    @Override
    protected int getDefaultNormalHatchTicks() {
        return HakugumaStatProfile.Egg.HATCH_TICKS;
    }

    @Override
    protected Supplier<BlockEntityType<HakugumaEggBlockEntity>> getEggBlockEntityType() {
        return ModBlockEntities.HAKUGUMA_EGG;
    }

    @Override
    protected HakugumaEggBlockEntity createEggBlockEntity(BlockPos pos, BlockState state) {
        return new HakugumaEggBlockEntity(pos, state);
    }

    @Override
    protected DragonEntity createBaby(ServerLevel level) {
        return ModEntities.HAKUGUMA.get().create(level);
    }

    @Override
    protected void applyBabyAttributes(DragonEntity baby) {
        baby.applyConfiguredAttributes();
    }
}
