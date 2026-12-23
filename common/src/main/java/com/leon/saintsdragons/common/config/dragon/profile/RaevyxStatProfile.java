package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RaevyxStatProfile {
    private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(3.5F, 0.62F, 4.0F);

    private RaevyxStatProfile() {
    }

    public static final class ElementalDamage {
        public static final DragonElementalDamage.Profile PROFILE = new DragonElementalDamage.Profile(Map.of(
                "chain_lightning", DragonElement.LIGHTNING,
                "thunderlance", DragonElement.LIGHTNING,
                "storms_wrath", DragonElement.LIGHTNING,
                "earth_splitter.lightning", DragonElement.LIGHTNING), RaevyxAbilityNames.LEGACY_ABILITIES);

        private ElementalDamage() {
        }
    }

    public static final class Vision {
        public static final double RANGE = 84.0D;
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
        public static final boolean AQUATIC = false;
        public static final boolean FAVORS_RANGED = true;
        public static final double ATTACK_RADIUS = 24.0D;
        public static final double ATTACK_HEIGHT = 10.0D;
        public static final double BITE_RANGE = 7.0D;
        public static final double PASS_LENGTH = 18.0D;
        public static final int BITE_INTERVAL_TICKS = 200;
        public static final double SURFACE_CLEARANCE = 0.75D;
        public static final double BEAM_PASS_SIDE_OFFSET = 12.0D;
        public static final int BEAM_FIRING_WINDOW_TICKS = 12;
        public static final int BEAM_SETUP_TIMEOUT_TICKS = 100;
        public static final int BEAM_SETUP_RETRY_TICKS = 40;
        public static final int BITE_PULL_OUT_LEAD_TICKS = 6;
        public static final int SURFACE_RECHECK_TICKS = 10;
        public static final DragonWaterCombatProfile PROFILE = new DragonWaterCombatProfile(
                AQUATIC, FAVORS_RANGED, ATTACK_RADIUS, ATTACK_HEIGHT, BITE_RANGE, PASS_LENGTH, BITE_INTERVAL_TICKS);

        private WaterSurfaceCombat() {
        }
    }

    public static final class Config {
        public static final double MAX_HEALTH = 180.0D;
        public static final double ARMOR = 8.0D;
        public static final double FLYING_SPEED = 0.5D;
        public static final double VOLTFANG_DAMAGE = 15.0D;
        public static final double THUNDERLANCE_DAMAGE = 35.0D;
        public static final double IMPALER_DAMAGE = 15.0D;
        public static final double FLASHSTEP_DAMAGE = 10.0D;
        public static final double TAMING_CHANCE_BASE = 20.0D;
        public static final double TAMING_CHANCE_MUTTON = 20.0D;
        public static final double TAMING_CHANCE_PORKCHOP = 20.0D;
        public static final double TAMING_CHANCE_HEARTY = 33.3333D;
        public static final double THUNDERLANCE_DRAIN_PER_TICK = 0.014D;
        public static final double THUNDERLANCE_REGEN_PER_TICK = 0.0025D;
        public static final double TEMPEST_ASCENDANT_COOLDOWN_TICKS = 4800.0D;
        public static final double TEMPEST_ASCENDANT_SUPERCHARGE_TICKS = 1200.0D;
        public static final double TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER = 2.0D;
        public static final double TEMPEST_ASCENDANT_DURATION_TICKS = 1200.0D;
        public static final boolean LEGACY_TAMING = false;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 18000.0D;
        public static final double EGG_HATCH_TIME_TICKS_THUNDER = 9600.0D;
        public static final double TAMING_STUN_HEALTH = MAX_HEALTH * (1.0D / 3.0D);
        public static final boolean DIVE_LOOP_ENABLED = true;
        public static final boolean AGGRESSIVE_WILD = false;

        private Config() {
        }
    }

    public static final class ForgeDefaults {
        public static final double TAMING_STUN_HEALTH = 60.0;

        private ForgeDefaults() {
        }
    }

    public static final class AirCombatBehaviour {
        public static final double MELEE_RANGE = 7.0D;
        public static final double RANGED_MIN_RANGE = 16.0D;
        public static final double ROAR_MIN_RANGE = 6.0D;
        public static final double ROAR_MAX_RANGE = 40.0D;
        public static final double CHASE_CONTAIN_RANGE = 18.0D;
        public static final double ORBIT_ABORT_RANGE = 32.0D;
        public static final double TACTICAL_ESCAPE_RANGE = 46.0D;
        public static final double ORBIT_RADIUS = 22.0D;
        public static final double TARGET_FLEE_SPEED = 0.10D;
        public static final double ORBIT_SPEED = 4.0D;
        public static final double DIRECT_CHASE_SPEED = 11.0D;
        public static final double DIVE_CHASE_SPEED = 12.5D;
        public static final double DIRECT_COMMIT_SPEED = 6.0D;
        public static final double DIVE_COMMIT_SPEED = 7.5D;
        public static final double BEAM_PASS_SPEED = 4.5D;
        public static final double ROAR_PASS_SPEED = 4.75D;
        public static final double BREAKAWAY_SPEED = 6.5D;
        public static final int MELEE_ATTACK_COOLDOWN_TICKS = 20;
        public static final int BEAM_ATTACK_COOLDOWN_TICKS = 12;
        public static final int ROAR_ATTACK_COOLDOWN_TICKS = 24;
        public static final int ROAR_COOLDOWN_TICKS = 160;
        public static final int CHASE_CAPTURE_TICKS = 12;
        public static final int CHASE_MINIMUM_TICKS = 12;

        public static final double RANGED_MAX_RANGE = RaevyxStatProfile.ThunderlanceAbility.RANGE * 0.85D;
        public static final double GROUND_ATTACK_MIN_HEIGHT = 22.0D;
        public static final double GROUND_ATTACK_EXTRA_HEIGHT = 12.0D;
        public static final double ORBIT_STEP_RADIANS = Math.toRadians(58.0D);
        public static final double BREAKAWAY_DISTANCE = 30.0D;
        public static final double BREAKAWAY_LATERAL_OFFSET = 6.0D;
        public static final double ROUTE_ARRIVAL_DISTANCE_SQR = 25.0D;
        public static final double ORBIT_RETARGET_DISTANCE_SQR = 100.0D;
        public static final double COMMIT_ABORT_DISTANCE_SQR = 324.0D;
        public static final double BREAKAWAY_CLEAR_DISTANCE_SQR = 34.0D * 34.0D;
        public static final int BEAM_OPENING_TICKS = 10;
        public static final int ROAR_DECISION_INTERVAL_TICKS = 40;
        public static final int ORBIT_MINIMUM_TICKS = 20;
        public static final int ORBIT_MAXIMUM_TICKS = 40;
        public static final int BEAM_SETUP_TIMEOUT_TICKS = 60;
        public static final int ORBIT_RETARGET_INTERVAL_TICKS = 10;

        private AirCombatBehaviour() {
        }
    }

    public static final class AutonomousFlightBehaviour {
        public static final double CRUISE_SPEED = 2.6D;

        private AutonomousFlightBehaviour() {
        }
    }

    public static final class FlightAnimation {
        public static final DragonFlightWakeProfile WATER_WAKE = new DragonFlightWakeProfile(3.5D, 9.0D, 1.0F, 0.24F);
        public static final float CRUISE_EFFORT = 0.14F;
        public static final float SPRINT_EFFORT = 0.90F;
        public static final float GLIDE_ENTER = 0.18F;
        public static final float FLAP_ENTER = 0.22F;
        public static final float SPRINT_ENTER = 0.80F;
        public static final float SPRINT_EXIT = 0.68F;
        public static final float EFFORT_RESPONSE = 0.20F;
        public static final float DIVE_POSE_PRIORITY_THRESHOLD = 0.10F;
        // Downward speed in blocks per tick for the wild flight animation.
        public static final double WILD_DIVE_START_DESCENT = 0.15D;
        public static final double WILD_DIVE_FULL_DESCENT = 1.50D;
        public static final float WILD_DIVE_ENTRY_RESPONSE = 0.40F;
        public static final float WILD_DESCENT_PITCH_DEGREES = 15.0F;
        public static final int MODE_SETTLE_TICKS = 6;
        public static final float FULL_FLAP_EFFORT = 0.50F;
        public static final int CRUISE_GLIDE_TICKS = 85;
        public static final int CRUISE_FLAP_TICKS = 60;
        public static final int CRUISE_FLAP_EXTRA_TICKS = 40;
        public static final float POSE_BLEND_RESPONSE = 0.30F;
        public static final float IDLE_BLEND_RESPONSE = 0.15F;
        private static final double FLAP_CYCLE_SECONDS = 1.6667D;
        private static final double SPRINT_CYCLE_SECONDS = 1.25D;
        private static final double IDLE_CYCLE_SECONDS = 1.6667D;
        public static final float FLAP_CYCLE_TICKS = (float) (FLAP_CYCLE_SECONDS * 20.0D);
        public static final float SPRINT_CYCLE_TICKS = (float) (SPRINT_CYCLE_SECONDS * 20.0D);
        public static final float IDLE_CYCLE_TICKS = (float) (IDLE_CYCLE_SECONDS * 20.0D);
        public static final int BLEND_ENTRY_TICKS = 6;
        public static final List<String> MOMENTUM_BONES = List.of(
                "heightController", "upperbody", "hip",
                "leftwing", "leftwingarm", "leftinnerphalanges", "leftmiddlephalanges",
                "leftmostmiddlephalanges", "leftouterphalanges",
                "rightwing", "rightwingarm", "rightinnerphalanges", "rightmiddlephalanges",
                "rightmostmiddlephalanges", "rightouterphalanges");
        public static final float MIN_AUDIBLE_WINGBEAT_WEIGHT = 0.25F;
        private static final float DIVE_WING_ARM_MAX_WEIGHT = 0.85F;
        public static final DragonFlightBlend.Profile BLEND_PROFILE = new DragonFlightBlend.Profile(
                GLIDE_ENTER, FULL_FLAP_EFFORT, SPRINT_EFFORT, POSE_BLEND_RESPONSE,
                FLAP_CYCLE_TICKS, SPRINT_CYCLE_TICKS, IDLE_BLEND_RESPONSE, IDLE_CYCLE_TICKS);
        public static final DragonFlightEffort.Profile PROFILE = new DragonFlightEffort.Profile(
                CRUISE_EFFORT, SPRINT_EFFORT, GLIDE_ENTER, FLAP_ENTER,
                SPRINT_ENTER, SPRINT_EXIT, EFFORT_RESPONSE, MODE_SETTLE_TICKS,
                CRUISE_GLIDE_TICKS, CRUISE_FLAP_TICKS, CRUISE_FLAP_EXTRA_TICKS, FULL_FLAP_EFFORT);
        public static final DragonFlightAnimationProfile ANIMATION_PROFILE = new DragonFlightAnimationProfile(
                PROFILE, BLEND_PROFILE,
                new DragonFlightAnimationProfile.Clips("animation.raevyx.fly_glide",
                        // Align the lowest wing poses when blending the keyed strokes.
                        DragonFlightAnimationProfile.Clip.keyframed("animation.raevyx.flap", 0.9583D / FLAP_CYCLE_SECONDS),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.raevyx.sprint_flap", 0.5833D / SPRINT_CYCLE_SECONDS),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.raevyx.fly_idle", 0.8333D / IDLE_CYCLE_SECONDS),
                        "raevyx_flap", "animation.raevyx.glide_down",
                        Map.of("leftwingarm", DIVE_WING_ARM_MAX_WEIGHT, "rightwingarm", DIVE_WING_ARM_MAX_WEIGHT)),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, AutonomousFlightBehaviour.CRUISE_SPEED),
                DIVE_POSE_PRIORITY_THRESHOLD, BLEND_ENTRY_TICKS, MIN_AUDIBLE_WINGBEAT_WEIGHT);

        private FlightAnimation() {
        }
    }

    public static final class Landing {
        public static final double APPROACH_SPEED = 3.6D;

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

    public static final class ThunderlanceAbility {
        public static final int AI_POST_BEAM_COOLDOWN_MIN_TICKS = 300;
        public static final int AI_POST_BEAM_COOLDOWN_MAX_TICKS = 400;
        public static final int AI_AIR_TARGET_COOLDOWN_MIN_TICKS = 160;
        public static final int AI_AIR_TARGET_COOLDOWN_MAX_TICKS = 240;
        public static final int AI_ABORTED_START_COOLDOWN_TICKS = 40;
        public static final float MAX_AIM_YAW_DEGREES = 40.0F;
        public static final float MAX_AIM_PITCH_DEGREES = 90.0F;
        public static final float AI_AIR_AIM_TURN_DEGREES = 12.0F;
        public static final double AI_AIR_FIRING_DISTANCE = 26.0D;
        public static final float AI_AIR_BODY_TURN_DEGREES = 12.0F;
        public static final float AI_BEAM_MERCY_HEALTH_FRACTION = 0.25F;
        public static final double AI_TARGET_HIT_RADIUS = 0.55D;
        public static final double RIDER_BEAM_RADIUS = 1.2D;
        public static final double AI_BEAM_RADIUS = 0.75D;
        public static final float DEFAULT_BEAM_DAMAGE = (float) Config.THUNDERLANCE_DAMAGE;

        public static final int STARTUP_TICKS = 20;
        public static final float ENERGY_COST_PER_TICK = 0.014f;

        public static final int RIDER_ACTIVE_TICKS = 400;
        public static final int AI_ACTIVE_TICKS = 80;
        public static final int COOLDOWN_TICKS = 0;

        public static final double PUSH_STRENGTH = 0.15D;
        public static final double LIFT_FORCE = 0.08D;

        public static final double RANGE = 64.0D;
        public static final double FALLBACK_REGEN_PER_TICK = 0.0025D;

        public static final int LIGHTNING_BEAM_START_SOUND_TICKS = 40;
        public static final int LIGHTNING_BEAM_STOP_SOUND_TICKS = 50;

        public static final float AIM_TURN_DEGREES = 9.0F;
        public static final double AIM_LEAD_TICKS = 0.0D;

        private ThunderlanceAbility() {
        }
    }

    public static final class VoltfangAbility {
        public static final float BASE_DAMAGE = (float) Config.VOLTFANG_DAMAGE;
        public static final double RANGE = 6.0;

        public static final double HITBOX_HALF_WIDTH = 3.75;
        public static final double HITBOX_HALF_HEIGHT = 3.4;
        public static final double HITBOX_FORWARD_OFFSET = 2.0;
        public static final int DEBUG_COLOR = 0x33D1FF;
        public static final int DEBUG_TICKS = 20;

        public static final int STARTUP_TICKS = 3;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 3;
        public static final int COOLDOWN_TICKS = 3;

        public static final int SOUND_TICKS = 50;

        private VoltfangAbility() {
        }
    }

    public static final class BreathPose {
        public static final int BLEND_IN_TICKS = 6;
        public static final int BLEND_OUT_TICKS = 8;
        public static final float AIM_RESPONSE = 0.45F;
        public static final float MAX_CORRECTION_DEGREES = 135.0F;
        public static final float NECK_1_WEIGHT = 0.25F;
        public static final float NECK_2_WEIGHT = 0.24F;
        public static final float NECK_3_WEIGHT = 0.32F;
        public static final float HEAD_WEIGHT = 0.38F;
        public static final DragonBreathPose.Profile PROFILE = new DragonBreathPose.Profile(
                BLEND_IN_TICKS, BLEND_OUT_TICKS, AIM_RESPONSE, MAX_CORRECTION_DEGREES, List.of(
                new DragonBreathPose.Joint("neck1Controller", NECK_1_WEIGHT),
                new DragonBreathPose.Joint("neck2Controller", NECK_2_WEIGHT),
                new DragonBreathPose.Joint("neck3Controller", NECK_3_WEIGHT),
                new DragonBreathPose.Joint("headController", HEAD_WEIGHT)));

        private BreathPose() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 16, 20, 36, 84, 4, 21);
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double WATER_CHASE_SPEED = 0.12D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class ChainLightningAbility {
        public static final float BITE_CHAIN_DAMAGE = 10.0F;
        public static final double BITE_CHAIN_RADIUS = 8.0D;
        public static final int BITE_CHAIN_JUMPS = 5;
        public static final float IMPACT_CHAIN_DAMAGE_MIN = 7.0F;
        public static final float IMPACT_CHAIN_DAMAGE_MAX = 15.0F;
        public static final double IMPACT_CHAIN_RADIUS = 12.0D;
        public static final int IMPACT_CHAIN_JUMPS = 4;

        public static final float BITE_CHAIN_FALLOFF = 0.75F;
        public static final int CHAIN_VISUAL_LIFETIME = 5;
        public static final float IMPACT_CHAIN_FALLOFF = 0.8F;

        private ChainLightningAbility() {
        }
    }

    public static final class ThunderfallAbility {
        public static final double MIN_IMPACT_SPEED = 1.45D;
        public static final double FULL_POWER_SPEED = 3.25D;
        public static final float BASE_DAMAGE = 8.0F;
        public static final float DAMAGE_PER_EXCESS_SPEED = 20.0F;
        public static final float MAX_DAMAGE = 40.0F;
        public static final double MIN_RADIUS = 7.0D;
        public static final double MAX_RADIUS = 12.0D;
        public static final double MIN_KNOCKBACK = 0.8D;
        public static final double MAX_KNOCKBACK = 2.0D;

        public static final int MIN_DIVE_TICKS = 8;
        public static final double MIN_DIVE_DROP = 12.0D;
        public static final int SONIC_RING_INTERVAL_TICKS = 3;

        public static final double MIN_VERTICAL_RADIUS = 3.0D;
        public static final double VERTICAL_RADIUS_SCALE = 0.6D;
        public static final double BASE_LIFT = 0.3D;
        public static final double LIFT_PER_POWER = 0.35D;

        private ThunderfallAbility() {
        }
    }

    public static final class Entity {
        public static final double GROUND_WALK_SPEED = 0.11D;
        public static final double GROUND_RUN_SPEED = 0.28D;
        public static final float TAMING_HEALTH_RATIO = 1.0F / 3.0F;
        public static final double BREED_PARTNER_RANGE = 8.0D;
        public static final double BREED_DISTANCE_SQR = 16.0D;
        public static final int GROUND_DODGE_DURATION_TICKS = 20;
        public static final int GROUND_DODGE_MOVEMENT_TICKS = 13;
        public static final double GROUND_DODGE_DISTANCE_BLOCKS = 20.0D;
        public static final int AIR_DODGE_DURATION_TICKS = 12;
        public static final int RIDER_DODGE_COOLDOWN_TICKS = 30;
        public static final int FLEX_COOLDOWN_TICKS = 120;
        public static final int FLEX_ANIMATION_TICKS = 73;
        public static final int FLEX_SOUND_TICKS = 80;
        public static final int SIT_IMPACT_TICK = (int) Math.round(1.08D * 20.0D);
        public static final ScreenShakeProfile SIT_SHAKE = new ScreenShakeProfile(35.0F, 0.25F, 14, 14);
        public static final int SIT_IDLE_TICKS = 84;
        public static final int SIT_IDLE_SOUND_TICKS = 97;
        public static final int SIT_YAWN_TICKS = 93;
        public static final int SIT_YAWN_SOUND_TICKS = 89;
        public static final int SELF_GROOM_TICKS = 86;
        public static final int SELF_GROOM_SOUND_TICKS = 100;
        public static final int SELF_GROOM_SHED_TICK = 38;
        public static final int FLEX_ROAR_START_TICK = 20;
        public static final int FLEX_ROAR_END_TICK = (int) Math.round(2.30D * 20.0D);
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, FLEX_ROAR_END_TICK - FLEX_ROAR_START_TICK, 20);
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, FLEX_ROAR_START_TICK, FLEX_ROAR_END_TICK, ROAR_RING);
        public static final int AI_DODGE_COOLDOWN_TICKS = 60;
        public static final double AIR_DODGE_DISTANCE_MULTIPLIER = 3.0D;
        public static final double DASH_NUDGE_DRAG = 0.9D;
        public static final double MOVE_CLIMB_BODY_SHARE = 10.0D;
        public static final float REACTIVE_HIT_DODGE_CHANCE = 0.35F;
        public static final int RIDER_LANDING_BLEND_DURATION = 5;
        public static final double BABY_MAX_HEALTH = 60.0D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 64.0D;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 1.0D;

        public static final int MIN_AMBIENT_DELAY = 200;
        public static final int MAX_AMBIENT_DELAY = 600;
        public static final float MODEL_SCALE = 1.0f;
        public static final int TAKEOFF_ANIMATION_TICKS = 29;
        public static final int SCENT_ASSESSMENT_TICKS = 129;
        public static final int LANDED_RECOVERY_TICKS = 38;
        public static final int COMBAT_LANDED_RECOVERY_TICKS = 8;
        public static final int AGGRO_TTL_TICKS = 200;
        public static final int DODGE_IFRAMES_TICKS = 8;
        public static final double DODGE_DISTANCE_BLOCKS = 10.0D;
        public static final float RIDER_KEY_PITCH_DEG = 25.0f;
        public static final float TAIL_BANK_FOLLOW_BLEND = 0.45F;

        private Entity() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double BITE_ONLY_PREY_RANGE = 1.35D;
        public static final double GORE_RANGE = 4.5D;
        public static final double BITE_RANGE = 3.0D;
        public static final double GROUND_REND_RANGE = 8.5D;
        public static final double GROUND_REND_MIN_RANGE = 3.4D;
        public static final int GROUND_REND_COOLDOWN_TICKS = 400;
        public static final int DAMAGE_MEMORY_TICKS = 30;
        public static final double DASH_MIN_RANGE = 8.0D;
        public static final double DASH_MAX_RANGE = 26.0D;
        public static final float BUDGET_REGEN_PER_TICK = 0.025F;
        public static final float DASH_COST = 0.62F;

        public static final double BEAM_MIN_GAP = 12.0D;
        public static final double BEAM_START_RANGE = RaevyxStatProfile.ThunderlanceAbility.RANGE * 0.85D;
        public static final int BEAM_DECISION_TICKS = 10;
        public static final int MODE_REEVALUATE_TICKS = 6;
        public static final float BEAM_COST = 0.25F;
        public static final int MOBILITY_LOCK_TICKS = 24;
        public static final int BEAM_LOCK_TICKS = 30;

        private GroundCombatBehaviour() {
        }
    }

    public static final class EarthSplitterAbility {
        public static final int COOLDOWN_TICKS = 32;
        public static final double AI_STEER_BACK_RANGE = 6.0D;
        public static final float RIDER_SURGE_SPEED = 2.0F;
        public static final float RIDER_RECOVERY_END_SPEED = 0.25F;
        public static final double AI_FORWARD_SPEED = 0.9D;
        public static final float HIT_DAMAGE = 5.0F;
        public static final double HIT_KNOCKBACK = 0.55D;
        public static final int HIT_COOLDOWN_TICKS = 5;

        public static final int STARTUP_TICKS = 24;
        public static final int ACTIVE_TICKS = 33;
        public static final int RECOVERY_TICKS = 21;
        public static final int GROUND_REND_SOUND_TICKS = 100;
        public static final int SLOWDOWN_START_TICKS = 36;
        public static final int STOP_TICKS = 60;
        public static final int GROUND_REND_TRAIL_END_TICKS = STOP_TICKS;
        public static final int FALLING_BLOCK_TICKS = STARTUP_TICKS;
        public static final int END_DUST_TICKS = STOP_TICKS;
        public static final double DUST_VIEW_DISTANCE = 128.0D;
        public static final double AI_RECOVERY_END_SPEED = RaevyxStatProfile.EarthSplitterAbility.AI_FORWARD_SPEED * (RaevyxStatProfile.EarthSplitterAbility.RIDER_RECOVERY_END_SPEED / RaevyxStatProfile.EarthSplitterAbility.RIDER_SURGE_SPEED);
        public static final float SUPERCHARGED_HIT_DAMAGE = RaevyxStatProfile.EarthSplitterAbility.HIT_DAMAGE * 2.0F;
        public static final float SUPERCHARGED_LIGHTNING_DAMAGE = SUPERCHARGED_HIT_DAMAGE - HIT_DAMAGE;

        public static final double BODY_HITBOX_INFLATE = 0.9D;
        public static final double MOUTH_HITBOX_INFLATE = 1.35D;

        public static final double BOLT_LINK_START_REACH = 1.1D;
        public static final double MAX_LINK_DISTANCE_SQR = 16.0D;
        public static final int BOLT_LIFETIME = 5;

        private EarthSplitterAbility() {
        }
    }

    public static final class ImpalerAbility {
        public static final float DEFAULT_GORE_DAMAGE = (float) Config.IMPALER_DAMAGE;
        public static final double GORE_RANGE = 4.0;

        public static final double HITBOX_FORWARD_OFFSET = 2.0;
        public static final int DEBUG_COLOR = 0xFFCC33;
        public static final int DEBUG_TICKS = 20;

        public static final int STARTUP_TICKS = 3;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 3;
        public static final int COOLDOWN_TICKS = 3;

        public static final double HITBOX_HORIZONTAL_INFLATE = GORE_RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = GORE_RANGE;

        public static final int SOUND_TICKS = 19;
        public static final float BASE_ARMOR_PENETRATION = 2.0f;
        public static final float BOOSTED_ARMOR_PENETRATION = 4.0f;
        public static final double BASE_KNOCKBACK = 1.4;
        public static final double BOOSTED_KNOCKBACK = 2.8;
        public static final float BASE_LIFT = 0.35f;
        public static final float BOOSTED_LIFT = 0.7f;

        private ImpalerAbility() {
        }
    }

    public static final class InteractionHandler {
        public static final double FALLBACK_TAMING_CHANCE_HEARTY = 33.3333D;
        public static final double FALLBACK_TAMING_CHANCE_MUTTON = 20.0D;
        public static final double FALLBACK_TAMING_CHANCE_PORKCHOP = 20.0D;
        public static final double FALLBACK_TAMING_CHANCE_BASE = 20.0D;

        private InteractionHandler() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", new Vec3(0.0D, 66.0D, -22.0D),
                new Vec3(0.0D, -0.595D, 0.55D))
                .withAnchorAdjustment(0.0D, 0.0D, -0.23125D)
                .withBoneLocator(0.0D, -3.0D, 0.0D));

        public static final double BASE_FLIGHT_SPEED_MULT = 4.0;
        public static final double SPRINT_FLIGHT_SPEED_MULT = 6.0;
        public static final double DRAG_NO_INPUT = 0.5;
        public static final double ASCEND_THRUST = 1.2D;
        public static final double DESCEND_THRUST = 1.0D;
        public static final double TERMINAL_VELOCITY = 1.5D;
        public static final double FLIGHT_ACCELERATION = 0.45D;
        public static final double DIVE_SPEED_MULTIPLIER = 3.0D;
        public static final double DIVE_ACCELERATION = 0.35D;

        private RiderController() {
        }
    }

    public static final class StormsWrathAbility {
        public static final float LIGHTNING_DAMAGE = 5.0F;

        public static final int STARTUP_TICKS = 6;
        public static final int ACTIVE_TICKS = 12;
        public static final int RECOVERY_TICKS = 12;
        public static final int COOLDOWN_TICKS = 30;
        public static final ScreenShakeProfile SCREEN_SHAKE = new ScreenShakeProfile(
                32.0F, 3.1F, STARTUP_TICKS + ACTIVE_TICKS + RECOVERY_TICKS, 0);
        public static final RoarVfxProfile ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, 0, SCREEN_SHAKE.durationTicks(), ROAR_RING);

        public static final double TARGET_SEARCH_RADIUS = 24.0D;
        public static final int MAX_TARGETS = 6;
        public static final int MAX_STRIKES = 6;
        public static final int MIN_MULTI_TARGET_STRIKES = 3;
        public static final int STRIKES_PER_TARGET = 2;
        public static final int SINGLE_TARGET_MIN_STRIKES = 2;
        public static final int SINGLE_TARGET_RANDOM_STRIKES = 2;
        public static final int SUPERCHARGED_STRIKE_MULTIPLIER = 2;
        public static final int STRIKE_INTERVAL_MIN_TICKS = 6;
        public static final int STRIKE_INTERVAL_RANDOM_TICKS = 6;
        public static final int DEBUFF_TICKS = 30;
        public static final int SLOWNESS_AMPLIFIER = 5;
        public static final int MAX_BLINDNESS_TICKS = 20;

        private StormsWrathAbility() {
        }
    }

    public static final class TempestAscendantAbility {
        public static final int DEFAULT_COOLDOWN_TICKS = 20 * 240;
        public static final int MIN_COOLDOWN_TICKS = 20;
        public static final int AIR_ANIMATION_TICKS = 123;
        public static final int AIR_TRANSITION_TICKS = 3;
        public static final int AIR_MOVEMENT_LOCK_TICKS = AIR_ANIMATION_TICKS + 2 * AIR_TRANSITION_TICKS;

        public static final int DEFAULT_SUPERCHARGE_TICKS = 20 * 60;
        public static final int MIN_SUPERCHARGE_TICKS = 20;

        public static final int RECOVERY_TICKS = 20;
        public static final int COOLDOWN_TICKS = 0;

        public static final double DEFAULT_DAMAGE_MULTIPLIER = 2.0D;

        public record ShakeWindow(float startTick, float endTick, ScreenShakeProfile profile) {
            public boolean contains(float tick) {
                return tick >= startTick && tick < endTick;
            }
        }

        public record CastTiming(int castTicks, float introTicks, int burstTicks, int soundTicks,
                                 ShakeWindow firstShake, ShakeWindow secondShake) {
            public float chargeTick() { return introTicks + burstTicks; }
            public float starFlashTick() { return introTicks - 7.0F; }
        }

        public static final CastTiming GROUND_TIMING = new CastTiming(104, 3.1667F * 20, 10, 144,
                shakeWindow(1.59F * 20, 2.67F * 20), shakeWindow(3.0F * 20, 4.60F * 20));
        public static final CastTiming AIR_TIMING = new CastTiming(110, 38.4F, 8, 150,
                shakeWindow(35, 110), null);

        private TempestAscendantAbility() {
        }

        public static CastTiming timingFor(boolean airCast) {
            return airCast ? AIR_TIMING : GROUND_TIMING;
        }

        private static ShakeWindow shakeWindow(float startTick, float endTick) {
            int duration = (int) Math.ceil(endTick) - (int) Math.ceil(startTick);
            return new ShakeWindow(startTick, endTick, new ScreenShakeProfile(64.0F, 4.0F, duration, duration));
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class FlashstepAbility {
        public static final float BASE_DAMAGE = (float) Config.FLASHSTEP_DAMAGE;

        public static final double HITBOX_FORWARD_WIDTH_FACTOR = 0.75D;
        public static final double BODY_HITBOX_INFLATE = 1.5D;
        public static final double FORWARD_HITBOX_INFLATE = 2.0D;
        public static final double KNOCKBACK_STRENGTH = 1.5D;
        public static final int HIT_INTERVAL_TICKS = 5;

        private FlashstepAbility() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double flyingSpeed = Config.FLYING_SPEED;
        double biteDamage = Config.VOLTFANG_DAMAGE;
        double lightningBeamDamage = Config.THUNDERLANCE_DAMAGE;
        double hornGoreDamage = Config.IMPALER_DAMAGE;
        double dashDamage = Config.FLASHSTEP_DAMAGE;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceMutton = Config.TAMING_CHANCE_MUTTON;
        double tamingChancePorkchop = Config.TAMING_CHANCE_PORKCHOP;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        double beamDrainPerTick = Config.THUNDERLANCE_DRAIN_PER_TICK;
        double beamRegenPerTick = Config.THUNDERLANCE_REGEN_PER_TICK;
        double summonStormCooldownTicks = Config.TEMPEST_ASCENDANT_COOLDOWN_TICKS;
        double summonStormSuperchargeTicks = Config.TEMPEST_ASCENDANT_SUPERCHARGE_TICKS;
        double summonStormSuperchargeDamageMultiplier = Config.TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER;
        double summonStormDurationTicks = Config.TEMPEST_ASCENDANT_DURATION_TICKS;
        boolean legacyTaming = Config.LEGACY_TAMING;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        double eggHatchTimeTicksThunder = Config.EGG_HATCH_TIME_TICKS_THUNDER;
        double tamingStunHealth = Config.TAMING_STUN_HEALTH;
        boolean diveLoopEnabled = Config.DIVE_LOOP_ENABLED;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "RAEVYX_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "RAEVYX_GROUND_RUN_SPEED");
                maxHealth = (double) configClass.getField("RAEVYX_MAX_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("RAEVYX_ARMOR").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_ARMOR").get(null));
                flyingSpeed = (double) configClass.getField("RAEVYX_FLYING_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_FLYING_SPEED").get(null));
                biteDamage = (double) configClass.getField("RAEVYX_VOLTFANG_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_VOLTFANG_DAMAGE").get(null));
                lightningBeamDamage = (double) configClass.getField("RAEVYX_THUNDERLANCE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_THUNDERLANCE_DAMAGE").get(null));
                hornGoreDamage = (double) configClass.getField("RAEVYX_IMPALER_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_IMPALER_DAMAGE").get(null));
                dashDamage = (double) configClass.getField("RAEVYX_FLASHSTEP_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_FLASHSTEP_DAMAGE").get(null));
                tamingChanceBase = (double) configClass.getField("RAEVYX_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TAMING_CHANCE_BASE").get(null));
                tamingChanceMutton = (double) configClass.getField("RAEVYX_TAMING_CHANCE_MUTTON").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TAMING_CHANCE_MUTTON").get(null));
                tamingChancePorkchop = (double) configClass.getField("RAEVYX_TAMING_CHANCE_PORKCHOP").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TAMING_CHANCE_PORKCHOP").get(null));
                tamingChanceHearty = (double) configClass.getField("RAEVYX_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TAMING_CHANCE_HEARTY").get(null));
                beamDrainPerTick = (double) configClass.getField("RAEVYX_THUNDERLANCE_DRAIN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_THUNDERLANCE_DRAIN_PER_TICK").get(null));
                beamRegenPerTick = (double) configClass.getField("RAEVYX_THUNDERLANCE_REGEN_PER_TICK").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_THUNDERLANCE_REGEN_PER_TICK").get(null));
                summonStormCooldownTicks = (double) configClass.getField("RAEVYX_TEMPEST_ASCENDANT_COOLDOWN_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TEMPEST_ASCENDANT_COOLDOWN_TICKS").get(null));
                summonStormSuperchargeTicks = (double) configClass.getField("RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_TICKS").get(null));
                summonStormSuperchargeDamageMultiplier = (double) configClass.getField("RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER").get(null));
                summonStormDurationTicks = (double) configClass.getField("RAEVYX_TEMPEST_ASCENDANT_DURATION_TICKS").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TEMPEST_ASCENDANT_DURATION_TICKS").get(null));
                legacyTaming = (boolean) configClass.getField("RAEVYX_LEGACY_TAMING").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_LEGACY_TAMING").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("RAEVYX_EGG_HATCH_TIME_TICKS_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_EGG_HATCH_TIME_TICKS_NORMAL").get(null));
                eggHatchTimeTicksThunder = (double) configClass.getField("RAEVYX_EGG_HATCH_TIME_TICKS_THUNDER").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_EGG_HATCH_TIME_TICKS_THUNDER").get(null));
                tamingStunHealth = (double) configClass.getField("RAEVYX_TAMING_STUN_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_TAMING_STUN_HEALTH").get(null));
                diveLoopEnabled = (boolean) configClass.getField("RAEVYX_DIVE_LOOP_ENABLED").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_DIVE_LOOP_ENABLED").get(null));
                aggressiveWild = (boolean) configClass.getField("RAEVYX_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("RAEVYX_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        Map<String, Double> extras = new HashMap<>();
        extras.put("taming_chance_base", tamingChanceBase);
        extras.put("taming_chance_mutton", tamingChanceMutton);
        extras.put("taming_chance_porkchop", tamingChancePorkchop);
        extras.put("taming_chance_hearty", tamingChanceHearty);
        extras.put("thunderlance_drain_per_tick", beamDrainPerTick);
        extras.put("thunderlance_regen_per_tick", beamRegenPerTick);
        extras.put("tempest_ascendant_cooldown_ticks", summonStormCooldownTicks);
        extras.put("tempest_ascendant_supercharge_ticks", summonStormSuperchargeTicks);
        extras.put("tempest_ascendant_supercharge_damage_multiplier", summonStormSuperchargeDamageMultiplier);
        extras.put("tempest_ascendant_duration_ticks", summonStormDurationTicks);
        extras.put("egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal);
        extras.put("egg_hatch_time_ticks_thunder", eggHatchTimeTicksThunder);
        extras.put("taming_stun_health", tamingStunHealth);

        extras.put("ground_walk_speed", walkSpeed);
        extras.put("ground_run_speed", runSpeed);
        return new DragonAttributeConfig(
                maxHealth,
                armor,
                flyingSpeed,
                Map.of(
                        "voltfang", DragonAbilityOverride.ofDamage(biteDamage),
                        "thunderlance", DragonAbilityOverride.ofDamage(lightningBeamDamage),
                        "impaler", DragonAbilityOverride.ofDamage(hornGoreDamage),
                        "flashstep", DragonAbilityOverride.ofDamage(dashDamage)
                ),
                extras,
                Map.of(
                        "legacy_taming", legacyTaming,
                        "dive_loop_enabled", diveLoopEnabled,
                        "aggressive_wild", aggressiveWild
                )
        );
    }
}
