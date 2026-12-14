package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class NulljawStatProfile {
    private NulljawStatProfile() {
    }

    public static final class Vision {
        public static final double RANGE = 16.0D;
        public static final double NEAR_DISTANCE = 4.0D;
        public static final double NEAR_HORIZONTAL = 110.0D;
        public static final double FAR_HORIZONTAL = 45.0D;
        public static final double NEAR_VERTICAL = 80.0D;
        public static final double FAR_VERTICAL = 45.0D;

        public static final DragonVisionProfile PROFILE = new DragonVisionProfile(
                RANGE, NEAR_DISTANCE, NEAR_HORIZONTAL, FAR_HORIZONTAL, NEAR_VERTICAL, FAR_VERTICAL);

        private Vision() {
        }
    }

    public static final class Config {
        public static final double MAX_HEALTH = 70.0D;
        public static final double ARMOR = 4.0D;
        public static final double BITE_DAMAGE = 8.0D;
        public static final double INVISIBILITY_DURATION_TICKS = 6000.0D;

        private Config() {
        }
    }

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = (float) Config.BITE_DAMAGE;
        public static final double RANGE = 2.75D;

        public static final double HITBOX_HALF_WIDTH = 3.3D;
        public static final double HITBOX_HALF_HEIGHT = 3.3D;
        public static final double HITBOX_FORWARD_OFFSET = 1.75D;

        public static final int COOLDOWN_TICKS = 12;

        public static final double LIFT_FORCE = 0.05D;
        public static final double PUSH_STRENGTH = 0.2D;

        public static final int SOUND_TICKS = 40;

        private BiteAbility() {
        }
    }

    public static final class BreedBehaviour {
        public static final double BREED_FLIGHT_SPEED = 0.22D;

        private BreedBehaviour() {
        }
    }

    public static final class RiderController {
        // The suspended passenger shares the extended hitbox and uses the normal player camera.
        public static final List<DragonSeatDefinition> SEATS = List.of(new DragonSeatDefinition(
                new Vec3(0.0D, -Entity.CARRIED_HITBOX_DOWNWARD_EXTENSION, 0.0D), "passengerSeat0",
                new DragonSeatDefinition.ModelAttachment("passengerBone", new Vec3(0.0D, -0.9D, 0.14375D),
                        -180.0F, new Vec3(-0.5D, 1.0D, 0.0D), false)));

        private RiderController() {
        }
    }

    public static final class Entity {
        public static final double NATURAL_SPAWN_NULLJAW_RADIUS = 96.0D;
        public static final double BREED_PARTNER_RANGE = 24.0D;
        public static final double BREED_DISTANCE_SQR = 9.0D;
        public static final int TAME_CHANCE_DENOMINATOR = 5;
        public static final int DEATH_SOUND_DURATION_TICKS = 44;
        public static final double RIDER_FLIGHT_SPEED = 0.32D;
        public static final double RIDER_ASCEND_SPEED = 0.16D;
        public static final double RIDER_DESCEND_SPEED = 0.18D;
        public static final double BABY_MAX_HEALTH = 70.0D;
        public static final double BABY_ARMOR = 4.0D;
        public static final int DEFAULT_CLOAK_DURATION_TICKS = 20 * 60 * 5;
        public static final double PACK_SEARCH_RADIUS = 28.0D;
        public static final double ATTRIBUTE_MOVEMENT_SPEED = 0.20D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 48.0D;

        public static final int MAX_NEARBY_WILD_NULLJAWS = 4;
        public static final double CARRIED_HITBOX_DOWNWARD_EXTENSION = 1.65D;
        public static final double CARRIED_COLLISION_ESCAPE_LIFT = 0.20D;
        public static final int MAX_CARRIED_RIDER_ESCAPE_LIFTS = 8;
        public static final int MIN_AMBIENT_DELAY = 220;
        public static final int MAX_AMBIENT_DELAY = 420;
        public static final double GROUND_CLEARANCE_LIFT = 0.08D;
        public static final float BABY_HITBOX_SCALE = 0.55F;
        public static final int MAX_PACK_SIZE = 4;

        private Entity() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 15, 14, 27, 58, 4, 22);

        private Brain() {}
    }

    public static final class FloatWanderBehaviour {
        public static final int HORIZONTAL_RANGE = 16;
        public static final int VERTICAL_RANGE = 8;
        public static final double SPEED = 1.0D;

        public static final int TARGET_ATTEMPTS = 8;
        public static final int MIN_REST_TICKS = 20;
        public static final int RANDOM_REST_TICKS = 41;

        private FloatWanderBehaviour() {
        }
    }

    public static final class FollowOwnerBehaviour {
        public static final double FLIGHT_SPEED = 1.0D;

        public static final double ADULT_START_DISTANCE_SQR = 20.0D * 20.0D;
        public static final double ADULT_STOP_DISTANCE_SQR = 8.0D * 8.0D;
        public static final double ADULT_CATCH_UP_DISTANCE_SQR = 18.0D * 18.0D;
        public static final double TARGET_EPSILON_SQR = 9.0D;

        private FollowOwnerBehaviour() {
        }
    }

    public static final class FollowParentBehaviour {
        public static final double FOLLOW_SPEED = 0.9D;

        private FollowParentBehaviour() {
        }
    }

    public static final class ForwardTeleportAbility {
        public static final int COOLDOWN_TICKS = 40;

        public static final double DISTANCE = 16.0D;
        public static final double SAMPLE_STEP = 0.5D;
        public static final double MIN_DISTANCE = 1.0D;

        private ForwardTeleportAbility() {
        }
    }

    public static final class PackCombatCoordinator {
        public static final double ORBIT_RADIUS = 8.5D;
        public static final double STAGE_RADIUS = 10.0D;
        public static final double ORBIT_ANGULAR_SPEED = 0.035D;

        public static final double EGRESS_DISTANCE = 11.0D;
        public static final double STAGE_ARRIVAL_DISTANCE_SQR = 9.0D;
        public static final double EGRESS_ARRIVAL_DISTANCE_SQR = 12.25D;
        public static final double TARGET_PREDICTION_TICKS = 2.0D;
        public static final int MEMBERSHIP_REFRESH_TICKS = 10;
        public static final int FORMATION_WARMUP_TICKS = 20;
        public static final int PINCER_STAGGER_TICKS = 6;
        public static final int BITE_COMMIT_TICKS = 7;
        public static final int STAGE_TIMEOUT_TICKS = 55;
        public static final int DIVE_TIMEOUT_TICKS = 35;
        public static final int EGRESS_TIMEOUT_TICKS = 55;
        public static final int GROUP_EXPIRY_TICKS = 200;

        private PackCombatCoordinator() {
        }
    }

    public static final class ShulkerBulletSensorBehaviour {
        public static final double SEARCH_RADIUS = 32.0D;
        public static final double MAX_CHASE_DISTANCE_FROM_OWNER_SQR = 40.0D * 40.0D;
        public static final double LAST_CHANCE_INTERCEPT_DISTANCE_SQR = 8.0D * 8.0D;

        public static final double MAX_DEFENDER_DISTANCE_FROM_OWNER_SQR = 48.0D * 48.0D;
        public static final int SEARCH_INTERVAL_TICKS = 4;

        private ShulkerBulletSensorBehaviour() {
        }
    }

    public static final class TacticalCombatBehaviour {
        public static final double EXTRA_BITE_REACH = 1.5D;
        public static final double PROJECTILE_EAT_REACH = 1.25D;
        public static final double PROJECTILE_CHASE_SPEED = 1.35D;
        public static final double PROJECTILE_VELOCITY_BLEND = 0.65D;

        public static final double WAYPOINT_CHANGE_DISTANCE_SQR = 16.0D;
        public static final double PROJECTILE_MIN_LEAD_TICKS = 1.5D;
        public static final double PROJECTILE_MAX_LEAD_TICKS = 10.0D;
        public static final int PROJECTILE_OBSTRUCTED_REFRESH_TICKS = 5;
        public static final double PROJECTILE_OBSTRUCTED_RETARGET_DISTANCE_SQR = 9.0D;

        private TacticalCombatBehaviour() {
        }
    }

    public static final class TemptBehaviour {
        public static final double START_RANGE = 32.0D;
        public static final double CONTINUE_RANGE = 34.0D;
        public static final double SPEED = 1.0D;

        public static final double STOP_DISTANCE_SQR = 5.0D * 5.0D;

        private TemptBehaviour() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double biteDamage = Config.BITE_DAMAGE;
        double invisibilityDurationTicks = Config.INVISIBILITY_DURATION_TICKS;
        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                maxHealth = StatProfileConfigSupport.forgeDouble(configClass, "NULLJAW_MAX_HEALTH");
                armor = StatProfileConfigSupport.forgeDouble(configClass, "NULLJAW_ARMOR");
                biteDamage = StatProfileConfigSupport.forgeDouble(configClass, "NULLJAW_BITE_DAMAGE");
                invisibilityDurationTicks = StatProfileConfigSupport.forgeDouble(configClass, "NULLJAW_INVISIBILITY_DURATION_TICKS");
            } catch (Exception ignored) {
            }
        }
        return new DragonAttributeConfig(
                maxHealth,
                armor,
                0.42D,
                Map.of("bite", DragonAbilityOverride.ofDamage(biteDamage)),
                Map.of(
                        "taming_chance_base", 20.0D,
                        "invisibility_duration_ticks", invisibilityDurationTicks
                ),
                Map.of(
                        "legacy_taming", true,
                        "aggressive_wild", false
                )
        );
    }
}
