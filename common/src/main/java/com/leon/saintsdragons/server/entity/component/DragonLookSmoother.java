package com.leon.saintsdragons.server.entity.component;

import net.minecraft.util.Mth;

public final class DragonLookSmoother {
    private final float[] yaw = new float[4];
    private final float[] pitch = new float[4];
    private boolean primed;

    public void sample(float headYawDegrees, float headPitchDegrees) {
        if (!primed) {
            for (int i = 0; i < 4; i++) {
                yaw[i] = Mth.wrapDegrees(headYawDegrees);
                pitch[i] = headPitchDegrees;
            }
            primed = true;
            return;
        }
        float unwrapped = yaw[3] + Mth.wrapDegrees(headYawDegrees - yaw[3]);
        for (int i = 0; i < 3; i++) {
            yaw[i] = yaw[i + 1];
            pitch[i] = pitch[i + 1];
        }
        yaw[3] = unwrapped;
        pitch[3] = headPitchDegrees;
    }

    public float yaw(float partialTick) {
        return Mth.wrapDegrees(catmullRom(yaw, partialTick));
    }

    public float pitch(float partialTick) {
        return catmullRom(pitch, partialTick);
    }

    public static float catmullRom(float[] points, float t) {
        float p0 = points[0], p1 = points[1], p2 = points[2], p3 = points[3];
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5F * (2.0F * p1 + (p2 - p0) * t
                + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * t2
                + (3.0F * p1 - p0 - 3.0F * p2 + p3) * t3);
    }
}
