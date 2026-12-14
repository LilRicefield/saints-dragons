package com.leon.saintsdragons.server.ai.navigation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

record DragonGroundSteering(float yaw, double forwardScale) {
    private static final float WALK_TURN = 12.0F;
    private static final float RUN_TURN = 9.0F;
    private static final float TIGHT_TURN = 24.0F;

    private static float turnLimit(float width, boolean running) {
        double agility = Mth.clamp(Math.sqrt(2.0D / Math.max(1.0F, width)), 0.75D, 1.2D);
        return (float) ((running ? RUN_TURN : WALK_TURN) * agility);
    }

    static DragonGroundSteering turnToward(float current, float target, float width, boolean running,
                                           double distance, double speed, Predicate<Vec3> clear) {
        float limit = turnLimit(width, running);
        float error = Mth.wrapDegrees(target - current);
        float angle = Math.abs(error);
        // Some final waypoints have a tolerance smaller than a single running stride
        double strideLength = Math.max(speed, 1.0E-5D);
        double approach = Math.min(1.0D, distance / strideLength);
        if (angle <= limit) return new DragonGroundSteering(current + error, approach);

        // A reversal can turn faster as the dragon shortens its stride
        float step = limit + Mth.clampedMap(angle, 90.0F, 180.0F, 0.0F, 7.0F);
        float yaw = current + Math.copySign(step, error);
        double probe = Math.min(distance, Math.max(0.5D, speed * 2.0D));
        if (!clear.test(Vec3.directionFromRotation(0.0F, yaw).scale(probe))) {
            // Hold forward input until we face the route through a narrow gap or along a ledge
            return new DragonGroundSteering(current + Mth.clamp(error, -TIGHT_TURN, TIGHT_TURN),
                    angle <= TIGHT_TURN ? approach : 0.0D);
        }

        float remaining = angle - step;
        double stride = Math.max(0.12D, Math.cos(Math.toRadians(remaining)));
        double maxStep = distance * step / (step + 1.5D * remaining);
        return new DragonGroundSteering(yaw, Math.min(stride, maxStep / strideLength));
    }
}
