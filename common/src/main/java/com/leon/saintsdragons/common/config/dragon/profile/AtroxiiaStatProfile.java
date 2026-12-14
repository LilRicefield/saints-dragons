package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class AtroxiiaStatProfile {
    private AtroxiiaStatProfile() {
    }

    public static final class ElementalDamage {
        public static final DragonElementalDamage.Profile PROFILE = new DragonElementalDamage.Profile(Map.of(
                "precise_strike", DragonElement.ICE,
                "gungnir_stab", DragonElement.ICE,
                "helheim_quake", DragonElement.ICE));

        private ElementalDamage() {
        }
    }

    public static final class Vision {
        public static final double RANGE = 48.0D;
        public static final double NEAR_DISTANCE = 8.0D;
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
        public static final double MAX_HEALTH = 200.0D;
        public static final double TAMING_STUN_HEALTH = 60.0D;
        public static final double ARMOR = 10.0D;
        public static final double SLAM_DAMAGE = 16.0D;
        public static final double SWIPE_DAMAGE = 12.0D;
        public static final double UNDERWATER_BITE_DAMAGE = 10.0D;
        public static final double GUNGNIR_STAB_DAMAGE = 40.0D;
        public static final double SLITHER_DAMAGE = 5.0D;
        public static final double PRECISE_STRIKE_DAMAGE = 9.0D;
        public static final double PRECISE_STRIKE_KNOCKBACK = 0.75D;
        public static final double PRECISE_STRIKE_STUN_DURATION_TICKS = 40.0D;
        public static final double DEVASTATING_SWEEP_DAMAGE = 13.0D;
        public static final double DEVASTATING_SWEEP_KNOCKBACK = 1.65D;
        public static final double HELHEIM_QUAKE_DAMAGE = 25.0D;
        public static final double HELHEIM_QUAKE_KNOCKBACK = 0.75D;
        public static final double HELHEIM_QUAKE_SECONDARY_KNOCKBACK = 1.8D;
        public static final double HELHEIM_QUAKE_STUN_DURATION_TICKS = 100.0D;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 24000.0D;
        public static final boolean FROST_IMPACT_ENABLED = true;
        public static final boolean AGGRESSIVE_WILD = false;

        private Config() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 23, 15, 29, 60, 3, 29);
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double WATER_CHASE_SPEED = 0.30D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class DevastatingSweepAbility {
        public static final float BASE_DAMAGE = (float) Config.DEVASTATING_SWEEP_DAMAGE;
        public static final double RADIUS = 12.0D;
        public static final double VERTICAL_RANGE = 6.0D;
        public static final double KNOCKBACK = 1.65D;
        public static final double KNOCKBACK_Y = 0.32D;

        public static final int HIT_TICK = 10;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 14;

        public static final int COOLDOWN_TICKS = 18;

        public static final int SOUND_TICKS = 40;

        private DevastatingSweepAbility() {
        }
    }

    public static final class Entity {
        public static final int FLEX_COOLDOWN_TICKS = 120;
        public static final int FLEX_SOUND_TICKS = 81;
        public static final int FLEX_ROAR_START_TICK = (int) Math.round(0.50D * 20.0D);
        public static final int FLEX_ROAR_END_TICK = 3 * 20;
        public static final ScreenShakeProfile FLEX_SHAKE = new ScreenShakeProfile(
                48.0F, 3.5F, FLEX_ROAR_END_TICK - FLEX_ROAR_START_TICK, 20);
        private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(3.5F, 0.62F, 4.0F);
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, FLEX_ROAR_START_TICK, FLEX_ROAR_END_TICK, ROAR_RING);
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 36.0D;
        public static final double BABY_MAX_HEALTH = 30.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final double RIDER_JUMP_STRENGTH = 1.15D;
        public static final double RIDER_JUMP_FORWARD_BOOST = 0.7D;
        public static final double GROUND_WALK_SPEED = 0.12D;
        public static final double GROUND_RUN_SPEED = 0.33D;
        public static final double PRECISE_STRIKE_NUDGE_DRAG = 0.78D;
        public static final float DEFAULT_TAMING_STUN_HEALTH = 60.0F;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 32.0D;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 1.0D;
        public static final double ATTRIBUTE_ATTACK_DAMAGE = 10.0D;

        public static final int MIN_AMBIENT_DELAY = 200;
        public static final int MAX_AMBIENT_DELAY = 600;
        public static final int FLEX_CONTROL_LOCK_TICKS = 67;
        public static final int SIT_DOWN_TICKS = 48;
        public static final int SIT_UP_TICKS = 25;
        public static final int FALL_ASLEEP_TICKS = 38;
        public static final int WAKE_UP_TICKS = 42;
        public static final int SCENT_ASSESSMENT_TICKS = 70;
        public static final int HURT_ANIMATION_TICKS = 15;
        public static final int DEATH_ANIMATION_TICKS = 40;
        public static final int EAT_ANIMATION_TICKS = 40;
        public static final int HURT_SOUND_TICKS = 20;
        public static final int EAT_SOUND_TICKS = 60;
        public static final float MAX_UP_STEP = 1.25F;
        public static final float RIDER_KEY_PITCH_DEG = 25.0F;

        private Entity() {
        }
    }

    public static final class FrostWalker {
        public static final int MAX_RADIUS = 84;
        public static final int SHORE_VERTICAL_REACH = 10;

        public static final int BASE_RADIUS = 2;

        private FrostWalker() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double MELEE_STOP_RANGE = 6.0D;
        public static final double SLAM_RANGE = 2.75D;
        public static final double SWIPE_RANGE = 6.0D;
        public static final double PRECISE_STRIKE_MIN_RANGE = 3.0D;
        public static final double PRECISE_STRIKE_MAX_RANGE = 6.5D;
        public static final double GUNGNIR_MIN_RANGE = 4.0D;
        public static final double GUNGNIR_MAX_RANGE = 8.0D;
        public static final double GUNGNIR_MAX_LATERAL_SPEED = 0.16D;
        public static final double GUNGNIR_RETREAT_SPEED = 0.04D;
        public static final double DEVASTATING_SWEEP_POINT_BLANK_RANGE = 2.5D;
        public static final double QUAKE_RANGE = 18.0D;

        public static final double GUNGNIR_FACING_DOT = 0.82D;
        public static final double GUNGNIR_LUNGE_DISTANCE = 8.0D;
        public static final int GUNGNIR_PRESSURE_TRIGGER_TICKS = 12;
        public static final int GUNGNIR_COMBO_WINDOW_TICKS = 100;
        public static final int KITE_PRESSURE_TRIGGER_TICKS = 50;
        public static final int DECISION_INTERVAL_TICKS = 6;
        public static final double FACING_DOT = 0.42D;
        public static final float COMBAT_TURN_DEGREES_PER_TICK = 10.0F;

        private GroundCombatBehaviour() {
        }
    }

    public static final class GungnirStabAbility {
        public static final int SECOND_NUDGE_AND_DAMAGE_TICK = 17;
        public static final double DAMAGE_RANGE = 20.0D;
        public static final double DAMAGE_HORIZONTAL = 3.0D;
        public static final double DAMAGE_VERTICAL = 4.0D;
        public static final float DEFAULT_DAMAGE = (float) Config.GUNGNIR_STAB_DAMAGE;

        public static final int ANIMATION_TICKS = 37;
        public static final int FIRST_NUDGE_TICK = 12;
        public static final int SHORT_NUDGE_TICKS = 4;
        public static final int FAR_NUDGE_TICKS = 7;
        public static final double SHORT_NUDGE_DISTANCE = 2.0D;
        public static final double FAR_NUDGE_DISTANCE = 8.0D;
        public static final int POST_HIT_STUN_TICKS = 40;

        public static final int COOLDOWN_TICKS = 30;

        private GungnirStabAbility() {
        }
    }

    public static final class HelheimQuakeAbility {
        public static final int COOLDOWN_TICKS = 50;
        public static final float DEFAULT_QUAKE_DAMAGE = (float) Config.HELHEIM_QUAKE_DAMAGE;
        public static final double QUAKE_RADIUS = 20.0D;
        public static final double QUAKE_VERTICAL_RADIUS = 6.0D;
        public static final double DEFAULT_QUAKE_ONE_KNOCKBACK = 0.75D;
        public static final double DEFAULT_QUAKE_TWO_KNOCKBACK = 1.8D;
        public static final int FROST_WALKER_LEVEL = 10;

        public static final int QUAKE_ONE_TICKS = (int) Math.round(1.7083D * 20.0D);
        public static final int QUAKE_TWO_TICKS = (int) Math.round(0.85 * 20.0D);
        public static final int CHAIN_TICK = (int) Math.round(1.1D * 20.0D);
        public static final int QUAKE_ONE_IMPACT_TICK = (int) Math.round(0.90D * 20.0D);
        public static final int QUAKE_TWO_IMPACT_TICK = (int) Math.round(0.70D * 20.0D);
        public static final int QUAKE_TWO_TAIL_FLASH_TICK = (int) Math.round(0.33D * 20.0D);
        public static final double QUAKE_ONE_LIFT = 0.2D;
        public static final double QUAKE_TWO_LIFT = 0.5D;
        public static final int DEFAULT_QUAKE_STUN_TICKS = 5 * 20;
        public static final float QUAKE_ONE_SCREEN_SHAKE = 0.55F;
        public static final int QUAKE_ONE_SCREEN_SHAKE_TICKS = 6;
        public static final float QUAKE_TWO_SCREEN_SHAKE = 1.1F;
        public static final int QUAKE_TWO_SCREEN_SHAKE_TICKS = 10;

        public static final int CONTROL_LOCK_REFRESH_TICKS = 3;

        private HelheimQuakeAbility() {
        }
    }

    public static final class InteractionHandler {
        public static final double FALLBACK_TAMING_CHANCE_HEARTY = 33.3333D;
        public static final double FALLBACK_TAMING_CHANCE_BASE = 20.0D;

        private InteractionHandler() {
        }
    }

    public static final class PreciseStrikeAbility {
        public static final float BASE_DAMAGE = (float) Config.PRECISE_STRIKE_DAMAGE;
        public static final int FIRST_NUDGE_AND_DAMAGE_TICK = 11;
        public static final int SECOND_DAMAGE_TICK = 45;
        public static final int THIRD_DAMAGE_TICK = 64;
        public static final double RANGE = 8.5D;
        public static final double DAMAGE_KNOCKBACK = 0.75D;
        public static final double DAMAGE_KNOCKBACK_Y = 0.16D;

        public static final int ANIMATION_TICKS = 100;
        public static final int RECOVERY_TICKS = 8;
        public static final int PULL_TARGETS_TICK = 25;
        public static final int SECOND_NUDGE_TICK = 39;
        public static final int THIRD_NUDGE_TICK = 53;
        public static final int NUDGE_TICKS = 5;
        public static final double NUDGE_DISTANCE = 5.0D;
        public static final double SWEEP_HORIZONTAL = 10.5D;
        public static final double SWEEP_VERTICAL = 10.5D;
        public static final double ANGLE_DEG = 100.0D;
        public static final double PULL_STRENGTH = 1.0D;
        public static final int POST_COMBO_STUN_TICKS = 40;
        public static final float THIRD_STRIKE_SCREEN_SHAKE = 0.75F;
        public static final int THIRD_STRIKE_SCREEN_SHAKE_TICKS = 8;
        public static final float AI_STEERING_DEGREES_PER_TICK = 10.0F;

        public static final int STARTUP_TICKS = 1;
        public static final int COOLDOWN_TICKS = 30;

        public static final double PULL_LIFT = 0.12D;

        public static final int SOUND_TICKS = 120;

        private PreciseStrikeAbility() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", "passengerSeat0", new Vec3(0.0D, 72.5D, -13.0D),
                new Vec3(0.0D, -0.66875D, 0.2625D))
                .withAnchorAdjustment(0.0D, -0.0625D, 0.0D)
                .withBoneLocator(0.0D, -3.0D, 0.0D));

        public static final double SWIM_SPEED = 0.30D;
        public static final double SPRINT_SWIM_SPEED = 0.42D;
        public static final double SWIM_RESPONSE = 0.28D;
        public static final double SWIM_ASCEND_THRUST = 0.10D;
        public static final double SWIM_DESCEND_THRUST = 0.12D;
        public static final double SWIM_VERTICAL_LIMIT = 0.36D;
        public static final double SWIM_PITCH_VERTICAL_SCALE = 0.65D;

        private RiderController() {
        }
    }

    public static final class SlamAbility {
        public static final float BASE_DAMAGE = (float) Config.SLAM_DAMAGE;
        public static final double RANGE = 5.5D;

        public static final double SWEEP_HORIZONTAL = 4.0D;
        public static final double SWEEP_VERTICAL = 4.0D;
        public static final double ANGLE_DEG = 100.0D;
        public static final int HIT_TICK = 10;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 13;

        public static final int COOLDOWN_TICKS = 12;

        public static final double LIFT_FORCE = 0.18D;
        public static final double PUSH_STRENGTH = 0.45D;

        public static final int SOUND_TICKS = 30;

        private SlamAbility() {
        }
    }

    public static final class SlitherAbility {
        public static final float DEFAULT_CONTACT_DAMAGE = (float) Config.SLITHER_DAMAGE;
        public static final double CONTACT_KNOCKBACK = 0.35D;

        public static final int ANIMATION_TICKS = 75;
        public static final int NUDGE_TICK = 7;
        public static final int AUTO_MOVE_TICK = 22;
        public static final int STOP_TICK = 67;
        public static final int CONTACT_HIT_INTERVAL_TICKS = 10;
        public static final double CONTACT_HORIZONTAL_INFLATE = 0.75D;
        public static final double CONTACT_VERTICAL_INFLATE = 0.35D;
        public static final int DUST_PARTICLES_PER_TICK = 2;
        public static final int DIRT_PARTICLES_PER_TICK = 4;

        public static final int COOLDOWN_TICKS = 30;

        public static final double MOVEMENT_NUDGE_DISTANCE = 24.0D;

        private SlitherAbility() {
        }
    }

    public static final class SwipeAbility {
        public static final float BASE_DAMAGE = (float) Config.SWIPE_DAMAGE;
        public static final double RANGE = 6.0D;

        public static final double SWEEP_HORIZONTAL = 4.5D;
        public static final double SWEEP_VERTICAL = 3.5D;
        public static final double ANGLE_DEG = 115.0D;
        public static final int HIT_TICK = 13;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 5;

        public static final int COOLDOWN_TICKS = 8;

        public static final double LIFT_FORCE = 0.1D;
        public static final double PUSH_STRENGTH = 0.3D;

        public static final int SOUND_TICKS = 30;

        private SwipeAbility() {
        }
    }

    public static final class UnderwaterBiteAbility {
        public static final float BASE_DAMAGE = (float) Config.UNDERWATER_BITE_DAMAGE;
        public static final double RANGE = 5.0D;
        public static final double CLOSE_HIT_RANGE = 2.5D;

        public static final double HITBOX_HALF_WIDTH = 3.0D;
        public static final double HITBOX_HALF_HEIGHT = 2.75D;
        public static final double ANGLE_DEGREES = 95.0D;

        public static final int STARTUP_TICKS = 9;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 8;
        public static final int COOLDOWN_TICKS = 12;

        public static final double LIFT_FORCE = 0.05D;
        public static final double PUSH_STRENGTH = 0.2D;

        private UnderwaterBiteAbility() {
        }
    }

    public static final class WaterCombatBehaviour {
        public static final double BITE_RANGE = 5.0D;

        public static final int ATTACK_CADENCE_TICKS = 24;

        private WaterCombatBehaviour() {
        }
    }

    public static final class FrostImpact {
        public static final int SLOWNESS_AMPLIFIER = 6;
        public static final int WEAKNESS_AMPLIFIER = 1;
        public static final int SNOW_BURST_PARTICLES = 28;
        public static final int CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS = 5 * 20;

        private FrostImpact() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double jumpStrength = Entity.RIDER_JUMP_STRENGTH;
        double jumpForwardBoost = Entity.RIDER_JUMP_FORWARD_BOOST;
        double maxHealth = Config.MAX_HEALTH;
        double tamingStunHealth = Config.TAMING_STUN_HEALTH;
        double armor = Config.ARMOR;
        double slamDamage = Config.SLAM_DAMAGE;
        double swipeDamage = Config.SWIPE_DAMAGE;
        double underwaterBiteDamage = Config.UNDERWATER_BITE_DAMAGE;
        double gungnirStabDamage = Config.GUNGNIR_STAB_DAMAGE;
        double slitherDamage = Config.SLITHER_DAMAGE;
        double preciseStrikeDamage = Config.PRECISE_STRIKE_DAMAGE;
        double preciseStrikeKnockback = Config.PRECISE_STRIKE_KNOCKBACK;
        double preciseStrikeStunDurationTicks = Config.PRECISE_STRIKE_STUN_DURATION_TICKS;
        double devastatingSweepDamage = Config.DEVASTATING_SWEEP_DAMAGE;
        double devastatingSweepKnockback = Config.DEVASTATING_SWEEP_KNOCKBACK;
        double helheimQuakeDamage = Config.HELHEIM_QUAKE_DAMAGE;
        double helheimQuakeKnockback = Config.HELHEIM_QUAKE_KNOCKBACK;
        double helheimQuakeSecondaryKnockback = Config.HELHEIM_QUAKE_SECONDARY_KNOCKBACK;
        double helheimQuakeStunDurationTicks = Config.HELHEIM_QUAKE_STUN_DURATION_TICKS;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        boolean frostImpactEnabled = Config.FROST_IMPACT_ENABLED;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_GROUND_RUN_SPEED");
                jumpStrength = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_JUMP_STRENGTH");
                jumpForwardBoost = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_JUMP_FORWARD_BOOST");
                maxHealth = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_MAX_HEALTH");
                tamingStunHealth = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_TAMING_STUN_HEALTH");
                armor = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_ARMOR");
                slamDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_SLAM_DAMAGE");
                swipeDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_SWIPE_DAMAGE");
                underwaterBiteDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_UNDERWATER_BITE_DAMAGE");
                gungnirStabDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_GUNGNIR_STAB_DAMAGE");
                slitherDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_SLITHER_DAMAGE");
                preciseStrikeDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_PRECISE_STRIKE_DAMAGE");
                preciseStrikeKnockback = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_PRECISE_STRIKE_KNOCKBACK");
                preciseStrikeStunDurationTicks = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_PRECISE_STRIKE_STUN_DURATION_TICKS");
                devastatingSweepDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_DEVASTATING_SWEEP_DAMAGE");
                devastatingSweepKnockback = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_DEVASTATING_SWEEP_KNOCKBACK");
                helheimQuakeDamage = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_HELHEIM_QUAKE_DAMAGE");
                helheimQuakeKnockback = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_HELHEIM_QUAKE_KNOCKBACK");
                helheimQuakeSecondaryKnockback = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_HELHEIM_QUAKE_SECONDARY_KNOCKBACK");
                helheimQuakeStunDurationTicks = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_HELHEIM_QUAKE_STUN_DURATION_TICKS");
                eggHatchTimeTicksNormal = StatProfileConfigSupport.forgeDouble(configClass, "ATROXIIA_EGG_HATCH_TIME_TICKS_NORMAL");
                frostImpactEnabled = StatProfileConfigSupport.forgeBoolean(configClass, "ATROXIIA_FROST_IMPACT_ENABLED");
                aggressiveWild = StatProfileConfigSupport.forgeBoolean(configClass, "ATROXIIA_AGGRESSIVE_WILD");
            } catch (Exception ignored) {
            }
        }

        return new DragonAttributeConfig(
                maxHealth,
                armor,
                0.0D,
                Map.of(
                        "slam", DragonAbilityOverride.ofDamage(slamDamage),
                        "swipe", DragonAbilityOverride.ofDamage(swipeDamage),
                        "underwater_bite", DragonAbilityOverride.ofDamage(underwaterBiteDamage),
                        "gungnir_stab", DragonAbilityOverride.ofDamage(gungnirStabDamage),
                        "slither", DragonAbilityOverride.ofDamage(slitherDamage),
                        "precise_strike", DragonAbilityOverride.ofTuning(
                                preciseStrikeDamage, preciseStrikeKnockback, null,
                                preciseStrikeStunDurationTicks, null),
                        "devastating_sweep", DragonAbilityOverride.ofTuning(
                                devastatingSweepDamage, devastatingSweepKnockback, null, null, null),
                        "helheim_quake", DragonAbilityOverride.ofTuning(
                                helheimQuakeDamage, helheimQuakeKnockback, helheimQuakeSecondaryKnockback,
                                helheimQuakeStunDurationTicks, null),
                        "frost_impact", DragonAbilityOverride.ofTuning(
                                null, null, null, null, frostImpactEnabled)
                ),
                Map.of(
                        "ground_walk_speed", walkSpeed,
                        "ground_run_speed", runSpeed,
                        DragonAttributeConfig.JUMP_STRENGTH, jumpStrength,
                        DragonAttributeConfig.JUMP_FORWARD_BOOST, jumpForwardBoost,
                        "taming_chance_base", 20.0D,
                        "taming_chance_hearty", 33.3333D,
                        "taming_stun_health", tamingStunHealth,
                        "egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal
                ),
                Map.of(
                        "legacy_taming", false,
                        "aggressive_wild", aggressiveWild
                )
        );
    }
}
