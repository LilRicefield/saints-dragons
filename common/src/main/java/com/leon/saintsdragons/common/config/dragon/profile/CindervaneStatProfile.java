package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class CindervaneStatProfile {
    public static final class ElementalDamage {
        public static final DragonElementalDamage.Profile PROFILE = new DragonElementalDamage.Profile(Map.of(
                "kindle", DragonElement.FIRE,
                "martyrfall", DragonElement.FIRE,
                "magma_volley", DragonElement.FIRE), CindervaneAbilityNames.LEGACY_ABILITIES);

        private ElementalDamage() {
        }
    }

    public static final class FlightAnimation {
        public static final DragonFlightWakeProfile WATER_WAKE = new DragonFlightWakeProfile(3.0D, 8.0D, 0.90F, 0.22F);
        public static final float CRUISE_EFFORT = 0.14F;
        public static final float SPRINT_EFFORT = 0.90F;
        public static final float GLIDE_ENTER = 0.18F;
        public static final float FLAP_ENTER = 0.22F;
        public static final float SPRINT_ENTER = 0.80F;
        public static final float SPRINT_EXIT = 0.68F;
        public static final float EFFORT_RESPONSE = 0.20F;
        public static final float DIVE_POSE_PRIORITY_THRESHOLD = 0.10F;
        public static final int MODE_SETTLE_TICKS = 6;
        public static final float FULL_FLAP_EFFORT = 0.50F;
        // Fixed glide interval, then a base flapping duration plus a random extension per burst
        public static final int CRUISE_GLIDE_TICKS = 85;
        public static final int CRUISE_FLAP_TICKS = 60;
        public static final int CRUISE_FLAP_EXTRA_TICKS = 40;
        public static final float POSE_BLEND_RESPONSE = 0.30F;
        public static final float IDLE_BLEND_RESPONSE = 0.15F;
        private static final double FLAP_CYCLE_SECONDS = 2.0833D;
        private static final double SPRINT_CYCLE_SECONDS = 1.6667D;
        public static final float IDLE_CYCLE_TICKS = 360.0F / 120.0F * 20.0F;
        public static final float FLAP_CYCLE_TICKS = (float) (FLAP_CYCLE_SECONDS * 20.0D);
        public static final float SPRINT_CYCLE_TICKS = (float) (SPRINT_CYCLE_SECONDS * 20.0D);
        public static final int BLEND_ENTRY_TICKS = 6;
        public static final List<String> MOMENTUM_BONES = List.of(
                "heightController",
                "leftwing", "leftforearm", "lefthand",
                "leftmostinnerphalanges", "leftmostouterphalanges", "leftfinger",
                "rightwing", "rightforearm", "righthand",
                "rightmostinnerphalanges", "rightmostouterphalanges", "rightfinger");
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
                new DragonFlightAnimationProfile.Clips("animation.cindervane.fly_glide",
                        DragonFlightAnimationProfile.Clip.keyframed("animation.cindervane.flap", 1.0833D / FLAP_CYCLE_SECONDS),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.cindervane.sprint_flap", 0.8333D / SPRINT_CYCLE_SECONDS),
                        // Idle's arm sine has the opposite sign; shift half a cycle to align the upper wing pose
                        DragonFlightAnimationProfile.Clip.procedural("animation.cindervane.fly_idle", 360.0D / 120.0D * 20.0D, 270.0D / 120.0D * 20.0D),
                        "cindervane_flap", "animation.cindervane.glide_down"),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, AutonomousFlightBehaviour.CRUISE_SPEED),
                DIVE_POSE_PRIORITY_THRESHOLD, BLEND_ENTRY_TICKS, MIN_AUDIBLE_WINGBEAT_WEIGHT);

        private FlightAnimation() {
        }
    }

    private CindervaneStatProfile() {
    }

    public static final class Vision {
        public static final double RANGE = 56.0D;
        public static final double NEAR_DISTANCE = 10.0D;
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
        public static final boolean FAVORS_RANGED = false;
        public static final double ATTACK_RADIUS = 12.0D;
        public static final double ATTACK_HEIGHT = 6.0D;
        public static final double BITE_RANGE = 3.0D;
        public static final double PASS_LENGTH = 12.0D;
        public static final int BITE_INTERVAL_TICKS = 80;
        public static final DragonWaterCombatProfile PROFILE = new DragonWaterCombatProfile(
                AQUATIC, FAVORS_RANGED, ATTACK_RADIUS, ATTACK_HEIGHT, BITE_RANGE, PASS_LENGTH, BITE_INTERVAL_TICKS);

        private WaterSurfaceCombat() {
        }
    }

    public static final class Config {
        public static final double MAX_HEALTH = 80.0D;
        public static final double ARMOR = 4.0D;
        public static final double FLYING_SPEED = 0.60D;
        public static final double BITE_DAMAGE = 12.0D;
        public static final double TWIN_FANG_DAMAGE = 15.0D;
        public static final double RAKING_TALONS_HIT1_DAMAGE = 5.0D;
        public static final double RAKING_TALONS_HIT2_DAMAGE = 7.0D;
        public static final double MAGMA_VOLLEY_DAMAGE = 20.0D;
        public static final double MAGMA_VOLLEY_COOLDOWN_SECONDS = 20.0D;
        public static final double KINDLE_DAMAGE = 3.0D;
        public static final double TAMING_CHANCE_BASE = 25.0D;
        public static final double TAMING_CHANCE_CHICKEN = 33.3333D;
        public static final double TAMING_CHANCE_HEARTY = 50.0D;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 12000.0D;
        public static final double MARTYRFALL_DAMAGE = 200.0D;
        public static final double MARTYRFALL_SELF_DAMAGE_ON_CRASH = 40.0D;
        public static final boolean AGGRESSIVE_WILD = false;

        private Config() {
        }
    }

    public static final class AirCombatMovementBehaviour {
        public static final double BITE_RANGE = 5.75D;
        public static final double DOUBLE_BITE_RANGE = 5.25D;
        public static final double FIRE_BODY_RANGE = 3.5D;
        public static final double FIRE_BODY_EXIT_RANGE = 11.0D;
        public static final double CHASE_HEIGHT_OFFSET = 0.5D;
        public static final double CHASE_SPEED = 2.3D;
        public static final double DIVE_CHASE_SPEED = 3.5D;
        public static final double DIVE_CHASE_MIN_HEIGHT_ADVANTAGE = 7.0D;
        public static final double DIVE_CHASE_MAX_HORIZONTAL_DISTANCE = 42.0D;
        public static final int POST_ABILITY_CHASE_TICKS = 8;

        public static final double MELEE_FACING_DOT = 0.25D;
        public static final double BITE_APPROACH_DISTANCE = 3.5D;
        public static final int DECISION_INTERVAL_TICKS = 6;
        public static final int FIRE_BODY_MIN_TICKS = 60;
        public static final int FIRE_BODY_MAX_TICKS = 160;

        private AirCombatMovementBehaviour() {
        }
    }

    public static final class AutonomousFlightBehaviour {
        public static final double CRUISE_SPEED = 1.25D;
        public static final double AUTONOMOUS_DIVE_SPEED = 2.2D;

        private AutonomousFlightBehaviour() {
        }
    }

    public static final class Landing {
        public static final double APPROACH_SPEED = 2.2D;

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

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = (float) Config.BITE_DAMAGE;
        public static final double RANGE = 4;
        public static final double AIR_RANGE_BONUS = 0.6;

        public static final double HITBOX_FORWARD_OFFSET = 5.0;
        public static final int DEBUG_COLOR = 0xFF5533;
        public static final int DEBUG_TICKS = 20;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 5;
        public static final int COOLDOWN_TICKS = 15;

        public static final double GROUND_LIFT = 0.05;
        public static final double AERIAL_OR_SWIM_LIFT = 0.15;
        public static final double PUSH_STRENGTH = 0.3;

        public static final double HITBOX_HORIZONTAL_INFLATE = RANGE;
        public static final double HITBOX_VERTICAL_INFLATE = RANGE;

        public static final int SOUND_TICKS = 25;

        private BiteAbility() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 22, 14, 28, 60, 3, 26);
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double WATER_CHASE_SPEED = 0.12D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class TwinFangAbility {
        public static final float BASE_DAMAGE_PER_BITE = (float) Config.TWIN_FANG_DAMAGE;

        public static final int ANIMATION_TICKS = 16;
        public static final int SOUND_TICKS = 20;

        public static final int RECOVERY_TICKS = 4;
        public static final int COOLDOWN_TICKS = 20;
        public static final int FIRST_HIT_TICK = 4;
        public static final int SECOND_HIT_TICK = 11;

        private TwinFangAbility() {
        }
    }

    public static final class Spawn {
        public static final double HOME_GUARD_RADIUS = 192.0D;
        public static final float MEADOW_CHANCE_SCALE = 0.25F;

        private Spawn() {
        }
    }

    public static final class Entity {
        public static final double BABY_MAX_HEALTH = 40.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final int RIDER_LANDING_BLEND_DURATION = 3;
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 2500.0D;
        public static final double PACK_SEARCH_RADIUS = 48.0D;
        public static final int FLEX_COOLDOWN_TICKS = 120;
        public static final int FLEX_SOUND_TICKS = 83;
        public static final int FLEX_ROAR_START_TICK = (int) Math.round(1.26D * 20.0D);
        public static final int FLEX_ROAR_END_TICK = 3 * 20;
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, FLEX_ROAR_END_TICK - FLEX_ROAR_START_TICK, 20);
        private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(1.5F, 0.62F, 4.0F);
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, FLEX_ROAR_START_TICK, FLEX_ROAR_END_TICK, ROAR_RING);
        public static final double GROUND_WALK_SPEED = 0.12D;
        public static final double GROUND_RUN_SPEED = 0.23D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 64.0D;

        public static final int LANDED_RECOVERY_TICKS = 34;
        public static final int TAKEOFF_ANIMATION_TICKS = 23;
        public static final int MAX_PACK_SIZE = 4;
        public static final int MIN_AMBIENT_DELAY = 180;
        public static final int MAX_AMBIENT_DELAY = 420;
        public static final int FLEX_CONTROL_LOCK_TICKS = 69;
        public static final float RIDER_KEY_PITCH_DEG = 25.0f;
        public static final float TAIL_BANK_FOLLOW_BLEND = 0.45F;

        private Entity() {
        }
    }

    public static final class FireballVolleyAbility {
        public static final double DEFAULT_COOLDOWN_SECONDS = 20.0D;
        public static final double VELOCITY_DOWN = -0.15D;
        public static final double VELOCITY_FORWARD = 0.55D;
        public static final double MAGMA_IMPACT_RADIUS = 7.0D;
        public static final float DEFAULT_IMPACT_DAMAGE = (float) Config.MAGMA_VOLLEY_DAMAGE;

        public static final int MAX_VOLLEYS = 3;
        public static final int BLOCKS_PER_VOLLEY = 3;
        public static final int VOLLEY_INTERVAL_TICKS = 10;
        public static final int ACTIVE_DURATION_TICKS = VOLLEY_INTERVAL_TICKS * (MAX_VOLLEYS - 1) + 1;
        public static final int MAGMA_BLOCK_LIFETIME = 200;
        public static final double SPAWN_FORWARD_OFFSET = 5.0D;
        public static final double SPAWN_VERTICAL_OFFSET = 1.5D;

        public static final int STARTUP_TICKS = 3;
        public static final int RECOVERY_TICKS = 5;
        public static final int COOLDOWN_TICKS = 0;

        public static final int SOUND_TICKS = 66;

        private FireballVolleyAbility() {
        }
    }

    public static final class KindleAbility {
        public static final double AURA_RADIUS = 3.5D;
        public static final float BASE_DAMAGE = (float) Config.KINDLE_DAMAGE;
        public static final double COOKING_RADIUS = 3.5D;
        public static final int ALLY_DAMAGE_RESIST_TICKS = 40;

        public static final double AURA_VERTICAL = 2.5D;
        public static final int FIRE_SECONDS = 4;
        public static final int ALLY_FIRE_RESIST_TICKS = 60;

        public static final int STARTUP_TICKS = 1;
        public static final int ACTIVE_TICKS = 1000;
        public static final int COOLDOWN_TICKS = 40;

        public static final double PUSH_STRENGTH = 0.15D;
        public static final double LIFT_FORCE = 0.05D;
        public static final double ALLY_HORIZONTAL_INFLATE = 1.5D;
        public static final double ALLY_VERTICAL_INFLATE = 0.75D;
        public static final int ALLY_DAMAGE_RESIST_AMPLIFIER = 4;
        public static final int IGNITION_SAMPLES_PER_TICK = 6;
        public static final float IGNITION_CHANCE = 0.12F;

        private KindleAbility() {
        }
    }

    public static final class MartyrfallAbility {
        public static final float EXPLOSION_RADIUS = 15.0F;
        public static final double IMPRINT_RADIUS = 9.0D;
        public static final float EXPLOSION_DAMAGE = (float) Config.MARTYRFALL_DAMAGE;
        public static final float SELF_DAMAGE_ON_CRASH = 40.0F;
        public static final double CRASH_MIN_DROP = 7.0D;
        public static final double IMPRINT_DEPTH_FACTOR = 0.6D;

        private MartyrfallAbility() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double MELEE_STOP_RANGE = 5.0D;
        public static final double BITE_RANGE = 4.5D;
        public static final double DOUBLE_BITE_RANGE = 4.75D;
        public static final double SLASH_GRAB_MIN_RANGE = 2.0D;
        public static final double SLASH_GRAB_MAX_RANGE = 6.25D;
        public static final double BOMBARDMENT_MIN_RANGE = 8.0D;
        public static final double BOMBARDMENT_MAX_RANGE = 32.0D;
        public static final double FIRE_BODY_POINT_BLANK_RANGE = 3.25D;
        public static final double FIRE_BODY_GROUP_RANGE = 6.5D;
        public static final double FIRE_BODY_EXIT_RANGE = 11.0D;
        public static final int INITIAL_CHASE_COMMIT_TICKS = 12;
        public static final int RETREAT_CHASE_COMMIT_TICKS = 18;
        public static final int POST_ABILITY_CHASE_COMMIT_TICKS = 8;

        public static final double CLOSE_FACING_DOT = 0.35D;
        public static final double BOMBARDMENT_FACING_DOT = 0.55D;
        public static final int DECISION_INTERVAL_TICKS = 6;
        public static final int FIRE_BODY_MIN_TICKS = 60;
        public static final int FIRE_BODY_MAX_TICKS = 180;
        public static final float COMBAT_TURN_DEGREES_PER_TICK = 12.0F;

        private GroundCombatBehaviour() {
        }
    }

    public static final class PackFlightCoordinator {
        public static final int UPDATE_INTERVAL_TICKS = 4;
        public static final int SLOT_CLEANUP_INTERVAL_TICKS = 20;
        public static final double SLOT_LATERAL_SPACING = 7.0D;
        public static final double SLOT_TRAILING_DISTANCE = 10.0D;
        public static final double SLOT_ROW_SPACING = 8.0D;
        public static final double SLOT_HEIGHT = 1.5D;
        public static final double SLOT_DEADBAND = 1.5D;
        public static final double SLOT_CORRECTION_GAIN = 0.065D;
        public static final double MAX_SLOT_CORRECTION_SPEED = 0.75D; // fraction of flight speed
        public static final double MAX_SPEED_MODIFIER = 1.65D;
        public static final double MIN_FORWARD_SPEED_FRACTION = 0.2D;
        public static final double CATCH_UP_SPEED_MODIFIER = MAX_SPEED_MODIFIER;
        public static final double CATCH_UP_START_DISTANCE = 18.0D;
        public static final double CATCH_UP_END_DISTANCE = 10.0D;
        public static final float HEADING_TURN_DEGREES_PER_TICK = 3.0F;
        public static final double LEADER_VELOCITY_BLEND = 0.2D;
        public static final double LOOK_AHEAD_TICKS = 20.0D;
        public static final double SEPARATION_RANGE = 8.0D;
        public static final double SEPARATION_PADDING = 2.0D;
        public static final double MAX_SEPARATION_SPEED = 0.5D; // fraction of flight speed

        private PackFlightCoordinator() {
        }
    }

    public static final class RiderController {
        // Both passenger bones share the same neutral translation from the model to the saddle.
        private static final double SADDLE_UP = 26.0D / 16.0D;
        private static final double SADDLE_FORWARD = 13.0D / 16.0D;
        public static final List<DragonSeatDefinition> SEATS = List.of(
                DragonSeatDefinition.fromModel("passengerBone1", "passengerSeat0",
                        new Vec3(0.0D, 14.31076D, -10.35071D), new Vec3(0.0D, -0.5194225D, 0.459419375D))
                        .withAnchorAdjustment(0.0D, SADDLE_UP, SADDLE_FORWARD)
                        .withBoneLocator(0.0D, -3.0D, 0.0D),
                DragonSeatDefinition.fromModel("passengerBone2", "passengerSeat1",
                        new Vec3(0.0D, 14.31076D, 2.38929D), new Vec3(0.0D, -0.5194225D, 0.913169375D))
                        .withAnchorAdjustment(0.0D, SADDLE_UP, SADDLE_FORWARD)
                        .withBoneLocator(0.0D, -3.0D, 0.0D));

        public static final double BASE_FLIGHT_SPEED_MULT = 3.0;
        public static final double SPRINT_FLIGHT_SPEED_MULT = 4.0;
        public static final double DRAG_NO_INPUT = 0.45;
        public static final double ASCEND_THRUST = 0.45D;
        public static final double DESCEND_THRUST = 0.85D;
        public static final double TERMINAL_VELOCITY = 1.2D;
        public static final double FLIGHT_ACCELERATION = 0.35D;
        public static final double DIVE_SPEED_MULTIPLIER = 2.75D;
        public static final double DIVE_ACCELERATION = 0.30D;

        private RiderController() {
        }
    }

    public static final class RakingTalonsAbility {
        public static final float DEFAULT_DAMAGE_HIT_1 = (float) Config.RAKING_TALONS_HIT1_DAMAGE;
        public static final float DEFAULT_DAMAGE_HIT_2 = (float) Config.RAKING_TALONS_HIT2_DAMAGE;
        public static final double GRAB_SEARCH_RADIUS = 3.00D;

        public static final int DEFAULT_HIT_1_TICK = 16;
        public static final int DEFAULT_DISMOUNT_TICK = 26;
        public static final int DEFAULT_MOUNT_TICK = 16;
        public static final int DEFAULT_ANIMATION_TICKS = 35;
        public static final double RELEASE_DROP_Y = -0.65D;
        public static final double GRAB_SIDE_OFFSET = 1.60D;
        public static final double GRAB_FORWARD_OFFSET = 5.25D;
        public static final double GRAB_VERTICAL_OFFSET = 1.15D;
        public static final double DEFAULT_MAX_TARGET_WIDTH = 4.30D;
        public static final double DEFAULT_MAX_TARGET_HEIGHT = 4.30D;

        public static final int RECOVERY_TICKS = 5;
        public static final int COOLDOWN_TICKS = 7;

        public static final int SOUND_TICKS = 40;

        private RakingTalonsAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;
        public static final double PACK_ASSIST_RANGE = 36.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class FireballEffect {
        public static final double COLLISION_INFLATE = 0.75D;
        public static final float HITBOX_WIDTH = 0.98F;
        public static final float HITBOX_HEIGHT = 0.98F;
        public static final int FIRE_SECONDS = 4;
        public static final float DIRECT_HIT_DAMAGE_FRACTION = 0.5F;

        private FireballEffect() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double flyingSpeed = Config.FLYING_SPEED;
        double biteDamage = Config.BITE_DAMAGE;
        double doubleBiteDamage = Config.TWIN_FANG_DAMAGE;
        double slashGrabHit1Damage = Config.RAKING_TALONS_HIT1_DAMAGE;
        double slashGrabHit2Damage = Config.RAKING_TALONS_HIT2_DAMAGE;
        double magmaVolleyDamage = Config.MAGMA_VOLLEY_DAMAGE;
        double magmaVolleyCooldownSeconds = Config.MAGMA_VOLLEY_COOLDOWN_SECONDS;
        double fireBodyDamage = Config.KINDLE_DAMAGE;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceChicken = Config.TAMING_CHANCE_CHICKEN;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        double fireBodyExplosionDamage = Config.MARTYRFALL_DAMAGE;
        double fireBodySelfDamageOnCrash = Config.MARTYRFALL_SELF_DAMAGE_ON_CRASH;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "CINDERVANE_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "CINDERVANE_GROUND_RUN_SPEED");
                maxHealth = (double) configClass.getField("CINDERVANE_MAX_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("CINDERVANE_ARMOR").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_ARMOR").get(null));
                flyingSpeed = (double) configClass.getField("CINDERVANE_FLYING_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_FLYING_SPEED").get(null));
                biteDamage = (double) configClass.getField("CINDERVANE_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_BITE_DAMAGE").get(null));
                doubleBiteDamage = (double) configClass.getField("CINDERVANE_TWIN_FANG_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_TWIN_FANG_DAMAGE").get(null));
                slashGrabHit1Damage = (double) configClass.getField("CINDERVANE_RAKING_TALONS_HIT1_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_RAKING_TALONS_HIT1_DAMAGE").get(null));
                slashGrabHit2Damage = (double) configClass.getField("CINDERVANE_RAKING_TALONS_HIT2_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_RAKING_TALONS_HIT2_DAMAGE").get(null));
                magmaVolleyDamage = (double) configClass.getField("CINDERVANE_MAGMA_VOLLEY_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_MAGMA_VOLLEY_DAMAGE").get(null));
                magmaVolleyCooldownSeconds = (double) configClass.getField("CINDERVANE_MAGMA_VOLLEY_COOLDOWN_SECONDS").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_MAGMA_VOLLEY_COOLDOWN_SECONDS").get(null));
                fireBodyDamage = (double) configClass.getField("CINDERVANE_KINDLE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_KINDLE_DAMAGE").get(null));
                tamingChanceBase = (double) configClass.getField("CINDERVANE_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_TAMING_CHANCE_BASE").get(null));
                tamingChanceChicken = (double) configClass.getField("CINDERVANE_TAMING_CHANCE_CHICKEN").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_TAMING_CHANCE_CHICKEN").get(null));
                tamingChanceHearty = (double) configClass.getField("CINDERVANE_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_TAMING_CHANCE_HEARTY").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("CINDERVANE_EGG_HATCH_CHANCE_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_EGG_HATCH_CHANCE_NORMAL").get(null));
                fireBodyExplosionDamage = (double) configClass.getField("CINDERVANE_MARTYRFALL_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_MARTYRFALL_DAMAGE").get(null));
                fireBodySelfDamageOnCrash = (double) configClass.getField("CINDERVANE_MARTYRFALL_SELF_DAMAGE_ON_CRASH").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_MARTYRFALL_SELF_DAMAGE_ON_CRASH").get(null));
                aggressiveWild = (boolean) configClass.getField("CINDERVANE_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("CINDERVANE_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        return new DragonAttributeConfig(
                maxHealth,
                armor,
                flyingSpeed,
                Map.of(
                        "bite", DragonAbilityOverride.ofDamage(biteDamage),
                        "twin_fang", DragonAbilityOverride.ofDamage(doubleBiteDamage),
                        "raking_talons_hit1", DragonAbilityOverride.ofDamage(slashGrabHit1Damage),
                        "raking_talons_hit2", DragonAbilityOverride.ofDamage(slashGrabHit2Damage),
                        "magma_volley", DragonAbilityOverride.ofDamage(magmaVolleyDamage),
                        "kindle", DragonAbilityOverride.ofDamage(fireBodyDamage)
                ),
                Map.of(
                        "ground_walk_speed", walkSpeed,
                        "ground_run_speed", runSpeed,
                        "taming_chance_base", tamingChanceBase,
                        "taming_chance_chicken", tamingChanceChicken,
                        "taming_chance_hearty", tamingChanceHearty,
                        "egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal,
                        "magma_volley_cooldown_seconds", magmaVolleyCooldownSeconds,
                        "martyrfall_damage", fireBodyExplosionDamage,
                        "martyrfall_self_damage_on_crash", fireBodySelfDamageOnCrash
                ),
                Map.of("aggressive_wild", aggressiveWild)
        );
    }
}
