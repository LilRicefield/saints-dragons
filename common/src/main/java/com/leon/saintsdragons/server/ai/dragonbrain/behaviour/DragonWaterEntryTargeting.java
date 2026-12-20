package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class DragonWaterEntryTargeting {
    private static final int SEARCH_RADIUS = 32;
    private static final int SURFACE_RANGE = 4;
    private static final int MAX_STEP_DOWN = 2;
    private static final int MAX_DROP = 10;

    private DragonWaterEntryTargeting() {
    }

    @Nullable
    public static <T extends RideableDragonBase> Target find(DragonBrainContext<T> context,
                                                              Vec3 destination,
                                                              Set<BlockPos> rejectedLandPositions) {
        T dragon = context.dragon();
        BlockPos origin = dragon.blockPosition();
        BlockPos destinationSurface = findDestinationSurfaceWater(context, destination);
        int surfaceY = destinationSurface != null ? destinationSurface.getY() : origin.getY() - 1;
        int reach = Math.max(1, Mth.ceil(dragon.getBbWidth() * 0.5F));

        Target here = evaluate(context, origin, surfaceY, reach, rejectedLandPositions);
        if (here != null) {
            return here;
        }
        for (int radius = 1; radius <= SEARCH_RADIUS; radius++) {
            Target best = null;
            double bestScore = Double.MAX_VALUE;
            for (int i = -radius; i <= radius; i++) {
                BlockPos[] ring = i == -radius || i == radius
                        ? new BlockPos[]{origin.offset(i, 0, -radius), origin.offset(i, 0, radius)}
                        : new BlockPos[]{origin.offset(i, 0, -radius), origin.offset(i, 0, radius),
                                origin.offset(-radius, 0, i), origin.offset(radius, 0, i)};
                for (BlockPos column : ring) {
                    Target candidate = evaluate(context, column, surfaceY, reach, rejectedLandPositions);
                    double score = score(dragon, candidate, destination);
                    if (score < bestScore) {
                        best = candidate;
                        bestScore = score;
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    public static boolean isCloseEnoughToEnter(RideableDragonBase dragon, Target target) {
        double radius = Math.max(2.5D, dragon.getBbWidth() * 0.75D + 1.0D);
        return dragon.position().distanceToSqr(target.landPosition()) <= radius * radius;
    }

    public static void moveIntoWater(RideableDragonBase dragon, Target target) {
        dragon.getAIMovement().moveIntoWater(target.waterPosition());
    }

    @Nullable
    private static <T extends RideableDragonBase> Target evaluate(DragonBrainContext<T> context,
                                                                   BlockPos column,
                                                                   int surfaceY,
                                                                   int reach,
                                                                   Set<BlockPos> rejectedLandPositions) {
        if (!context.level().hasChunkAt(column)) {
            return null;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos adjacentWater = findSurfaceWater(context, column.relative(direction), surfaceY);
            if (adjacentWater == null) {
                continue;
            }
            BlockPos shore = findShore(context, column.getX(), column.getZ(), adjacentWater.getY() + 1);
            if (shore == null || rejectedLandPositions.contains(shore)) {
                continue;
            }
            BlockPos water = adjacentWater;
            for (int step = reach * 2 + 1; step > 1; step--) {
                BlockPos far = findSurfaceWater(context, shore.relative(direction, step), adjacentWater.getY());
                if (far != null) {
                    water = far;
                    break;
                }
            }
            return new Target(Vec3.atBottomCenterOf(shore), Vec3.atCenterOf(water));
        }
        return null;
    }

    private static double score(RideableDragonBase dragon, @Nullable Target target, Vec3 destination) {
        if (target == null) {
            return Double.MAX_VALUE;
        }
        return target.waterPosition().distanceToSqr(destination) * 4.0D
                + target.landPosition().distanceToSqr(dragon.position());
    }

    @Nullable
    private static <T extends RideableDragonBase> BlockPos findDestinationSurfaceWater(DragonBrainContext<T> context,
                                                                                        Vec3 destination) {
        BlockPos destinationPos = BlockPos.containing(destination);
        int highestY = Math.min(
                context.level().getMaxBuildHeight() - 1,
                Math.max(context.dragon().blockPosition().getY(), destinationPos.getY()) + 8
        );
        int lowestY = Math.max(
                context.level().getMinBuildHeight(),
                Math.min(context.dragon().blockPosition().getY(), destinationPos.getY()) - 16
        );
        for (int y = highestY; y >= lowestY; y--) {
            BlockPos water = new BlockPos(destinationPos.getX(), y, destinationPos.getZ());
            if (isSurfaceWater(context, water)) {
                return water;
            }
        }
        return null;
    }

    @Nullable
    private static <T extends RideableDragonBase> BlockPos findShore(DragonBrainContext<T> context,
                                                                      int x,
                                                                      int z,
                                                                      int waterLevelFeetY) {
        for (int y = waterLevelFeetY - MAX_STEP_DOWN; y <= waterLevelFeetY + MAX_DROP; y++) {
            BlockPos feet = new BlockPos(x, y, z);
            if (isStandable(context, feet)) {
                return feet;
            }
        }
        return null;
    }

    private static <T extends RideableDragonBase> boolean isStandable(DragonBrainContext<T> context, BlockPos feet) {
        BlockPos floor = feet.below();
        return context.level().getFluidState(feet).isEmpty()
                && !context.level().getBlockState(floor).getCollisionShape(context.level(), floor).isEmpty()
                && isOpen(context, feet)
                && isOpen(context, feet.above());
    }

    private static <T extends RideableDragonBase> boolean isOpen(DragonBrainContext<T> context, BlockPos pos) {
        return context.level().getFluidState(pos).isEmpty()
                && context.level().getBlockState(pos).getCollisionShape(context.level(), pos).isEmpty();
    }

    @Nullable
    private static <T extends RideableDragonBase> BlockPos findSurfaceWater(DragonBrainContext<T> context,
                                                                             BlockPos column,
                                                                             int referenceY) {
        for (int y = referenceY + SURFACE_RANGE; y >= referenceY - SURFACE_RANGE; y--) {
            BlockPos water = new BlockPos(column.getX(), y, column.getZ());
            if (isSurfaceWater(context, water)) {
                return water;
            }
        }
        return null;
    }

    private static <T extends RideableDragonBase> boolean isSurfaceWater(DragonBrainContext<T> context, BlockPos water) {
        return context.level().getFluidState(water).is(FluidTags.WATER)
                && !context.level().getFluidState(water.above()).is(FluidTags.WATER)
                && context.level().getBlockState(water).getCollisionShape(context.level(), water).isEmpty();
    }

    public record Target(Vec3 landPosition, Vec3 waterPosition) {
    }
}
