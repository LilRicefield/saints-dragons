package com.leon.saintsdragons.common.config.dragon.profile;

import com.leon.saintsdragons.common.config.dragon.DragonAbilityOverride;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonElement;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonExplorationProfile;
import com.leon.saintsdragons.server.entity.component.DragonRoostProfile;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public final class HakugumaStatProfile {
    public static final double ATTACK_SOUND_BROADCAST_RADIUS = 20.0D;

    private HakugumaStatProfile() {
    }

    public static final class Entity {
        public static final float HITBOX_WIDTH = 2.5F;
        public static final float HITBOX_HEIGHT = 2.75F;
        public static final float MAX_UP_STEP = 1.25F;
        public static final double BABY_HEALTH_MULTIPLIER = 0.7D;
        public static final double BABY_ARMOR = 0.0D;
        public static final double MAX_HEALTH = 100.0D;
        public static final double ARMOR = 0.0D;
        public static final double GROUND_WALK_SPEED = 0.055D;
        public static final double GROUND_RUN_SPEED = 0.25D;
        public static final double ATTRIBUTE_ATTACK_DAMAGE = 4.0D;
        public static final double ATTRIBUTE_FOLLOW_RANGE = 24.0D;
        public static final double TAMING_STUN_HEALTH = 30.0D;
        public static final boolean AGGRESSIVE_WILD = false;

        private Entity() {
        }
    }

    public static final class Roost {
        public static final double TERRITORY_RADIUS = 48.0D;
        public static final double SLEEP_RADIUS = 3.0D;
        public static final int SLEEP_SETTLE_TICKS = 60;
        public static final DragonRoostProfile PROFILE = new DragonRoostProfile(TERRITORY_RADIUS, SLEEP_RADIUS);

        private Roost() {
        }
    }

    public static final class Spawn {
        public static final float ROOST_FAMILY_CHANCE = 0.05F;
        public static final int ROOST_FAMILY_BABIES = 1;

        private Spawn() {
        }
    }

    public static final class Egg {
        public static final int HATCH_TICKS = 20 * 60 * 15;

        private Egg() {
        }
    }

    public static final class Animation {
        public static final int SIT_TRANSITION_TICKS = 33;
        public static final int FALL_ASLEEP_TICKS = 33;
        public static final int WAKE_UP_TICKS = 33;
        public static final int EAT_TICKS = 33;
        public static final int HURT_TICKS = 17;
        public static final int DEATH_TICKS = 40;
        public static final int HURT_SOUND_TICKS = 22;
        public static final int EAT_SOUND_TICKS = 27;
        public static final int GRUMBLE_SOUND_TICKS = 41;
        public static final int MIN_AMBIENT_DELAY = 200;
        public static final int MAX_AMBIENT_DELAY = 600;
        public static final int POSE_BLEND_TICKS = 4;

        private Animation() {
        }
    }

    public static final class ClawCombo {
        public static final int CLIP_TICKS = 16;
        public static final int TRANSITION_TICKS = 0;
        public static final int OPENING_HIT_TICK = 9;
        public static final int FOLLOW_UP_HIT_TICK = 10;
        public static final double BASE_DAMAGE = Entity.ATTRIBUTE_ATTACK_DAMAGE + 6.0D;
        public static final double RANGE = 4.75D;
        public static final double HITBOX_HALF_WIDTH = 1.25D;
        public static final double HITBOX_HALF_HEIGHT = 1.35D;
        public static final double FORWARD_OFFSET = 0.75D;

        private ClawCombo() {
        }
    }

    public static final class IceBreath {
        public static final int ANIMATION_TICKS = 40;
        public static final float CHARGE_START_TICK = 0.4167F * 20.0F;
        public static final float CHARGE_END_TICK = 20.0F;
        public static final float OUTER_PULSE_DELAY_TICKS = 2.0F;
        public static final double BURST_RADIUS = 6.0D;
        public static final float BURST_DAMAGE = 12.0F;
        public static final int DEBUFF_DURATION_TICKS = 10 * 20;
        public static final int FREEZE_TICKS = 10 * 20;
        public static final int SNOW_BURST_PARTICLES = 28;
        public static final int CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS = 5 * 20;
        public static final double MUZZLE_HEIGHT = 1.95D;
        public static final double MUZZLE_FORWARD = 1.95D;
        public static final DragonElementalDamage.Profile DAMAGE_PROFILE =
                new DragonElementalDamage.Profile(Map.of("ice_breath", DragonElement.ICE));
        public static final int SOUND_TICKS = 109;

        private IceBreath() {
        }
    }

    public static final class RiderController {
        public static final double JUMP_STRENGTH = 0.60D;
        public static final double JUMP_FORWARD_BOOST = 0.30D;
        public static final double SWIM_SPEED = 0.36D;
        public static final double SWIM_IDLE_SINK = 0.02D;
        public static final List<DragonSeatDefinition> SEATS = List.of(DragonSeatDefinition.fromModel(
                "passengerBone", new Vec3(0.0D, 41.0D, -10.0D),
                new Vec3(0.0D, -0.60D, 0.0D)));

        private RiderController() {
        }
    }

    public static final class Brain {
        public static final DragonExplorationProfile EXPLORATION =
                new DragonExplorationProfile(20 * 28, 12, 23, 46, 3, 36);
        public static final float LOOK_TURN_SPEED = 30.0F;
        public static final double BREED_SPEED = 1.0D;
        public static final double BREED_PARTNER_RANGE = 20.0D;
        public static final double BREED_DISTANCE_SQR = 2500.0D;
        public static final int WANDER_INTERVAL_TICKS = 120;
        public static final double MIN_AGGRO_RANGE = 16.0D;
        public static final double MIN_RETAIN_RANGE = 32.0D;
        public static final int PLAYER_POLL_INTERVAL_TICKS = 10;
        public static final float WATER_ESCAPE_TURN_DEGREES = 8.0F;
        public static final double WATER_ESCAPE_SPEED = 0.12D;
        public static final double WATER_CHASE_SPEED = 0.12D;
        public static final float WATER_CHASE_TURN_DEGREES = 8.0F;
        public static final double ROOST_RETURN_SWIM_SPEED = 0.12D;
        public static final float ROOST_RETURN_SWIM_TURN_DEGREES = 8.0F;
        public static final int RECENT_ATTACKER_PRIORITY_TICKS = 20 * 30;

        private Brain() {
        }
    }

    public static final class GroundCombatBehaviour {
        public static final double MELEE_STOP_GAP = 2.0D;
        public static final double CLAW_REACH_GAP = 3.5D;
        public static final double ICE_BREATH_REACH_GAP = 4.5D;
        public static final float ATTACK_FACING_DEGREES = 35.0F;
        public static final float TURN_DEGREES_PER_TICK = 12.0F;
        public static final int MIN_COMBO_SWIPES = 2;
        public static final int MAX_COMBO_SWIPES = 4;
        public static final int POST_ATTACK_PAUSE_TICKS = 10;
        public static final int CLAW_CADENCE_TICKS = 20;
        public static final int ICE_BREATH_CADENCE_TICKS = 40;
        public static final int ICE_BREATH_COOLDOWN_TICKS = 120;
        public static final int ICE_BREATH_REFRESH_TICKS = 80;
        public static final float ICE_BREATH_CHANCE = 0.6F;
        public static final int ICE_BREATH_CROWD_SIZE = 2;

        private GroundCombatBehaviour() {
        }
    }

    public static final class Taming {
        public static final double CHANCE_BASE = 20.0D;
        public static final double CHANCE_HEARTY = 33.3333D;
        public static final float FEED_HEAL = 10.0F;
        public static final int REGENERATION_TICKS = 200;

        private Taming() {
        }
    }

    public static final class Harvesting {
        public static final int TUFT_COUNT = 3;

        private Harvesting() {
        }
    }

    public static DragonAttributeConfig defaults(boolean forge) {
        double maxHealth = Entity.MAX_HEALTH;
        double armor = Entity.ARMOR;
        double walkSpeed = Entity.GROUND_WALK_SPEED;
        double runSpeed = Entity.GROUND_RUN_SPEED;
        double clawDamage = ClawCombo.BASE_DAMAGE;
        double burstDamage = IceBreath.BURST_DAMAGE;
        double jumpStrength = RiderController.JUMP_STRENGTH;
        double jumpForwardBoost = RiderController.JUMP_FORWARD_BOOST;
        double tamingStunHealth = Entity.TAMING_STUN_HEALTH;
        double tamingChanceBase = Taming.CHANCE_BASE;
        double tamingChanceHearty = Taming.CHANCE_HEARTY;
        double eggHatchTicks = Egg.HATCH_TICKS;
        boolean aggressiveWild = Entity.AGGRESSIVE_WILD;
        if (forge) {
            try {
                Class<?> configClass = Class.forName("com.leon.saintsdragons.forge.platform.ForgeDragonAttributesConfig");
                maxHealth = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_MAX_HEALTH");
                armor = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_ARMOR");
                walkSpeed = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_GROUND_WALK_SPEED");
                runSpeed = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_GROUND_RUN_SPEED");
                clawDamage = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_CLAW_DAMAGE");
                burstDamage = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_ICE_BREATH_DAMAGE");
                jumpStrength = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_JUMP_STRENGTH");
                jumpForwardBoost = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_JUMP_FORWARD_BOOST");
                tamingStunHealth = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_TAMING_STUN_HEALTH");
                tamingChanceBase = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_TAMING_CHANCE_BASE");
                tamingChanceHearty = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_TAMING_CHANCE_HEARTY");
                eggHatchTicks = StatProfileConfigSupport.forgeDouble(configClass, "HAKUGUMA_EGG_HATCH_TIME_TICKS_NORMAL");
                aggressiveWild = StatProfileConfigSupport.forgeBoolean(configClass, "HAKUGUMA_AGGRESSIVE_WILD");
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return new DragonAttributeConfig(maxHealth, armor, DragonAttributeConfig.EMPTY.flyingSpeed(),
                Map.of("claw", DragonAbilityOverride.ofDamage(clawDamage),
                        "ice_breath", DragonAbilityOverride.ofDamage(burstDamage)),
                Map.of("ground_walk_speed", walkSpeed, "ground_run_speed", runSpeed,
                        DragonAttributeConfig.JUMP_STRENGTH, jumpStrength,
                        DragonAttributeConfig.JUMP_FORWARD_BOOST, jumpForwardBoost,
                        "egg_hatch_time_ticks_normal", eggHatchTicks,
                        "taming_stun_health", tamingStunHealth,
                        "taming_chance_base", tamingChanceBase,
                        "taming_chance_hearty", tamingChanceHearty),
                Map.of("aggressive_wild", aggressiveWild));
    }
}
