package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowOwnerBehaviour;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.server.flight.DragonFlightEffort;
import com.leon.saintsdragons.server.flight.DragonRiderFlightSettings;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class SylvestriaStatProfile {
    private SylvestriaStatProfile() {
    }

    public static final class Entity {
        public static final double MAX_HEALTH = 160.0D;
        public static final double ARMOR = 4.0D;
        public static final double GROUND_MOVEMENT_SPEED = 0.25D;
        public static final double FLYING_SPEED = 0.75D;
        public static final double FOLLOW_RANGE = 48.0D;
        public static final float STEP_HEIGHT = 1.0F;
        public static final float FEMALE_MODEL_SCALE = 1.0F;
        public static final float MALE_MODEL_SCALE = 0.8F;
        public static final double PREFERRED_FLIGHT_ALTITUDE = 28.0D;
        public static final int TAKEOFF_ANIMATION_TICKS = 23;
        public static final int SIT_DOWN_ANIMATION_TICKS = 40;
        public static final int SIT_UP_ANIMATION_TICKS = 40;
        public static final int LANDED_ANIMATION_TICKS = 21;

        private Entity() {
        }
    }

    public static final class Brain {
        public static final double GROUND_WANDER_SPEED = 1.0D;
        public static final int GROUND_WANDER_INTERVAL = 160;
        public static final DragonFollowOwnerBehaviour.Config OWNER_FOLLOW =
                DragonFollowOwnerBehaviour.Config.withStandardGround(30.0D, 10.0D, 2.5D, 4.0D);

        private Brain() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", "passengerSeat0", new Vec3(0.0D, 55.0D, -27.0D),
                new Vec3(0.0D, -0.6D, 0.0D)));
        public static final double WALK_SPEED = 0.18D;
        public static final double RUN_SPEED = 0.45D;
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
        public static final int ANIMATION_TICKS = 30;
        public static final int RECOVERY_TICKS = 4;
        public static final int COOLDOWN_TICKS = 60;
        public static final int TRANSITION_TICKS = 1;
        public static final int MOB_STUN_TICKS = 120;
        public static final int PLAYER_BLINDNESS_TICKS = 120;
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
        public static final float FLAP_CYCLE_TICKS = 20.0F;
        public static final float SPRINT_CYCLE_TICKS = 15.038F;
        public static final float IDLE_CYCLE_TICKS = 20.0F;
        public static final DragonFlightEffort.Profile EFFORT = new DragonFlightEffort.Profile(
                0.14F, 0.90F, 0.18F, 0.22F, 0.80F, 0.68F, 0.20F, 6,
                85, 60, 40, 0.50F);
        public static final DragonFlightBlend.Profile BLEND = new DragonFlightBlend.Profile(
                0.18F, 0.50F, 0.90F, 0.30F, FLAP_CYCLE_TICKS, SPRINT_CYCLE_TICKS,
                0.15F, IDLE_CYCLE_TICKS);
        public static final DragonFlightAnimationProfile PROFILE = new DragonFlightAnimationProfile(
                EFFORT, BLEND,
                new DragonFlightAnimationProfile.Clips("sylvestria.animation.fly_glide",
                        DragonFlightAnimationProfile.Clip.keyframed("sylvestria.animation.flap", 0.5417D),
                        DragonFlightAnimationProfile.Clip.keyframed("sylvestria.animation.sprint_flap", 0.4063D / 0.7519D),
                        DragonFlightAnimationProfile.Clip.keyframed("sylvestria.animation.fly_idle", 0.5417D),
                        "sylvestria_flap", "sylvestria.animation.glide_down"),
                new DragonFlightAnimationProfile.Speeds(RiderController.BASE_FLIGHT_SPEED_MULT,
                        RiderController.SPRINT_FLIGHT_SPEED_MULT, Brain.OWNER_FOLLOW.flightSpeed()),
                0.10F, 6, 0.25F);

        private FlightAnimation() {
        }
    }

    public static DragonAttributeConfig defaults() {
        return new DragonAttributeConfig(Entity.MAX_HEALTH, Entity.ARMOR, Entity.FLYING_SPEED,
                Map.of("claw", DragonAbilityOverride.ofDamage(ClawAbility.BASE_DAMAGE_PER_HIT)), Map.of(), Map.of());
    }
}
