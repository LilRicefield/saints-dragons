package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowOwnerBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressionProfile;
import com.leon.saintsdragons.server.ai.DragonFlightBehaviorProfile;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonRiderFlightSettings;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class SylvestriaStatProfile {
    private SylvestriaStatProfile() {
    }

    public static final class Entity {
        public static final double GROUND_WALK_SPEED = 0.11D;
        public static final float GROUND_PROWL_SPEED_MULTIPLIER = 0.6F;
        public static final double GROUND_RUN_SPEED = 0.35D;
        public static final double MAX_HEALTH = 160.0D;
        public static final double ARMOR = 4.0D;
        public static final double BABY_HEALTH_MULTIPLIER = 0.7D;
        public static final double BABY_ARMOR = 0.0D;
        public static final float BABY_HITBOX_SCALE = 0.5F;
        public static final float MALE_HITBOX_SCALE = 0.85F;
        public static final double FLYING_SPEED = 0.75D;
        public static final double FOLLOW_RANGE = 48.0D;
        public static final float STEP_HEIGHT = 1.0F;
        public static final float FEMALE_MODEL_SCALE = 1.0F;
        public static final float MALE_MODEL_SCALE = 0.78F;
        public static final double PREFERRED_FLIGHT_ALTITUDE = 28.0D;
        public static final int TAKEOFF_ANIMATION_TICKS = 23;
        public static final int SIT_DOWN_ANIMATION_TICKS = 40;
        public static final int SIT_UP_ANIMATION_TICKS = 40;
        public static final int FALL_ASLEEP_ANIMATION_TICKS = 40;
        public static final int WAKE_UP_ANIMATION_TICKS = 40;
        public static final int LANDED_ANIMATION_TICKS = 21;
        public static final int DEATH_ANIMATION_TICKS = 23;
        public static final int EAT_ANIMATION_TICKS = 28;
        public static final int BABY_EAT_ANIMATION_TICKS = 13;
        public static final float FEED_HEAL = 10.0F;

        private Entity() {
        }
    }

    public static final class Egg {
        public static final int MAX_HATCH_TICKS = 20 * 60 * 15;

        private Egg() {
        }
    }

    public static final class Harvesting {
        public static final int HORN_COUNT = 2;
        public static final int FEMALE_MOSS_COUNT = 10;
        public static final int MALE_MOSS_COUNT = 6;

        private Harvesting() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 14, 12, 26, 54, 4, 19);
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double BREED_SPEED = 1.0D;
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 16.0D;
        public static final int MELEE_CADENCE_TICKS = 20;
        public static final int COMBAT_LANDING_RETRY_TICKS = 10;
        public static final float COMBAT_TURN_DEGREES = 30.0F;
        public static final float COMBAT_FACING_TOLERANCE = 15.0F;
        public static final double COMBAT_MIN_APPROACH_RANGE = 0.5D;
        public static final double FLARE_APPROACH_BUFFER = 1.0D;
        public static final double CLAW_APPROACH_BUFFER = 0.25D;
        public static final int GROUND_WANDER_INTERVAL = 160;
        public static final int WILD_GROUND_WANDER_INTERVAL = 60;
        public static final int WILD_GROUND_WANDER_ATTEMPTS = 4;
        public static final DragonFollowOwnerBehaviour.Config OWNER_FOLLOW =
                DragonFollowOwnerBehaviour.Config.withStandardGround(30.0D, 10.0D, 2.5D, 4.0D);

        private Brain() {
        }
    }

    public static final class Wild {
        public static final int OBSERVATION_INTERVAL_TICKS = 5;
        public static final double APEX_FEAR_RANGE = 40.0D;
        public static final double PLAYER_FEAR_RANGE = 14.0D;
        public static final double PROJECTILE_ALARM_RANGE = 12.0D;
        public static final int THREAT_MEMORY_TICKS = 200;
        public static final int RETREAT_MIN_TICKS = 60;
        public static final int RETREAT_MAX_TICKS = 240;
        public static final int RETREAT_REPATH_TICKS = 20;
        public static final double RETREAT_DISTANCE = 18.0D;
        public static final double FLARE_DISTANCE = 10.0D;
        public static final double WARN_DISTANCE = 14.0D;
        public static final double WARN_FLARE_DISTANCE = 10.0D;
        public static final int WARN_ANIMATION_TICKS = 40;
        public static final int WARN_TRANSITION_TICKS = 1;
        public static final float WARN_SOUND_VOLUME = 1.2F;
        public static final int WARN_COOLDOWN_TICKS = 20 * 30;
        public static final float WARN_TRUST_LIMIT = 0.25F;
        public static final int TAME_CALM_TICKS = 100;
        public static final int TAME_WINDOW_TICKS = 600;
        public static final int TAME_FEED_INTERVAL_TICKS = 40;
        public static final int THROWN_FOOD_MAX_AGE_TICKS = 20 * 30;
        public static final double THROWN_FOOD_EAT_RANGE = 2.0D;
        public static final int TAME_MAX_SCARES = 3;
        public static final int TAME_RETRY_TICKS = 200;
        public static final double TAME_CHANCE_BASE = 20.0D;
        public static final double TAME_CHANCE_HEARTY = 33.3333D;
        public static final int TAME_PROGRESS_MEMORY_TICKS = 2400;
        public static final double TAME_NOTICE_RANGE = 16.0D;
        public static final double TAME_NOTICE_VERTICAL_RANGE = 4.0D;
        public static final int HUNT_START_HUNGER = 60;
        public static final int HUNGER_DECAY_INTERVAL_TICKS = 1200;
        public static final int HUNT_ASSESS_TICKS = 40;
        public static final int HUNT_PROGRESS_TIMEOUT_TICKS = 200;
        public static final int HUNT_RETRY_TICKS = 600;
        public static final int HUNT_MAX_GROUP_SIZE = 2;
        public static final double HUNT_COMPANION_RADIUS = 10.0D;
        public static final double HUNT_RUSH_DISTANCE = 9.0D;
        public static final float HUNT_LOOK_TURN_DEGREES = 30.0F;
        public static final int HUNT_ATTACK_CADENCE_TICKS = 20;
        public static final double HUNT_GROUND_ARRIVAL_RADIUS = 2.0D;
        public static final double HUNT_AIR_SPEED = 0.6D;
        public static final double HUNT_AIR_CLEARANCE = 0.75D;
        public static final double HUNT_AIR_MIN_CLEARANCE = 0.25D;
        public static final double HUNT_AIR_TARGET_PADDING = 0.5D;
        public static final double HUNT_AIR_ARRIVAL_RADIUS = 0.15D;
        public static final int HUNT_AIR_REPATH_TICKS = 5;
        public static final float FOOD_BASE_DESIRE = 0.45F;
        public static final float FOOD_HUNGER_DESIRE = 0.5F;
        public static final float PERCH_BASE_DESIRE = 0.35F;
        public static final float PERCH_SLEEP_DESIRE = 0.2F;
        public static final float PERCH_HUNGER_PENALTY = 0.2F;
        public static final int FOOD_SCAN_INTERVAL_TICKS = 5;
        public static final int FOOD_MEMORY_TICKS = 80;
        public static final int FOOD_SEARCH_INTERVAL_TICKS = 20;
        public static final int FOOD_SEARCH_MAX_TICKS = 200;
        public static final int FOOD_SEARCH_RANGE = 16;
        public static final int FOOD_SEARCH_HEIGHT = 16;
        public static final int HUNTING_GROUND_RADIUS = 32;
        public static final int HUNTING_GROUND_MEMORY_TICKS = 20 * 30;
        public static final int BERRY_SCAN_INTERVAL_TICKS = 30;
        public static final int BERRY_SCAN_RADIUS = 12;
        public static final int BERRY_SCAN_HEIGHT = 5;
        public static final int BERRY_SCAN_DEPTH_FROM_AIR = Mth.ceil(Entity.PREFERRED_FLIGHT_ALTITUDE) + BERRY_SCAN_HEIGHT;
        public static final double BERRY_EAT_RANGE = 3.0D;
        public static final double BERRY_WALK_ONLY_RANGE = 16.0D;
        public static final int FOOD_MOVEMENT_STALL_TICKS = 80;
        public static final int FOOD_FLIGHT_RETRY_TICKS = 200;
        public static final int FOOD_FLIGHT_MAX_TICKS = 200;
        public static final double FOOD_WATER_SPEED = 0.25D;

        private Wild() {
        }
    }

    public static final class Impressions {
        public static final double PERSONAL_SPACE = 6.0D;
        public static final float APPROACH_ALARM = 0.05F;
        public static final float CROWD_ALARM = 0.02F;
        public static final float CALM_TRUST = 0.0005F;
        public static final float CALM_TRUST_CAP = 0.3F;
        public static final float FEED_TRUST = 0.35F;
        public static final float HURT_ALARM = 1.0F;
        public static final float HURT_GRUDGE = 0.8F;
        public static final float HURT_TRUST_LOSS = 0.6F;
        public static final float TRUST_SHIELD = 0.75F;
        public static final int ALARM_HALF_LIFE_TICKS = 100;
        public static final int GRUDGE_HALF_LIFE_TICKS = 24000;
        public static final int TRUST_HALF_LIFE_TICKS = 24000;
        public static final float WARY_LINE = 0.25F;
        public static final float FEAR_LINE = 0.6F;
        public static final float TRUST_LINE = 0.5F;
        public static final DragonImpressionProfile PROFILE = new DragonImpressionProfile(
                Wild.OBSERVATION_INTERVAL_TICKS, Wild.PLAYER_FEAR_RANGE, PERSONAL_SPACE,
                APPROACH_ALARM, CROWD_ALARM, CALM_TRUST, CALM_TRUST_CAP, FEED_TRUST, Wild.TAME_PROGRESS_MEMORY_TICKS,
                HURT_ALARM, HURT_GRUDGE, HURT_TRUST_LOSS, TRUST_SHIELD,
                ALARM_HALF_LIFE_TICKS, GRUDGE_HALF_LIFE_TICKS, TRUST_HALF_LIFE_TICKS,
                WARY_LINE, FEAR_LINE, TRUST_LINE,
                List.of(new DragonImpressionProfile.Instinct(ModTags.EntityTypes.SYLVESTRIA_THREATS,
                        1.0F, Wild.APEX_FEAR_RANGE)));

        private Impressions() {
        }
    }

    public static final class Perching {
        public static final int FOOTING_GRACE_TICKS = 20;
        public static final int CALM_MIN_TICKS = 20 * 30;
        public static final int CALM_MAX_TICKS = 20 * 45;
        public static final int RETRY_TICKS = 20 * 60 * 3;
        public static final int SEARCH_MAX_TICKS = 20 * 10;
        public static final int TRAVEL_MAX_TICKS = 20 * 30;
        public static final int VALIDATION_INTERVAL_TICKS = 20;
        public static final int SEARCH_RADIUS = 32;
        public static final int RING_STEP = 4;
        public static final int SAMPLES_PER_RING = 16;
        public static final int SAMPLES_PER_TICK = 4;
        public static final int MAX_RISE = 24;
        public static final double MIN_RISE = 3.0D;
        public static final double MIN_ELEVATION = 5.0D;
        public static final double CANOPY_MIN_SUPPORT_FRACTION = 0.5D;
        public static final int CANOPY_SUPPORT_DEPTH = 1;
        public static final double ARRIVAL_RADIUS = 1.0D;
        public static final int LAUNCH_ATTEMPTS = 8;
        public static final int LAUNCH_RANGE = 12;
        public static final int REST_MIN_TICKS = 20 * 30;
        public static final int REST_MAX_TICKS = 20 * 60;
        public static final int NAP_REST_MIN_TICKS = 20 * 75;
        public static final int NAP_REST_MAX_TICKS = 20 * 105;
        public static final int NAP_MIN_HUNGER = 35;
        public static final int POST_NAP_MIN_TICKS = 20 * 15;
        public static final int POST_NAP_MAX_TICKS = 20 * 30;
        public static final float RELOCATE_CHANCE = 0.5F;
        public static final double RELOCATE_MIN_DISTANCE = 10.0D;
        public static final double RELOCATE_MIN_RISE = -12.0D;
        public static final int RELOCATE_MAX_RISE = 12;
        public static final int SCOUT_MIN_TICKS = 20 * 12;
        public static final int SCOUT_MAX_TICKS = 20 * 20;
        public static final double SCOUT_MIN_RADIUS = 12.0D;
        public static final double SCOUT_MAX_RADIUS = 24.0D;
        public static final double SCOUT_MIN_HEIGHT = 5.0D;
        public static final double SCOUT_MAX_HEIGHT = 9.0D;
        public static final double SCOUT_MAX_RISE = 14.0D;
        public static final int SCOUT_TARGET_ATTEMPTS = 8;

        private Perching() {
        }
    }

    public static final class AutonomousFlightBehaviour {
        public static final double CRUISE_SPEED = 1.1D;
        public static final double MIN_RANGE = 32.0D;
        public static final double EXTRA_RANGE = 24.0D;
        public static final int TARGET_ATTEMPTS = 8;
        public static final DragonFlightBehaviorProfile PROFILE = new DragonFlightBehaviorProfile(
                100, 64.0D, 200, 10, 10, 10, 1, 1, 1, 200, 200, 200);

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

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", new Vec3(0.0D, 55.0D, -27.0D),
                new Vec3(0.0D, -0.6D, 0.0D)));
        public static final double BASE_FLIGHT_SPEED_MULT = 1.0D;
        public static final double SPRINT_FLIGHT_SPEED_MULT = 1.5D;
        public static final double TAKEOFF_LIFT = 0.12D;
        public static final double WATER_BREACH_LIFT = 0.18D;
        public static final double TAKEOFF_BOOST = 0.03D;

        public static DragonRiderFlightSettings flightSettings(double baseSpeed) {
            return new DragonRiderFlightSettings(baseSpeed * BASE_FLIGHT_SPEED_MULT,
                    baseSpeed * SPRINT_FLIGHT_SPEED_MULT, 0.35D, 2.75D, 0.30D,
                    0.4D, 0.45D, 0.45D, 0.85D, 1.2D, TAKEOFF_BOOST);
        }

        private RiderController() {
        }
    }

    public static final class Sounds {
        public static final int TAKEOFF_TICKS = 45;
        public static final int LANDED_TICKS = 30;
        public static final int DIE_TICKS = 51;
        public static final int EAT_TICKS = 28;
        public static final int GRUMBLE_TICKS = 21;
        public static final int AMBIENT_MIN_TICKS = 180;
        public static final int AMBIENT_MAX_TICKS = 420;
        public static final int TAIL_TICKS = 2;
        public static final float TAKEOFF_VOLUME = 1.2F;
        public static final float LANDED_VOLUME = 1.0F;

        private Sounds() {
        }
    }

    public static final class ClawAbility {
        public static final float SOUND_VOLUME = 2.0F;
        public static final int AIR_SOUND_TICKS = 25;
        public static final int SOUND_TICKS = 70;
        public static final int SOUND_TAIL_TICKS = 2; // this'll give the clip room to finish b4 the custom sound system stops it
        public static final float BASE_DAMAGE_PER_HIT = 10.0F;
        public static final int FIRST_HIT_TICK = 15;
        public static final int SECOND_HIT_TICK = 20;
        public static final int AIR_FIRST_HIT_TICK = 11;
        public static final int AIR_SECOND_HIT_TICK = 15;
        public static final int ANIMATION_TICKS = 35;
        public static final int RECOVERY_TICKS = 4;
        public static final int COOLDOWN_TICKS = 10;
        public static final int TRANSITION_TICKS = 1;
        public static final double RANGE = 4.0D;
        public static final double AIR_RANGE_BONUS = 2.5D;
        public static final double HITBOX_FORWARD_OFFSET = 1.0D;
        public static final double HITBOX_HORIZONTAL_INFLATE = 1.5D;
        public static final double HITBOX_VERTICAL_INFLATE = 1.8D;
        public static final double WILD_REACH_SLACK = 1.5D;
        public static final double WILD_VERTICAL_REACH = 2.0D;
        public static final int DEBUG_COLOR = 0x66FFAA;
        public static final int DEBUG_TICKS = 20;

        private ClawAbility() {
        }
    }

    public static final class FeatherFlareAbility {
        public static final int SOUND_TICKS = 43;
        public static final int AIR_SOUND_TICKS = 58;
        public static final int SOUND_TAIL_TICKS = 2; //same shit above
        public static final float SOUND_VOLUME = 1.2F;
        public static final int REVEAL_TICK = 10;
        public static final int ANIMATION_TICKS = 32;
        public static final int RECOVERY_TICKS = 4;
        public static final int COOLDOWN_TICKS = 60;
        public static final int TRANSITION_TICKS = 1;
        public static final int MOB_STUN_TICKS = 120;
        public static final double RANGE = 30.0D;
        public static final double CONE_DEGREES = 140.0D;
        public static final double FACING_OFFSET_DEGREES = 0.0D;
        public static final boolean REQUIRE_TARGET_FACING = true;
        public static final double TARGET_VIEW_DEGREES = 160.0D;
        public static final double DISPLAY_HEIGHT = 2.5D;
        public static final double DISPLAY_FORWARD_OFFSET = 0.5D;
        public static final double WING_SAMPLE_OFFSET = 2.5D;
        public static final int DEBUG_COLOR = 0xFFDD66;
        public static final int DEBUG_TICKS = 20;

        private FeatherFlareAbility() {
        }
    }

    public static final class FeatherFlareVisuals {
        public static final int START_TICK = FeatherFlareAbility.REVEAL_TICK - 2;
        public static final int AIR_START_TICK = START_TICK + 5;
        public static final float STAR_HALF_SIZE = 6.5F;
        public static final float STAR_FADE_IN_TICKS = 3.0F;
        public static final float STAR_FADE_OUT_TICKS = 6.0F;
        public static final float CIRCLE_HALF_SIZE = 4.0F;
        public static final float IMPACT_HALF_SIZE = 3.5F;
        public static final float IMPACT_FRAME_TICKS = 1.0F;
        public static final int EMITTERS_PER_EYESPOT = 30;
        public static final double EMITTER_MIN_SPEED = 0.45D;
        public static final double EMITTER_MAX_SPEED = 0.85D;
        public static final double EMITTER_SPREAD = 0.45D;
        public static final float EMITTER_RED = 0.2F;
        public static final float EMITTER_GREEN = 1.0F;
        public static final float EMITTER_BLUE = 0.3F;

        private FeatherFlareVisuals() {
        }
    }

    public static final class FeatherFlareStunVisuals {
        public static final int STAR_COUNT = 3;
        public static final float FRAME_TICKS = 1.0F;
        public static final float ORBIT_RADIANS_PER_TICK = 0.22F;
        public static final float SPIN_RADIANS_PER_TICK = 0.35F;
        public static final float SIZE_MULTIPLIER = 0.18F;
        public static final float RADIUS_MULTIPLIER = 0.65F;

        private FeatherFlareStunVisuals() {
        }
    }

    public static final class FlightAnimation {
        public static final DragonFlightWakeProfile WATER_WAKE = new DragonFlightWakeProfile(1.875D, 5.5D, 0.80F, 0.36F);
        public static final float FLAP_CYCLE_TICKS = 20.0F;
        public static final float SPRINT_CYCLE_TICKS = 15.038F;
        public static final float IDLE_CYCLE_TICKS = 20.0F;
        private static final float DIVE_WING_MAX_WEIGHT = 0.85F;
        public static final List<String> MOMENTUM_BONES = List.of(
                "heightController", "frontbody",
                "leftwing", "leftwingarm", "leftwingtip",
                "rightwing", "rightwingarm", "rightwingtip");
        public static final DragonFlightEffort.Profile EFFORT = new DragonFlightEffort.Profile(
                0.14F, 0.90F, 0.18F, 0.22F, 0.80F, 0.68F, 0.20F, 6,
                85, 60, 40, 0.50F);
        public static final DragonFlightBlend.Profile BLEND = new DragonFlightBlend.Profile(
                0.18F, 0.50F, 0.90F, 0.30F, FLAP_CYCLE_TICKS, SPRINT_CYCLE_TICKS,
                0.15F, IDLE_CYCLE_TICKS);
        public static final DragonFlightAnimationProfile PROFILE = new DragonFlightAnimationProfile(
                EFFORT, BLEND,
                new DragonFlightAnimationProfile.Clips("animation.sylvestria.fly_glide",
                        DragonFlightAnimationProfile.Clip.keyframed("animation.sylvestria.flap", 0.5417D),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.sylvestria.sprint_flap", 0.4063D / 0.7519D),
                        DragonFlightAnimationProfile.Clip.keyframed("animation.sylvestria.fly_idle", 0.5417D),
                        "sylvestria_flap", "animation.sylvestria.glide_down",
                        // Keep the shoulder, arm and tip on the same fold so the wing stays clear of the body.
                        Map.of(
                                "leftwing", DIVE_WING_MAX_WEIGHT, "rightwing", DIVE_WING_MAX_WEIGHT,
                                "leftwingarm", DIVE_WING_MAX_WEIGHT, "rightwingarm", DIVE_WING_MAX_WEIGHT,
                                "leftwingtip", DIVE_WING_MAX_WEIGHT, "rightwingtip", DIVE_WING_MAX_WEIGHT)),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, Brain.OWNER_FOLLOW.flightSpeed()),
                0.10F, 6, 0.25F);

        private FlightAnimation() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double maxHealth = Entity.MAX_HEALTH;
        double armor = Entity.ARMOR;
        double flyingSpeed = Entity.FLYING_SPEED;
        double clawDamage = ClawAbility.BASE_DAMAGE_PER_HIT;
        double eggHatchTicks = Egg.MAX_HATCH_TICKS;
        double flareStunTicks = FeatherFlareAbility.MOB_STUN_TICKS;
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double tamingChanceBase = Wild.TAME_CHANCE_BASE;
        double tamingChanceHearty = Wild.TAME_CHANCE_HEARTY;
        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                maxHealth = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_MAX_HEALTH");
                armor = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_ARMOR");
                flyingSpeed = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_FLYING_SPEED");
                clawDamage = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_CLAW_DAMAGE");
                eggHatchTicks = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_EGG_HATCH_TIME_TICKS_NORMAL");
                flareStunTicks = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_FEATHER_FLARE_STUN_TICKS");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_GROUND_RUN_SPEED");
                tamingChanceBase = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_TAMING_CHANCE_BASE");
                tamingChanceHearty = StatProfileConfigSupport.forgeDouble(configClass, "SYLVESTRIA_TAMING_CHANCE_HEARTY");
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return new DragonAttributeConfig(maxHealth, armor, flyingSpeed,
                Map.of("claw", DragonAbilityOverride.ofDamage(clawDamage)),
                Map.of("egg_hatch_time_ticks_normal", eggHatchTicks,
                        "feather_flare_stun_ticks", flareStunTicks,
                        "ground_walk_speed", walkSpeed,
                        "ground_run_speed", runSpeed,
                        "taming_chance_base", tamingChanceBase,
                        "taming_chance_hearty", tamingChanceHearty), Map.of());
    }
}
