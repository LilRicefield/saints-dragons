package com.leon.saintsdragons.server.ai.navigation;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiPredicate;
import java.util.function.ToDoubleFunction;

public final class GroundLedgeJump {
    static final double MAX_APPROACH = 1.0D;
    static final double APPROACH_STEP = 0.125D;
    static final double PROBE_LIFT = 0.01D;
    static final double MIN_REACH = 0.5D;
    static final double CLEARANCE_MARGIN = 0.25D;
    static final double LIFT_MARGIN = 0.05D;
    private static final int MAX_APEX_TICKS = 200;

    private GroundLedgeJump() {
    }

    public record Ledge(Vec3 direction, double rise, double distance) {
    }

    public static double apexHeight(double launchVelocity, double gravity, double drag) {
        double height = 0.0D;
        double velocity = launchVelocity;
        for (int tick = 0; tick < MAX_APEX_TICKS && velocity > 0.0D; tick++) {
            height += velocity;
            velocity = (velocity - gravity) * drag;
        }
        return height;
    }

    public static @Nullable Ledge find(AABB body, Vec3 toward, double stepHeight, double clearance,
                                       BiPredicate<AABB, Vec3> isClear, ToDoubleFunction<AABB> highestTop) {
        Vec3 center = body.getCenter();
        Vec3 flat = new Vec3(toward.x - center.x, 0.0D, toward.z - center.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return null;
        }
        Vec3 direction = flat.normalize();
        AABB raised = body.move(0.0D, PROBE_LIFT, 0.0D);
        double gap = -1.0D;
        for (double travelled = 0.0D; travelled <= MAX_APPROACH + 1.0E-6D; travelled += APPROACH_STEP) {
            if (!isClear.test(raised.move(direction.scale(travelled)), direction.scale(APPROACH_STEP))) {
                gap = travelled;
                break;
            }
        }
        if (gap < 0.0D) {
            return null;
        }
        double reach = Math.max(MIN_REACH, Math.max(body.getXsize(), body.getZsize()) * 0.5D);
        AABB atFace = body.move(direction.scale(gap));
        AABB landing = atFace.move(direction.scale(reach));
        double top = highestTop.applyAsDouble(new AABB(landing.minX, body.minY, landing.minZ,
                landing.maxX, body.minY + clearance, landing.maxZ));
        double rise = top - body.minY;
        if (!(rise > stepHeight) || rise > clearance - CLEARANCE_MARGIN) {
            return null;
        }
        Vec3 lift = new Vec3(0.0D, rise + LIFT_MARGIN, 0.0D);
        if (!isClear.test(atFace, lift) || !isClear.test(atFace.move(lift), direction.scale(reach))) {
            return null;
        }
        return new Ledge(direction, rise, gap + reach);
    }
}
