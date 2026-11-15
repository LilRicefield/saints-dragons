package com.leon.saintsdragons.common.particle;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

public final class VolitansBreathMotion {
    public static final double SPEED = VolitansStatProfile.BreathAbility.STREAM_SPEED;
    public static final double DRAG = VolitansStatProfile.BreathAbility.STREAM_DRAG;
    public static final int LIFETIME = VolitansStatProfile.BreathAbility.STREAM_LIFETIME_TICKS;
    public static final double SPREAD = VolitansStatProfile.BreathAbility.STREAM_SPREAD;
    public static final int PARTICLES_PER_SECTION = 8;
    public static final double RANGE = VolitansStatProfile.BreathAbility.STREAM_RANGE;

    private VolitansBreathMotion() {}
}
