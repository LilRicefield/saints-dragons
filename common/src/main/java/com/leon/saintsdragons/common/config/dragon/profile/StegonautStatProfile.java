package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class StegonautStatProfile {
    private StegonautStatProfile() {
    }

    public static final class Vision {
        public static final double RANGE = 24.0D;
        public static final double NEAR_DISTANCE = 6.0D;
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
        public static final double MAX_HEALTH = 100.0D;
        public static final double ARMOR = 15.0D;
        public static final double BITE_DAMAGE = 5.0D;
        public static final double CHIN_SLAM_DAMAGE = 8.0D;
        public static final double GROUND_EATING_DAMAGE = 10.0D;
        public static final double GROUND_SLAM_DAMAGE = 20.0D;
        public static final double GROUND_SLAM_KNOCKBACK = 1.35D;
        public static final double GROUND_SLAM2_DAMAGE = 25.0D;
        public static final double GROUND_SLAM2_KNOCKBACK = 1.8D;
        public static final double GROUND_SLAM_PILLAR_DAMAGE = 10.0D;
        public static final double GROUND_SLAM_PILLAR_KNOCKBACK = 0.9D;
        public static final double TAMING_CHANCE_BASE = 100.0D;
        public static final double TAMING_CHANCE_HEARTY = 100.0D;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 30000.0D;
        public static final boolean AGGRESSIVE_WILD = false;

        private Config() {
        }
    }

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = (float) Config.BITE_DAMAGE;
        public static final double RANGE = 4.0;

        public static final int HIT_TICK = 13;
        public static final double ANGLE_DEGREES = 80.0;

        public static final int STARTUP_TICKS = 7;
        public static final int ACTIVE_TICKS = 3;
        public static final int RECOVERY_TICKS = 11;
        public static final int COOLDOWN_TICKS = 16;

        public static final double LIFT_FORCE = 0.06;
        public static final double PUSH_STRENGTH = 0.25;

        public static final int SOUND_TICKS = 59;

        private BiteAbility() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 36, 9, 17, 28, 2, 47);
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double WATER_CHASE_SPEED = 0.12D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class BuffAbility {
        public static final double BUFF_RANGE = 8.0D;
        public static final int BUFF_DURATION_TICKS = 40;
        public static final int RESISTANCE_AMPLIFIER = 0;

        public static final int UPDATE_INTERVAL = 20;
        public static final int ABSORPTION_AMPLIFIER = 0;

        private BuffAbility() {
        }
    }

    public static final class ChinSlamAbility {
        public static final float BASE_DAMAGE = (float) Config.CHIN_SLAM_DAMAGE;
        public static final float ARMOR_PENETRATION = 4.0f;
        public static final double RANGE = 5.0;

        public static final int HIT_TICK = 13;
        public static final double SLAM_ANGLE_DEG = 95.0;
        public static final double SWEEP_HORIZONTAL = 4.5;
        public static final double SWEEP_VERTICAL = 4.5;

        public static final int STARTUP_TICKS = 6;
        public static final int ACTIVE_TICKS = 3;
        public static final int RECOVERY_TICKS = 8;
        public static final int COOLDOWN_TICKS = 18;

        public static final double LIFT_FORCE = 0.14;
        public static final double PUSH_STRENGTH = 0.3;

        public static final int SOUND_TICKS = 51;

        private ChinSlamAbility() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", "passengerSeat0", new Vec3(0.0D, 34.0D, -29.0D),
                new Vec3(0.0D, -0.575D, 0.0625D))
                .withBoneLocator(0.0D, -3.0D, 0.0D));

        private RiderController() {
        }
    }

    public static final class Entity {
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 2500.0D;
        public static final double BABY_MAX_HEALTH = 50.0D;
        public static final double BABY_ARMOR = 5.0D;
        public static final double RIDER_JUMP_STRENGTH = 0.75D;
        public static final double RIDER_JUMP_FORWARD_BOOST = 0.7D;
        public static final double RIDER_SWIM_SPEED = 0.32D;
        public static final int FLEX_COOLDOWN_TICKS = 210;
        public static final int FLEX_SOUND_TICKS = 160;
        public static final int FLEX_ROAR_START_TICK = (int) Math.round(1.60D * 20.0D);
        public static final int FLEX_ROAR_END_TICK = (int) Math.round(6.67D * 20.0D);
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 1.0F, FLEX_ROAR_END_TICK - FLEX_ROAR_START_TICK, 20);
        private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(1.5F, 0.62F, 4.0F);
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, FLEX_ROAR_START_TICK, FLEX_ROAR_END_TICK, ROAR_RING);
        public static final double GROUND_WALK_SPEED = 0.055D;
        public static final double GROUND_RUN_SPEED = 0.25D;
        public static final double PACK_SEARCH_RADIUS = 48.0D;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 1.0D;
        public static final double ATTRIBUTE_ATTACK_DAMAGE = 2.0D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 32.0D;

        public static final int MIN_AMBIENT_DELAY = 200;
        public static final int MAX_AMBIENT_DELAY = 600;
        public static final float BABY_HITBOX_SCALE = 0.65F;
        public static final float MAX_UP_STEP = 1.25F;
        public static final int FLEX_CONTROL_LOCK_TICKS = 150;
        public static final int MAX_PACK_SIZE = 4;

        private Entity() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double GROUND_ATTACK_RANGE = 3.4D;
        public static final double WATER_ATTACK_RANGE = 6.0D;
        public static final int ATTACK_COOLDOWN_TICKS = 26;

        private GroundCombatBehaviour() {
        }
    }

    public static final class GroundEatingAbility {
        public static final int COOLDOWN_TICKS = 30;
        public static final double PROJECTILE_SPEED = 2.5D;
        public static final double PROJECTILE_RADIUS = 3.2D;
        public static final float PROJECTILE_DAMAGE = (float) Config.GROUND_EATING_DAMAGE;

        public static final int CHARGE_ANIM_TICKS = 29;
        public static final int HOLD_LOOP_TRIGGER_TICKS = 29;
        public static final int FIRE_RELEASE_TICKS = 18;
        public static final int PROJECTILE_LIFETIME_TICKS = 80;
        public static final float PROJECTILE_SCALE = 1.2F;
        public static final double TARGET_LEAD_FACTOR = 0.55D;

        public static final int GROUND_EATING_SOUND_TICKS = 37;
        public static final int GROUND_EATING_CANCEL_SOUND_TICKS = 22;
        public static final int GROUND_EATING_SHOOT_SOUND_TICKS = 75;

        private GroundEatingAbility() {
        }
    }

    public static final class GroundSlamAbility {
        public static final int COOLDOWN_TICKS = 60;
        public static final float DEFAULT_SLAM_DAMAGE = (float) Config.GROUND_SLAM_DAMAGE;
        public static final float DEFAULT_PILLAR_DAMAGE = (float) Config.GROUND_SLAM_PILLAR_DAMAGE;
        public static final double SLAM_RADIUS = 10.0D;
        public static final double DEFAULT_SLAM_KNOCKBACK = 1.35D;
        public static final float DEFAULT_SLAM2_DAMAGE = (float) Config.GROUND_SLAM2_DAMAGE;
        public static final double SLAM2_RADIUS = 20.0D;
        public static final double DEFAULT_SLAM2_KNOCKBACK = 1.8D;
        public static final double DEFAULT_PILLAR_KNOCKBACK = 0.9D;

        public static final int FIRST_SLAM_TICKS = (int) Math.round(0.875D * 20.0D) + 5;
        public static final int SECOND_SLAM_TICKS = (int) Math.round(1.25D * 20.0D);
        public static final int FIRST_HIT_TICK = 18;
        public static final int PILLAR_SPAWN_TICK = 25;
        public static final double SLAM_VERTICAL = 3.0D;
        public static final double SLAM2_VERTICAL = 6.0D;
        public static final int PILLARS_PER_AXIS = 4;
        public static final double PILLAR_SPACING = 4.5D;
        public static final float PILLAR_SCALE = 2.0F;
        public static final double DUST_VIEW_DISTANCE = 56.0D;

        public static final double FIRST_SLAM_LIFT = 0.38D;
        public static final double SECOND_SLAM_LIFT = 0.5D;

        public static final int CONTROL_LOCK_REFRESH_TICKS = 3;

        private GroundSlamAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;
        public static final double PACK_ASSIST_RANGE = 36.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class AmethystPillarEffect {
        public static final int DEFAULT_WARMUP_TICKS = 4;
        public static final int DEFAULT_LIFETIME_TICKS = 26;
        public static final int SUBSIDE_TICKS = 10;
        public static final double DAMAGE_RADIUS = 4.5D;
        public static final double DAMAGE_HEIGHT = 7.5D;
        public static final double DEFAULT_KNOCKBACK_STRENGTH = 0.9D;

        public static final float HITBOX_WIDTH = 2.0F;
        public static final float HITBOX_HEIGHT = 4.0F;
        public static final double LIFT_FORCE = 0.32D;

        private AmethystPillarEffect() {
        }
    }

    public static final class GroundChunkEffect {
        public static final double COLLISION_INFLATE = 0.8D;
        public static final float HITBOX_WIDTH = 0.98F;
        public static final float HITBOX_HEIGHT = 0.98F;
        public static final double KNOCKBACK_PER_SCALE = 0.55D;
        public static final double LIFT_FORCE = 0.16D;

        private GroundChunkEffect() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double jumpStrength = Entity.RIDER_JUMP_STRENGTH;
        double jumpForwardBoost = Entity.RIDER_JUMP_FORWARD_BOOST;
        double maxHealth = Config.MAX_HEALTH;
        double armor = Config.ARMOR;
        double biteDamage = Config.BITE_DAMAGE;
        double chinSlamDamage = Config.CHIN_SLAM_DAMAGE;
        double groundEatingDamage = Config.GROUND_EATING_DAMAGE;
        double groundSlamDamage = Config.GROUND_SLAM_DAMAGE;
        double groundSlamKnockback = Config.GROUND_SLAM_KNOCKBACK;
        double groundSlam2Damage = Config.GROUND_SLAM2_DAMAGE;
        double groundSlam2Knockback = Config.GROUND_SLAM2_KNOCKBACK;
        double groundSlamPillarDamage = Config.GROUND_SLAM_PILLAR_DAMAGE;
        double groundSlamPillarKnockback = Config.GROUND_SLAM_PILLAR_KNOCKBACK;
        double tamingChanceBase = Config.TAMING_CHANCE_BASE;
        double tamingChanceHearty = Config.TAMING_CHANCE_HEARTY;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "STEGONAUT_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "STEGONAUT_GROUND_RUN_SPEED");
                jumpStrength = StatProfileConfigSupport.forgeDouble(configClass, "STEGONAUT_JUMP_STRENGTH");
                jumpForwardBoost = StatProfileConfigSupport.forgeDouble(configClass, "STEGONAUT_JUMP_FORWARD_BOOST");
                maxHealth = (double) configClass.getField("STEGONAUT_MAX_HEALTH").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("STEGONAUT_ARMOR").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_ARMOR").get(null));
                biteDamage = (double) configClass.getField("STEGONAUT_BITE_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_BITE_DAMAGE").get(null));
                chinSlamDamage = (double) configClass.getField("STEGONAUT_CHIN_SLAM_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_CHIN_SLAM_DAMAGE").get(null));
                groundEatingDamage = (double) configClass.getField("STEGONAUT_GROUND_EATING_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_EATING_DAMAGE").get(null));
                groundSlamDamage = (double) configClass.getField("STEGONAUT_GROUND_SLAM_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM_DAMAGE").get(null));
                groundSlamKnockback = (double) configClass.getField("STEGONAUT_GROUND_SLAM_KNOCKBACK").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM_KNOCKBACK").get(null));
                groundSlam2Damage = (double) configClass.getField("STEGONAUT_GROUND_SLAM2_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM2_DAMAGE").get(null));
                groundSlam2Knockback = (double) configClass.getField("STEGONAUT_GROUND_SLAM2_KNOCKBACK").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM2_KNOCKBACK").get(null));
                groundSlamPillarDamage = (double) configClass.getField("STEGONAUT_GROUND_SLAM_PILLAR_DAMAGE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM_PILLAR_DAMAGE").get(null));
                groundSlamPillarKnockback = (double) configClass.getField("STEGONAUT_GROUND_SLAM_PILLAR_KNOCKBACK").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_GROUND_SLAM_PILLAR_KNOCKBACK").get(null));
                tamingChanceBase = (double) configClass.getField("STEGONAUT_TAMING_CHANCE_BASE").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_TAMING_CHANCE_BASE").get(null));
                tamingChanceHearty = (double) configClass.getField("STEGONAUT_TAMING_CHANCE_HEARTY").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_TAMING_CHANCE_HEARTY").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("STEGONAUT_EGG_HATCH_CHANCE_NORMAL").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_EGG_HATCH_CHANCE_NORMAL").get(null));
                aggressiveWild = (boolean) configClass.getField("STEGONAUT_AGGRESSIVE_WILD").get(null).getClass().getMethod("get")
                        .invoke(configClass.getField("STEGONAUT_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        return new DragonAttributeConfig(
                maxHealth,
                armor,
                0.0D,
                Map.of(
                        "bite", DragonAbilityOverride.ofDamage(biteDamage),
                        "chin_slam", DragonAbilityOverride.ofDamage(chinSlamDamage),
                        "ground_eating", DragonAbilityOverride.ofDamage(groundEatingDamage),
                        "ground_slam", DragonAbilityOverride.ofDamage(groundSlamDamage),
                        "ground_slam2", DragonAbilityOverride.ofDamage(groundSlam2Damage),
                        "ground_slam_pillar", DragonAbilityOverride.ofDamage(groundSlamPillarDamage)
                ),
                Map.of(
                        "ground_walk_speed", walkSpeed,
                        "ground_run_speed", runSpeed,
                        DragonAttributeConfig.JUMP_STRENGTH, jumpStrength,
                        DragonAttributeConfig.JUMP_FORWARD_BOOST, jumpForwardBoost,
                        "taming_chance_base", tamingChanceBase,
                        "taming_chance_hearty", tamingChanceHearty,
                        "egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal,
                        "ground_slam_knockback", groundSlamKnockback,
                        "ground_slam2_knockback", groundSlam2Knockback,
                        "ground_slam_pillar_knockback", groundSlamPillarKnockback
                ),
                Map.of("aggressive_wild", aggressiveWild)
        );
    }
}
