package com.leon.saintsdragons.server.entity.base;

import net.minecraft.util.Mth;

public final class DragonGroundLean {
    public static final float MAX_DEGREES = 8.0F;
    public static final float FULL_TURN_YAW_VELOCITY = 10.0F;
    public static final float EASE = 0.3F;
    private static final float REST_EPSILON = 0.001F;

    private DragonGroundLean() {
    }

    public static float target(float stride, float yawVelocity) {
        float turn = Mth.clamp(yawVelocity / FULL_TURN_YAW_VELOCITY, -1.0F, 1.0F);
        return MAX_DEGREES * Mth.clamp(stride, 0.0F, 1.0F) * turn;
    }

    public static float step(float current, boolean offFlightAndWater, boolean leaning, float stride, float yawVelocity) {
        if (!offFlightAndWater) return 0.0F;
        return ease(current, leaning ? target(stride, yawVelocity) : 0.0F);
    }

    public static float ease(float current, float target) {
        float next = current + (target - current) * EASE;
        return target == 0.0F && Math.abs(next) < REST_EPSILON ? 0.0F : next;
    }
}
