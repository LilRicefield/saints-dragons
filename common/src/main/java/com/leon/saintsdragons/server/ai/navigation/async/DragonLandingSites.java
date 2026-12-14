package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.DragonFlightCapable;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

public final class DragonLandingSites {
    private static final double GROUND_ESCAPE_MIN_RISE = 3.0D;
    private static final double GROUND_ESCAPE_MAX_RISE = 24.0D;

    private DragonLandingSites() { }

    public static @Nullable Vec3 find(Mob dragon, @Nullable LivingEntity target) {
        Vec3 anchor = target != null && target.isAlive() ? target.position() : dragon.position();
        double separation = target == null ? 0.0D
                : Math.max(5.0D, (dragon.getBbWidth() + target.getBbWidth()) * 0.5D + 2.0D);
        return findNear(dragon, anchor, 32, separation, position -> true);
    }

    public static @Nullable Vec3 findNear(Mob dragon, Vec3 target) {
        return findNear(dragon, target, 12, 0.0D, position -> true);
    }

    public static @Nullable Vec3 findDryTravelSite(Mob dragon, Vec3 target) {
        return findDryTravelSite(dragon, target, 0.0D, null);
    }

    public static @Nullable Vec3 findDryTravelSite(Mob dragon, Vec3 target, double minimumProgress,
                                                    @Nullable Vec3 rejected) {
        Vec3 origin = dragon.position();
        Vec3 direction = target.subtract(origin).multiply(1, 0, 1).normalize();
        double progress = Math.max(minimumProgress, Math.min(8.0D, horizontalDistance(origin, target) * 0.5D));
        return findNear(dragon, target, 12, 0.0D,
                position -> (rejected == null || horizontalDistance(position, rejected) >= Math.max(3.0D, dragon.getBbWidth()))
                        && hasDrySupport(dragon, position)
                        && position.subtract(origin).dot(direction) >= progress);
    }

    public static @Nullable GroundEscape findGroundEscape(Mob dragon, Vec3 target) {
        Vec3 origin = dragon.position();
        Vec3 direction = target.subtract(origin).multiply(1, 0, 1);
        Vec3 anchor = origin.add(direction.normalize().scale(Math.min(16.0D, direction.length())))
                .add(0, GROUND_ESCAPE_MAX_RISE, 0);
        DragonFlightSpace space = space(dragon);
        double clearance = Math.max(8.0D, dragon.getBbHeight() + 4.0D);
        double separation = Math.max(4.0D, dragon.getBbWidth());
        Vec3 touchdown = findNear(dragon, anchor, 12, 0.0D, candidate -> {
            if (candidate.y < origin.y + GROUND_ESCAPE_MIN_RISE
                    || horizontalDistance(origin, candidate) < separation || !hasDrySupport(dragon, candidate)) {
                return false;
            }
            Vec3 approach = candidate.add(0, clearance, 0);
            Vec3 climb = new Vec3(origin.x, approach.y, origin.z);
            return space.corridorClear(origin, climb) && space.corridorClear(climb, approach);
        });
        return touchdown == null ? null : new GroundEscape(touchdown,
                new Vec3(origin.x, touchdown.y + clearance, origin.z));
    }

    public record GroundEscape(Vec3 touchdown, Vec3 climb) {}

    public static @Nullable Vec3 findAlongCourse(Mob dragon, @Nullable Vec3 destination,
                                                Vec3 threat, double separation) {
        Vec3 motion = dragon.getDeltaMovement().multiply(1, 0, 1);
        Vec3 direction = motion.lengthSqr() > 0.04D ? motion
                : destination == null ? Vec3.ZERO : destination.subtract(dragon.position()).multiply(1, 0, 1);
        if (direction.lengthSqr() < 1.0E-6D) direction = Vec3.directionFromRotation(0, dragon.getYRot());
        Vec3 forward = direction.normalize();
        Vec3 anchor = dragon.position().add(forward.scale(Mth.clamp(motion.length() * 16, 12, 28)));
        DragonFlightSpace space = space(dragon);
        return findNear(dragon, anchor, 16, 0.0D,
                position -> position.subtract(dragon.position()).dot(forward) >= 4
                        && horizontalDistance(position, threat) >= separation
                        && hasDrySupport(dragon, position)
                        && space.corridorClear(dragon.position(), approachPosition(position)));
    }

    public static @Nullable Vec3 findForOwner(Mob dragon, Vec3 owner, double stopDistance,
                                             double maxDistance, double maxVerticalDelta) {
        return findNear(dragon, owner, Mth.ceil(maxDistance), stopDistance,
                position -> horizontalDistance(position, owner) <= maxDistance
                        && Math.abs(position.y - owner.y) <= maxVerticalDelta);
    }

    public static @Nullable Vec3 findWaterNear(Mob dragon, Vec3 anchor, int radius, double separation) {
        if (!canLandOnWater(dragon)) return null;
        return findNear(dragon, anchor, radius, separation, position -> true, true);
    }

    private static @Nullable Vec3 findNear(Mob dragon, Vec3 anchor, int radius,
                                           double separation, Predicate<Vec3> allowed) {
        return findNear(dragon, anchor, radius, separation, allowed, false);
    }

    private static @Nullable Vec3 findNear(Mob dragon, Vec3 anchor, int radius,
                                           double separation, Predicate<Vec3> allowed, boolean waterOnly) {
        if (dragon.level().isClientSide) return null;
        DragonFlightSpace space = space(dragon);
        Set<Long> columns = new HashSet<>();
        Vec3 best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        Vec3 bestWater = null;
        double bestWaterScore = Double.POSITIVE_INFINITY;
        boolean allowWater = canLandOnWater(dragon);
        for (int ring = 0; ring <= radius; ring += 4) {
            int samples = ring == 0 ? 1 : 16;
            for (int sample = 0; sample < samples; sample++) {
                double angle = sample * Math.PI * 2.0D / samples;
                BlockPos column = BlockPos.containing(anchor.x + Math.cos(angle) * ring,
                        Math.max(anchor.y, dragon.getY()), anchor.z + Math.sin(angle) * ring);
                if (!columns.add(BlockPos.asLong(column.getX(), 0, column.getZ()))) continue;
                BlockPos ground = waterOnly ? null : DragonFlightSpace.findLandingGround(dragon, column, column.getY());
                if (ground == null) {
                    // Ordinary landing prefers dry land; an explicit water entry searches only water.
                    if (!allowWater || best != null) continue;
                    Vec3 water = findWaterSurface(dragon, column);
                    if (water == null || !allowed.test(water)) continue;
                    double score = Math.abs(horizontalDistance(water, anchor) - separation) * 2.0D
                            + dragon.position().distanceTo(water) * 0.1D;
                    if (score < bestWaterScore && isValid(dragon, water)
                            && space.corridorClear(water.add(0, FlightLandingMotion.TOUCHDOWN_HEIGHT, 0), water)) {
                        bestWater = water;
                        bestWaterScore = score;
                    }
                    continue;
                }
                Vec3 touchdown = Vec3.atBottomCenterOf(ground.above());
                double score = Math.abs(horizontalDistance(touchdown, anchor) - separation) * 2.0D
                        + dragon.position().distanceTo(touchdown) * 0.1D;
                if (score >= bestScore || !allowed.test(touchdown) || !isValid(dragon, touchdown)) continue;
                // Only the last short descent needs a straight corridor; the route may go around obstacles.
                Vec3 above = touchdown.add(0.0D, FlightLandingMotion.TOUCHDOWN_HEIGHT, 0.0D);
                if (!space.corridorClear(above, touchdown)) continue;
                best = touchdown;
                bestScore = score;
            }
        }
        return best != null ? best : bestWater;
    }

    public static boolean isValid(Mob dragon, Vec3 touchdown) {
        if (touchdown == null || !Double.isFinite(touchdown.x) || !Double.isFinite(touchdown.y)
                || !Double.isFinite(touchdown.z) || !space(dragon).fits(touchdown)) return false;
        return hasDrySupport(dragon, touchdown) || isWaterSurface(dragon, touchdown);
    }

    public static boolean hasDrySupport(Mob dragon, Vec3 touchdown) {
        return hasDryFootprint(dragon, touchdown) || hasCanopySupport(dragon, touchdown);
    }

    private static boolean hasCanopySupport(Mob dragon, Vec3 touchdown) {
        if (!(dragon instanceof DragonFlightCapable flight) || !flight.canAiLandOnLeaves()) return false;
        double fraction = Mth.clamp(flight.getAiLeafLandingSupportFraction(), 0.25D, 1.0D);
        int depth = Mth.clamp(flight.getAiLeafLandingSupportDepth(), 0, 2);
        if (fraction >= 1.0D && depth == 0) return false;
        int y = Mth.floor(touchdown.y - 0.05D);
        if (Math.abs(touchdown.y - (y + 1.0D)) > 0.01D) return false;
        BlockPos center = BlockPos.containing(touchdown.x, y, touchdown.z);
        if (!dragon.level().hasChunkAt(center) || !dragon.level().getBlockState(center).is(BlockTags.LEAVES)
                || !isDrySupport(dragon, center)) return false;
        double halfWidth = dragon.getBbWidth() * 0.5D;
        int total = 0;
        int supported = 0;
        for (int x = Mth.floor(touchdown.x - halfWidth + 0.05D);
             x <= Mth.floor(touchdown.x + halfWidth - 0.05D); x++) {
            for (int z = Mth.floor(touchdown.z - halfWidth + 0.05D);
                 z <= Mth.floor(touchdown.z + halfWidth - 0.05D); z++) {
                BlockPos support = new BlockPos(x, y, z);
                if (!dragon.level().hasChunkAt(support)) return false;
                total++;
                for (int below = 0; below <= depth; below++) {
                    if (isDrySupport(dragon, support.below(below))) {
                        supported++;
                        break;
                    }
                }
            }
        }
        return supported >= Mth.ceil(total * fraction);
    }

    private static boolean hasDryFootprint(Mob dragon, Vec3 touchdown) {
        double halfWidth = dragon.getBbWidth() * 0.5D;
        int y = Mth.floor(touchdown.y - 0.05D);
        for (int x = Mth.floor(touchdown.x - halfWidth + 0.05D);
             x <= Mth.floor(touchdown.x + halfWidth - 0.05D); x++) {
            for (int z = Mth.floor(touchdown.z - halfWidth + 0.05D);
                 z <= Mth.floor(touchdown.z + halfWidth - 0.05D); z++) {
                BlockPos support = new BlockPos(x, y, z);
                if (!dragon.level().hasChunkAt(support)) return false;
                if (!isDrySupport(dragon, support)) return false;
            }
        }
        return true;
    }

    public static boolean isDrySupport(Mob dragon, BlockPos support) {
        if (!dragon.level().hasChunkAt(support)) return false;
        var state = dragon.level().getBlockState(support);
        if (!state.getFluidState().isEmpty()) return false;
        return state.isFaceSturdy(dragon.level(), support, Direction.UP)
                || dragon instanceof DragonFlightCapable flight && flight.canAiLandOnLeaves()
                && state.is(BlockTags.LEAVES)
                && Block.isFaceFull(state.getCollisionShape(dragon.level(), support), Direction.UP);
    }

    public static Vec3 approachPosition(Vec3 touchdown) {
        return touchdown.add(0.0D, FlightLandingMotion.TOUCHDOWN_HEIGHT, 0.0D);
    }

    public static boolean canLandOnWater(Mob dragon) {
        return dragon instanceof DragonFlightCapable flight && flight.canAiLandOnWater()
                && dragon instanceof SemiAquaticDragon
                && dragon instanceof RideableDragonBase rideable && rideable.canSwim();
    }
    
    private static @Nullable Vec3 findWaterSurface(Mob dragon, BlockPos column) {
        if (!dragon.level().hasChunkAt(column)) return null;
        int top = Math.min(column.getY(), dragon.level().getHeight(
                Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) - 1);
        int bottom = Math.max(dragon.level().getMinBuildHeight(), top - 96);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(column.getX(), top, column.getZ());
        for (int y = top; y >= bottom; y--) {
            cursor.setY(y);
            var state = dragon.level().getBlockState(cursor);
            if (!state.getFluidState().isEmpty()) {
                return state.getFluidState().is(FluidTags.WATER)
                        ? Vec3.atBottomCenterOf(cursor.above()) : null;
            }
            if (!state.getCollisionShape(dragon.level(), cursor).isEmpty()) return null;
        }
        return null;
    }

    public static boolean isWaterSurface(Mob dragon, Vec3 touchdown) {
        if (!canLandOnWater(dragon)) return false;
        double halfWidth = dragon.getBbWidth() * 0.5D;
        int surface = Mth.floor(touchdown.y - 0.05D);
        if (Math.abs(touchdown.y - (surface + 1.0D)) > 0.01D) return false;
        for (int x = Mth.floor(touchdown.x - halfWidth + 0.05D);
             x <= Mth.floor(touchdown.x + halfWidth - 0.05D); x++) {
            for (int z = Mth.floor(touchdown.z - halfWidth + 0.05D);
                 z <= Mth.floor(touchdown.z + halfWidth - 0.05D); z++) {
                // Require calm, open water and enough depth to enter without striking the bottom.
                for (int depth = 0; depth < 2; depth++) {
                    BlockPos pos = new BlockPos(x, surface - depth, z);
                    if (!dragon.level().hasChunkAt(pos)) return false;
                    var state = dragon.level().getBlockState(pos);
                    if (!state.getFluidState().is(FluidTags.WATER)
                            || !state.getFluidState().isSource()
                            || !state.getCollisionShape(dragon.level(), pos).isEmpty()) return false;
                }
                BlockPos above = new BlockPos(x, surface + 1, z);
                if (!dragon.level().getFluidState(above).isEmpty()) return false;
            }
        }
        return true;
    }

    private static DragonFlightSpace space(Mob dragon) {
        return dragon instanceof RideableDragonBase rideable
                ? rideable.getAIMovement().flightSpace() : new DragonFlightSpace(dragon);
    }

    private static double horizontalDistance(Vec3 first, Vec3 second) {
        return first.subtract(second).horizontalDistance();
    }
}
