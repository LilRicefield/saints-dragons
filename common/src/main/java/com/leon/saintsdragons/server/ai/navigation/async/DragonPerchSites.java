package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DragonPerchSites {
    private DragonPerchSites() {
    }

    public static boolean isElevated(Mob dragon, Vec3 position, double minimumElevation) {
        double ground = nearbyGroundHeight(dragon, position);
        return Double.isFinite(ground) && position.y - ground >= minimumElevation
                && DragonLandingSites.isValid(dragon, position);
    }

    public static boolean hasClearDeparture(Mob dragon, Vec3 position) {
        DragonFlightSpace space = new DragonFlightSpace(dragon);
        Vec3 approach = DragonLandingSites.approachPosition(position);
        if (!space.fits(approach) || !space.corridorClear(approach, position)) return false;
        double distance = Math.max(4.0D, dragon.getBbWidth() + 2.0D);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0D;
            if (space.corridorClear(approach, approach.add(Math.cos(angle) * distance,
                    0.0D, Math.sin(angle) * distance))) return true;
        }
        return false;
    }

    private static double nearbyGroundHeight(Mob dragon, Vec3 position) {
        int radius = Mth.ceil(dragon.getBbWidth()) + 3;
        int minimum = dragon.level().getMaxBuildHeight();
        for (int[] offset : new int[][]{{0, 0}, {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}}) {
            BlockPos column = BlockPos.containing(position.x + offset[0], position.y, position.z + offset[1]);
            if (!dragon.level().hasChunkAt(column)) return Double.NaN;
            minimum = Math.min(minimum, dragon.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    column.getX(), column.getZ()));
        }
        return minimum;
    }

    public static final class Search {
        private final Mob dragon;
        private final DragonFlightSpace flightSpace;
        private final Vec3 origin;
        private final int radius;
        private final int ringStep;
        private final int samplesPerRing;
        private final int maxRise;
        private final double minimumRise;
        private final double minimumElevation;
        private final double minimumDistance;
        private final double angleOffset;
        private final int sampleCount;
        private int sampleIndex;
        private @Nullable Vec3 best;
        private double bestScore = Double.POSITIVE_INFINITY;
        private int unloaded;
        private int wrongRise;
        private int lowElevation;
        private int invalidLanding;
        private int blockedBody;
        private int insufficientSupport;
        private int blockedDeparture;
        private int canopyAdjusted;
        private int tooClose;

        public Search(Mob dragon, int radius, int ringStep, int samplesPerRing, int maxRise,
                      double minimumRise, double minimumElevation) {
            this(dragon, radius, ringStep, samplesPerRing, maxRise, minimumRise, minimumElevation, 0.0D);
        }

        public Search(Mob dragon, int radius, int ringStep, int samplesPerRing, int maxRise,
                      double minimumRise, double minimumElevation, double minimumDistance) {
            this.dragon = dragon;
            this.flightSpace = new DragonFlightSpace(dragon);
            this.origin = dragon.position();
            this.radius = Math.max(1, radius);
            this.ringStep = Math.max(1, ringStep);
            this.samplesPerRing = Math.max(1, samplesPerRing);
            this.maxRise = Math.max(1, maxRise);
            this.minimumRise = minimumRise;
            this.minimumElevation = minimumElevation;
            this.minimumDistance = Math.max(0.0D, minimumDistance);
            this.angleOffset = dragon.getRandom().nextDouble() * Math.PI * 2.0D;
            this.sampleCount = 1 + this.radius / this.ringStep * this.samplesPerRing;
        }

        public void advance(int budget) {
            for (int i = 0; i < budget && sampleIndex < sampleCount; i++, sampleIndex++) {
                int ring = sampleIndex == 0 ? 0 : 1 + (sampleIndex - 1) / samplesPerRing;
                double angle = angleOffset + (sampleIndex == 0 ? 0 : (sampleIndex - 1) % samplesPerRing)
                        * Math.PI * 2.0D / samplesPerRing;
                BlockPos column = BlockPos.containing(origin.x + Math.cos(angle) * ring * ringStep,
                        origin.y, origin.z + Math.sin(angle) * ring * ringStep);
                if (!dragon.level().hasChunkAt(column)) {
                    unloaded++;
                    continue;
                }
                BlockPos surface = canopyTop(column);
                int y = surface.getY();
                if (y < origin.y + minimumRise || y > origin.y + maxRise) {
                    wrongRise++;
                    continue;
                }
                Vec3 candidate = Vec3.atBottomCenterOf(surface);
                if (candidate.subtract(origin).horizontalDistanceSqr() < minimumDistance * minimumDistance) {
                    tooClose++;
                    continue;
                }
                double ground = nearbyGroundHeight(dragon, candidate);
                if (!Double.isFinite(ground) || candidate.y - ground < minimumElevation) {
                    lowElevation++;
                    continue;
                }
                boolean leaves = dragon.level().getBlockState(BlockPos.containing(candidate).below()).is(BlockTags.LEAVES);
                double score = origin.distanceTo(candidate) * 0.25D
                        - Math.min(16.0D, candidate.y - ground) * 0.5D - (leaves ? 4.0D : 0.0D);
                if (score >= bestScore) continue;
                if (!flightSpace.fits(candidate)) {
                    blockedBody++;
                    invalidLanding++;
                    continue;
                }
                if (!DragonLandingSites.hasDrySupport(dragon, candidate)) {
                    insufficientSupport++;
                    invalidLanding++;
                    continue;
                }
                if (!hasClearDeparture(dragon, candidate)) {
                    blockedDeparture++;
                    continue;
                }
                best = candidate;
                bestScore = score;
            }
        }

        private BlockPos canopyTop(BlockPos column) {
            int y = dragon.level().getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            BlockPos bestColumn = new BlockPos(column.getX(), y, column.getZ());
            if (!dragon.level().getBlockState(bestColumn.below()).is(BlockTags.LEAVES)) return bestColumn;
            int range = Mth.clamp(Mth.ceil(dragon.getBbWidth() * 0.5D), 1, 3);
            for (int x = column.getX() - range; x <= column.getX() + range; x++) {
                for (int z = column.getZ() - range; z <= column.getZ() + range; z++) {
                    BlockPos nearby = new BlockPos(x, y, z);
                    if (!dragon.level().hasChunkAt(nearby)
                            || Vec3.atBottomCenterOf(nearby).subtract(origin).horizontalDistanceSqr()
                            > (double) radius * radius) continue;
                    int top = dragon.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    if (top <= bestColumn.getY() || top > origin.y + maxRise) continue;
                    BlockPos higher = new BlockPos(x, top, z);
                    if (dragon.level().getBlockState(higher.below()).is(BlockTags.LEAVES)) bestColumn = higher;
                }
            }
            if (bestColumn.getX() != column.getX() || bestColumn.getZ() != column.getZ()) canopyAdjusted++;
            return bestColumn;
        }

        public boolean isDone() {
            return sampleIndex >= sampleCount;
        }

        public @Nullable Vec3 best() {
            return best;
        }

        public int samplesChecked() {
            return sampleIndex;
        }

        public String debugSummary() {
            return "checked=" + sampleIndex + "/" + sampleCount + ",unloaded=" + unloaded
                    + ",wrongRise=" + wrongRise + ",lowElevation=" + lowElevation
                    + ",invalidLanding=" + invalidLanding + ",blockedBody=" + blockedBody
                    + ",insufficientSupport=" + insufficientSupport + ",blockedDeparture=" + blockedDeparture
                    + ",canopyAdjusted=" + canopyAdjusted
                    + ",tooClose=" + tooClose
                    + ",found=" + (best != null);
        }
    }
}
