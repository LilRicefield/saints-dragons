package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class DragonFeedingBowlBlockEntity extends BlockEntity {
    private static final double FEED_RADIUS_SQUARED = 512.0D * 512.0D;
    private static final Map<ServerLevel, Set<DragonFeedingBowlBlockEntity>> LOADED_BOWLS = new WeakHashMap<>();

    public DragonFeedingBowlBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAGON_FEEDING_BOWL.get(), pos, state);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel serverLevel) {
            LOADED_BOWLS.computeIfAbsent(serverLevel, unused -> Collections.newSetFromMap(new WeakHashMap<>()))
                    .add(this);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel) {
            Set<DragonFeedingBowlBlockEntity> bowls = LOADED_BOWLS.get(serverLevel);
            if (bowls != null) bowls.remove(this);
        }
        super.setRemoved();
    }

    public static boolean feedNearbyDragon(ServerLevel level, DragonEntity dragon) {
        Set<DragonFeedingBowlBlockEntity> bowls = LOADED_BOWLS.get(level);
        if (bowls == null || bowls.isEmpty()) return false;

        BlockPos closest = null;
        BlockState closestState = null;
        double closestDistance = FEED_RADIUS_SQUARED;
        for (DragonFeedingBowlBlockEntity bowl : bowls) {
            BlockPos pos = bowl.getBlockPos();
            double distance = pos.distToCenterSqr(dragon.getX(), dragon.getY(), dragon.getZ());
            if (distance > closestDistance || !level.hasChunkAt(pos)) continue;

            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DragonFeedingBowlBlock
                    && state.getValue(DragonFeedingBowlBlock.MEALS) > 0) {
                closest = pos;
                closestState = state;
                closestDistance = distance;
            }
        }
        if (closest == null || closestState == null) return false;

        int stored = closestState.getValue(DragonFeedingBowlBlock.MEALS);
        if (!level.setBlockAndUpdate(closest, closestState.setValue(DragonFeedingBowlBlock.MEALS, stored - 1))) {
            return false;
        }
        HeartyDragonMealItem.feedDragon(dragon);
        return true;
    }
}
