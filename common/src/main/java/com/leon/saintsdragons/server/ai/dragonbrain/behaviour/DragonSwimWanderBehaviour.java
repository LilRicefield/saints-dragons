package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncSwimController;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

public final class DragonSwimWanderBehaviour<T extends RideableDragonBase & SemiAquaticDragon>
        extends DragonBehaviour<T> {
    private static final int TARGET_ATTEMPTS_PER_RANGE = 6;
    private static final int[] TARGET_SEARCH_RANGES = {16, 32, 48, 64};
    private static final int TARGET_VERTICAL_SEARCH = 12;
    private static final int MAX_FAILED_SEARCHES = 3;
    private static final int NO_ROUTE_BACKOFF_TICKS = 200;

    private final float turnSpeed;
    private final double speedModifier;
    private final int interval;
    private final Predicate<T> eligibility;
    private final BiPredicate<T, Vec3> targetFilter;
    @Nullable
    private Vec3 target;
    private int recalcTimer;
    private int obstructionCooldown;
    private boolean obstructed;
    private boolean noRoute;

    public DragonSwimWanderBehaviour(float turnSpeed,
                                     double speedModifier,
                                     int interval,
                                     Predicate<T> eligibility,
                                     BiPredicate<T, Vec3> targetFilter) {
        this.turnSpeed = turnSpeed;
        this.speedModifier = speedModifier;
        this.interval = interval;
        this.eligibility = Objects.requireNonNull(eligibility);
        this.targetFilter = Objects.requireNonNull(targetFilter);
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return 0.2F;
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        return basicConditions(context.dragon()) ? null : "cannot-wander";
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return dragon.isInWaterOrBubble() && !dragon.isAerial() && !hasCommittedAction(dragon);
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!basicConditions(dragon) || dragon.getRandom().nextInt(interval) != 0) {
            return false;
        }
        target = findTarget(dragon);
        return target != null;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return basicConditions(dragon)
                && !noRoute
                && target != null
                && dragon.distanceToSqr(target) > 4.0D;
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        recalcTimer = 0;
        obstructionCooldown = 0;
        obstructed = false;
        noRoute = false;
        if (!context.dragon().getAIMovement().beginSwimMovement()) return;
    }

    @Override
    protected int cooldownForTicks(DragonBrainContext<T> context) {
        return noRoute ? NO_ROUTE_BACKOFF_TICKS : 0;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (target == null) {
            return;
        }
        if (!dragon.getAIMovement().beginSwimMovement()) return;
        if (++recalcTimer > 100) {
            replaceTarget(dragon);
            recalcTimer = 0;
        }
        AsyncSwimController controller = dragon.getAiSwimController();
        if (controller.failedSearches() >= MAX_FAILED_SEARCHES) {
            noRoute = true;
            return;
        }
        if (obstructionCooldown-- <= 0) {
            obstructed = !controller.hasRouteOrSearch() && isObstructed(dragon, dragon.position(), target);
            obstructionCooldown = 5;
        }
        if (obstructed) {
            replaceTarget(dragon);
        }

        double speed = dragon.getSwimSpeed() * speedModifier;
        if (!controller.trackTarget(target, speed, turnSpeed)) {
            replaceTarget(dragon);
            return;
        }
        controller.serverTick();
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        target = null;
        context.dragon().getAiSwimController().stop();
    }

    private boolean basicConditions(T dragon) {
        return DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT) == null
                && dragon.canSwim()
                && dragon.isInWaterOrBubble()
                && !dragon.isAerial()
                && (!dragon.isTame() || dragon.getCommand() == 2)
                && eligibility.test(dragon);
    }

    private void replaceTarget(T dragon) {
        Vec3 replacement = findTarget(dragon);
        if (replacement != null) {
            target = replacement;
            obstructed = false;
        }
    }

    @Nullable
    private Vec3 findTarget(T dragon) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int startY = Mth.floor(dragon.getY());
        for (int maxDistance : TARGET_SEARCH_RANGES) {
            double minDistance = Math.max(4.0D, maxDistance * 0.5D);
            for (int attempt = 0; attempt < TARGET_ATTEMPTS_PER_RANGE; attempt++) {
                double angle = dragon.getRandom().nextDouble() * Math.PI * 2.0D;
                double distance = minDistance
                        + dragon.getRandom().nextDouble() * (maxDistance - minDistance);
                int x = Mth.floor(dragon.getX() + Math.cos(angle) * distance);
                int z = Mth.floor(dragon.getZ() + Math.sin(angle) * distance);
                Vec3 candidate = findWaterTargetInColumn(dragon, cursor, x, z, startY);
                if (candidate != null && targetFilter.test(dragon, candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    @Nullable
    private Vec3 findWaterTargetInColumn(T dragon,
                                         BlockPos.MutableBlockPos cursor,
                                         int x,
                                         int z,
                                         int startY) {
        int footprint = Math.max(0, Mth.ceil(dragon.getBbWidth() * 0.5F - 0.5F));
        if (!areaLoaded(dragon, x - footprint, z - footprint, x + footprint, z + footprint)) {
            return null;
        }

        int minY = Math.max(dragon.level().getMinBuildHeight() + 1, startY - TARGET_VERTICAL_SEARCH);
        int maxY = Math.min(dragon.level().getMaxBuildHeight() - 2, startY + TARGET_VERTICAL_SEARCH);
        int topWaterY = Integer.MIN_VALUE;
        int bottomWaterY = Integer.MIN_VALUE;
        for (int y = maxY; y >= minY; y--) {
            cursor.set(x, y, z);
            boolean usableWater = dragon.level().getFluidState(cursor).is(FluidTags.WATER)
                    && dragon.level().getBlockState(cursor)
                    .getCollisionShape(dragon.level(), cursor).isEmpty();
            if (usableWater) {
                if (topWaterY == Integer.MIN_VALUE) {
                    topWaterY = y;
                }
                bottomWaterY = y;
            } else if (topWaterY != Integer.MIN_VALUE) {
                break;
            }
        }
        if (topWaterY == Integer.MIN_VALUE) {
            return null;
        }

        int lowerTargetY = Math.max(bottomWaterY, topWaterY - 2);
        int targetY = lowerTargetY + dragon.getRandom().nextInt(topWaterY - lowerTargetY + 1);
        return fitsBody(dragon, cursor, x, targetY, z, footprint)
                ? new Vec3(x + 0.5D, targetY + 0.5D, z + 0.5D) : null;
    }

    private boolean fitsBody(T dragon, BlockPos.MutableBlockPos cursor, int x, int y, int z, int footprint) {
        int height = Math.max(1, Mth.ceil(dragon.getBbHeight() + 0.5F));
        for (int dx = -footprint; dx <= footprint; dx++) {
            for (int dz = -footprint; dz <= footprint; dz++) {
                cursor.set(x + dx, y, z + dz);
                if (!dragon.level().getFluidState(cursor).is(FluidTags.WATER)) return false;
                for (int dy = 0; dy < height; dy++) {
                    cursor.set(x + dx, y + dy, z + dz);
                    if (!dragon.level().getBlockState(cursor).getCollisionShape(dragon.level(), cursor).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean isObstructed(T dragon, Vec3 from, Vec3 to) {
        int minX = Mth.floor(Math.min(from.x, to.x)) - 1;
        int maxX = Mth.floor(Math.max(from.x, to.x)) + 1;
        int minZ = Mth.floor(Math.min(from.z, to.z)) - 1;
        int maxZ = Mth.floor(Math.max(from.z, to.z)) + 1;
        if (!areaLoaded(dragon, minX, minZ, maxX, maxZ)) {
            return true;
        }
        HitResult hit = dragon.level().clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        return hit.getType() != HitResult.Type.MISS;
    }

    private boolean areaLoaded(T dragon, int minX, int minZ, int maxX, int maxZ) {
        int minChunkX = SectionPos.blockToSectionCoord(Math.min(minX, maxX));
        int maxChunkX = SectionPos.blockToSectionCoord(Math.max(minX, maxX));
        int minChunkZ = SectionPos.blockToSectionCoord(Math.min(minZ, maxZ));
        int maxChunkZ = SectionPos.blockToSectionCoord(Math.max(minZ, maxZ));
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                BlockPos sample = new BlockPos((chunkX << 4) + 8, Mth.floor(dragon.getY()), (chunkZ << 4) + 8);
                if (!dragon.level().hasChunkAt(sample)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of("swim_target", target == null ? "none" : target.toString(),
                "no_route", Boolean.toString(noRoute));
    }
}
