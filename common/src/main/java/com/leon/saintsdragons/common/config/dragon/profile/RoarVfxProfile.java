package com.leon.saintsdragons.common.config.dragon.profile;

import org.jetbrains.annotations.Nullable;

public record RoarVfxProfile(String mouthBone, @Nullable String directionBone,
                             int startTick, int endTick, Ring ring, Spray spray) {
    public RoarVfxProfile {
        if (mouthBone.isBlank()) {
            throw new IllegalArgumentException("A roar needs a mouth bone");
        }
        if (startTick < 0 || endTick <= startTick) {
            throw new IllegalArgumentException("Invalid roar emission window");
        }
    }

    public boolean isEmitting(long elapsedTicks) {
        return elapsedTicks >= startTick && elapsedTicks < endTick;
    }

    public static RoarVfxProfile withStandardSpray(String mouthBone, @Nullable String directionBone,
                                                   int startTick, int endTick, Ring ring) {
        return new RoarVfxProfile(mouthBone, directionBone, startTick, endTick, ring,
                new Spray(36, 0.60D, 0.30D, 0.85D, 0xFFF3D9));
    }

    public record Ring(float halfSize, float opacity, float fadeOutTicks) {
        public Ring {
            if (!(halfSize > 0.0F) || !(opacity >= 0.0F && opacity <= 1.0F) || !(fadeOutTicks > 0.0F)) {
                throw new IllegalArgumentException("Invalid roar ring settings");
            }
        }
    }

    public record Spray(int particlesPerBurst, double spread,
                        double minSpeed, double maxSpeed, int color) {
        public Spray {
            if (particlesPerBurst < 0 || !(spread >= 0.0D)
                    || !(minSpeed >= 0.0D && maxSpeed >= minSpeed)) {
                throw new IllegalArgumentException("Invalid roar spray settings");
            }
        }
    }
}
