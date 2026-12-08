package com.leon.saintsdragons.server.ai.navigation;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class GroundRouteWatch {
    static final String BELOW_ROUTE = "below-route";
    static final String NO_PROGRESS = "no-progress";
    static final double JUMP_RISE = 1.5D;
    static final double MIN_PROGRESS = 0.25D;
    static final int BELOW_ROUTE_TICKS = 10;
    static final int NO_PROGRESS_TICKS = 60;
    private double bestDistance = Double.POSITIVE_INFINITY;
    private int stallTicks;
    private int belowTicks;

    void restart() {
        bestDistance = Double.POSITIVE_INFINITY;
        stallTicks = 0;
        belowTicks = 0;
    }

    @Nullable
    String observe(Vec3 position, Vec3 waypoint, double stepHeight, boolean paused) {
        if (paused) {
            restart();
            return null;
        }
        boolean below = waypoint.y - position.y > Math.max(1.0D, stepHeight) + JUMP_RISE;
        belowTicks = below ? belowTicks + 1 : 0;
        if (belowTicks >= BELOW_ROUTE_TICKS) {
            return BELOW_ROUTE;
        }
        double distance = position.distanceTo(waypoint);
        if (distance < bestDistance - MIN_PROGRESS) {
            bestDistance = distance;
            stallTicks = 0;
            return null;
        }
        return ++stallTicks >= NO_PROGRESS_TICKS ? NO_PROGRESS : null;
    }

    int stallTicks() {
        return stallTicks;
    }

    int belowTicks() {
        return belowTicks;
    }
}
