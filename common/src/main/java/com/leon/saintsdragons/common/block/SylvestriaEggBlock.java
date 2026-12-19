package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public final class SylvestriaEggBlock extends AbstractTimedDragonEggBlock<SylvestriaEggBlockEntity> {
    private static final VoxelShape SHAPE = box(5.0D, 0.0D, 5.0D, 11.0D, 7.0D, 11.0D);

    public SylvestriaEggBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HATCH, 0));
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level,
                                        @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected DragonAdvancements getHatchAdvancement() {
        return DragonAdvancements.HATCH_SYLVESTRIA;
    }

    @Override
    protected ResourceLocation getDragonConfigId() {
        return DragonAttributeConfigLoader.SYLVESTRIA_ID;
    }

    @Override
    protected int getDefaultNormalHatchTicks() {
        return SylvestriaStatProfile.Egg.MAX_HATCH_TICKS;
    }

    @Override
    protected int resolveNormalHatchTicks() {
        return Math.min(SylvestriaStatProfile.Egg.MAX_HATCH_TICKS, super.resolveNormalHatchTicks());
    }

    @Override
    protected Supplier<BlockEntityType<SylvestriaEggBlockEntity>> getEggBlockEntityType() {
        return ModBlockEntities.SYLVESTRIA_EGG;
    }

    @Override
    protected SylvestriaEggBlockEntity createEggBlockEntity(BlockPos pos, BlockState state) {
        return new SylvestriaEggBlockEntity(pos, state);
    }

    @Override
    protected DragonEntity createBaby(ServerLevel level) {
        return ModEntities.SYLVESTRIA.get().create(level);
    }

    @Override
    protected void applyBabyAttributes(DragonEntity baby) {
        ((Sylvestria) baby).applyConfiguredAttributes();
    }
}
