package com.leon.saintsdragons.common.config.dragon.profile;

public record ScreenShakeProfile(float radius, float strength, int durationTicks, int fadeOutTicks) {
    public ScreenShakeProfile {
        if (!Float.isFinite(radius) || radius < 0.0F || !Float.isFinite(strength) || strength < 0.0F
                || durationTicks <= 0 || fadeOutTicks < 0 || fadeOutTicks > durationTicks) {
            throw new IllegalArgumentException("Invalid screen shake profile");
        }
    }

    public float strengthAt(long remainingTicks) {
        if (remainingTicks <= 0L) return 0.0F;
        return fadeOutTicks == 0 ? strength : strength * Math.min(1.0F, remainingTicks / (float) fadeOutTicks);
    }
}
