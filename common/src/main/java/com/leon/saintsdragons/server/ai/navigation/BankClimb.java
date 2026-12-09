package com.leon.saintsdragons.server.ai.navigation;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BankClimb {
    public static final double PROBE_AHEAD = 0.5D;
    public static final double MIN_PUSH = 0.01D;
    public static final double SURFACING_LIFT = 0.12D;
    public static final double PROBE_INTERVAL = 1.0D;
    private static final double MIN_PROBE_INTERVAL = 0.25D;
    private static final double LANDING_EPSILON = 1.0E-4D;
    private static final double MIN_RISE = 1.0E-3D;

    private BankClimb() {
    }

    public interface BankSpace {
        boolean isClear(AABB box);

        double sweepDown(AABB box, double distance);
    }

    public static BankSpace space(Entity body) {
        return new BankSpace() {
            @Override
            public boolean isClear(AABB box) {
                return body.level().noCollision(body, box);
            }

            @Override
            public double sweepDown(AABB box, double distance) {
                return Entity.collideBoundingBox(body, new Vec3(0.0D, -distance, 0.0D), box, body.level(), List.of()).y;
            }
        };
    }

    public static double lift(AABB body, Vec3 movement, double reach, double maxLift, BankSpace space) {
        if (maxLift <= 0.0D || reach <= 0.0D || movement.horizontalDistanceSqr() < MIN_PUSH * MIN_PUSH) {
            return 0.0D;
        }
        return Math.min(rise(body, movement, reach, space), maxLift);
    }

    public static double rise(AABB body, Vec3 heading, double reach, BankSpace space) {
        double length = Math.sqrt(heading.x * heading.x + heading.z * heading.z);
        if (reach <= 0.0D || length < 1.0E-6D) {
            return 0.0D;
        }
        double aheadX = heading.x / length * PROBE_AHEAD;
        double aheadZ = heading.z / length * PROBE_AHEAD;
        double interval = Math.max(MIN_PROBE_INTERVAL, Math.min(PROBE_INTERVAL, body.getYsize()));
        double cleared = 0.0D;
        while (cleared < reach) {
            double height = Math.min(reach, cleared + interval);
            AABB overhead = new AABB(body.minX, body.maxY + cleared, body.minZ, body.maxX, body.maxY + height, body.maxZ);
            if (!space.isClear(overhead)) {
                return 0.0D;
            }
            AABB raised = body.move(aheadX, height, aheadZ);
            if (space.isClear(raised)) {
                double drop = space.sweepDown(raised, height);
                double rise = height + drop;
                return drop > -height + LANDING_EPSILON && rise > MIN_RISE ? rise : 0.0D;
            }
            cleared = height;
        }
        return 0.0D;
    }

    public static double exitVertical(double current, boolean blocked, boolean eyesUnderWater, double blockedPush) {
        if (blocked) {
            return Math.max(current, blockedPush);
        }
        return eyesUnderWater ? Math.max(current, SURFACING_LIFT) : current;
    }

    public static final class Tracker {
        private double floorY = Double.NaN;
        private long tick = Long.MIN_VALUE;
        private double climbed;
        private AABB failedBody;
        private double failedX;
        private double failedZ;

        public void observe(double feetY, boolean grounded) {
            if (grounded || !(feetY >= floorY)) {
                floorY = feetY;
            }
        }

        public double heightAboveFloor(double feetY) {
            return Double.isNaN(floorY) ? 0.0D : Math.max(0.0D, feetY - floorY);
        }

        public double lift(long gameTime, AABB body, Vec3 movement, double reach, double stepHeight, BankSpace space) {
            if (gameTime != tick) {
                tick = gameTime;
                climbed = 0.0D;
                failedBody = null;
            }
            if (body.equals(failedBody) && movement.x == failedX && movement.z == failedZ) {
                return 0.0D;
            }
            double maxLift = stepHeight - climbed;
            double lift = BankClimb.lift(body, movement, reach, maxLift, space);
            if (lift <= 0.0D && maxLift > 0.0D) {
                failedBody = body;
                failedX = movement.x;
                failedZ = movement.z;
            }
            climbed += lift;
            return lift;
        }
    }
}
