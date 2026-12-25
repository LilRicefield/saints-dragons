package com.leon.saintsdragons.server.entity.component;

import net.minecraft.util.Mth;

public final class DragonSwimLook {
    private static final float EASE = 0.2F;
    private static final float BLEND_STEP = 1.0F / 8.0F;
    private static final float YAW_LIMIT_DEGREES = 45.0F;
    private static final float PITCH_LIMIT_DEGREES = 30.0F;

    private float yaw;
    private float previousYaw;
    private float pitch;
    private float previousPitch;
    private float blend;
    private float previousBlend;

    public void tick(boolean swimming, float headYawDegrees, float headPitchDegrees) {
        float targetYaw = Mth.clamp(Mth.wrapDegrees(headYawDegrees), -YAW_LIMIT_DEGREES, YAW_LIMIT_DEGREES);
        float targetPitch = Mth.clamp(headPitchDegrees, -PITCH_LIMIT_DEGREES, PITCH_LIMIT_DEGREES);
        boolean settled = blend > 0.0F;
        previousYaw = settled ? yaw : targetYaw;
        previousPitch = settled ? pitch : targetPitch;
        previousBlend = blend;
        yaw = Mth.lerp(EASE, previousYaw, targetYaw);
        pitch = Mth.lerp(EASE, previousPitch, targetPitch);
        blend = Mth.approach(blend, swimming ? 1.0F : 0.0F, BLEND_STEP);
    }

    public float weight(float partialTick) {
        float value = Mth.lerp(partialTick, previousBlend, blend);
        return value * value * (3.0F - 2.0F * value);
    }

    public float yaw(float partialTick) {
        return Mth.lerp(partialTick, previousYaw, yaw);
    }

    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, previousPitch, pitch);
    }
}
