package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class VolitansStatProfile {
    public static final class ElementalDamage {
        public static final DragonElementalDamage.Profile PROFILE = new DragonElementalDamage.Profile(Map.of(
                "torrent", DragonElement.WATER,
                "miasma", DragonElement.POISON,
                "venom_globules", DragonElement.POISON,
                "roar_ground", DragonElement.POISON,
                "roar_air_water", DragonElement.POISON,
                "venomfall", DragonElement.POISON), VolitansAbilityNames.LEGACY_ABILITIES);

        private ElementalDamage() {
        }
    }

    public static final class RestAnimation {
        public static final double ADULT_GROUND_DURATION_SECONDS = 1.6667D;
        public static final int ADULT_GROUND_DURATION_TICKS = (int) Math.ceil(ADULT_GROUND_DURATION_SECONDS * 20.0D);
        public static final int BABY_SIT_DOWN_TICKS = 50;
        public static final int BABY_SIT_UP_TICKS = 25;
        public static final int BABY_FALL_ASLEEP_TICKS = 51;
        public static final int BABY_WAKE_UP_TICKS = 43;
        public static final int UNDERWATER_FALL_ASLEEP_TICKS = (int) Math.ceil(1.6667D * 20.0D);
        public static final int UNDERWATER_WAKE_UP_TICKS = (int) Math.ceil(1.6667D * 20.0D);

        private RestAnimation() {
        }
    }

    public static final class SeatedIdle {
        public static final int SIT_IDLE_TICKS = 113;
        public static final int SIT_IDLE_SOUND_TICKS = 117;
        public static final int SIT_YAWN_TICKS = 100;
        public static final int SIT_YAWN_SOUND_TICKS = 91;
        public static final int SELF_GROOM_TICKS = 130;
        public static final int SELF_GROOM_SOUND_TICKS = 114;
        public static final int SELF_GROOM_SHED_TICK = 50;

        private SeatedIdle() {
        }
    }

    public static final class FlightAnimation {
        public static final DragonFlightWakeProfile WATER_WAKE = new DragonFlightWakeProfile(2.875D, 8.0D, 0.96F, 0.32F);
        public static final float CRUISE_EFFORT = 0.14F;
        public static final float SPRINT_EFFORT = 0.90F;
        public static final float GLIDE_ENTER = 0.18F;
        public static final float FLAP_ENTER = 0.22F;
        public static final float SPRINT_ENTER = 0.80F;
        public static final float SPRINT_EXIT = 0.68F;
        public static final float EFFORT_RESPONSE = 0.20F;
        public static final float DIVE_POSE_PRIORITY_THRESHOLD = 0.10F;
        public static final int MODE_SETTLE_TICKS = 10;
        public static final float FULL_FLAP_EFFORT = 0.50F;
        // Fixed glide interval, then a base flapping duration plus a random extension per burst
        public static final int CRUISE_GLIDE_TICKS = 100;
        public static final int CRUISE_FLAP_TICKS = 54;
        public static final int CRUISE_FLAP_EXTRA_TICKS = 40;
        public static final float POSE_BLEND_RESPONSE = 0.30F;
        public static final float IDLE_BLEND_RESPONSE = 0.13F;
        // Each Molang wing formula repeats every 360 / frequency seconds, not once per long clip
        public static final float IDLE_CYCLE_TICKS = 360.0F / 280.0F * 20.0F;
        public static final float FLAP_CYCLE_TICKS = 360.0F / 260.0F * 20.0F;
        public static final float SPRINT_CYCLE_TICKS = 360.0F / 300.0F * 20.0F;
        public static final int BLEND_ENTRY_TICKS = 6;
        public static final List<String> MOMENTUM_BONES = List.of(
                "heightController", "thirdbody",
                "leftwing", "leftarm", "leftinnerphalanges", "leftmostinnerphalanges",
                "leftouterphalanges", "leftmostouterphalanges",
                "rightwing", "rightarm", "rightinnerphalanges", "rightmostinnerphalanges",
                "rightouterphalanges", "rightmostouterphalanges");
        public static final float MIN_AUDIBLE_WINGBEAT_WEIGHT = 0.25F;
        public static final DragonFlightBlend.Profile BLEND_PROFILE = new DragonFlightBlend.Profile(
                GLIDE_ENTER, FULL_FLAP_EFFORT, SPRINT_EFFORT, POSE_BLEND_RESPONSE,
                FLAP_CYCLE_TICKS, SPRINT_CYCLE_TICKS, IDLE_BLEND_RESPONSE, IDLE_CYCLE_TICKS);
        public static final DragonFlightEffort.Profile PROFILE = new DragonFlightEffort.Profile(
                CRUISE_EFFORT, SPRINT_EFFORT, GLIDE_ENTER, FLAP_ENTER,
                SPRINT_ENTER, SPRINT_EXIT, EFFORT_RESPONSE, MODE_SETTLE_TICKS,
                CRUISE_GLIDE_TICKS, CRUISE_FLAP_TICKS, CRUISE_FLAP_EXTRA_TICKS, FULL_FLAP_EFFORT);
        public static final DragonFlightAnimationProfile ANIMATION_PROFILE = new DragonFlightAnimationProfile(
                PROFILE, BLEND_PROFILE,
                new DragonFlightAnimationProfile.Clips("animation.volitans.fly_glide",
                        // sin(t * 260) and sin(t * 300 + 20): phase-align individual strokes, not the long clips.
                        DragonFlightAnimationProfile.Clip.procedural("animation.volitans.flap", 360.0D / 260.0D * 20.0D, 90.0D / 260.0D * 20.0D),
                        DragonFlightAnimationProfile.Clip.procedural("animation.volitans.sprint_flap", 360.0D / 300.0D * 20.0D, 70.0D / 300.0D * 20.0D),
                        DragonFlightAnimationProfile.Clip.procedural("animation.volitans.fly_idle", 360.0D / 280.0D * 20.0D, 90.0D / 280.0D * 20.0D),
                        "volitans_flap"),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, 1.65D),
                DIVE_POSE_PRIORITY_THRESHOLD, BLEND_ENTRY_TICKS, MIN_AUDIBLE_WINGBEAT_WEIGHT);

        private FlightAnimation() {
        }
    }

    private VolitansStatProfile() {
    }

    public static final class Vision {
        public static final double RANGE = 64.0D;
        public static final double NEAR_DISTANCE = 12.0D;
        public static final double NEAR_HORIZONTAL = 110.0D;
        public static final double FAR_HORIZONTAL = 50.0D;
        public static final double NEAR_VERTICAL = 85.0D;
        public static final double FAR_VERTICAL = 55.0D;

        public static final DragonVisionProfile PROFILE = new DragonVisionProfile(
                RANGE, NEAR_DISTANCE, NEAR_HORIZONTAL, FAR_HORIZONTAL, NEAR_VERTICAL, FAR_VERTICAL);

        private Vision() {
        }
    }

    public static final class WaterSurfaceCombat {
        public static final boolean AQUATIC = true;
        public static final boolean FAVORS_RANGED = true;
        public static final double ATTACK_RADIUS = 24.0D;
        public static final double ATTACK_HEIGHT = 10.0D;
        public static final double BITE_RANGE = 6.0D;
        public static final double PASS_LENGTH = 18.0D;
        public static final int BITE_INTERVAL_TICKS = 200;
        public static final DragonWaterCombatProfile PROFILE = new DragonWaterCombatProfile(
                AQUATIC, FAVORS_RANGED, ATTACK_RADIUS, ATTACK_HEIGHT, BITE_RANGE, PASS_LENGTH, BITE_INTERVAL_TICKS);

        private WaterSurfaceCombat() {
        }
    }

    public static final class Config {
        public static final double RIDER_SWIM_SPEED = 1.42D;
        public static final double MAX_HEALTH = 160.0D;
        public static final double ARMOR = 6.0D;
        public static final double FLYING_SPEED = 0.38D;
        public static final double BITE_DAMAGE = 12.0D;
        public static final double CLAW_DAMAGE = 11.0D;
        public static final double HORN_GORE_DAMAGE = 15.0D;
        public static final double ROAR_GROUND_DAMAGE = 10.0D;
        public static final double ROAR_AIR_WATER_DAMAGE = 7.0D;
        public static final double EARTHBREACH_DAMAGE = 30.0D;
        public static final double VENOM_GLOBULES_DAMAGE = 12.0D;
        public static final double TORRENT_DAMAGE = 1.8D;
        public static final double MIASMA_DAMAGE = 1.4D;
        public static final double TAMING_CHANCE_BASE = 20.0D;
        public static final double TAMING_CHANCE_HEARTY = 30.0D;
        public static final double TAMING_STUN_HEALTH = 60.0D;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 18000.0D;
        public static final double BREATH_ACTIVE_TICKS_MAX = 240.0D;
        public static final double BREATH_DRAIN_PER_TICK = 1.0D / (20.0D * 12.0D);
        public static final double BREATH_REGEN_PER_TICK = 0.0025D;
        public static final double MIASMA_POISON_DURATION_TICKS = 80.0D;
        public static final double MIASMA_POISON_LEVEL = 1.0D;
        public static final double VENOM_GLOBULES_POISON_DURATION_TICKS = 120.0D;
        public static final double VENOM_GLOBULES_POISON_LEVEL = 1.0D;
        public static final double ROAR_GROUND_POISON_DURATION_TICKS = 1200.0D;
        public static final double ROAR_GROUND_POISON_LEVEL = 3.0D;
        public static final double ROAR_AIR_WATER_POISON_DURATION_TICKS = 200.0D;
        public static final double ROAR_AIR_WATER_POISON_LEVEL = 2.0D;
        public static final boolean LEGACY_TAMING = false;
        public static final boolean AGGRESSIVE_WILD = true;

        private Config() {
        }
    }

    public static final class AirCombatBehaviour {
        public static final double MELEE_RANGE = 6.0D;
        public static final double POISON_MAX_RANGE = 32.0D;
        public static final double ROAR_MAX_RANGE = 12.0D;
        public static final double CHASE_HEIGHT_OFFSET = 2.0D;
        public static final double CHASE_SPEED = 2.3D;
        public static final double DIVE_CHASE_SPEED = 3.5D;
        public static final double DIVE_CHASE_MIN_HEIGHT_ADVANTAGE = 7.0D;
        public static final double DIVE_CHASE_MAX_HORIZONTAL_DISTANCE = 42.0D;
        public static final double POSITION_SPEED = 0.85D;

        public static final double BITE_APPROACH_DISTANCE = 3.5D;
        public static final int MELEE_CADENCE_TICKS = 30;

        private AirCombatBehaviour() {
        }
    }

    public static final class Landing {
        public static final boolean ALLOW_WATER_TOUCHDOWN = true;
        public static final double APPROACH_SPEED = 2.65D;

        private Landing() {
        }
    }

    public static final class TravelFlight {
        public static final double MINIMUM_TRIP = 24.0D;
        public static final double GLIDE_RATIO = 3.0D;
        public static final DragonTravelFlight SETTINGS = new DragonTravelFlight(
                FlightAnimation.ANIMATION_PROFILE.speeds().aiCruise(), Landing.APPROACH_SPEED, MINIMUM_TRIP, GLIDE_RATIO);

        private TravelFlight() {
        }
    }

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = (float) Config.BITE_DAMAGE;
        public static final double RANGE = 4.5;

        public static final int SOUND_TICKS = 30;
        public static final double HITBOX_FORWARD_OFFSET = 2.0;
        public static final int DEBUG_COLOR = 0x33D1FF;
        public static final int DEBUG_TICKS = 20;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 7;
        public static final int COOLDOWN_TICKS = 10;

        public static final double LIFT_FORCE = 0.1;
        public static final double PUSH_STRENGTH = 0.30;

        public static final double HITBOX_HORIZONTAL_INFLATE = RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = RANGE;

        private BiteAbility() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 12, 18, 34, 76, 5, 16);
        public static final double OWNER_WATER_EXIT_START_DISTANCE = 20.0D;
        public static final double OWNER_WATER_EXIT_STOP_DISTANCE = 12.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.28D;
        public static final float SWIM_FOLLOW_TURN_DEGREES = 8.0F;
        public static final double SWIM_FOLLOW_SPEED = 0.24D;
        public static final float SWIM_WANDER_TURN_DEGREES = 6.0F;
        public static final double SWIM_WANDER_SPEED = 0.20D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;
        public static final double WATER_CHASE_BREATH_SPEED = 0.16D;
        public static final double WATER_CHASE_SPEED = 0.28D;

        private Brain() {
        }
    }

    public static final class TorrentMiasmaAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final float MAX_AIM_YAW_DEGREES = 70.0F;
        public static final float MAX_AIM_PITCH_DEGREES = 90.0F;
        public static final float AI_AIR_AIM_TURN_DEGREES = 8.0F;
        public static final double AI_AIR_FIRING_DISTANCE = 18.0D;
        public static final float AI_AIR_BODY_TURN_DEGREES = 8.0F;

        public static final int STARTUP_TICKS = 17;
        public static final int BREATH_START_SOUND_TICKS = 20;
        public static final int BREATH_END_SOUND_TICKS = 50;
        public static final float BREATH_VOLUME = 2.0F;

        public static final double STREAM_SPEED = 1.6D;
        public static final double STREAM_DRAG = 0.997D;
        public static final int STREAM_LIFETIME_TICKS = 28;
        public static final double STREAM_SPREAD = 0.20D;
        public static final double STREAM_RANGE = STREAM_SPEED * (1.0D - Math.pow(STREAM_DRAG, STREAM_LIFETIME_TICKS - 1)) / (1.0D - STREAM_DRAG);
        public static final int DAMAGE_INTERVAL_TICKS = 2;
        public static final double START_HALF_WIDTH = 0.8D;
        public static final float WATER_DAMAGE = (float) Config.TORRENT_DAMAGE;
        public static final float POISON_DAMAGE = (float) Config.MIASMA_DAMAGE;
        public static final float WATER_PUSH = 0.14F;
        public static final double WATER_LIFT = 0.04D;
        public static final int POISON_TICKS = (int) Config.MIASMA_POISON_DURATION_TICKS;
        public static final int POISON_LEVEL = (int) Config.MIASMA_POISON_LEVEL;

        public static final float AIM_TURN_DEGREES = 8.0F;
        public static final double AIM_LEAD_TICKS = 1.0D;

        private TorrentMiasmaAbility() {
        }
    }

    public static final class BreathPose {
        public static final int BLEND_IN_TICKS = 6;
        public static final int BLEND_OUT_TICKS = 8;
        public static final float AIM_RESPONSE = 0.45F;
        public static final float MAX_CORRECTION_DEGREES = 135.0F;
        // The short neck needs more bend at the base to avoid folding
        // Leaving this here in case I forgor
        public static final float NECK_1_WEIGHT = 0.45F;
        public static final float NECK_2_WEIGHT = 0.20F;
        public static final float HEAD_WEIGHT = 0.50F;
        public static final DragonBreathPose.Profile PROFILE = new DragonBreathPose.Profile(
                BLEND_IN_TICKS, BLEND_OUT_TICKS, AIM_RESPONSE, MAX_CORRECTION_DEGREES, List.of(
                new DragonBreathPose.Joint("neck1Controller", NECK_1_WEIGHT),
                new DragonBreathPose.Joint("neck2Controller", NECK_2_WEIGHT),
                new DragonBreathPose.Joint("headController", HEAD_WEIGHT)));

        private BreathPose() {
        }
    }

    public static final class EarthbreachAbility {
        public static final double BURROW_MOVEMENT_PARTICLE_SPEED_SQR = 0.015D;
        public static final int COOLDOWN_TICKS = 50;
        public static final float EXIT_DAMAGE = (float) Config.EARTHBREACH_DAMAGE;
        public static final double EXIT_RADIUS = 12.0D;
        public static final double EXIT_DUST_COLUMN_SPEED = 0.32D;
        public static final double EXIT_LATE_DUST_RADIUS = 4.2D;
        public static final double EXIT_LATE_DUST_SPEED = 0.18D;
        public static final double EXIT_FALLING_BLOCK_RADIUS = 3.8D;
        public static final double EXIT_FALLING_BLOCK_SPEED_MIN = 0.32D;
        public static final double EXIT_FALLING_BLOCK_SPEED_MAX = 0.62D;
        public static final double EXIT_FALLING_BLOCK_UP_SPEED_MIN = 0.32D;
        public static final double EXIT_FALLING_BLOCK_UP_SPEED_MAX = 0.58D;

        public static final int STARTUP_TICKS = 14;
        public static final int ACTIVE_TICKS_MAX = 20 * 15;
        public static final int ANIMATION_TRANSITION_TICKS = 1;
        public static final double EXIT_ANIMATION_SECONDS = 2.9167D;
        public static final int EXIT_TICKS = (int) Math.ceil(EXIT_ANIMATION_SECONDS * 20.0D) + ANIMATION_TRANSITION_TICKS;
        public static final int EXIT_INVULNERABILITY_TICKS = 52;
        public static final int EXIT_BURST_DELAY_TICKS = 28;
        public static final int EXIT_LATE_DUST_DELAY_TICKS = 50;
        public static final int ENTER_BURROW_MOUND_DELAY_TICKS = 13;
        public static final int EXIT_BURROW_MOUND_DELAY_TICKS = 26;
        public static final int ENTER_BURROW_SOUND_TICKS = 60;
        public static final int EXIT_BURROW_SOUND_TICKS = 100;
        public static final int GROUND_CHUNK_INTERVAL_TICKS = 6;
        public static final double GROUND_CHUNK_MIN_DISTANCE_SQR = 2.25D;
        public static final double EXIT_UPWARD_KNOCK = 1.0D;
        public static final double EXIT_DUST_COLUMN_HEIGHT = 6.0D;
        public static final int EXIT_DUST_COLUMN_STEPS = 10;
        public static final int EXIT_DUST_COLUMN_PARTICLES_PER_STEP = 5;
        public static final int EXIT_LATE_DUST_COUNT = 42;
        public static final int EXIT_BLOCK_PARTICLE_COUNT = 120;
        public static final int EXIT_BLOCK_TRAIL_PARTICLE_COUNT = 96;
        public static final int EXIT_FALLING_BLOCK_COUNT = 16;
        public static final int EXIT_FALLING_BLOCK_LIFETIME = 48;

        public static final double RIDER_SPEED = 0.40D;
        public static final float MOVE_SHAKE_INTENSITY = 0.12F;
        public static final int EXIT_TAKEOFF_BLOCK_BUFFER_TICKS = 8;

        private EarthbreachAbility() {
        }
    }

    public static final class ClawAbility {
        public static final float BASE_DAMAGE = (float) Config.CLAW_DAMAGE;
        public static final double RANGE = 3.5;

        public static final double HITBOX_FORWARD_OFFSET = 2.0;
        public static final int DEBUG_COLOR = 0x66FFAA;
        public static final int DEBUG_TICKS = 20;
        public static final int CLAW_SOUND_TICKS = 26;

        public static final int STARTUP_TICKS = 3;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 5;
        public static final int COOLDOWN_TICKS = 8;

        public static final double HITBOX_HORIZONTAL_INFLATE = RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = RANGE;

        private ClawAbility() {
        }
    }

    public static final class Entity {
        public static final int ACTION_TRANSITION_TICKS = 4;
        public static final double BABY_MAX_HEALTH = 60.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final double GROUND_WALK_SPEED = 0.11D;
        public static final double GROUND_RUN_SPEED = 0.28D;
        public static final double RIDER_SWIM_SPEED = 1.42D;
        public static final int EAT_SOUND_DURATION_TICKS = 34;
        public static final int RIDER_BACK_DASH_COOLDOWN_TICKS = 30;
        public static final int RIDER_DASH_SOUND_TICKS = 60;
        public static final int FLEX_COOLDOWN_TICKS = 65;
        public static final int FLEX_SOUND_TICKS = 97;
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, RoarAbility.ROAR_EFFECT_DURATION_TICKS, 20);
        public static final int RIDER_BACK_DASH_LOCK_TICKS = (int) Math.ceil(1.0417D * 20.0D);
        public static final int RIDER_BACK_DASH_DURATION_TICKS = 8;
        public static final double RIDER_BACK_DASH_DISTANCE_BLOCKS = 12.0D;
        public static final double RIDER_BACK_DASH_HORIZONTAL_DRAG = 0.90D;
        public static final double RIDER_BACK_DASH_VERTICAL_DRAG = 0.95D;
        public static final int RIDER_BACK_DASH_RECOVERY_TICKS = 5;
        public static final double RIDER_BACK_DASH_RECOVERY_DRAG = 0.82D;
        public static final float REACTIVE_HIT_EVADE_CHANCE = 0.35F;
        public static final int RIDER_FORWARD_DASH_LOCK_TICKS = (int) Math.ceil(1.3333D * 20.0D);
        public static final int RIDER_FORWARD_DASH_DURATION_TICKS = 25;
        public static final double RIDER_FORWARD_DASH_DISTANCE_BLOCKS = 26.0D;
        public static final double RIDER_FORWARD_DASH_HORIZONTAL_DRAG = 0.90D;
        public static final int RIDER_SIDE_DODGE_LOCK_TICKS = (int) Math.ceil(1.25D * 20.0D);
        public static final int RIDER_SIDE_DODGE_DURATION_TICKS = 7;
        public static final double RIDER_SIDE_DODGE_VERTICAL_DRAG = 0.95D;
        public static final double RIDER_SIDE_DODGE_RECOVERY_DRAG = 0.82D;
        public static final int RIDER_NUDGE_FORWARD_DASH = 1;
        public static final int RIDER_NUDGE_BACK_DASH = 2;
        public static final int SPINE_DROP_COOLDOWN_TICKS = 30;
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 16.0D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 64.0D;
        public static final double FALLBACK_TAMING_STUN_HEALTH = 60.0D;

        public static final float BABY_HITBOX_SCALE = 0.55F;
        public static final int SLEEP_AFTER_SPAWN_GRACE_TICKS = 600;
        public static final int SCENT_ASSESSMENT_TICKS = 90;
        public static final int WATER_SURFACE_SLEEP_SCAN_BLOCKS = 16;
        public static final double MIN_UNDERWATER_SLEEP_SURFACE_CLEARANCE = 10D;
        public static final double TAKEOFF_ANIMATION_SECONDS = 1.1667D;
        public static final int TAKEOFF_ANIMATION_TICKS = (int) Math.ceil(TAKEOFF_ANIMATION_SECONDS * 20.0D);
        public static final int SLEEP_EXIT_SUPPRESSION_TICKS = 20;
        public static final int SLEEP_WAKE_SUPPRESSION_TICKS = 20;
        public static final int LANDED_CONTROL_LOCK_TICKS = 20;
        public static final int LANDED_RECOVERY_TICKS = 23;
        public static final int MIN_AMBIENT_DELAY = 220;
        public static final int MAX_AMBIENT_DELAY = 420;
        public static final int RIDER_DODGE_SOUND_TICKS = 60;
        public static final int FLEX_CONTROL_LOCK_TICKS = 65;
        public static final double RIDER_SIDE_DODGE_DISTANCE_BLOCKS = 7.0D;
        public static final int RIDER_SIDE_DODGE_RECOVERY_TICKS = 5;
        public static final double MOVE_CLIMB_BODY_SHARE = 10.0D;
        public static final int RIDER_NUDGE_NONE = 0;
        public static final int RIDER_NUDGE_SIDE_DODGE = 3;
        public static final float BREATH_DEPLETED_THRESHOLD = 0.01F;
        public static final float BREATH_REARM_THRESHOLD = 0.20F;
        public static final double LANDING_BLEND_ALTITUDE = RideableFlyingDragon.LANDING_BLEND_ALTITUDE;

        private Entity() {
        }
    }

    public static final class FindSleepDepthBehaviour {
        public static final int HORIZONTAL_RADIUS = 14;
        public static final int COOLDOWN_TICKS = 80;

        public static final int TARGET_ATTEMPTS = 24;
        public static final int DOWN_SCAN_BLOCKS = 24;
        public static final double ARRIVAL_DISTANCE_SQR = 9.0D;
        public static final int FLOOR_CLEARANCE_BLOCKS = 2;

        private FindSleepDepthBehaviour() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double BITE_RANGE = 4.1D;
        public static final double CHASE_STOP_RANGE = 3.5D;
        public static final double CLAW_RANGE = 5.1D;
        public static final double GORE_RANGE = 6.2D;
        public static final double POISON_BALL_MIN_RANGE = 8.0D;
        public static final double POISON_BALL_MAX_RANGE = 24.0D;
        public static final double ROAR_OPEN_RANGE = 14.0D;
        public static final double BURROW_MIN_RANGE = 8.0D;
        public static final double BURROW_MAX_RANGE = 40.0D;
        public static final double BURROW_CHASE_SPEED = 0.6045D;
        public static final double DASH_MIN_RANGE = 8.0D;
        public static final double DASH_MAX_RANGE = 26.0D;
        public static final float DASH_CHANCE = 0.14F;
        public static final float RETREATING_DASH_CHANCE = 0.20F;
        public static final double DASH_MAX_HEIGHT_DIFFERENCE = 3.0D;
        public static final int DASH_COOLDOWN_TICKS = 50;
        public static final int INITIAL_CHASE_COMMIT_TICKS = 32;
        public static final int RETREAT_CHASE_COMMIT_TICKS = 36;
        public static final int POST_ABILITY_CHASE_COMMIT_TICKS = 18;
        public static final int FAILED_PRESSURE_CHASE_COMMIT_TICKS = 12;
        public static final double TARGET_STABLE_SPEED = 0.12D;
        public static final double RETREATING_SPEED = 0.07D;

        public static final int MELEE_CADENCE_TICKS = 30;
        public static final int PRESSURE_STABLE_TICKS = 12;
        public static final int PRESSURE_DECISION_INTERVAL_TICKS = 8;
        public static final int ROAR_OPENER_WINDOW_TICKS = 100;
        public static final int BURROW_ROUTE_STALL_TICKS = 24;
        public static final double STABLE_GAP_DELTA = 0.06D;
        public static final int BURROW_LOST_SIGHT_TICKS = 80;

        private GroundCombatBehaviour() {
        }
    }

    public static final class HornGoreAbility {
        public static final float BASE_DAMAGE = (float) Config.HORN_GORE_DAMAGE;
        public static final double RANGE = 4.5;

        public static final int HORN_GORE_SOUND_TICKS = 30;
        public static final double HITBOX_FORWARD_OFFSET = 2.0;
        public static final int DEBUG_COLOR = 0xFFCC33;
        public static final int DEBUG_TICKS = 20;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 8;
        public static final int COOLDOWN_TICKS = 12;

        public static final float KNOCKBACK_STRENGTH = 1.4f;

        public static final double HITBOX_HORIZONTAL_INFLATE = RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = RANGE;

        private HornGoreAbility() {
        }
    }

    public static final class InteractionHandler {
        public static final double FALLBACK_TAMING_CHANCE_HEARTY = 3.0D;
        public static final double FALLBACK_TAMING_CHANCE_BASE = 5.0D;

        private InteractionHandler() {
        }
    }

    public static final class VenomGlobulesAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final double PROJECTILE_SPEED = 3.5D;
        public static final double IMPACT_RADIUS = 5.0D;
        public static final float IMPACT_DAMAGE = (float) Config.VENOM_GLOBULES_DAMAGE;
        public static final int POISON_DURATION_TICKS = 120;

        public static final int READY_TICKS = 13;
        public static final int SHOOT_RELEASE_TICKS = 8;
        public static final int RELEASE_TAKEOFF_BLOCK_TICKS = 16;
        public static final int READY_SOUND_TICKS = 25;
        public static final int SHOOT_SOUND_TICKS = 52;
        public static final int PROJECTILE_LIFETIME_TICKS = 200;
        public static final float PROJECTILE_SCALE = 2.2F;
        public static final int POISON_AMPLIFIER = 0;
        public static final double TARGET_LEAD_FACTOR = 0.6D;

        private VenomGlobulesAbility() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", "passengerSeat0", new Vec3(0.0D, 47.0D, -46.0D),
                new Vec3(0.0D, -0.5375D, 0.725D))
                .withBoneLocator(0.0D, -3.0D, 0.0D));

        public static final double SWIM_SPRINT_MULTIPLIER = 1.6D;
        public static final double BASE_FLIGHT_SPEED_MULT = 4.0;
        public static final double SPRINT_FLIGHT_SPEED_MULT = 5.0;
        public static final double ASCEND_THRUST = 0.45D;
        public static final double DESCEND_THRUST = 0.85D;
        public static final double TERMINAL_VELOCITY = 1.5D;
        public static final double FLIGHT_ACCELERATION = 0.35D;
        public static final double DIVE_SPEED_MULTIPLIER = 2.75D;
        public static final double DIVE_ACCELERATION = 0.30D;
        public static final double SWIM_ASCEND_THRUST = 0.18D;
        public static final double SWIM_DESCEND_THRUST = 0.20D;
        public static final double SWIM_VERTICAL_LIMIT = 0.55D;
        public static final double SWIM_PITCH_VERTICAL_SCALE = 0.65D;

        private RiderController() {
        }
    }

    public static final class RoarAbility {
        public static final int SOUND_DURATION_TICKS = 100;
        public static final int ROAR_EFFECT_DURATION_TICKS = 37;
        public static final float GROUNDED_ROAR_DAMAGE = (float) Config.ROAR_GROUND_DAMAGE;
        public static final float AIR_WATER_ROAR_DAMAGE = (float) Config.ROAR_AIR_WATER_DAMAGE;
        public static final int GROUNDED_POISON_DURATION_TICKS = 1200;
        public static final int AIR_WATER_POISON_DURATION_TICKS = 200;
        public static final double GROUNDED_HIT_RADIUS = 20.0D;
        public static final double AIR_WATER_HIT_RADIUS = 12.0D;

        public static final int STARTUP_TICKS = 8;
        public static final int ACTIVE_TICKS = 46;
        public static final int RECOVERY_TICKS = 10;
        public static final int ROAR_ANIM_TOTAL_TICKS = STARTUP_TICKS + ACTIVE_TICKS + RECOVERY_TICKS;
        public static final int AIR_WATER_ROAR_TICKS = 33;
        public static final int AIR_WATER_ROAR_SOUND_TICKS = 60;
        public static final int GROUNDED_ROAR_TAKEOFF_BLOCK_BUFFER_TICKS = 10;
        public static final int AIR_WATER_ARROW_START_DELAY_TICKS = 5;
        public static final int ROAR_EFFECT_START_TICK = 23;
        private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(3.5F, 0.62F, 20.0F);
        public static final RoarVfxProfile GROUND_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, ROAR_EFFECT_START_TICK,
                ROAR_EFFECT_START_TICK + ROAR_EFFECT_DURATION_TICKS, ROAR_RING);
        public static final RoarVfxProfile AIR_WATER_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, AIR_WATER_ARROW_START_DELAY_TICKS, AIR_WATER_ROAR_TICKS, ROAR_RING);
        public static final int ROAR_ARROW_PULSE_INTERVAL_TICKS = 6;
        public static final float ROAR_SHAKE_INTENSITY = 0.85F;
        public static final int GROUNDED_POISON_LEVEL = 3;
        public static final int AIR_WATER_POISON_LEVEL = 2;
        public static final int GROUNDED_STUN_TICKS = 40;
        public static final int AIR_WATER_STUN_TICKS = 20;

        public static final int COOLDOWN_TICKS = 30;

        private RoarAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class VenomfallAbility {
        public static final int COOLDOWN_TICKS = 40;
        public static final double SLAM_INITIAL_SPEED = -2.5D;
        public static final float BASE_DAMAGE = 24.0F;
        public static final double IMPACT_RADIUS = 20.0D;
        public static final int POISON_DURATION_TICKS = 20 * 30;

        public static final int ANIMATION_TRANSITION_TICKS = 1;
        public static final int SLAMMING_ANIM_TICKS = 25;
        public static final double SLAMMED_ANIMATION_SECONDS = 1.2083D;
        public static final int RECOVERY_TICKS = (int) Math.ceil(SLAMMED_ANIMATION_SECONDS * 20.0D);
        public static final int POST_IMPACT_TAKEOFF_BLOCK_TICKS = 8;
        public static final double SLAM_EXTRA_PULL_PER_TICK = 0.15D;
        public static final double HORIZONTAL_DAMPING = 0.78D;
        public static final float IMPACT_SCREEN_SHAKE = 1.2F;
        public static final int IMPACT_SHAKE_TICKS = 12;
        public static final int POISON_AMPLIFIER = 1;
        public static final int STUN_TICKS = 40;
        public static final int SLAMMING_SOUND_TICKS = 90;
        public static final int IMPACT_ARROW_WAVES = 3;

        public static final double PUSH_STRENGTH = 1.0D;
        public static final double LIFT_FORCE = 0.45D;

        private VenomfallAbility() {
        }
    }

    public static final class UnderwaterBreedBehaviour {
        public static final int NEST_SEARCH_RADIUS = 8;
        public static final double COURTSHIP_SWIM_SPEED_SCALE = 0.20D;

        public static final int NEST_SEARCH_DEPTH = 12;

        private UnderwaterBreedBehaviour() {
        }
    }

    public static final class WaterCombatBehaviour {
        public static final int ROAR_COOLDOWN_TICKS = 200;
        public static final double BITE_RANGE = 4.1D;
        public static final double CLAW_RANGE = 5.1D;
        public static final double GORE_RANGE = 6.2D;
        public static final double ROAR_MIN_RANGE = 4.5D;
        public static final double ROAR_MAX_RANGE = 12.0D;

        public static final int MELEE_CADENCE_TICKS = 30;

        private WaterCombatBehaviour() {
        }
    }

    public static final class BurrowMoundEffect {
        public static final int LIFETIME_TICKS = 38;
        public static final int FADE_TICKS = 12;

        private BurrowMoundEffect() {
        }
    }

    public static final class GroundChunkEffect {
        public static final int HOLD_TICKS = 18;
        public static final int DESPAWN_TICKS = 9;

        private GroundChunkEffect() {
        }
    }

    public static final class SpineEffect {
        public static final int LIFETIME_TICKS = 40;

        private SpineEffect() {
        }
    }

    public static final class PoisonOrbEffect {
        public static final double COLLISION_INFLATE = 1.0D;
        public static final float HITBOX_WIDTH = 0.98F;
        public static final float HITBOX_HEIGHT = 0.98F;
        public static final double KNOCKBACK_PER_SCALE = 0.18D;
        public static final double LIFT_FORCE = 0.05D;

        private PoisonOrbEffect() {
        }
    }

    public static final class DashAbility {
        public static final float BACK_SPIKE_DAMAGE = 5.0F;
        public static final int BACK_SPIKE_POISON_DURATION_TICKS = 100;
        public static final int BACK_SPIKE_POISON_AMPLIFIER = 0;
        public static final int FORWARD_HIT_TICK = 14;
        public static final float FORWARD_DAMAGE = 16.0F;
        public static final double FORWARD_DAMAGE_RADIUS = 8.0D;

        public static final double FORWARD_HITBOX_WIDTH_FACTOR = 0.75D;
        public static final int BACK_SPIKE_COUNT = 3;
        public static final float BACK_SPIKE_SPEED = 2.9F;
        public static final float BACK_SPIKE_INACCURACY = 0.10F;
        public static final int BACK_SPIKE_DELAY_TICKS = 8;
        public static final double BACK_SPIKE_HEIGHT_FACTOR = 0.75D;
        public static final double BACK_SPIKE_AIM_RANGE = 64.0D;
        public static final double BACK_SPIKE_SPREAD = 0.24D;

        private DashAbility() {
        }
    }

    public static final class BreathCombat {
        public static final double FIRING_RANGE = TorrentMiasmaAbility.STREAM_RANGE * 0.9D;
        public static final double START_GAP = 7.0D;
        public static final double STOP_GAP = 4.5D;
        public static final float MIN_START_ENERGY = 0.30F;
        public static final float RESUME_ENERGY = 0.60F;
        public static final int DECISION_INTERVAL_TICKS = 8;
        public static final int MIXED_DECISION_INTERVAL_TICKS = 24;
        public static final float MIXED_BREATH_CHANCE = 0.35F;
        public static final int START_CADENCE_TICKS = 16;
        public static final int MAJOR_COOLDOWN_TICKS = 20;
        public static final int POISON_REFRESH_TICKS = 40;
        public static final int MAX_WATER_BURSTS = 2;
        public static final float POISON_CHANCE_AFTER_WATER = 0.75F;
        public static final float INITIAL_POISON_CHANCE = 0.5F;
        public static final int BURST_MIN_TICKS = 40;
        public static final int BURST_RANDOM_TICKS = 41;
        public static final int MIXED_BURST_MIN_TICKS = 20;
        public static final int MIXED_BURST_RANDOM_TICKS = 21;
        public static final int ALIGNMENT_GRACE_TICKS = 20;
        public static final int OBSTRUCTION_GRACE_TICKS = 12;
        public static final double EXTENSION_MIN_GAP = 10.0D;
        public static final float EXTENSION_MIN_ENERGY = RESUME_ENERGY;
        public static final double EXTENSION_MAX_TARGET_SPEED_SQR = 0.04D;
        public static final float EXTENSION_CHANCE = 0.4F;
        public static final int EXTENSION_TICKS = 20;
        public static final int MIN_COMPLETED_FIRING_TICKS = 10;
        public static final int RECOVERY_MIN_TICKS = 40;
        public static final int RECOVERY_RANDOM_TICKS = 21;
        public static final int RECOVERY_CADENCE_TICKS = 12;
        public static final int RECOVERY_PASS_TICKS = 24;
        public static final double AIR_PASS_SIDE_OFFSET = 4.0D;
        public static final double ACTIVE_PASS_FORWARD_OFFSET = 14.0D;
        public static final double ACTIVE_PASS_SIDE_OFFSET = 8.0D;
        public static final double RECOVERY_PASS_FORWARD_OFFSET = 18.0D;
        public static final double RECOVERY_PASS_SIDE_OFFSET = 6.0D;
        public static final int PREDICTION_TICKS = 3;
        public static final double MAX_PREDICTION_DISTANCE = 6.0D;
        public static final double APPROACH_LEAD_TICKS = 4.0D;
        public static final double MAX_APPROACH_LEAD_SQR = 36.0D;
        public static final double APPROACH_SIDE_OFFSET = 4.0D;
        public static final double APPROACH_GAP = 18.0D;
        public static final double MELEE_STOP_GAP = 3.5D;

        private BreathCombat() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double riderSwimSpeed = Config.RIDER_SWIM_SPEED;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double flyingSpeed = Config.FLYING_SPEED;
        double biteDamage = Config.BITE_DAMAGE;
        double clawDamage = Config.CLAW_DAMAGE;
        double hornGoreDamage = Config.HORN_GORE_DAMAGE;
        double roarGroundDamage = Config.ROAR_GROUND_DAMAGE;
        double roarAirWaterDamage = Config.ROAR_AIR_WATER_DAMAGE;
        double burrowDamage = Config.EARTHBREACH_DAMAGE;
        double poisonBallDamage = Config.VENOM_GLOBULES_DAMAGE;
        double waterBreathDamage = Config.TORRENT_DAMAGE;
        double poisonBreathDamage = Config.MIASMA_DAMAGE;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        double tamingStunHealth = Config.TAMING_STUN_HEALTH;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        double breathActiveTicksMax = Config.BREATH_ACTIVE_TICKS_MAX;
        double breathDrainPerTick = Config.BREATH_DRAIN_PER_TICK;
        double breathRegenPerTick = Config.BREATH_REGEN_PER_TICK;
        double poisonBreathPoisonDurationTicks = Config.MIASMA_POISON_DURATION_TICKS;
        double poisonBreathPoisonLevel = Config.MIASMA_POISON_LEVEL;
        double poisonBallPoisonDurationTicks = Config.VENOM_GLOBULES_POISON_DURATION_TICKS;
        double poisonBallPoisonLevel = Config.VENOM_GLOBULES_POISON_LEVEL;
        double roarGroundPoisonDurationTicks = Config.ROAR_GROUND_POISON_DURATION_TICKS;
        double roarGroundPoisonLevel = Config.ROAR_GROUND_POISON_LEVEL;
        double roarAirWaterPoisonDurationTicks = Config.ROAR_AIR_WATER_POISON_DURATION_TICKS;
        double roarAirWaterPoisonLevel = Config.ROAR_AIR_WATER_POISON_LEVEL;
        boolean legacyTaming = Config.LEGACY_TAMING;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "VOLITANS_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "VOLITANS_GROUND_RUN_SPEED");
                maxHealth = (double) configClass.getField("VOLITANS_MAX_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("VOLITANS_ARMOR").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ARMOR").get(null));
                flyingSpeed = (double) configClass.getField("VOLITANS_FLYING_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_FLYING_SPEED").get(null));
                riderSwimSpeed = (double) configClass.getField("VOLITANS_RIDER_SWIM_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_RIDER_SWIM_SPEED").get(null));
                biteDamage = (double) configClass.getField("VOLITANS_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_BITE_DAMAGE").get(null));
                clawDamage = (double) configClass.getField("VOLITANS_CLAW_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_CLAW_DAMAGE").get(null));
                hornGoreDamage = (double) configClass.getField("VOLITANS_HORN_GORE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_HORN_GORE_DAMAGE").get(null));
                roarGroundDamage = (double) configClass.getField("VOLITANS_ROAR_GROUND_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_GROUND_DAMAGE").get(null));
                roarAirWaterDamage = (double) configClass.getField("VOLITANS_ROAR_AIR_WATER_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_AIR_WATER_DAMAGE").get(null));
                burrowDamage = (double) configClass.getField("VOLITANS_EARTHBREACH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_EARTHBREACH_DAMAGE").get(null));
                poisonBallDamage = (double) configClass.getField("VOLITANS_VENOM_GLOBULES_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_VENOM_GLOBULES_DAMAGE").get(null));
                waterBreathDamage = (double) configClass.getField("VOLITANS_TORRENT_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_TORRENT_DAMAGE").get(null));
                poisonBreathDamage = (double) configClass.getField("VOLITANS_MIASMA_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_MIASMA_DAMAGE").get(null));
                tamingChanceBase = (double) configClass.getField("VOLITANS_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_TAMING_CHANCE_BASE").get(null));
                tamingChanceHearty = (double) configClass.getField("VOLITANS_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_TAMING_CHANCE_HEARTY").get(null));
                tamingStunHealth = (double) configClass.getField("VOLITANS_TAMING_STUN_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_TAMING_STUN_HEALTH").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("VOLITANS_EGG_HATCH_CHANCE_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_EGG_HATCH_CHANCE_NORMAL").get(null));
                breathActiveTicksMax = (double) configClass.getField("VOLITANS_BREATH_ACTIVE_TICKS_MAX").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_BREATH_ACTIVE_TICKS_MAX").get(null));
                breathDrainPerTick = (double) configClass.getField("VOLITANS_BREATH_DRAIN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_BREATH_DRAIN_PER_TICK").get(null));
                breathRegenPerTick = (double) configClass.getField("VOLITANS_BREATH_REGEN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_BREATH_REGEN_PER_TICK").get(null));
                poisonBreathPoisonDurationTicks = (double) configClass.getField("VOLITANS_MIASMA_POISON_DURATION_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_MIASMA_POISON_DURATION_TICKS").get(null));
                poisonBreathPoisonLevel = (double) configClass.getField("VOLITANS_MIASMA_POISON_LEVEL").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_MIASMA_POISON_LEVEL").get(null));
                poisonBallPoisonDurationTicks = (double) configClass.getField("VOLITANS_VENOM_GLOBULES_POISON_DURATION_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_VENOM_GLOBULES_POISON_DURATION_TICKS").get(null));
                poisonBallPoisonLevel = (double) configClass.getField("VOLITANS_VENOM_GLOBULES_POISON_LEVEL").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_VENOM_GLOBULES_POISON_LEVEL").get(null));
                roarGroundPoisonDurationTicks = (double) configClass.getField("VOLITANS_ROAR_GROUND_POISON_DURATION_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_GROUND_POISON_DURATION_TICKS").get(null));
                roarGroundPoisonLevel = (double) configClass.getField("VOLITANS_ROAR_GROUND_POISON_LEVEL").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_GROUND_POISON_LEVEL").get(null));
                roarAirWaterPoisonDurationTicks = (double) configClass.getField("VOLITANS_ROAR_AIR_WATER_POISON_DURATION_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_AIR_WATER_POISON_DURATION_TICKS").get(null));
                roarAirWaterPoisonLevel = (double) configClass.getField("VOLITANS_ROAR_AIR_WATER_POISON_LEVEL").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_ROAR_AIR_WATER_POISON_LEVEL").get(null));
                legacyTaming = (boolean) configClass.getField("VOLITANS_LEGACY_TAMING").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_LEGACY_TAMING").get(null));
                aggressiveWild = (boolean) configClass.getField("VOLITANS_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("VOLITANS_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        Map<String, DragonAbilityOverride> abilities = new HashMap<>();
        abilities.put("bite", DragonAbilityOverride.ofDamage(biteDamage));
        abilities.put("claw", DragonAbilityOverride.ofDamage(clawDamage));
        abilities.put("horn_gore", DragonAbilityOverride.ofDamage(hornGoreDamage));
        abilities.put("roar_ground", DragonAbilityOverride.ofDamage(roarGroundDamage));
        abilities.put("roar_air_water", DragonAbilityOverride.ofDamage(roarAirWaterDamage));
        abilities.put("earthbreach", DragonAbilityOverride.ofDamage(burrowDamage));
        abilities.put("venom_globules", DragonAbilityOverride.ofDamage(poisonBallDamage));
        abilities.put("torrent", DragonAbilityOverride.ofDamage(waterBreathDamage));
        abilities.put("miasma", DragonAbilityOverride.ofDamage(poisonBreathDamage));

        Map<String, Double> extras = new HashMap<>();
        extras.put("taming_chance_base", tamingChanceBase);
        extras.put("taming_chance_hearty", tamingChanceHearty);
        extras.put("taming_stun_health", tamingStunHealth);
        extras.put("egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal);
        extras.put("rider_swim_speed", riderSwimSpeed);
        extras.put("breath_active_ticks_max", breathActiveTicksMax);
        extras.put("breath_drain_per_tick", breathDrainPerTick);
        extras.put("breath_regen_per_tick", breathRegenPerTick);
        extras.put("miasma_poison_duration_ticks", poisonBreathPoisonDurationTicks);
        extras.put("miasma_poison_level", poisonBreathPoisonLevel);
        extras.put("venom_globules_poison_duration_ticks", poisonBallPoisonDurationTicks);
        extras.put("venom_globules_poison_level", poisonBallPoisonLevel);
        extras.put("roar_ground_poison_duration_ticks", roarGroundPoisonDurationTicks);
        extras.put("roar_ground_poison_level", roarGroundPoisonLevel);
        extras.put("roar_air_water_poison_duration_ticks", roarAirWaterPoisonDurationTicks);
        extras.put("roar_air_water_poison_level", roarAirWaterPoisonLevel);

        extras.put("ground_walk_speed", walkSpeed);
        extras.put("ground_run_speed", runSpeed);
        return new DragonAttributeConfig(
                maxHealth,
                armor,
                flyingSpeed,
                abilities,
                extras,
                Map.of(
                        "legacy_taming", legacyTaming,
                        "aggressive_wild", aggressiveWild
                )
        );
    }
}
