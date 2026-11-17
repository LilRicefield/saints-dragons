package com.leon.saintsdragons.common.particle;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

public final class VolitansBreathMotion {
    public static final double SPEED = VolitansStatProfile.TorrentMiasmaAbility.STREAM_SPEED;
    public static final double DRAG = VolitansStatProfile.TorrentMiasmaAbility.STREAM_DRAG;
    public static final int LIFETIME = VolitansStatProfile.TorrentMiasmaAbility.STREAM_LIFETIME_TICKS;
    public static final double SPREAD = VolitansStatProfile.TorrentMiasmaAbility.STREAM_SPREAD;
    public static final int PARTICLES_PER_SECTION = 8;
    public static final double RANGE = VolitansStatProfile.TorrentMiasmaAbility.STREAM_RANGE;

    private VolitansBreathMotion() {}
}
