package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.entity.component.DragonRoostProfile;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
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

public final class IgnivorusStatProfile {
    private IgnivorusStatProfile() {
    }

    public static final class SeatedIdle {
        public static final float VOLUME = 1.1F;
        public static final int SIT_CALLING_TICKS = 120;
        public static final int SIT_CALLING_SOUND_TICKS = 142;
        public static final int SIT_YAWNING_TICKS = 160;
        public static final int SIT_YAWNING_SOUND_TICKS = 161;
        public static final int SELF_GROOM_TICKS = 140;
        public static final int SELF_GROOM_SOUND_TICKS = 177;
        public static final int SELF_GROOM_SHED_TICK = 55;

        private SeatedIdle() {
        }
    }

    public static final class ElementalDamage {
        public static final DragonElementalDamage.Profile PROFILE = new DragonElementalDamage.Profile(Map.of(
                "flaming_bite", DragonElement.FIRE,
                "infernal_breath", DragonElement.FIRE,
                "magma_upheaval", DragonElement.FIRE,
                "pyroclast", DragonElement.FIRE,
                "skyfall", DragonElement.FIRE), IgnivorusAbilityNames.LEGACY_ABILITIES);

        private ElementalDamage() {
        }
    }

    public static final class AncientTrait {
        public static final DragonStatModifiers MODIFIERS = new DragonStatModifiers(
                5.0D, 2.0D, Map.of("skyfall", 10.0D), 6.0D);

        private AncientTrait() {
        }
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
        public static final double FLAMING_BITE_DAMAGE = 50.0D;
        public static final double BODY_SLAM_DAMAGE = 40.0D;
        public static final double LEAPING_BODY_SLAM_DAMAGE = 50.0D;
        public static final double INFERNAL_BREATH_DAMAGE = 80.0D;
        public static final double PYROCLAST_DAMAGE = 70.0D;
        public static final double MAGMA_UPHEAVAL_DAMAGE = 18.0D;
        public static final double WING_SWIPE_DAMAGE = 15.0D;
        public static final double STOMP_DAMAGE = 18.0D;
        public static final double CATACLYSMIC_CHARGE_DAMAGE = 10.0D;
        public static final double SKYFALL_DAMAGE = 200.0D;
        public static final double SKYFALL_PENALTY_HEALTH = 50.0D;
        public static final double TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION = 0.6D;
        public static final double TAMING_CHANCE_BASE = 14.2857D;
        public static final double TAMING_CHANCE_BEEF = 20.0D;
        public static final double TAMING_CHANCE_MUTTON = 14.2857D;
        public static final double TAMING_CHANCE_PORKCHOP = 14.2857D;
        public static final double TAMING_CHANCE_HEARTY = 25.0D;
        public static final boolean LEGACY_TAMING = false;
        public static final boolean DOVAHKIIN_IGNIVORUS = false;
        public static final double INFERNAL_BREATH_DRAIN_PER_TICK = 0.004166666666666667D;
        public static final double INFERNAL_BREATH_REGEN_PER_TICK = 0.0025D;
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
        public static final DragonFlightWakeProfile WATER_WAKE = new DragonFlightWakeProfile(5.75D, 12.0D, 1.20F, 0.40F);
        // Start the flight blend near the end of the 1.5417-second clips, before the one-shot can restart.
        public static final int TAKEOFF_HANDOFF_TICKS = 31;
        public static final int TAKEOFF_TRANSITION_TICKS = 2;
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
        public static final List<String> MOMENTUM_BONES = List.of(
                "heightController", "middlebody", "hip",
                "leftwing", "leftwingjoint", "leftinnerphalanges", "leftphalanges",
                "leftmiddlephalanges", "leftouterphalanges",
                "rightwing", "rightwingjoint", "rightinnerphalanges", "rightphalanges",
                "rightmiddlephalanges", "rightouterphalanges");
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
        public static final double FIRING_RANGE = InfernalBreathAbility.RANGE * 0.65D;
        public static final int APPROACH_TIMEOUT = 80;
        public static final int EGRESS_TIMEOUT = 100;
        public static final int RANGED_RECOVERY_WINDOW = 60;
        public static final int AIR_FIREBALL_COOLDOWN = 160;
        public static final double BITE_GAP = 7.0D;
        public static final double AIR_TARGET_BREATH_GAP = 10.0D;
        public static final double GROUND_TARGET_BREATH_GAP = 18.0D;
        public static final double MIN_APPROACH_GAP = 8.0D;
        public static final double FIREBALL_SHOT_RANGE = GroundCombatBehaviour.FIREBALL_SHOT_RANGE;
        public static final double APPROACH_ABORT_DISTANCE_SQR = 400.0D;
        public static final double APPROACH_ALIGN_DISTANCE_SQR = 144.0D;
        public static final double APPROACH_REACH_DISTANCE_SQR = 16.0D;
        public static final float LOOK_TURN_DEGREES = 30.0F;

        private AirCombatBehaviour() {
        }
    }

    public static final class Landing {
        public static final double APPROACH_SPEED = 2.4D;

        private Landing() {
        }
    }

    public static final class TravelFlight {
        public static final double MINIMUM_TRIP = 24.0D;
        public static final double GLIDE_RATIO = 3.0D;
        public static final DragonTravelFlight SETTINGS = new DragonTravelFlight(
                AutonomousFlightBehaviour.CRUISE_SPEED, Landing.APPROACH_SPEED, MINIMUM_TRIP, GLIDE_RATIO);

        private TravelFlight() {
        }
    }

    public static final class FlamingBiteAbility {
        public static final float BASE_DAMAGE = (float) Config.FLAMING_BITE_DAMAGE;
        public static final float ARMOR_PENETRATION = 5.0f;
        public static final double RANGE = 6.0;
        public static final double AIR_RANGE_BONUS = 2.0;
        public static final double HITBOX_FORWARD_OFFSET = 5.0;
        public static final int DEBUG_COLOR = 0xFF6A22;
        public static final int DEBUG_TICKS = 20;
        public static final int STARTUP_TICKS = 6;
        public static final int ACTIVE_TICKS = 3;
        public static final int RECOVERY_TICKS = 8;
        public static final int COOLDOWN_TICKS = 20;
        public static final int SOUND_TICKS = 60;
        public static final int FIRE_SECONDS = 3;
        public static final double GROUND_PUSH = 0.25D;
        public static final double AIR_PUSH = 0.4D;
        public static final double GROUND_LIFT = 0.08D;
        public static final double AIR_LIFT = 0.2D;
        public static final double HITBOX_HORIZONTAL_INFLATE = RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = RANGE;
        public static final double AIR_HITBOX_INFLATE_BONUS = AIR_RANGE_BONUS;

        private FlamingBiteAbility() {
        }
    }

    public static final class BodySlamAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final float BASE_DAMAGE = (float) Config.BODY_SLAM_DAMAGE;
        public static final int STARTUP_TICKS = 15;
        public static final int ACTIVE_TICKS = 7;
        public static final int RECOVERY_TICKS = 8;
        public static final int CONTROL_LOCK_TICKS = 29;
        public static final double PUSH_STRENGTH = 1.1D;
        public static final double LIFT_FORCE = 0.6D;
        public static final double MIN_BODY_WIDTH = 1.5D;
        public static final double HITBOX_WIDTH_MULTIPLIER = 1.75D;
        public static final double MIN_VERTICAL_INFLATE = 1.5D;
        public static final double HITBOX_HEIGHT_MULTIPLIER = 1.75D;
        public static final double PUSH_WIDTH_MULTIPLIER = 0.15D;
        public static final int SOUND_TICKS = 53;

        private BodySlamAbility() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 26, 26, 46, 96, 3, 35);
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
        public static final double GROUND_RUN_SPEED = 0.4D;
        public static final int LEAP_STATE_NONE = 0;
        public static final int LEAP_STATE_TAKEOFF = 1;
        public static final int FLEX_COOLDOWN_TICKS = 200;
        public static final int FLEX_SOUND_TICKS = 189;
        public static final int FLEX2_SOUND_TICKS = 237;
        public static final int FLEX2_CONTROL_LOCK_TICKS = 168;
        public static final int FLEX_ROAR_START_TICK = (int) Math.round(2.75D * 20.0D);
        public static final int FLEX_ROAR_END_TICK = (int) Math.round(6.13D * 20.0D);
        public static final int FLEX2_SHAKE_START_TICK = (int) Math.round(2.40D * 20.0D);
        public static final int FLEX2_SHAKE_END_TICK = (int) Math.round(6.5D * 20.0D);
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, FLEX_ROAR_END_TICK - FLEX_ROAR_START_TICK, 20);
        public static final ScreenShakeProfile FLEX2_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, FLEX2_SHAKE_END_TICK - FLEX2_SHAKE_START_TICK, 20);
        public static final int SIT_IMPACT_TICK = (int) Math.round(1.17D * 20.0D);
        public static final ScreenShakeProfile SIT_SHAKE = new ScreenShakeProfile(48.0F, 1.2F, 14, 14);
        public static final int SIT_DUST_COUNT = 56;
        public static final double SIT_DUST_RADIUS_SCALE = 0.78D;
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = flexRoarVisuals(FLEX_ROAR_START_TICK, FLEX_ROAR_END_TICK);
        public static final RoarVfxProfile FLEX2_ROAR_VISUALS = flexRoarVisuals(FLEX2_SHAKE_START_TICK, FLEX2_SHAKE_END_TICK);
        public static final double BABY_MAX_HEALTH = 90.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final float TAMING_HEALTH_RATIO = 1.0F / 3.0F;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 2.0D;
        public static final double FALLBACK_BITE = 15.0D;
        public static final double FALLBACK_ULTIMATE_TRIGGER_HEALTH_FRACTION = 0.6D;

        private Entity() {
        }

        private static RoarVfxProfile flexRoarVisuals(int startTick, int endTick) {
            return new RoarVfxProfile("headController", null, startTick, endTick,
                    new RoarVfxProfile.Ring(5.0F, 0.62F, 4.0F),
                    new RoarVfxProfile.Spray(36, 0.60D, 0.30D, 0.85D, 0xFFF3D9));
        }
    }

    public static final class PyroclastAbility {
        public static final int COOLDOWN_TICKS = 20;
        public static final double FIREBALL_SPEED = 5.0D;
        public static final double BASE_IMPACT_RADIUS = 8.0D;
        public static final float DEFAULT_IMPACT_DAMAGE = (float) Config.PYROCLAST_DAMAGE;
        public static final float LEVEL_2_MULTIPLIER = 1.5F;
        public static final float LEVEL_3_MULTIPLIER = 2.0F;
        public static final int MAGMA_LIFETIME_TICKS = 200;
        public static final int FIRE_RELEASE_TICKS = 15;
        public static final int AI_ALIGNMENT_TICKS = 30;
        public static final int AI_HOLD_MIN_TICKS = 12;
        public static final int AI_HOLD_MAX_TICKS = 20;
        public static final int CHARGE_LEVEL_2_TICKS = 25;
        public static final int CHARGE_LEVEL_3_TICKS = 50;
        public static final int MAX_CHARGE_TICKS = 95;
        public static final int MIN_CHARGE_DISPLAY_TICKS = 3;
        public static final float BASE_SCALE = 4.0F;
        public static final int AI_AIR_RELEASE_MIN_TICKS = 12;
        public static final int AI_AIR_RELEASE_MAX_TICKS = 45;
        public static final double AI_STOP_GAP = 6.0D;
        public static final int AI_LOST_SIGHT_TICKS = 12;
        public static final int AI_ALIGNED_TICKS = 2;
        public static final double AI_SHOT_TOLERANCE_DEGREES = 5.0D;
        public static final int AI_MAX_TRAVEL_TICKS = 32;
        public static final int AI_PREDICTION_TICKS = 12;
        public static final int AI_PREDICTION_ITERATIONS = 4;
        public static final int LEARNING_START_TICKS = 20;
        public static final double AIM_TARGET_HEIGHT_FRACTION = 0.6D;
        public static final float AI_AIR_MAX_YAW_DEGREES = 70.0F;
        public static final float AI_AIR_MAX_PITCH_DEGREES = 55.0F;
        public static final float AI_AIR_TURN_DEGREES = 3.0F;
        public static final double AI_AIR_LEAD_TICKS = 0.0D;
        public static final int LEVEL_1_CHARGE_SOUND_TICKS = 54;
        public static final int LEVEL_2_CHARGE_SOUND_TICKS = 68;
        public static final int LEVEL_3_CHARGE_SOUND_TICKS = 94;
        public static final int LEVEL_1_SHOOT_SOUND_TICKS = 66;
        public static final int LEVEL_2_SHOOT_SOUND_TICKS = 76;
        public static final int LEVEL_3_SHOOT_SOUND_TICKS = 45;

        private PyroclastAbility() {
        }
    }

    public static final class InfernalBreathAbility {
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
        public static final int STARTUP_TICKS = 9;
        public static final int START_SOUND_MAX_LIFETIME_TICKS = 1200;
        public static final int RIDER_ACTIVE_TICKS = 240;
        public static final int AI_ACTIVE_TICKS = 240;
        public static final int BLOCK_BREAK_START_TICKS = 120;
        public static final float DEFAULT_FIRE_BREATH_DRAIN_PER_TICK = 1.0f / RIDER_ACTIVE_TICKS;
        public static final double AI_START_GAP = 10.0D;
        public static final double AI_STOP_GAP = 6.0D;
        public static final int AI_LOST_SHOT_GRACE_TICKS = 12;
        public static final double RANGE = 96.0D;
        public static final double STREAM_SPEED = 4.0D;
        public static final int STREAM_MAX_TICKS = 40;
        public static final double START_HALF_WIDTH = 0.6D;
        public static final double MAX_HALF_WIDTH = 8.0D;
        public static final double GROWTH_PER_BLOCK = 0.3D;
        public static final double COLLISION_THICKNESS = 0.08D;
        public static final int DAMAGE_INTERVAL_TICKS = 10;
        public static final float BASE_DAMAGE = (float) Config.INFERNAL_BREATH_DAMAGE;
        public static final int FIRE_SECONDS = 3;
        public static final double IGNITION_RADIUS = 1.2D;
        public static final int AI_BURST_MIN_TICKS = 80;
        public static final int AI_BURST_MAX_TICKS = 160;
        public static final float AI_MIN_START_ENERGY = 0.4F;
        public static final double AI_START_RANGE_FRACTION = 0.85D;
        public static final double AI_UNDERNEATH_GAP = 2.0D;
        public static final double AI_LEARNED_AIM_OFFSET = 2.0D;
        public static final int AI_SHOT_ALIGNMENT_GRACE_TICKS = 20;
        public static final int AI_COMPLETION_MIN_TICKS = 10;
        public static final int PROGRESS_TICKS = 40;
        public static final int STOP_SOUND_TICKS = 40;
        public static final float GROUND_AIM_TURN_DEGREES = 6.0F;
        public static final float AIR_ALIGNMENT_TURN_DEGREES = 3.0F;
        public static final double AIM_LEAD_TICKS = 1.0D;

        private InfernalBreathAbility() {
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
        public static final int DECISION_INTERVAL_TICKS = 8;
        public static final double FIREBALL_MIN_GAP = 8.0;
        public static final double FIREBALL_MAX_GAP = 48.0;
        public static final double BODY_SLAM_POINT_BLANK_GAP = 2.5D;
        public static final double MIN_ABILITY_SCORE = 50.0D;
        public static final double FIREBALL_SHOT_RANGE = 64.0D;
        public static final double RANGED_STOP_GAP = 22.0D;
        public static final double NEARBY_ENEMY_RADIUS = 18.0D;
        public static final double TARGET_CLUSTER_RADIUS = 8.0D;
        public static final double BREATH_MIN_GAP = 10.0D;
        public static final double BREATH_MAX_GAP = 24.0D;
        public static final double FAVORED_BREATH_MAX_GAP = 48.0D;
        public static final double BREATH_SWEET_SPOT_MAX_GAP = 20.0D;
        public static final double FIREBALL_FULL_CHARGE_GAP = 30.0D;
        public static final double FIREBALL_MEDIUM_CHARGE_GAP = 18.0D;
        public static final float LOOK_TURN_DEGREES = 30.0F;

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
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", new Vec3(-0.06603D, 94.45D, -211.05D),
                new Vec3(-0.004126875D, -0.703125D, 0.690625D))
                .withBoneLocator(0.0D, -3.0D, 0.0D));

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

    public static final class MagmaUpheavalAbility {
        public static final ScreenShakeProfile SCREEN_SHAKE = new ScreenShakeProfile(30.0F, 1.8F, 72, 72);
        public static final float BASE_DAMAGE = (float) Config.MAGMA_UPHEAVAL_DAMAGE;
        public static final float DAMAGE_PER_WAVE = 4.0f;
        public static final double BASE_KNOCKBACK = 0.9D;
        public static final double KNOCKBACK_PER_WAVE = 0.2D;
        public static final int STARTUP_TICKS = 8;
        public static final int ACTIVE_TICKS = 36;
        public static final int RECOVERY_TICKS = 16;
        public static final int SOUND_DELAY_TICKS = 4;
        public static final int WAVES = 3;
        public static final int FIRST_WAVE_TICK = STARTUP_TICKS + 2;
        public static final int WAVE_INTERVAL_TICKS = 6;
        public static final double LANE_SPACING = 5.0D;
        public static final double BASE_FORWARD_OFFSET = 20.0D;
        public static final double FORWARD_STEP = 6.0D;
        public static final int PILLAR_WARMUP_TICKS = 5;
        public static final int PILLAR_LIFETIME_TICKS = 34;
        public static final int COOLDOWN_TICKS = 50;
        public static final int LANES_PER_SIDE = 1;
        public static final int SOUND_TICKS = 89;

        private MagmaUpheavalAbility() {
        }
    }

    public static final class StompAbility {
        public static final float DEFAULT_DAMAGE = (float) Config.STOMP_DAMAGE;
        public static final double AOE_RADIUS = 18.0;
        public static final double UPWARD_FORCE = 0.75;
        public static final int STARTUP_TICKS = 20;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 7;
        public static final int COOLDOWN_TICKS = 6;
        public static final int CONTROL_LOCK_TICKS = 29;
        public static final int SOUND_TICKS = 68;

        private StompAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class SkyfallAbility {
        public static final int COOLDOWN_TICKS_RIDER = 0;
        public static final int COOLDOWN_TICKS_AI = 6000;
        public static final float EXPLOSION_DAMAGE = (float) Config.SKYFALL_DAMAGE;
        public static final float PENALTY_HEALTH = (float) Config.SKYFALL_PENALTY_HEALTH;
        public static final int SKYFALL_TICKS = 14 * 20;
        public static final int SKYFALL_AIR_SOUND_TICKS = 15 * 20;
        public static final int SKYFALL_EXPLOSION_TICK = (int) Math.round(6.23D * 20.0D);
        public static final int SKYFALL_STAR_TICK = SKYFALL_EXPLOSION_TICK - 4;
        public static final int SKYFALL_CHARGE_TICK = SKYFALL_EXPLOSION_TICK - 20;
        public static final int SKYFALL_AURA_TICK = SKYFALL_CHARGE_TICK + 2;
        public static final int SKYFALL_SHARP_TICK = SKYFALL_EXPLOSION_TICK - 8;
        public static final int SKYFALL_SWIRL_TICK = SKYFALL_EXPLOSION_TICK - 24;
        public static final int SKYFALL_ABSORB_TICK = 5 * 20;
        public static final double EXPLOSION_VISUAL_HEIGHT = 20.0D;
        public static final int FIRE_PUFF_COUNT = 96;
        public static final int SPEC_PUFF_COUNT = 64;
        public static final double FIRE_PUFF_VIEW_DISTANCE_SQR = 128.0D * 128.0D;
        public static final int PHASE2_SKYFALL_OFFSET = 16;
        public static final int SCREEN_SHAKE_END_TICK = (int) Math.round(10.67D * 20.0D);
        public static final int PHASE2_SCREEN_SHAKE_END_TICK = (int) Math.round(9.67D * 20.0D);
        public static final ScreenShakeProfile SCREEN_SHAKE = screenShake(SCREEN_SHAKE_END_TICK - SKYFALL_EXPLOSION_TICK);
        public static final ScreenShakeProfile PHASE2_SCREEN_SHAKE = screenShake(
                PHASE2_SCREEN_SHAKE_END_TICK - (SKYFALL_EXPLOSION_TICK - PHASE2_SKYFALL_OFFSET));

        private SkyfallAbility() {
        }

        private static ScreenShakeProfile screenShake(int durationTicks) {
            return new ScreenShakeProfile((float) SkyfallEffect.MAX_RADIUS, 4.0F, durationTicks, durationTicks);
        }
    }

    public static final class WingSwipeAbility {
        public static final int HIT_TICK = 24;
        public static final int ACTIVE_TICKS = 2;
        public static final int DURATION_TICKS = 34;
        public static final float DEFAULT_DAMAGE = (float) Config.WING_SWIPE_DAMAGE;
        public static final double AOE_RADIUS = 22.0;
        public static final double KNOCKBACK_STRENGTH = 4.0;
        public static final int COOLDOWN_TICKS = 3;
        public static final int SOUND_TICKS = 55;
        public static final double LIFT_FORCE = 0.5D;
        public static final double HITBOX_HEIGHT_FRACTION = 0.5D;
        public static final double RIGHT_MIN_ANGLE_RADIANS = -2.356D;
        public static final double RIGHT_MAX_ANGLE_RADIANS = 2.356D;
        public static final double LEFT_MIN_ANGLE_RADIANS = -0.785D;
        public static final double LEFT_MAX_ANGLE_RADIANS = 2.356D;

        private WingSwipeAbility() {
        }
    }

    public static final class FireballProjectile {
        public static final double STAGE_ONE_STRAIGHT_DISTANCE = 25.0D;
        public static final double STAGE_TWO_STRAIGHT_DISTANCE = 50.0D;
        public static final double STAGE_THREE_STRAIGHT_DISTANCE = 85.0D;
        public static final double FIREBALL_GRAVITY = 0.01D;
        public static final float STAGE_TWO_SCALE = PyroclastAbility.BASE_SCALE * PyroclastAbility.LEVEL_2_MULTIPLIER;
        public static final float STAGE_THREE_SCALE = PyroclastAbility.BASE_SCALE * PyroclastAbility.LEVEL_3_MULTIPLIER;
        public static final float STAGE_ONE_MAX_SCALE = 4.01F;
        public static final double COLLISION_INFLATE = 1.0D;
        public static final float DIRECT_HIT_DAMAGE_FRACTION = 0.5F;
        public static final int FIRE_SECONDS_PER_SCALE = 4;
        public static final double STAGE_TWO_KNOCKBACK_PER_SCALE = 0.15D;
        public static final double STAGE_THREE_KNOCKBACK_PER_SCALE = 0.25D;
        public static final double STAGE_TWO_LIFT = 0.3D;
        public static final double STAGE_THREE_LIFT = 0.5D;
        public static final int STAGE_TWO_DESTRUCTION_RADIUS = 6;
        public static final int STAGE_THREE_DESTRUCTION_RADIUS = 12;

        private FireballProjectile() {
        }
    }

    public static final class MagmaPillar {
        public static final int SUBSIDE_DURATION_TICKS = 9;
        public static final double DAMAGE_RADIUS_BASE = 2.25D;
        public static final double DAMAGE_RADIUS_SCALE_MULTIPLIER = 0.65D;
        public static final double DAMAGE_VERTICAL_BELOW = 0.75D;
        public static final double DAMAGE_VERTICAL_HEIGHT_BASE = 5.5D;
        public static final double DAMAGE_VERTICAL_HEIGHT_SCALE_MULTIPLIER = 2.4D;
        public static final float WIDTH = 5.5F;
        public static final float HEIGHT = 5.5F;
        public static final float DEFAULT_IMPACT_DAMAGE = 16.0F;
        public static final double DEFAULT_KNOCKBACK = 1.0D;
        public static final int DEFAULT_WARMUP_TICKS = 6;
        public static final int DEFAULT_LIFETIME_TICKS = 36;
        public static final float BASE_SCALE = 1.0F;
        public static final float SCALE_PER_STAGE = 0.2F;
        public static final int FIRE_SECONDS = 4;
        public static final double BASE_LIFT = 0.35D;
        public static final double LIFT_PER_STAGE = 0.05D;

        private MagmaPillar() {
        }
    }

    public static final class SkyfallEffect {
        public static final int DURATION = 20;
        public static final double MAX_RADIUS = 64.0D;
        public static final float DEFAULT_DAMAGE = 100.0F;
        public static final int FIRE_SECONDS = 8;
        public static final double KNOCKBACK_STRENGTH = 1.2D;
        public static final double LIFT_FORCE = 0.4D;

        private SkyfallEffect() {
        }
    }

    public static final class CataclysmicChargeAbility {
        public static final double RIDER_SPEED = 0.55D;
        public static final double TUNNEL_REACH = 2.5D;
        public static final double BODY_COLLISION_REACH = 8.0D;
        public static final double DAMAGE_FORWARD_REACH = 4.5D;
        public static final double DAMAGE_HALF_WIDTH = 7.0D;
        public static final double DAMAGE_HALF_HEIGHT = 2.5D;
        public static final float BASE_DAMAGE = (float) Config.CATACLYSMIC_CHARGE_DAMAGE;
        public static final float MAX_UP_STEP = 0;
        public static final double HEAD_FORWARD_FALLBACK = 0.5D;
        public static final double TUNNEL_HALF_WIDTH = 7.0D;
        public static final int TUNNEL_HEIGHT = 7;
        public static final int TUNNEL_MAX_BREAKS_PER_TICK = 60;
        public static final int ANIMATION_TRANSITION_TICKS = 5;
        public static final double ENTER_ANIMATION_SECONDS = 1.2917D;
        public static final double EXIT_ANIMATION_SECONDS = 1.0417D;
        public static final int ENTER_TICKS = (int) Math.ceil(ENTER_ANIMATION_SECONDS * 20.0D) + ANIMATION_TRANSITION_TICKS;
        public static final int EXIT_TICKS = (int) Math.ceil(EXIT_ANIMATION_SECONDS * 20.0D) + ANIMATION_TRANSITION_TICKS;
        public static final int AI_STANCE_TICKS = 6;
        public static final int AI_CHARGE_MAX_TICKS = 80;
        public static final int AI_COOLDOWN_TICKS = 200;
        public static final int AI_POST_RECOVERY_TICKS = 12;
        public static final int AI_FOLLOW_THROUGH_TICKS = 4;
        public static final double AI_MIN_GAP = 12.0D;
        public static final double AI_MAX_GAP = 32.0D;
        public static final double AI_MAX_HEIGHT_DIFFERENCE = 3.0D;
        public static final double AI_RETREAT_SPEED = 0.07D;
        public static final double AI_PREDICTION_TICKS = 8.0D;
        public static final double AI_MAX_PREDICTION_DISTANCE = 6.0D;
        public static final double AI_SCORE = 68.0D;
        public static final double AI_RETREAT_SCORE_BONUS = 28.0D;
        public static final double AI_CLUSTER_SCORE_BONUS = 14.0D;
        public static final double AI_DISTANCE_SCORE_BONUS = 12.0D;
        public static final double AI_RANGED_SCORE_PENALTY = 12.0D;
        public static final int COOLDOWN_TICKS = 40;
        public static final int HIT_INTERVAL_TICKS = 5;
        public static final double KNOCKBACK_STRENGTH = 2.0D;

        private CataclysmicChargeAbility() {
        }
    }

    public static final class LeapingBodySlamAbility {
        public static final double ARC_FORWARD_DISTANCE = 42.0D;
        public static final double ARC_HEIGHT = 15.0D;
        public static final int ARC_ASCENT_TICKS = 20;
        public static final int ARC_DESCENT_TICKS = 10;
        public static final float BASE_DAMAGE = (float) Config.LEAPING_BODY_SLAM_DAMAGE;
        public static final double AOE_RADIUS = 20.0D;
        public static final double KNOCKBACK = 5.5D;
        public static final double LIFT = 0.8D;
        public static final double IMPACT_TRIGGER_HEIGHT = 7.0D;
        public static final int GROUNDED_FAILSAFE_TICKS = 6;
        public static final int COOLDOWN_TICKS = 140;
        public static final int WINDUP_TICKS = 20;
        public static final int RECOVERY_TICKS = 18;
        public static final double HITBOX_BELOW = 1.0D;
        public static final double HITBOX_ABOVE = 1.0D;

        private LeapingBodySlamAbility() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double flyingSpeed = Config.FLYING_SPEED;
        double biteDamage = Config.FLAMING_BITE_DAMAGE;
        double bodySlamDamage = Config.BODY_SLAM_DAMAGE;
        double leapSlamDamage = Config.LEAPING_BODY_SLAM_DAMAGE;
        double fireBreathDamage = Config.INFERNAL_BREATH_DAMAGE;
        double fireballDamage = Config.PYROCLAST_DAMAGE;
        double magmaPillarDamage = Config.MAGMA_UPHEAVAL_DAMAGE;
        double wingSwipeDamage = Config.WING_SWIPE_DAMAGE;
        double stompDamage = Config.STOMP_DAMAGE;
        double bulldozeDamage = Config.CATACLYSMIC_CHARGE_DAMAGE;
        double ultimateDamage = Config.SKYFALL_DAMAGE;
        double ultimatePenaltyHealth = Config.SKYFALL_PENALTY_HEALTH;
        double ultimateTriggerHealthFraction = Config.TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceBeef = Config.TAMING_CHANCE_BEEF;
        double tamingChanceMutton = Config.TAMING_CHANCE_MUTTON;
        double tamingChancePorkchop = Config.TAMING_CHANCE_PORKCHOP;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        boolean legacyTaming = Config.LEGACY_TAMING;
        boolean dovahkiinIgnivorus = Config.DOVAHKIIN_IGNIVORUS;
        double fireBreathDrainPerTick = Config.INFERNAL_BREATH_DRAIN_PER_TICK;
        double fireBreathRegenPerTick = Config.INFERNAL_BREATH_REGEN_PER_TICK;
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
                biteDamage = (double) configClass.getField("IGNIVORUS_FLAMING_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_FLAMING_BITE_DAMAGE").get(null));
                bodySlamDamage = (double) configClass.getField("IGNIVORUS_BODY_SLAM_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_BODY_SLAM_DAMAGE").get(null));
                leapSlamDamage = (double) configClass.getField("IGNIVORUS_LEAPING_BODY_SLAM_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_LEAPING_BODY_SLAM_DAMAGE").get(null));
                fireBreathDamage = (double) configClass.getField("IGNIVORUS_INFERNAL_BREATH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_INFERNAL_BREATH_DAMAGE").get(null));
                fireballDamage = (double) configClass.getField("IGNIVORUS_PYROCLAST_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_PYROCLAST_DAMAGE").get(null));
                magmaPillarDamage = (double) configClass.getField("IGNIVORUS_MAGMA_UPHEAVAL_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_MAGMA_UPHEAVAL_DAMAGE").get(null));
                wingSwipeDamage = (double) configClass.getField("IGNIVORUS_WING_SWIPE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_WING_SWIPE_DAMAGE").get(null));
                stompDamage = (double) configClass.getField("IGNIVORUS_STOMP_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_STOMP_DAMAGE").get(null));
                bulldozeDamage = (double) configClass.getField("IGNIVORUS_CATACLYSMIC_CHARGE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_CATACLYSMIC_CHARGE_DAMAGE").get(null));
                ultimateDamage = (double) configClass.getField("IGNIVORUS_SKYFALL_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_SKYFALL_DAMAGE").get(null));
                ultimatePenaltyHealth = (double) configClass.getField("IGNIVORUS_SKYFALL_PENALTY_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_SKYFALL_PENALTY_HEALTH").get(null));
                ultimateTriggerHealthFraction = (double) configClass.getField("IGNIVORUS_TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION").get(null));
                tamingChanceBase = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_BASE").get(null));
                tamingChanceBeef = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_BEEF").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_BEEF").get(null));
                tamingChanceMutton = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_MUTTON").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_MUTTON").get(null));
                tamingChancePorkchop = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_PORKCHOP").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_PORKCHOP").get(null));
                tamingChanceHearty = (double) configClass.getField("IGNIVORUS_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_CHANCE_HEARTY").get(null));
                legacyTaming = (boolean) configClass.getField("IGNIVORUS_LEGACY_TAMING").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_LEGACY_TAMING").get(null));
                dovahkiinIgnivorus = (boolean) configClass.getField("IGNIVORUS_DOVAHKIIN_MODE").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_DOVAHKIIN_MODE").get(null));
                fireBreathDrainPerTick = (double) configClass.getField("IGNIVORUS_INFERNAL_BREATH_DRAIN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_INFERNAL_BREATH_DRAIN_PER_TICK").get(null));
                fireBreathRegenPerTick = (double) configClass.getField("IGNIVORUS_INFERNAL_BREATH_REGEN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_INFERNAL_BREATH_REGEN_PER_TICK").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("IGNIVORUS_EGG_HATCH_CHANCE_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_EGG_HATCH_CHANCE_NORMAL").get(null));
                tamingStunHealth = (double) configClass.getField("IGNIVORUS_TAMING_STUN_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_TAMING_STUN_HEALTH").get(null));
                aggressiveWild = (boolean) configClass.getField("IGNIVORUS_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("IGNIVORUS_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        Map<String, Double> extras = new HashMap<>();
        extras.put("skyfall_penalty_health", ultimatePenaltyHealth);
        extras.put("titans_ascension_trigger_health_fraction", ultimateTriggerHealthFraction);
        extras.put("infernal_breath_drain_per_tick", fireBreathDrainPerTick);
        extras.put("infernal_breath_regen_per_tick", fireBreathRegenPerTick);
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
                        "flaming_bite", DragonAbilityOverride.ofDamage(biteDamage),
                        "body_slam", DragonAbilityOverride.ofDamage(bodySlamDamage),
                        "leaping_body_slam", DragonAbilityOverride.ofDamage(leapSlamDamage),
                        "infernal_breath", DragonAbilityOverride.ofDamage(fireBreathDamage),
                        "pyroclast", DragonAbilityOverride.ofDamage(fireballDamage),
                        "magma_upheaval", DragonAbilityOverride.ofDamage(magmaPillarDamage),
                        "wing_swipe", DragonAbilityOverride.ofDamage(wingSwipeDamage),
                        "stomp", DragonAbilityOverride.ofDamage(stompDamage),
                        "cataclysmic_charge", DragonAbilityOverride.ofDamage(bulldozeDamage),
                        "skyfall", DragonAbilityOverride.ofDamage(ultimateDamage)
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
