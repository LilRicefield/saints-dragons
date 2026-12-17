package com.leon.saintsdragons.server.ai.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;

public final class SwimTargets {
    private SwimTargets() {
    }

    public static boolean isOpenWater(Mob swimmer, BlockPos pos) {
        Level level = swimmer.level();
        if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER)
                || !level.getBlockState(pos).isPathfindable(level, pos, PathComputationType.WATER)) {
            return false;
        }
        Vec3 offset = Vec3.atCenterOf(pos).subtract(swimmer.getBoundingBox().getCenter());
        return level.noCollision(swimmer, swimmer.getBoundingBox().move(offset));
    }
}
