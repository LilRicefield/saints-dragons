package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DragonFlightSpace {
    private static final int VERTICAL_RANGE = 32;
    private static final int CACHE_TICKS = 10;
    private static final int CACHE_COLUMNS = 32;
    private static final int MAX_CORRIDOR_LENGTH = 256;
    private static final double[] DESTINATION_OFFSETS = {0, -2, 2, -4, 4, -8, 8};
    private static final double[] OBSTACLE_CLIMB_HEIGHTS = {4, 8, 12, 16};
    private final Mob dragon;
    private final Map<Long, Column> columns = new LinkedHashMap<>();
    private long cacheTick = Long.MIN_VALUE;
    private double cachedWidth;
    private double cachedHeight;
    private String decision = "unobserved";
    private String targetSelection = "none";
    private FlightClearance lastClearance;
    private BlockPos lastColumn;
    private float wanderTurnDegrees;
    private int wanderLegsRemaining;
    private long lastWanderSelection = Long.MIN_VALUE;

    public DragonFlightSpace(Mob dragon) {
        this.dragon = dragon;
    }

    public @Nullable FlightClearance observe(Vec3 feet) {
        if (!finite(feet)) return null;
        long tick = dragon.level().getGameTime();
        if (tick - cacheTick >= CACHE_TICKS || tick < cacheTick
                || cachedWidth != dragon.getBbWidth() || cachedHeight != dragon.getBbHeight()) {
            columns.clear();
            cacheTick = tick;
            cachedWidth = dragon.getBbWidth();
            cachedHeight = dragon.getBbHeight();
        }
        BlockPos key = BlockPos.containing(feet);
        double lower = Math.max(dragon.level().getMinBuildHeight(), key.getY() - VERTICAL_RANGE);
        double upper = Math.min(dragon.level().getMaxBuildHeight(), key.getY() + 1 + dragon.getBbHeight() + VERTICAL_RANGE);
        if (lower > upper) return unloadedColumn(key);
        int bottom = Mth.floor(lower);
        int top = Mth.ceil(upper);
        long columnKey = BlockPos.asLong(key.getX(), 0, key.getZ());
        Column column = columns.get(columnKey);
        if (column == null) {
            Column created = new Column(bottom, top);
            if (!scanInto(created, key, bottom, top)) return unloadedColumn(key);
            if (columns.size() >= CACHE_COLUMNS) columns.remove(columns.keySet().iterator().next());
            columns.put(columnKey, created);
            column = created;
        } else if (!extend(column, key, bottom, top)) {
            return unloadedColumn(key);
        }
        lastClearance = FlightClearance.measure(bodyAt(feet), lower, upper, column.obstacles);
        lastColumn = key;
        return lastClearance;
    }

    private boolean extend(Column column, BlockPos key, int bottom, int top) {
        if (bottom < column.bottom) {
            if (!scanInto(column, key, bottom, column.bottom)) return false;
            column.bottom = bottom;
        }
        if (top > column.top) {
            if (!scanInto(column, key, column.top, top)) return false;
            column.top = top;
        }
        return true;
    }

    private boolean scanInto(Column column, BlockPos key, int from, int to) {
        double radius = dragon.getBbWidth() * 0.5D + 1.0D;
        AABB scan = new AABB(key.getX() - radius, from, key.getZ() - radius,
                key.getX() + 1 + radius, to, key.getZ() + 1 + radius);
        if (!loaded(dragon, scan)) return false;
        BlockCollisionScan.scan(dragon.level(), dragon, scan, column.obstacles::add);
        return true;
    }

    private @Nullable FlightClearance unloadedColumn(BlockPos key) {
        decision = "unloaded-column";
        lastClearance = null;
        lastColumn = key;
        return null;
    }

    public @Nullable Vec3 fitDestination(Vec3 desired) {
        if (!finite(desired)) return null;
        // Prefer the requested altitude, then bounded nearby adjustments. Routing still requires a clear path.
        for (double offset : DESTINATION_OFFSETS) {
            Vec3 seed = desired.add(0, offset, 0);
            FlightClearance space = observe(seed);
            if (space == null || !space.clear()) continue;
            double y = space.fitHeight(desired.y, dragon.getBbHeight(), 0.25D, 0.5D);
            if (!Double.isFinite(y) || Math.abs(y - desired.y) > 8.0D) continue;
            Vec3 fitted = new Vec3(desired.x, y, desired.z);
            if (fits(fitted)) {
                decision = fitted.distanceToSqr(desired) < 0.01D ? "destination-clear" : "destination-adjusted";
                return fitted;
            }
        }
        decision = "no-local-destination";
        return null;
    }

    public boolean fits(Vec3 feet) {
        if (!finite(feet)) return false;
        AABB body = bodyAt(feet).deflate(1.0E-4D);
        return loaded(dragon, body) && dragon.level().noCollision(dragon, body)
                && !VoxelAabbSweeper.touchesFluid(dragon.level(), body);
    }

    public boolean corridorClear(Vec3 from, Vec3 to) {
        return corridorClear(from, to, false);
    }

    /** Water-breach takeoffs need solid headroom checks even while the body is still submerged. */
    public boolean takeoffHeadroomClear(double lift) {
        return corridorClear(dragon.position(), dragon.position().add(0, lift, 0), true);
    }

    private boolean corridorClear(Vec3 from, Vec3 to, boolean allowFluids) {
        if (!finite(from) || !finite(to)) return false;
        double distance = from.distanceTo(to);
        if (distance > MAX_CORRIDOR_LENGTH) return false;
        int steps = Math.max(1, Mth.ceil(distance / 4.0D));
        Vec3 step = to.subtract(from).scale(1.0D / steps);
        for (int i = 0; i < steps; i++) {
            AABB body = bodyAt(from.add(step.scale(i))).deflate(1.0E-4D);
            if (!stepClear(body, step, allowFluids)
                    || i == 0 && !allowFluids && VoxelAabbSweeper.touchesFluid(dragon.level(), body)) return false;
        }
        return true;
    }

    boolean velocityClear(Vec3 velocity) {
        return finite(velocity) && stepClear(dragon.getBoundingBox().deflate(1.0E-4D), velocity, false);
    }

    private boolean stepClear(AABB body, Vec3 step, boolean allowFluids) {
        return loaded(dragon, body.expandTowards(step))
                && VoxelAabbSweeper.isClear(dragon.level(), dragon, body, step, fluid -> !allowFluids);
    }

    public boolean canTakeoff(double lift) {
        Vec3 from = dragon.position();
        Vec3 to = from.add(0, Math.max(2.0D, lift), 0);
        boolean clear = corridorClear(from, to) && fits(to);
        decision = clear ? "takeoff-clear" : "takeoff-blocked";
        return clear;
    }

    public boolean canLeadWander(Vec3 target, double reachedDistanceSq) {
        Vec3 position = dragon.position();
        Vec3 remaining = target.subtract(position);
        Vec3 velocity = dragon.getDeltaMovement();
        double lead = Math.min(24.0D, Math.sqrt(reachedDistanceSq) + velocity.length() * 12.0D);
        return remaining.lengthSqr() <= lead * lead && remaining.dot(velocity) > 0.0D && corridorClear(position, target);
    }

    /** Keep a gentle turn across several destinations, even when a selection needs multiple attempts. */
    public Vec3 wanderHeading() {
        long now = dragon.level().getGameTime();
        if (now != lastWanderSelection) {
            if (wanderLegsRemaining == 0) {
                wanderTurnDegrees = (dragon.getRandom().nextFloat() - 0.5F) * 60.0F;
                wanderLegsRemaining = 2 + dragon.getRandom().nextInt(3);
            }
            wanderLegsRemaining--;
            lastWanderSelection = now;
        }
        Vec3 velocity = dragon.getDeltaMovement();
        float heading = velocity.horizontalDistanceSqr() > 0.01D
                ? (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z)) : dragon.getYRot();
        return Vec3.directionFromRotation(0.0F, heading + wanderTurnDegrees);
    }

    public @Nullable Vec3 findCruiseTarget(double maxTurnDegrees, double minRange, double extraRange,
                                          double maxHeightAboveFloor, boolean widerSearch) {
        return findCruiseTarget(maxTurnDegrees, minRange, extraRange, maxHeightAboveFloor, widerSearch, false);
    }

    public @Nullable Vec3 findCruiseTarget(double maxTurnDegrees, double minRange, double extraRange,
                                          double maxHeightAboveFloor, boolean widerSearch, boolean wander) {
        Vec3 origin = dragon.position();
        FlightClearance local = observe(origin);
        if (local == null || !local.clear()) return null;
        boolean enclosed = local.ceilingKnown();
        double wantedY = local.floorKnown()
                ? local.floor() + Math.min(maxHeightAboveFloor, enclosed ? 5.0D : 15.0D + dragon.getRandom().nextDouble() * 20.0D)
                : origin.y;
        wantedY = Mth.clamp(wantedY, origin.y - 6.0D, origin.y + 6.0D);
        wantedY = local.fitHeight(wantedY, dragon.getBbHeight(), 1.5D, 1.5D);
        if (!Double.isFinite(wantedY)) {
            decision = "insufficient-flight-height";
            return null;
        }
        double yaw = Math.toRadians(dragon.getYRot());
        Vec3 heading = wander && !widerSearch && !enclosed ? wanderHeading() : null;
        Vec3 routedTarget = null;
        for (int attempt = 0; attempt < 16; attempt++) {
            if (!enclosed && attempt == 8 && routedTarget != null) {
                decision = "cruise-routed";
                targetSelection = decision;
                return routedTarget;
            }
            boolean nearby = enclosed || attempt >= 8;
            double range = nearby ? 6.0D + dragon.getRandom().nextDouble() * 18.0D
                    : Math.min(192.0D, minRange + dragon.getRandom().nextDouble() * extraRange);
            double turn = widerSearch || nearby ? 360.0D : maxTurnDegrees;
            double offset;
            if (heading != null && attempt < 3) {
                double drift = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-heading.x, heading.z) - yaw));
                double spread = Math.min(20.0D, turn);
                offset = Mth.clamp(drift + (dragon.getRandom().nextDouble() - 0.5D) * spread, -turn * 0.5D, turn * 0.5D);
            } else {
                offset = (dragon.getRandom().nextDouble() - 0.5D) * turn;
            }
            double angle = yaw + Math.toRadians(offset);
            Vec3 candidate = new Vec3(origin.x - Math.sin(angle) * range,
                    wantedY + (dragon.getRandom().nextDouble() - 0.5D) * 3.0D, origin.z + Math.cos(angle) * range);
            FlightClearance there = observe(candidate);
            if (there == null) continue;
            double y = there.fitHeight(candidate.y, dragon.getBbHeight(), 1.5D, 1.5D);
            if (!Double.isFinite(y) || Math.abs(y - origin.y) > 8.0D) {
                candidate = enclosed || nearby ? null : raisedDestination(candidate);
                if (candidate == null) continue;
            } else {
                candidate = new Vec3(candidate.x, y, candidate.z);
                if (!fits(candidate)) continue;
            }
            if (corridorClear(origin, candidate)) {
                decision = enclosed ? "cruise-enclosed" : nearby ? "cruise-local" : "cruise-open";
                targetSelection = decision;
                return candidate;
            }
            if (!enclosed && !nearby && routedTarget == null) routedTarget = candidate;
        }
        decision = "no-clear-cruise-corridor";
        targetSelection = decision;
        return null;
    }

    public @Nullable Vec3 findLandingRecoveryTarget() {
        Vec3 origin = dragon.position();
        Vec3 motion = dragon.getDeltaMovement();
        double yaw = motion.horizontalDistanceSqr() > 0.01D
                ? Math.atan2(-motion.x, motion.z) : Math.toRadians(dragon.getYRot());
        for (double range : new double[]{48, 24, 12}) {
            Vec3 routedTarget = null;
            for (double turn : new double[]{0, 30, -30, 60, -60, 90, -90, 180}) {
                double angle = yaw + Math.toRadians(turn);
                Vec3 levelTarget = new Vec3(origin.x - Math.sin(angle) * range,
                        origin.y, origin.z + Math.cos(angle) * range);
                if (fits(levelTarget) && corridorClear(origin, levelTarget)) {
                    decision = "landing-recovery-level-flight";
                    targetSelection = decision;
                    return levelTarget;
                }
                Vec3 raised = raisedDestination(levelTarget);
                if (raised == null) continue;
                if (corridorClear(origin, raised)) {
                    decision = "landing-recovery-climb";
                    targetSelection = decision;
                    return raised;
                }
                if (routedTarget == null) routedTarget = raised;
            }
            if (routedTarget != null) {
                decision = "landing-recovery-routed-climb";
                targetSelection = decision;
                return routedTarget;
            }
        }
        decision = "no-clear-landing-recovery-route";
        targetSelection = decision;
        return null;
    }

    private @Nullable Vec3 raisedDestination(Vec3 destination) {
        for (double lift : OBSTACLE_CLIMB_HEIGHTS) {
            Vec3 candidate = destination.add(0.0D, lift, 0.0D);
            if (fits(candidate)) return candidate;
        }
        return null;
    }

    public static double heightAboveLocalFloor(Entity entity, double range) {
        Vec3 from = entity.position().add(0, 0.01D, 0);
        Vec3 to = from.add(0, -Math.min(96.0D, Math.max(1.0D, range)), 0);
        if (!loaded(entity, new AABB(from, to).inflate(0.01D))) return 0.0D;
        var hit = entity.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
        return hit.getType() == HitResult.Type.MISS ? from.y - to.y : Math.max(0, entity.getY() - hit.getLocation().y);
    }

    public static @Nullable BlockPos findLandingGround(Mob dragon, BlockPos column, int referenceY) {
        if (!dragon.level().hasChunkAt(column)) return null;
        int top = Math.min(referenceY, dragon.level().getMaxBuildHeight() - 1);
        // Skip empty sky using the already loaded column's heightmap. Inside caves the
        // surface is above us, so retain the bounded local downward scan.
        top = Math.min(top, dragon.level().getHeight(
                Heightmap.Types.MOTION_BLOCKING,
                column.getX(), column.getZ()) - 1);
        int bottom = Math.max(dragon.level().getMinBuildHeight(), top - 96);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(column.getX(), top, column.getZ());
        if (!dragon.level().hasChunkAt(cursor)) return null;
        for (int y = top; y >= bottom; y--) {
            cursor.setY(y);
            var state = dragon.level().getBlockState(cursor);
            if (!state.getFluidState().isEmpty()) return null;
            if (state.getCollisionShape(dragon.level(), cursor).isEmpty()) continue;
            return y < referenceY && DragonLandingSites.isDrySupport(dragon, cursor) ? cursor.immutable() : null;
        }
        return null;
    }

    public String debugSummary() {
        return decision + ",sample=" + lastColumn + (lastClearance == null ? "" : ",floor=" + lastClearance.floor()
                + ",ceiling=" + lastClearance.ceiling() + ",floorKnown=" + lastClearance.floorKnown()
                + ",ceilingKnown=" + lastClearance.ceilingKnown() + ",clear=" + lastClearance.clear())
                + ",columns=" + columns.size() + ",targetSelection=" + targetSelection;
    }

    private AABB bodyAt(Vec3 feet) {
        return dragon.getBoundingBox().move(feet.subtract(dragon.position()));
    }

    private static boolean finite(Vec3 v) {
        return v != null && Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    static boolean loaded(Entity entity, AABB box) {
        if (box.minY < entity.level().getMinBuildHeight() || box.maxY > entity.level().getMaxBuildHeight()) return false;
        if (!entity.level().getWorldBorder().isWithinBounds(box)) return false;
        for (int x = Mth.floor(box.minX) >> 4; x <= Mth.floor(box.maxX) >> 4; x++) {
            for (int z = Mth.floor(box.minZ) >> 4; z <= Mth.floor(box.maxZ) >> 4; z++) {
                if (!entity.level().hasChunk(x, z)) return false;
            }
        }
        return true;
    }

    private static final class Column {
        private int bottom;
        private int top;
        private final List<AABB> obstacles = new ArrayList<>();

        private Column(int bottom, int top) {
            this.bottom = bottom;
            this.top = top;
        }
    }
}
