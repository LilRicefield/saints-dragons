package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class AtroxiiaEggBlock extends AbstractColdDragonEggBlock<AtroxiiaEggBlockEntity> {
    private static final int DEFAULT_HATCH_TICKS = 24000; // 20 minutes

    public AtroxiiaEggBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState();
    }

    @Override
    protected ResourceLocation getDragonConfigId() {
        return DragonAttributeConfigLoader.ATROXIIA_ID;
    }

    @Override
    protected int getDefaultNormalHatchTicks() {
        return DEFAULT_HATCH_TICKS;
    }

    @Override
    protected Supplier<BlockEntityType<AtroxiiaEggBlockEntity>> getEggBlockEntityType() {
        return ModBlockEntities.ATROXIIA_EGG;
    }

    @Override
    protected AtroxiiaEggBlockEntity createEggBlockEntity(BlockPos pos, BlockState state) {
        return new AtroxiiaEggBlockEntity(pos, state);
    }

    @Override
    protected DragonEntity createBaby(ServerLevel level) {
        return ModEntities.ATROXIIA.get().create(level);
    }

    @Override
    protected void applyBabyAttributes(DragonEntity baby) {
        baby.applyConfiguredAttributes();
    }

    @Override
    protected DragonAdvancements getHatchAdvancement() {
        return DragonAdvancements.HATCH_ATROXIIA;
    }
}
