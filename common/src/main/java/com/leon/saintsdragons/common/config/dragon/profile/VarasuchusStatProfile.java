package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.entity.component.DragonRoostProfile;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class VarasuchusStatProfile {
    private VarasuchusStatProfile() {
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
        public static final double ARMOR = 8.0D;
        public static final double BITE_DAMAGE = 15.0D;
        public static final double SAVAGE_BITE_DAMAGE = 25.0D;
        public static final double TAIL_LASH_DAMAGE = 7.0D;
        public static final double TAILGUARD_PARRY_DAMAGE = 10.0D;
        public static final double TAILRUSH_DAMAGE = 10.0D;
        public static final double SAVAGE_RUSH_DAMAGE = 15.0D;
        public static final double CLAW_DAMAGE = 12.0D;
        public static final double HORN_THRUST_DAMAGE = 8.0D;
        public static final double HORN_THRUST_UNSHACKLED_DAMAGE = 15.8D;
        public static final double ONSLAUGHT_DAMAGE = 15.0D;
        public static final double SWIM_SPEED = 1.45D;
        public static final double TAMING_CHANCE = 16.6667D;
        public static final double TAMING_CHANCE_BEEF = 16.6667D;
        public static final double TAMING_CHANCE_TROPICAL = 25.0D;
        public static final boolean LEGACY_TAMING = false;
        public static final double EGG_HATCH_TIME_TICKS_NORMAL = 24000.0D;
        public static final boolean AGGRESSIVE_WILD = true;

        private Config() {
        }
    }

    public static final class SavageBiteAbility {
        public static final float BASE_DAMAGE = (float) Config.SAVAGE_BITE_DAMAGE;
        public static final float DEFAULT_ATTACK_DAMAGE = 10.0f;
        public static final double RANGE = 6.0;
        public static final double CLOSE_HIT_RANGE = 2.75;

        public static final int SOUND_TICKS = 24;
        public static final double HITBOX_HALF_WIDTH = 2.4;
        public static final double HITBOX_HALF_HEIGHT = 1.55;
        public static final double ANGLE_DEGREES = 95.0;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 6;
        public static final int RECOVERY_TICKS = 6;
        public static final int COOLDOWN_TICKS = 15;

        public static final double GROUND_LIFT = 0.08;
        public static final double AERIAL_OR_SWIM_LIFT = 0.2;
        public static final double PUSH_STRENGTH = 0.35;

        private SavageBiteAbility() {
        }
    }

    public static final class BiteAbility {
        public static final float BASE_DAMAGE = (float) Config.BITE_DAMAGE;
        public static final float DEFAULT_ATTACK_DAMAGE = 10.0f;
        public static final double RANGE = 5.0;
        public static final double CLOSE_HIT_RANGE = 2.5;

        public static final int SOUND_TICKS = 24;
        public static final double HITBOX_HALF_WIDTH = 3.0;
        public static final double HITBOX_HALF_HEIGHT = 1.35;
        public static final double ANGLE_DEGREES = 90.0;
        public static final double AI_DIRECT_EXTRA_REACH = VarasuchusStatProfile.BiteAbility.RANGE;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 6;
        public static final int RECOVERY_TICKS = 6;
        public static final int COOLDOWN_TICKS = 15;

        public static final double GROUND_LIFT = 0.05;
        public static final double AERIAL_OR_SWIM_LIFT = 0.15;
        public static final double PUSH_STRENGTH = 0.3;

        private BiteAbility() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 18, 12, 26, 52, 4, 25);
        public static final double BREED_SPEED = 1.0D;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.30D;
        public static final float SWIM_FOLLOW_TURN_DEGREES = 8.0F;
        public static final double SWIM_FOLLOW_SPEED = 0.25D;
        public static final float SWIM_WANDER_TURN_DEGREES = 6.0F;
        public static final double SWIM_WANDER_SPEED = 0.20D;
        public static final double ROOST_RETURN_SWIM_SPEED = 0.25D;
        public static final float ROOST_RETURN_SWIM_TURN_DEGREES = 8.0F;
        public static final double WATER_CHASE_SPEED = 0.30D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;

        private Brain() {
        }
    }

    public static final class ClawAbility {
        public static final float BASE_DAMAGE = (float) Config.CLAW_DAMAGE;
        public static final float DEFAULT_ATTACK_DAMAGE = 10.0f;
        public static final double RANGE = 6.5;
        public static final double BLOCK_BREAK_RANGE = 6.0;

        public static final double CLAW_ANGLE_DEG = 100.0;
        public static final double CLAW_SWIPE_HORIZONTAL = 3.0;
        public static final double CLAW_SWIPE_VERTICAL = 4.0;
        public static final double BLOCK_BREAK_WIDTH = 3.0;
        public static final double BLOCK_BREAK_HEIGHT = 6.0;

        public static final int STARTUP_TICKS = 1;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = 2;
        public static final int COOLDOWN_TICKS = 3;

        public static final int SOUND_TICKS = 30;

        private ClawAbility() {
        }
    }

    public static final class CombatBehaviour {
        public static final double BITE_RANGE = 5.0D;
        public static final double LAND_PREY_BITE_RANGE = 1.45D;
        public static final double HORN_RANGE = 5.0D;
        public static final double CLAW_RANGE = 3.5D;
        public static final float PHASE_TWO_HEALTH_THRESHOLD = 0.5F;

        public static final int MELEE_CADENCE_TICKS = 30;

        private CombatBehaviour() {
        }
    }

    public static final class Roost {
        public static final double TERRITORY_RADIUS = 48.0D;
        public static final double SLEEP_RADIUS = 3.0D;
        public static final DragonRoostProfile PROFILE = new DragonRoostProfile(TERRITORY_RADIUS, SLEEP_RADIUS);

        private Roost() {
        }
    }

    public static final class Entity {
        public static final double RIDDEN_SWIM_SPRINT_MULTIPLIER = 1.6D;
        public static final double GROUND_WALK_SPEED = 0.09D;
        public static final double GROUND_RUN_SPEED = 0.22D;
        public static final double RIDER_JUMP_STRENGTH = 1.0D;
        public static final double RIDER_JUMP_FORWARD_BOOST = 0.4D;
        public static final double BABY_MAX_HEALTH = 80.0D;
        public static final double BABY_ARMOR = 0.0D;
        public static final float MAX_UP_STEP = 1.25F;
        public static final double LEAP_HORIZONTAL_DRAG = 0.92D;
        public static final double MOVE_CLIMB_BODY_SHARE = 10.0D;
        public static final int WILD_RIDE_BUCK_COOLDOWN_TICKS = 20 * 5;
        public static final int WILD_RIDE_BUCK_DURATION_TICKS = 100;
        public static final double WILD_RIDE_BUCK_HORIZONTAL_SPEED = 1.0D;
        public static final double WILD_RIDE_BUCK_UPWARD_SPEED = 1.25D;
        public static final double BREED_PARTNER_RANGE = 30.0D;
        public static final double BREED_DISTANCE_SQR = 16.0D;
        public static final int FLEX_COOLDOWN_TICKS = 60;
        public static final int FLEX_SOUND_TICKS = 74;
        public static final int FLEX2_SOUND_TICKS = 142;
        private static final RoarVfxProfile.Ring ROAR_RING = new RoarVfxProfile.Ring(3.5F, 0.62F, 4.0F);
        public static final RoarVfxProfile FLEX_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, (int) Math.round(1.16D * 20.0D), 2 * 20, ROAR_RING);
        public static final RoarVfxProfile FLEX2_ROAR_VISUALS = RoarVfxProfile.withStandardSpray(
                "headController", null, 2 * 20, 6 * 20, ROAR_RING);
        public static final ScreenShakeProfile FLEX_SHAKE = flexShake(FLEX_ROAR_VISUALS);
        public static final ScreenShakeProfile FLEX2_SHAKE = flexShake(FLEX2_ROAR_VISUALS);
        public static final double ATTRIBUTE_FOLLOW_RANGE = 32.0D;
        public static final double ATTRIBUTE_KNOCKBACK_RESISTANCE = 1.0D;
        public static final double ATTRIBUTE_ATTACK_DAMAGE = 10.0D;
        public static final double FALLBACK_SWIM_SPEED = 1.45D;

        public static final int ROOST_SLEEP_SETTLE_TICKS = 60;
        public static final int RECENT_ATTACKER_PRIORITY_TICKS = 20 * 30;
        public static final float RIDER_KEY_PITCH_DEG = 25.0f;
        public static final int MIN_AMBIENT_DELAY = 200;
        public static final int MAX_AMBIENT_DELAY = 600;
        public static final int SCENT_ASSESSMENT_TICKS = 70;
        public static final float BABY_HITBOX_SCALE = 0.5F;
        public static final int FLEX_CONTROL_LOCK_TICKS = 60;
        public static final int FLEX2_CONTROL_LOCK_TICKS = 140;
        public static final float SHAKE_DECAY_PER_TICK = 0.02F;

        private Entity() {
        }

        private static ScreenShakeProfile flexShake(RoarVfxProfile visuals) {
            int duration = visuals.endTick() - visuals.startTick();
            return new ScreenShakeProfile(48.0F, 3.5F, duration, Math.min(20, duration));
        }
    }

    public static final class SeatedIdle {
        public static final int SELF_GROOM_TICKS = 100;
        public static final int SELF_GROOM_SOUND_TICKS = 118;
        public static final int SELF_GROOM_SHED_TICK = 50;

        private SeatedIdle() {
        }
    }

    public static final class Basking {
        public static final int ENTER_TICKS = 50;
        public static final int MAX_BASK_TICKS = 20 * 20;
        public static final int EXIT_TICKS = 50;
        public static final int EXIT_SOUND_TICKS = 38;
        public static final int BLEND_TICKS = 4;
        public static final int THREAT_WAIT_TICKS = 20;
        public static final int BITE_TICKS = 20;
        public static final int BITE_HIT_TICK = 5;
        public static final int BITE_SOUND_TICKS = 16;

        private Basking() {
        }
    }

    public static final class HornThrustAbility {
        public static final float DEFAULT_DAMAGE = (float) Config.HORN_THRUST_DAMAGE;
        public static final float DEFAULT_UNSHACKLED_DAMAGE = (float) Config.HORN_THRUST_UNSHACKLED_DAMAGE;
        public static final float DEFAULT_ATTACK_DAMAGE = 10.0f;
        public static final double GORE_RANGE = 5.0;

        public static final double GORE_ANGLE_DEG = 90.0;
        public static final double AI_DIRECT_EXTRA_REACH = VarasuchusStatProfile.HornThrustAbility.GORE_RANGE;

        public static final int STARTUP_TICKS = 5;
        public static final int ACTIVE_TICKS = 6;
        public static final int RECOVERY_TICKS = 6;
        public static final int COOLDOWN_TICKS = 3;

        public static final int SOUND_TICKS = 24;
        public static final float BASE_ARMOR_PENETRATION = 3.0f;
        public static final float BOOSTED_ARMOR_PENETRATION = 5.0f;
        public static final double BASE_KNOCKBACK = 2.0;
        public static final double BOOSTED_KNOCKBACK = 3.5;
        public static final float BASE_LIFT = 0.5f;
        public static final float BOOSTED_LIFT = 0.9f;

        private HornThrustAbility() {
        }
    }

    public static final class InteractionHandler {
        public static final double FALLBACK_TAMING_CHANCE = 16.6667D;
        public static final double FALLBACK_TAMING_CHANCE_TROPICAL = 25.0D;
        public static final double FALLBACK_TAMING_CHANCE_BEEF = 16.6667D;

        private InteractionHandler() {
        }
    }

    public static final class OnslaughtAbility {
        public static final float HIT_DAMAGE = (float) Config.ONSLAUGHT_DAMAGE;
        public static final double CLAW_RANGE = 6.5;

        public static final int TOTAL_TICKS = 93;
        public static final int SOUND_TICKS = 140;
        public static final double CLAW_HORIZONTAL = 3.0;
        public static final double CLAW_VERTICAL = 4.0;
        public static final double CLAW_ANGLE_DEG = 100.0;

        public static final int ACTIVE_TICKS = 93;
        public static final int COOLDOWN_TICKS = 16;
        public static final List<Integer> HIT_TICKS = List.of(2, 8, 14, 20, 24, 30, 36, 41, 46, 51, 61, 71, 78, 82);

        public static final double PUSH_DIRECTION_SCALE = 0.25D;
        public static final double PUSH_STRENGTH = 0.1D;

        private OnslaughtAbility() {
        }
    }

    public static final class TailLashAbility {
        public static final float DEFAULT_DAMAGE = (float) Config.TAIL_LASH_DAMAGE;
        public static final double RANGE = 9.8;
        public static final double KNOCKBACK_STRENGTH = 1.4;

        public static final double TAIL_ANGLE_DEG = 170.0;
        public static final double TAIL_SWIPE_HORIZONTAL = 4.0;
        public static final double TAIL_SWIPE_VERTICAL = 7.0;
        public static final int CONTROL_LOCK_TICKS = (int) Math.round(1.6667D * 20.0D) + 1;
        public static final int TAIL_ATTACK_SOUND_TICKS = 50;

        public static final int STARTUP_TICKS = 12;
        public static final int ACTIVE_TICKS = 2;
        public static final int RECOVERY_TICKS = CONTROL_LOCK_TICKS - STARTUP_TICKS - ACTIVE_TICKS;
        public static final int COOLDOWN_TICKS = 5;

        public static final double LIFT_FORCE = 0.2;

        private TailLashAbility() {
        }
    }

    public static final class TailguardAbility {
        public static final int GUARD_COOLDOWN_TICKS = 4 * 10;
        public static final int PARRY_COOLDOWN_TICKS = 15 * 20;
        public static final float DEFAULT_PARRY_DAMAGE = (float) Config.TAILGUARD_PARRY_DAMAGE;
        public static final double PARRY_RANGE_SQR = 8.0D * 8.0D;
        public static final double KNOCKBACK_STRENGTH = 1.5D;

        public static final int BLEND_TICKS = 2;
        public static final int STARTUP_TICKS = (int) Math.round(1.125D * 20.0D);
        public static final int MAX_USE_TICKS = 20 * 20;
        public static final int MAX_HOLD_TICKS = Math.max(1, MAX_USE_TICKS - STARTUP_TICKS - BLEND_TICKS);
        public static final int CANCEL_TICKS = 20;
        public static final int PARRY_TICKS = (int) Math.round(0.75D * 20.0D);
        public static final double PARRY_SWEEP_HORIZONTAL = 6.5D;
        public static final double PARRY_SWEEP_VERTICAL = 3.0D;

        public static final double LIFT_FORCE = 0.35D;

        public static final int CONTROL_LOCK_REFRESH_TICKS = 3;

        private TailguardAbility() {
        }
    }

    public static final class TargetingBehaviour {
        public static final double BABY_PROTECTION_RANGE = 16.0D;
        public static final double COMMITTED_RETENTION_MULTIPLIER = 2.0D;

        private TargetingBehaviour() {
        }
    }

    public static final class RiderController {
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", "passengerSeat0", new Vec3(0.0D, 53.56904D, -55.70184D),
                new Vec3(0.0D, -0.568065D, 0.231365D))
                .withBoneLocator(0.0D, -3.0D, 0.0D));

        public static final double SWIM_SPRINT_MULTIPLIER = 1.3D;

        private RiderController() {
        }
    }

    public static final class UnshackledAbility {
        public static final int GROUND_TRANSITION_TICKS = 21;
        // Both phase shifts use 1.0417-second clips on land and in water.
        public static final int UNDERWATER_TRANSITION_TICKS = GROUND_TRANSITION_TICKS;
        public static final int PHASE_TWO_SOUND_TICKS = 60;
        public static final int PHASE_TWO_UNDERWATER_SOUND_TICKS = 60;
        public static final int PHASE_ONE_UNDERWATER_SOUND_TICKS = 20;

        public static final int COOLDOWN_TICKS = 0;

        public static final int LINGER_TICKS = 20 * 30;

        private UnshackledAbility() {
        }
    }

    public static final class DashAbility {
        public static final float TAILRUSH_DAMAGE = (float) Config.TAILRUSH_DAMAGE;
        public static final float SAVAGE_RUSH_DAMAGE = (float) Config.SAVAGE_RUSH_DAMAGE;

        public static final int PHASE_ONE_WINDUP_TICKS = (int) Math.round(0.2917D * 20.0D);
        public static final int PHASE_ONE_STOP_TICK = (int) Math.round(1.125D * 20.0D);
        public static final int PHASE_ONE_HIT_TICK = 32;
        public static final int PHASE_TWO_HIT_TICK = 18;
        public static final double HITBOX_INFLATE = 8.0D;
        public static final double TAIL_SWIPE_KNOCKBACK = 2.0D;
        public static final double TAIL_SWIPE_LIFT = 0.8D;

        private DashAbility() {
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
        double savageBiteDamage = Config.SAVAGE_BITE_DAMAGE;
        double tailLashDamage = Config.TAIL_LASH_DAMAGE;
        double tailguardParryDamage = Config.TAILGUARD_PARRY_DAMAGE;
        double tailrushDamage = Config.TAILRUSH_DAMAGE;
        double savageRushDamage = Config.SAVAGE_RUSH_DAMAGE;
        double clawDamage = Config.CLAW_DAMAGE;
        double hornThrustDamage = Config.HORN_THRUST_DAMAGE;
        double hornThrustUnshackledDamage = Config.HORN_THRUST_UNSHACKLED_DAMAGE;
        double onslaughtDamage = Config.ONSLAUGHT_DAMAGE;
        double swimSpeed = Config.SWIM_SPEED;
        double tamingChance = Config.TAMING_CHANCE;
        double tamingChanceBeef = Config.TAMING_CHANCE_BEEF;
        double tamingChanceTropical = Config.TAMING_CHANCE_TROPICAL;
        boolean legacyTaming = Config.LEGACY_TAMING;
        double eggHatchTimeTicksNormal = Config.EGG_HATCH_TIME_TICKS_NORMAL;
        boolean aggressiveWild = Config.AGGRESSIVE_WILD;

        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "VARASUCHUS_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "VARASUCHUS_GROUND_RUN_SPEED");
                jumpStrength = StatProfileConfigSupport.forgeDouble(configClass, "VARASUCHUS_JUMP_STRENGTH");
                jumpForwardBoost = StatProfileConfigSupport.forgeDouble(configClass, "VARASUCHUS_JUMP_FORWARD_BOOST");
                maxHealth = (double) configClass.getField("VARASUCHUS_MAX_HEALTH").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_MAX_HEALTH").get(null));
                armor = (double) configClass.getField("VARASUCHUS_ARMOR").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_ARMOR").get(null));
                biteDamage = (double) configClass.getField("VARASUCHUS_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_BITE_DAMAGE").get(null));
                savageBiteDamage = (double) configClass.getField("VARASUCHUS_SAVAGE_BITE_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_SAVAGE_BITE_DAMAGE").get(null));
                tailLashDamage = (double) configClass.getField("VARASUCHUS_TAIL_LASH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAIL_LASH_DAMAGE").get(null));
                tailguardParryDamage = (double) configClass.getField("VARASUCHUS_TAILGUARD_PARRY_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAILGUARD_PARRY_DAMAGE").get(null));
                tailrushDamage = (double) configClass.getField("VARASUCHUS_TAILRUSH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAILRUSH_DAMAGE").get(null));
                savageRushDamage = (double) configClass.getField("VARASUCHUS_SAVAGE_RUSH_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_SAVAGE_RUSH_DAMAGE").get(null));
                clawDamage = (double) configClass.getField("VARASUCHUS_CLAW_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_CLAW_DAMAGE").get(null));
                hornThrustDamage = (double) configClass.getField("VARASUCHUS_HORN_THRUST_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_HORN_THRUST_DAMAGE").get(null));
                hornThrustUnshackledDamage = (double) configClass.getField("VARASUCHUS_HORN_THRUST_UNSHACKLED_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_HORN_THRUST_UNSHACKLED_DAMAGE").get(null));
                onslaughtDamage = (double) configClass.getField("VARASUCHUS_ONSLAUGHT_DAMAGE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_ONSLAUGHT_DAMAGE").get(null));
                swimSpeed = (double) configClass.getField("VARASUCHUS_SWIM_SPEED").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_SWIM_SPEED").get(null));
                tamingChance = (double) configClass.getField("VARASUCHUS_TAMING_CHANCE").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAMING_CHANCE").get(null));
                tamingChanceBeef = (double) configClass.getField("VARASUCHUS_TAMING_CHANCE_BEEF").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAMING_CHANCE_BEEF").get(null));
                tamingChanceTropical = (double) configClass.getField("VARASUCHUS_TAMING_CHANCE_TROPICAL").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_TAMING_CHANCE_TROPICAL").get(null));
                legacyTaming = (boolean) configClass.getField("VARASUCHUS_LEGACY_TAMING").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_LEGACY_TAMING").get(null));
                eggHatchTimeTicksNormal = (double) configClass.getField("VARASUCHUS_EGG_HATCH_TIME_TICKS_NORMAL").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_EGG_HATCH_TIME_TICKS_NORMAL").get(null));
                aggressiveWild = (boolean) configClass.getField("VARASUCHUS_AGGRESSIVE_WILD").get(null).getClass().getMethod("get").invoke(configClass.getField("VARASUCHUS_AGGRESSIVE_WILD").get(null));
            } catch (Exception ignored) {
            }
        }

        return new DragonAttributeConfig(
                maxHealth,
                armor,
                0.0D,
                Map.of(
                        "bite", DragonAbilityOverride.ofDamage(biteDamage),
                        "savage_bite", DragonAbilityOverride.ofDamage(savageBiteDamage),
                        "tail_lash", DragonAbilityOverride.ofDamage(tailLashDamage),
                        "tailguard_parry", DragonAbilityOverride.ofDamage(tailguardParryDamage),
                        "tailrush", DragonAbilityOverride.ofDamage(tailrushDamage),
                        "savage_rush", DragonAbilityOverride.ofDamage(savageRushDamage),
                        "claw", DragonAbilityOverride.ofDamage(clawDamage),
                        "horn_thrust", DragonAbilityOverride.ofDamage(hornThrustDamage),
                        "horn_thrust_unshackled", DragonAbilityOverride.ofDamage(hornThrustUnshackledDamage),
                        "onslaught", DragonAbilityOverride.ofDamage(onslaughtDamage)
                ),
                Map.of(
                        "ground_walk_speed", walkSpeed,
                        "ground_run_speed", runSpeed,
                        DragonAttributeConfig.JUMP_STRENGTH, jumpStrength,
                        DragonAttributeConfig.JUMP_FORWARD_BOOST, jumpForwardBoost,
                        "swim_speed", swimSpeed,
                        "taming_chance", tamingChance,
                        "taming_chance_beef", tamingChanceBeef,
                        "taming_chance_tropical", tamingChanceTropical,
                        "egg_hatch_time_ticks_normal", eggHatchTimeTicksNormal
                ),
                Map.of(
                        "legacy_taming", legacyTaming,
                        "aggressive_wild", aggressiveWild
                )
        );
    }
}
