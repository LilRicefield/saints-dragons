package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.server.entity.component.DragonRoostProfile;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class IgnivorusStatProfile {
    private IgnivorusStatProfile() {
    }

    public static final class Vision {
        public static final double RANGE = 128.0D;
        public static final double NEAR_DISTANCE = 18.0D;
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
        public static final boolean AQUATIC = false;
        public static final boolean FAVORS_RANGED = true;
        public static final double ATTACK_RADIUS = 32.0D;
        public static final double ATTACK_HEIGHT = 14.0D;
        public static final double BITE_RANGE = 7.0D;
        public static final double PASS_LENGTH = 26.0D;
        public static final int BITE_INTERVAL_TICKS = 240;
        public static final DragonWaterCombatProfile PROFILE = new DragonWaterCombatProfile(
                AQUATIC, FAVORS_RANGED, ATTACK_RADIUS, ATTACK_HEIGHT, BITE_RANGE, PASS_LENGTH, BITE_INTERVAL_TICKS);

        private WaterSurfaceCombat() {
        }
    }

    public static final class Config {
        public static final double MAX_HEALTH = 450.0D;
        public static final double ARMOR = 4.0D;
        public static final double FLYING_SPEED = 0.35D;
        public static final double BITE_DAMAGE = 50.0D;
        public static final double BODY_SLAM_DAMAGE = 40.0D;
        public static final double LEAP_SLAM_DAMAGE = 50.0D;
        public static final double FIRE_BREATH_DAMAGE = 80.0D;
        public static final double FIREBALL_DAMAGE = 70.0D;
        public static final double MAGMA_PILLAR_DAMAGE = 18.0D;
        public static final double WING_SWIPE_DAMAGE = 15.0D;
        public static final double STOMP_DAMAGE = 18.0D;
        public static final double BULLDOZE_DAMAGE = 10.0D;
        public static final double ULTIMATE_DAMAGE = 200.0D;
        public static final double ULTIMATE_PENALTY_HEALTH = 50.0D;
        public static final double ULTIMATE_TRIGGER_HEALTH_FRACTION = 0.6D;
        public static final double TAMING_CHANCE_BASE = 14.2857D;
        public static final double TAMING_CHANCE_BEEF = 20.0D;
        public static final double TAMING_CHANCE_MUTTON = 14.2857D;
        public static final double TAMING_CHANCE_PORKCHOP = 14.2857D;
        public static final double TAMING_CHANCE_HEARTY = 25.0D;
        public static final boolean LEGACY_TAMING = false;
        public static final boolean DOVAHKIIN_IGNIVORUS = false;
        public static final double FIRE_BREATH_DRAIN_PER_TICK = 0.004166666666666667D;
        public static final double FIRE_BREATH_REGEN_PER_TICK = 0.0025D;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 36000.0D;
        public static final double TAMING_STUN_HEALTH = MAX_HEALTH * (1.0D / 3.0D);
        public static final boolean AGGRESSIVE_WILD = false;

        private Config() {
        }
    }

    public static final class ForgeDefaults {
        public static final double TAMING_STUN_HEALTH = 100.0;

        private ForgeDefaults() {
        }
    }

    public static final class FlightAnimation {
        public static final float CRUISE_EFFORT = 0.14F;
        public static final float SPRINT_EFFORT = 0.90F;
        public static final float GLIDE_ENTER = 0.18F;
        public static final float FLAP_ENTER = 0.22F;
        public static final float SPRINT_ENTER = 0.80F;
        public static final float SPRINT_EXIT = 0.68F;
        public static final float EFFORT_RESPONSE = 0.20F;
        public static final float DIVE_POSE_PRIORITY_THRESHOLD = 0.10F;
        public static final int MODE_SETTLE_TICKS = 15;
        public static final float FULL_FLAP_EFFORT = 0.50F;
        // Fixed glide interval, then a base flapping duration plus a random extension per burst
        public static final int CRUISE_GLIDE_TICKS = 100;
        public static final int CRUISE_FLAP_TICKS = 54;
        public static final int CRUISE_FLAP_EXTRA_TICKS = 40;
        public static final float POSE_BLEND_RESPONSE = 0.30F;
        public static final float IDLE_BLEND_RESPONSE = 0.11F;
        // Idle is one keyed stroke; the Molang wing formulas repeat every 360 / frequency seconds.
        public static final float IDLE_CYCLE_TICKS = 2.0833F * 20.0F;
        public static final float FLAP_CYCLE_TICKS = 360.0F / 150.0F * 20.0F;
        public static final float SPRINT_CYCLE_TICKS = 360.0F / 300.0F * 20.0F;
        public static final int BLEND_ENTRY_TICKS = 6;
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
                new DragonFlightAnimationProfile.Clips("animation.ignivorus.glide",
                        // sin(t * 150 + 50) and sin(t * 300): start both strokes at the upper wing position.
                        DragonFlightAnimationProfile.Clip.procedural("animation.ignivorus.flap", 360.0D / 150.0D * 20.0D, 40.0D / 150.0D * 20.0D),
                        DragonFlightAnimationProfile.Clip.procedural("animation.ignivorus.sprint_flap", 360.0D / 300.0D * 20.0D, 90.0D / 300.0D * 20.0D),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.ignivorus.fly_idle", 1.0833D / 2.0833D),
                        "ignivorus_flap"),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, AutonomousFlightBehaviour.CRUISE_SPEED),
                DIVE_POSE_PRIORITY_THRESHOLD, BLEND_ENTRY_TICKS, MIN_AUDIBLE_WINGBEAT_WEIGHT);

        private FlightAnimation() {
        }
    }

    public static final class AutonomousFlightBehaviour {
        public static final double CRUISE_SPEED = 2.25D;

        private AutonomousFlightBehaviour() {
        }
    }

    public static final class AirCombatBehaviour {
        public static final double CHASE_SPEED = 6.25D;
        public static final double DIVE_SPEED = 7.0D;
        public static final double APPROACH_SPEED = 2.4D;
        public static final double BREATH_PASS_SPEED = 2.8D;
        public static final double EGRESS_SPEED = 3.5D;

        private AirCombatBehaviour() {
        }
    }

    public static final class Landing {
        public static final double APPROACH_SPEED = 2.4D;

        private Landing() {
        }
    }

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = 50.0f;
        public static final float ARMOR_PENETRATION = 5.0f;
        public static final double RANGE = 6.0;
        public static final double AIR_RANGE_BONUS = 2.0;

        private BiteAbility() {
        }
    }

    public static final class BodySlamAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final float BASE_DAMAGE = 40.0f;

        private BodySlamAbility() {
        }
    }

    public static final class Brain {
        public static final int GROUND_WANDER_HORIZONTAL_RANGE = 48;
        public static final int GROUND_WANDER_VERTICAL_RANGE = 8;
        public static final double GROUND_WANDER_MIN_DISTANCE = 24.0D;
        public static final double CRUISE_MIN_RANGE = 48.0D;
        public static final double CRUISE_MAX_RANGE = 112.0D;
        public static final double ROOST_CRUISE_MIN_RANGE = 256.0D;
        public static final double ROOST_CRUISE_MAX_RANGE = 384.0D;
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double ROOST_RETURN_SWIM_SPEED = 0.25D;
        public static final float ROOST_RETURN_SWIM_TURN_DEGREES = 8.0F;
        public static final double WATER_CHASE_SPEED = 0.12D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class Roost {
        public static final double TERRITORY_RADIUS = 256.0D;
        public static final double SLEEP_RADIUS = 6.0D;
        public static final DragonRoostProfile PROFILE = new DragonRoostProfile(TERRITORY_RADIUS, SLEEP_RADIUS);

        private Roost() {
        }
    }

    public static final class Entity {
        public static final double BASE_FOLLOW_RANGE = 128.0D;
        public static final float FIRE_BREATH_ENERGY_REGEN = 0.0025f;
        public static final float BARREL_ROLL_INPUT_SPEED = 0.235f;
        public static final int RIDER_LANDING_BLEND_DURATION = 5;
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 2500.0D;
        public static final double GROUND_WALK_SPEED = 0.13D;
        public static final double GROUND_RUN_SPEED = 0.275D;
        public static final double RIDER_BULLDOZE_SPEED = 0.55D;
        public static final double BULLDOZE_TUNNEL_REACH = 2.5D;
        public static final double BULLDOZE_BODY_COLLISION_REACH = 8.0D;
        public static final double BULLDOZE_DAMAGE_FORWARD_REACH = 4.5D;
        public static final double BULLDOZE_DAMAGE_HALF_WIDTH = 7.0D;
        public static final double BULLDOZE_DAMAGE_HALF_HEIGHT = 2.5D;
        public static final double LEAP_ARC_FORWARD_DISTANCE = 42.0D;
        public static final double LEAP_ARC_HEIGHT = 15.0D;
        public static final int LEAP_ARC_ASCENT_TICKS = 20;
        public static final int LEAP_ARC_DESCENT_TICKS = 10;
        public static final float LEAP_SLAM_DAMAGE = 50.0F;
        public static final float DEFAULT_BULLDOZE_DAMAGE = 10.0F;
        public static final double LEAP_SLAM_RADIUS = 20.0D;
        public static final double LEAP_KNOCKBACK = 5.5D;
        public static final double LEAP_LIFT = 0.8D;
        public static final double LEAP_IMPACT_TRIGGER_HEIGHT = 7.0D;
        public static final int LEAP_GROUNDED_FAILSAFE_TICKS = 6;
        public static final int LEAP_COOLDOWN_TICKS = 140;
        public static final int LEAP_WINDUP_TICKS = 20;
        public static final int LEAP_STATE_NONE = 0;
        public static final int LEAP_STATE_TAKEOFF = 1;
        public static final int LEAP_IMPACT_RECOVERY_DURATION = 18;
        public static final int FLEX_COOLDOWN_TICKS = 200;
        public static final int FLEX_SOUND_TICKS = 189;
        public static final int FLEX2_SOUND_TICKS = 237;
        public static final int FLEX2_CONTROL_LOCK_TICKS = 168;
        public static final double BABY_MAX_HEALTH = 90.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final float TAMING_HEALTH_RATIO = 1.0F / 3.0F;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 2.0D;
        public static final double FALLBACK_BITE = 15.0D;
        public static final double FALLBACK_ULTIMATE_TRIGGER_HEALTH_FRACTION = 0.6D;

        private Entity() {
        }
    }

    public static final class FireballAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final double FIREBALL_SPEED = 5.0D;
        public static final double BASE_IMPACT_RADIUS = 8.0D;
        public static final float DEFAULT_IMPACT_DAMAGE = 70.0F;
        public static final float LEVEL_2_MULTIPLIER = 1.5F;
        public static final float LEVEL_3_MULTIPLIER = 2.0F;

        private FireballAbility() {
        }
    }

    public static final class FireBreathAbility {
        public static final int COOLDOWN_TICKS = 40;
        public static final int AI_POST_BREATH_COOLDOWN_MIN_TICKS = 400;
        public static final int AI_POST_BREATH_COOLDOWN_MAX_TICKS = 600;
        public static final int AI_AIR_TARGET_COOLDOWN_MIN_TICKS = 120;
        public static final int AI_AIR_TARGET_COOLDOWN_MAX_TICKS = 200;
        public static final int AI_ABORTED_START_COOLDOWN_TICKS = 40;
        public static final float MAX_AIM_YAW_DEGREES = 70.0F;
        public static final float MAX_AIM_PITCH_DEGREES = 90.0F;
        public static final float AI_AIR_AIM_TURN_DEGREES = 6.0F;
        public static final double AI_AIR_FIRING_DISTANCE = 30.0D;
        public static final float AI_AIR_BODY_TURN_DEGREES = 6.0F;

        private FireBreathAbility() {
        }
    }

    public static final class BreathPose {
        public static final int BLEND_IN_TICKS = 6;
        public static final int BLEND_OUT_TICKS = 8;
        public static final float AIM_RESPONSE = 0.45F;
        // Vertical shot can need more than 90 degrees from an upward-facing animation pose
        public static final float MAX_CORRECTION_DEGREES = 135.0F;
        // Relative shares of the total correction as we keep the base of the neck restrained
        public static final float NECK_1_WEIGHT = 0.25F;
        public static final float NECK_2_WEIGHT = 0.16F;
        public static final float NECK_3_WEIGHT = 0.22F;
        public static final float NECK_4_WEIGHT = 0.26F;
        public static final float HEAD_WEIGHT = 0.30F;

        public static final DragonBreathPose.Profile PROFILE = new DragonBreathPose.Profile(
                BLEND_IN_TICKS, BLEND_OUT_TICKS, AIM_RESPONSE, MAX_CORRECTION_DEGREES, List.of(
                new DragonBreathPose.Joint("neck1Controller", NECK_1_WEIGHT),
                new DragonBreathPose.Joint("neck2Controller", NECK_2_WEIGHT),
                new DragonBreathPose.Joint("neck3Controller", NECK_3_WEIGHT),
                new DragonBreathPose.Joint("neck4Controller", NECK_4_WEIGHT),
                new DragonBreathPose.Joint("headController", HEAD_WEIGHT)));

        private BreathPose() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double MELEE_ENGAGE_RANGE = 6.0D;
        public static final int FIREBALL_DECISION_COOLDOWN_TICKS = 140;
        public static final int FIREBALL_POST_COOLDOWN_TICKS = 200;
        public static final double AI_PHASE2_LEAP_TRIGGER_GAP = 24.0;
        public static final double AI_PHASE2_LEAP_MAX_GAP = 56.0;
        public static final int AI_PHASE2_LEAP_POST_COOLDOWN = 30;

        private GroundCombatBehaviour() {
        }
    }

    public static final class InteractionHandler {
        public static final double FALLBACK_TAMING_CHANCE_HEARTY = 25.0D;
        public static final double FALLBACK_TAMING_CHANCE_BEEF = 20.0D;
        public static final double FALLBACK_TAMING_CHANCE_MUTTON = 14.2857D;
        public static final double FALLBACK_TAMING_CHANCE_PORKCHOP = 14.2857D;
        public static final double FALLBACK_TAMING_CHANCE_BASE = 14.2857D;

        private InteractionHandler() {
        }
    }

    public static final class RiderController {
        public static final double BASE_FLIGHT_SPEED_MULT = 3.95;
        public static final double SPRINT_FLIGHT_SPEED_MULT = 4.75;
        public static final double DRAG_NO_INPUT = 0.5;
        public static final double ASCEND_THRUST = 0.45D;
        public static final double DESCEND_THRUST = 1.0D;
        public static final double TERMINAL_VELOCITY = 1.5D;
        public static final double FLIGHT_ACCELERATION = 0.35D;
        public static final double DIVE_SPEED_MULTIPLIER = 2.0D;
        public static final double DIVE_ACCELERATION = 0.30D;

        private RiderController() {
        }
    }

    public static final class RoarAbility {
        public static final float BASE_DAMAGE = 18.0f;
        public static final float DAMAGE_PER_WAVE = 4.0f;
        public static final double BASE_KNOCKBACK = 0.9D;
        public static final double KNOCKBACK_PER_WAVE = 0.2D;

        private RoarAbility() {
        }
    }

    public static final class StompAbility {
        public static final float DEFAULT_DAMAGE = 18.0f;
        public static final double AOE_RADIUS = 18.0;

        private StompAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class UltimateAbility {
        public static final int COOLDOWN_TICKS_RIDER = 0;
        public static final int COOLDOWN_TICKS_AI = 6000;
        public static final float EXPLOSION_DAMAGE = 200.0F;
        public static final float PENALTY_HEALTH = 50.0F;

        private UltimateAbility() {
        }
    }

    public static final class WingSwipeAbility {
        public static final int HIT_TICK = 24;
        public static final int ACTIVE_TICKS = 2;
        public static final int DURATION_TICKS = 34;
        public static final float DEFAULT_DAMAGE = 15.0f;
        public static final double AOE_RADIUS = 22.0;
        public static final double KNOCKBACK_STRENGTH = 4.0;

        private WingSwipeAbility() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double flyingSpeed = Config.FLYING_SPEED;
        double biteDamage = Config.BITE_DAMAGE;
        double bodySlamDamage = Config.BODY_SLAM_DAMAGE;
        double leapSlamDamage = Config.LEAP_SLAM_DAMAGE;
        double fireBreathDamage = Config.FIRE_BREATH_DAMAGE;
        double fireballDamage = Config.FIREBALL_DAMAGE;
        double magmaPillarDamage = Config.MAGMA_PILLAR_DAMAGE;
        double wingSwipeDamage = Config.WING_SWIPE_DAMAGE;
        double stompDamage = Config.STOMP_DAMAGE;
        double bulldozeDamage = Config.BULLDOZE_DAMAGE;
        double ultimateDamage = Config.ULTIMATE_DAMAGE;
        double ultimatePenaltyHealth = Config.ULTIMATE_PENALTY_HEALTH;
        double ultimateTriggerHealthFraction = Config.ULTIMATE_TRIGGER_HEALTH_FRACTION;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceBeef = Config.TAMING_CHANCE_BEEF;
        double tamingChanceMutton = Config.TAMING_CHANCE_MUTTON;
        double tamingChancePorkchop = Config.TAMING_CHANCE_PORKCHOP;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        boolean legacyTaming = Config.LEGACY_TAMING;
        boolean dovahkiinIgnivorus = Config.DOVAHKIIN_IGNIVORUS;
        double fireBreathDrainPerTick = Config.FIRE_BREATH_DRAIN_PER_TICK;
        double fireBreathRegenPerTick = Config.FIRE_BREATH_REGEN_PER_TICK;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        double tamingStunHealth = Config.TAMING_STUN_HEALTH;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "IGNIVORUS_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "IGNIVORUS_GROUND_RUN_SPEED");
                maxHealth = (double) configClass.getField("IGNIVORUS_MAX_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("IGNIVORUS_ARMOR").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_ARMOR").get(null));
                flyingSpeed = (double) configClass.getField("IGNIVORUS_FLYING_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FLYING_SPEED").get(null));
                biteDamage = (double) configClass.getField("IGNIVORUS_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_BITE_DAMAGE").get(null));
                bodySlamDamage = (double) configClass.getField("IGNIVORUS_BODY_SLAM_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_BODY_SLAM_DAMAGE").get(null));
                leapSlamDamage = (double) configClass.getField("IGNIVORUS_LEAP_SLAM_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_LEAP_SLAM_DAMAGE").get(null));
                fireBreathDamage = (double) configClass.getField("IGNIVORUS_FIRE_BREATH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FIRE_BREATH_DAMAGE").get(null));
                fireballDamage = (double) configClass.getField("IGNIVORUS_FIREBALL_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FIREBALL_DAMAGE").get(null));
                magmaPillarDamage = (double) configClass.getField("IGNIVORUS_MAGMA_PILLAR_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_MAGMA_PILLAR_DAMAGE").get(null));
                wingSwipeDamage = (double) configClass.getField("IGNIVORUS_WING_SWIPE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_WING_SWIPE_DAMAGE").get(null));
                stompDamage = (double) configClass.getField("IGNIVORUS_STOMP_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_STOMP_DAMAGE").get(null));
                bulldozeDamage = (double) configClass.getField("IGNIVORUS_BULLDOZE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_BULLDOZE_DAMAGE").get(null));
                ultimateDamage = (double) configClass.getField("IGNIVORUS_ULTIMATE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_ULTIMATE_DAMAGE").get(null));
                ultimatePenaltyHealth = (double) configClass.getField("IGNIVORUS_ULTIMATE_PENALTY_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_ULTIMATE_PENALTY_HEALTH").get(null));
                ultimateTriggerHealthFraction = (double) configClass.getField("IGNIVORUS_ULTIMATE_TRIGGER_HEALTH_FRACTION").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_ULTIMATE_TRIGGER_HEALTH_FRACTION").get(null));
                tamingChanceBase = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_BASE").get(null));
                tamingChanceBeef = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_BEEF").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_BEEF").get(null));
                tamingChanceMutton = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_MUTTON").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_MUTTON").get(null));
                tamingChancePorkchop = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_PORKCHOP").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_PORKCHOP").get(null));
                tamingChanceHearty = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_HEARTY").get(null));
                legacyTaming = (boolean) configClass.getField("IGNIVORUS_LEGACY_TAMING").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_LEGACY_TAMING").get(null));
                dovahkiinIgnivorus = (boolean) configClass.getField("IGNIVORUS_DOVAHKIIN_MODE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_DOVAHKIIN_MODE").get(null));
                fireBreathDrainPerTick = (double) configClass.getField("IGNIVORUS_FIRE_BREATH_DRAIN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FIRE_BREATH_DRAIN_PER_TICK").get(null));
                fireBreathRegenPerTick = (double) configClass.getField("IGNIVORUS_FIRE_BREATH_REGEN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FIRE_BREATH_REGEN_PER_TICK").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("IGNIVORUS_EGG_HATCH_CHANCE_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_EGG_HATCH_CHANCE_NORMAL").get(null));
                tamingStunHealth = (double) configClass.getField("IGNIVORUS_TAMING_STUN_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_STUN_HEALTH").get(null));
                aggressiveWild = (boolean) configClass.getField("IGNIVORUS_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        Map<String, Double> extras = new HashMap<>();
        extras.put("ultimate_penalty_health", ultimatePenaltyHealth);
        extras.put("ultimate_trigger_health_fraction", ultimateTriggerHealthFraction);
        extras.put("fire_breath_drain_per_tick", fireBreathDrainPerTick);
        extras.put("fire_breath_regen_per_tick", fireBreathRegenPerTick);
        extras.put("taming_chance_base", tamingChanceBase);
        extras.put("taming_chance_beef", tamingChanceBeef);
        extras.put("taming_chance_mutton", tamingChanceMutton);
        extras.put("taming_chance_porkchop", tamingChancePorkchop);
        extras.put("taming_chance_hearty", tamingChanceHearty);
        extras.put("egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal);
        extras.put("taming_stun_health", tamingStunHealth);

        extras.put("ground_walk_speed", walkSpeed);
        extras.put("ground_run_speed", runSpeed);
        return new DragonAttributeConfig(
                maxHealth,
                armor,
                flyingSpeed,
                Map.of(
                        "bite", DragonAbilityOverride.ofDamage(biteDamage),
                        "body_slam", DragonAbilityOverride.ofDamage(bodySlamDamage),
                        "leap_slam", DragonAbilityOverride.ofDamage(leapSlamDamage),
                        "fire_breath", DragonAbilityOverride.ofDamage(fireBreathDamage),
                        "fireball", DragonAbilityOverride.ofDamage(fireballDamage),
                        "magma_pillar", DragonAbilityOverride.ofDamage(magmaPillarDamage),
                        "wing_swipe", DragonAbilityOverride.ofDamage(wingSwipeDamage),
                        "stomp", DragonAbilityOverride.ofDamage(stompDamage),
                        "bulldoze", DragonAbilityOverride.ofDamage(bulldozeDamage),
                        "ultimate", DragonAbilityOverride.ofDamage(ultimateDamage)
                ),
                extras,
                Map.of(
                        "legacy_taming", legacyTaming,
                        "aggressive_wild", aggressiveWild,
                        "dovahkiin_ignivorus", dovahkiinIgnivorus
                )
        );
    }
}
