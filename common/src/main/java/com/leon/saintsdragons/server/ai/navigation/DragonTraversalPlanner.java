package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class DragonTraversalPlanner {
    private static final int LOOK_AHEAD = 24;
    private static final int RECHECK_TICKS = 20;
    private static final int DEFAULT_WALKABLE_DROP = 2;
    private final RideableDragonBase dragon;
    private @Nullable Vec3 lastTarget;
    private @Nullable Vec3 lastOrigin;
    private long nextCheck;
    private Terrain cached = Terrain.CLEAR;

    DragonTraversalPlanner(RideableDragonBase dragon) {
        this.dragon = dragon;
    }

    void reset() {
        lastTarget = null;
    }

    record Terrain(int waterSpan, boolean cliff, int minimumProgress) {
        static final Terrain CLEAR = new Terrain(0, false, 0);
    }

    Terrain terrain(Vec3 target, long now) {
        if (lastTarget == null || lastOrigin == null || lastTarget.distanceToSqr(target) >= 16.0D || now >= nextCheck
                || lastOrigin.distanceToSqr(dragon.position()) >= 9.0D) {
            lastTarget = target;
            lastOrigin = dragon.position();
            nextCheck = now + RECHECK_TICKS;
            cached = scanTerrain(dragon.level(), lastOrigin, target, dragon.getMaxFallDistance());
        }
        return cached;
    }

    static Terrain scanTerrain(Level level, Vec3 origin, Vec3 target) {
        return scanTerrain(level, origin, target, DEFAULT_WALKABLE_DROP);
    }

    static Terrain scanTerrain(Level level, Vec3 origin, Vec3 target, int walkableDrop) {
        Vec3 offset = target.subtract(origin).multiply(1, 0, 1);
        int distance = (int) Math.min(LOOK_AHEAD, offset.length());
        Vec3 direction = offset.normalize();
        int longest = 0;
        int span = 0;
        int steep = 0;
        boolean cliff = false;
        int progress = 0;
        int feet = BlockPos.containing(origin).getY();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= distance; step++) {
            cursor.set(origin.x + direction.x * step, feet, origin.z + direction.z * step);
            if (!level.hasChunkAt(cursor)) break;
            boolean wet = false;
            boolean supported = false;
            for (int depth = 0; depth <= walkableDrop + 1; depth++) {
                var state = level.getBlockState(cursor);
                if (!state.getCollisionShape(level, cursor).isEmpty()) {
                    if (depth == 0 && solid(level, cursor.above()) && solid(level, cursor.above(2))) break;
                    feet = cursor.getY() + 1;
                    supported = true;
                    break;
                }
                if (state.getFluidState().is(FluidTags.WATER)) {
                    wet = true;
                    feet = cursor.getY() + 1;
                    break;
                }
                cursor.move(0, -1, 0);
            }
            steep = !wet && !supported ? steep + 1 : 0;
            if (steep >= 2) {
                cliff = true;
                progress = step;
            }
            span = wet ? span + 1 : 0;
            if (span > longest) {
                longest = span;
                if (span >= 3) progress = step;
            }
        }
        return new Terrain(longest, cliff, progress);
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    record ShoreExit(Vec3 water, Vec3 land) {}

    @Nullable ShoreExit findExit(Vec3 target, double surfaceY) {
        if (!Double.isFinite(surfaceY)) return null;
        Vec3 origin = dragon.position();
        Vec3 forward = target.subtract(origin).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < 0.5D) return null;
        Level level = dragon.level();
        for (int ray = 0; ray <= 6; ray++) {
            int angle = (ray % 2 == 0 ? 1 : -1) * ((ray + 1) / 2);
            Vec3 heading = forward.yRot((float) (angle * Math.PI / 8));
            Vec3 previousWater = null;
            for (int step = 0; step <= LOOK_AHEAD; step++) {
                BlockPos pos = BlockPos.containing(origin.x + heading.x * step, surfaceY, origin.z + heading.z * step);
                if (!level.hasChunkAt(pos)) break;
                if (level.getFluidState(pos).is(FluidTags.WATER)
                        && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                    previousWater = Vec3.atCenterOf(pos);
                    continue;
                }
                if (previousWater == null || dragon.getAiSwimController().isRejectedTarget(previousWater)) break;
                for (int rise = 0; rise <= 1; rise++) {
                    BlockPos floor = pos.above(rise);
                    if (!DragonLandingSites.isDrySupport(dragon, floor)) continue;
                    Vec3 land = Vec3.atBottomCenterOf(floor.above());
                    if (rise > dragon.maxUpStep()
                            || !level.getFluidState(floor.above()).isEmpty()) continue;
                    var body = dragon.getBoundingBox().move(land.subtract(origin)).deflate(1.0E-3D);
                    if (level.hasChunksAt(BlockPos.containing(body.minX, body.minY, body.minZ),
                            BlockPos.containing(body.maxX, body.maxY, body.maxZ)) && level.noCollision(dragon, body)) {
                        return new ShoreExit(previousWater, land);
                    }
                }
                break;
            }
        }
        return null;
    }
}
