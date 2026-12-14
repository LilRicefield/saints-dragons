package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonDestinationMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightSpace;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiPredicate;

final class DragonExplorationTargets {
    static final ResourceLocation EXPLORE = SaintsDragonsCommon.rl("explore");
    private static final int DIRECTIONS = 12;
    private static final int HEIGHT_RANGE = 8;
    private static final double AVOID_FAILURE_RADIUS = 5.0D;

    private DragonExplorationTargets() {}

    record Target(Vec3 position, boolean swimming) {}

    /** Sample once per stop. Only the winning destination gets a path request. */
    static <T extends RideableDragonBase> @Nullable Target choose(DragonBrainContext<T> context,
            DragonExplorationProfile profile, Vec3 origin, Vec3 heading, boolean floating,
            BiPredicate<T, Vec3> allowed) {
        T dragon = context.dragon();
        var level = context.level();
        var memory = context.utilities().destinations();
        var random = dragon.getRandom();
        String dimension = level.dimension().location().toString();
        boolean aquatic = dragon instanceof SemiAquaticDragon && dragon.canSwim();
        boolean swimming = aquatic && dragon.isInWaterOrBubble();
        double radius = profile.rangeFromOrigin(dragon.isTame());
        double sector = 2.0D * Math.PI / DIRECTIONS;
        double offset = random.nextDouble() * sector;
        Vec3 here = dragon.position();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Target best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = offset + sector * i;
            double distance = Mth.lerp(random.nextDouble(), profile.minStep(), profile.maxStep());
            BlockPos column = BlockPos.containing(here.x + Math.cos(angle) * distance, here.y,
                    here.z + Math.sin(angle) * distance);
            if (!DragonDestinationMemory.loaded(level, column)) continue;
            Vec3 center = Vec3.atBottomCenterOf(column);
            if (center.subtract(origin).horizontalDistanceSqr() > radius * radius) continue;
            Target target = sample(dragon, column, cursor, floating, swimming, origin);
            if (target == null || !allowed.test(dragon, target.position())) continue;
            BlockPos pos = BlockPos.containing(target.position());
            if (!dragon.isWithinRestriction(pos) || !dragon.getRestComponent().places().isSafe(dimension, pos, context.gameTime())
                    || memory.nearestDistanceSqr(EXPLORE, level, pos, DragonDestinationMemory.Outcome.FAILED)
                    <= AVOID_FAILURE_RADIUS * AVOID_FAILURE_RADIUS) continue;
            double seen = memory.nearestDistanceSqr(EXPLORE, level, pos, DragonDestinationMemory.Outcome.SUCCESS);
            double score = score(profile, here, heading, origin, target.position(), seen);
            if (target.swimming() || aquatic && !swimming && nearWater(dragon, pos)) score += 0.4D;
            if (score > bestScore) {
                best = target;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean nearWater(RideableDragonBase dragon, BlockPos pos) {
        int reach = Mth.ceil(dragon.getBbWidth() * 0.5D) + 2;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos bank = pos.below().relative(direction, reach);
            if (dragon.level().hasChunkAt(bank) && dragon.level().getFluidState(bank).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    static double score(DragonExplorationProfile profile, Vec3 here, Vec3 heading, Vec3 origin,
                        Vec3 next, double nearestVisitSqr) {
        Vec3 step = next.subtract(here).multiply(1, 0, 1);
        // Include the departure area without marking an uncompleted trip in destination memory.
        double separation = Math.sqrt(Math.min(nearestVisitSqr, next.distanceToSqr(origin)));
        double novelty = Math.min(1.0D, separation / profile.minStep());
        double alignment = step.normalize().dot(heading);
        return 2.0D * novelty + alignment + 0.5D * step.length() / profile.maxStep();
    }

    private static @Nullable Target sample(RideableDragonBase dragon, BlockPos column,
            BlockPos.MutableBlockPos cursor, boolean floating, boolean swimming, Vec3 origin) {
        var space = dragon.getAIMovement().flightSpace();
        if (floating) {
            double altitude = Mth.clamp(dragon.getY() + dragon.getRandom().nextInt(11) - 5,
                    origin.y - HEIGHT_RANGE, origin.y + HEIGHT_RANGE);
            Vec3 air = new Vec3(column.getX() + 0.5D, altitude, column.getZ() + 0.5D);
            return space.fits(air) ? new Target(air, false) : null;
        }
        if (swimming) {
            Vec3 water = DragonSwimWanderBehaviour.findWaterTargetInColumn(dragon, cursor,
                    column.getX(), column.getZ(), column.getY());
            if (water != null) return new Target(water, true);
        }
        BlockPos floor = DragonFlightSpace.findLandingGround(dragon, column, column.getY() + HEIGHT_RANGE);
        if (floor == null || floor.getY() + 1 < column.getY() - HEIGHT_RANGE
                || dragon.level().getBlockState(floor).is(BlockTags.LEAVES)) return null;
        Vec3 ground = Vec3.atBottomCenterOf(floor.above());
        return space.fits(ground) ? new Target(ground, false) : null;
    }
}
