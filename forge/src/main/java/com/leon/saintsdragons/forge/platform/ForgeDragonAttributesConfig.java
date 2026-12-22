package com.leon.saintsdragons.forge.platform;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.common.config.dragon.profile.CindervaneStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.StegonautStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.NulljawStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import net.minecraftforge.common.ForgeConfigSpec;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Forge dragon attributes configuration.
 * Builds a ForgeConfigSpec for all dragon attributes including health, armor, speeds, abilities, and taming.
 */

public final class ForgeDragonAttributesConfig {
    public static ForgeConfigSpec.DoubleValue CINDERVANE_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue RAEVYX_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue RAEVYX_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue VOLITANS_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue VOLITANS_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_ARMOR;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_FLYING_SPEED;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_CLAW_DAMAGE;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_GROUND_WALK_SPEED;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_GROUND_RUN_SPEED;
    public static ForgeConfigSpec.IntValue SYLVESTRIA_EGG_HATCH_TIME_TICKS_NORMAL;
    public static ForgeConfigSpec.IntValue SYLVESTRIA_FEATHER_FLARE_STUN_TICKS;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue SYLVESTRIA_TAMING_CHANCE_HEARTY;

    // Hakuguma
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_ARMOR;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_GROUND_WALK_SPEED;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_GROUND_RUN_SPEED;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_CLAW_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_ICE_BREATH_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_JUMP_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_JUMP_FORWARD_BOOST;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_TAMING_STUN_HEALTH;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_TAMING_CHANCE_BASE;
    public static final ForgeConfigSpec.DoubleValue HAKUGUMA_TAMING_CHANCE_HEARTY;
    public static final ForgeConfigSpec.IntValue HAKUGUMA_EGG_HATCH_TIME_TICKS_NORMAL;
    public static final ForgeConfigSpec.BooleanValue HAKUGUMA_AGGRESSIVE_WILD;

    // Rider ground jumps
    public static final ForgeConfigSpec.DoubleValue VARASUCHUS_JUMP_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue VARASUCHUS_JUMP_FORWARD_BOOST;
    public static final ForgeConfigSpec.DoubleValue STEGONAUT_JUMP_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue STEGONAUT_JUMP_FORWARD_BOOST;
    public static final ForgeConfigSpec.DoubleValue ATROXIIA_JUMP_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue ATROXIIA_JUMP_FORWARD_BOOST;

    public static ForgeConfigSpec ATTRIBUTES_SPEC;

    // Cindervane
    public static ForgeConfigSpec.DoubleValue CINDERVANE_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_ARMOR;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_FLYING_SPEED;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_TWIN_FANG_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_RAKING_TALONS_HIT1_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_RAKING_TALONS_HIT2_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_MAGMA_VOLLEY_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_MAGMA_VOLLEY_COOLDOWN_SECONDS;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_KINDLE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_TAMING_CHANCE_CHICKEN;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_TAMING_CHANCE_HEARTY;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_EGG_HATCH_CHANCE_NORMAL;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_MARTYRFALL_DAMAGE;
    public static ForgeConfigSpec.DoubleValue CINDERVANE_MARTYRFALL_SELF_DAMAGE_ON_CRASH;
    public static ForgeConfigSpec.BooleanValue CINDERVANE_AGGRESSIVE_WILD;

    // Raevyx
    public static ForgeConfigSpec.DoubleValue RAEVYX_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue RAEVYX_ARMOR;
    public static ForgeConfigSpec.DoubleValue RAEVYX_FLYING_SPEED;
    public static ForgeConfigSpec.BooleanValue RAEVYX_DIVE_LOOP_ENABLED;
    public static ForgeConfigSpec.DoubleValue RAEVYX_VOLTFANG_DAMAGE;
    public static ForgeConfigSpec.DoubleValue RAEVYX_THUNDERLANCE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue RAEVYX_IMPALER_DAMAGE;
    public static ForgeConfigSpec.DoubleValue RAEVYX_FLASHSTEP_DAMAGE;
    public static ForgeConfigSpec.DoubleValue RAEVYX_THUNDERLANCE_DRAIN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue RAEVYX_THUNDERLANCE_REGEN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TEMPEST_ASCENDANT_COOLDOWN_TICKS;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_TICKS;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TEMPEST_ASCENDANT_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TAMING_CHANCE_MUTTON;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TAMING_CHANCE_PORKCHOP;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TAMING_CHANCE_HEARTY;
    public static ForgeConfigSpec.DoubleValue RAEVYX_TAMING_STUN_HEALTH;
    public static ForgeConfigSpec.BooleanValue RAEVYX_LEGACY_TAMING;
    public static ForgeConfigSpec.DoubleValue RAEVYX_EGG_HATCH_TIME_TICKS_NORMAL;
    public static ForgeConfigSpec.DoubleValue RAEVYX_EGG_HATCH_TIME_TICKS_THUNDER;
    public static ForgeConfigSpec.BooleanValue RAEVYX_AGGRESSIVE_WILD;

    // Varasuchus
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_ARMOR;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_SAVAGE_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAIL_LASH_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAILGUARD_PARRY_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAILRUSH_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_SAVAGE_RUSH_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_CLAW_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_HORN_THRUST_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_HORN_THRUST_UNSHACKLED_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_ONSLAUGHT_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_SWIM_SPEED;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAMING_CHANCE;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAMING_CHANCE_BEEF;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_TAMING_CHANCE_TROPICAL;
    public static ForgeConfigSpec.BooleanValue VARASUCHUS_LEGACY_TAMING;
    public static ForgeConfigSpec.DoubleValue VARASUCHUS_EGG_HATCH_TIME_TICKS_NORMAL;
    public static ForgeConfigSpec.BooleanValue VARASUCHUS_AGGRESSIVE_WILD;

    // Ignivorus
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_ARMOR;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_FLYING_SPEED;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_FLAMING_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_BODY_SLAM_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_LEAPING_BODY_SLAM_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_INFERNAL_BREATH_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_PYROCLAST_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_MAGMA_UPHEAVAL_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_WING_SWIPE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_STOMP_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_CATACLYSMIC_CHARGE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_SKYFALL_DAMAGE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_SKYFALL_PENALTY_HEALTH;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_INFERNAL_BREATH_DRAIN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_INFERNAL_BREATH_REGEN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_CHANCE_BEEF;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_CHANCE_MUTTON;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_CHANCE_PORKCHOP;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_CHANCE_HEARTY;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_TAMING_STUN_HEALTH;
    public static ForgeConfigSpec.BooleanValue IGNIVORUS_LEGACY_TAMING;
    public static ForgeConfigSpec.DoubleValue IGNIVORUS_EGG_HATCH_CHANCE_NORMAL;
    public static ForgeConfigSpec.BooleanValue IGNIVORUS_AGGRESSIVE_WILD;
    public static ForgeConfigSpec.BooleanValue IGNIVORUS_DOVAHKIIN_MODE;

    // Stegonaut
    public static ForgeConfigSpec.DoubleValue STEGONAUT_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_ARMOR;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_CHIN_SLAM_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_EATING_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM2_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM2_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM_PILLAR_DAMAGE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_GROUND_SLAM_PILLAR_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_TAMING_CHANCE_HEARTY;
    public static ForgeConfigSpec.DoubleValue STEGONAUT_EGG_HATCH_CHANCE_NORMAL;
    public static ForgeConfigSpec.BooleanValue STEGONAUT_AGGRESSIVE_WILD;

    // Volitans
    public static ForgeConfigSpec.DoubleValue VOLITANS_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ARMOR;
    public static ForgeConfigSpec.DoubleValue VOLITANS_FLYING_SPEED;
    public static ForgeConfigSpec.DoubleValue VOLITANS_RIDER_SWIM_SPEED;
    public static ForgeConfigSpec.DoubleValue VOLITANS_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_CLAW_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_HORN_GORE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_GROUND_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_AIR_WATER_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_EARTHBREACH_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_VENOM_GLOBULES_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_TORRENT_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_MIASMA_DAMAGE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_TAMING_CHANCE_BASE;
    public static ForgeConfigSpec.DoubleValue VOLITANS_TAMING_CHANCE_HEARTY;
    public static ForgeConfigSpec.DoubleValue VOLITANS_TAMING_STUN_HEALTH;
    public static ForgeConfigSpec.BooleanValue VOLITANS_LEGACY_TAMING;
    public static ForgeConfigSpec.DoubleValue VOLITANS_EGG_HATCH_CHANCE_NORMAL;
    public static ForgeConfigSpec.DoubleValue VOLITANS_BREATH_ACTIVE_TICKS_MAX;
    public static ForgeConfigSpec.DoubleValue VOLITANS_BREATH_DRAIN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue VOLITANS_BREATH_REGEN_PER_TICK;
    public static ForgeConfigSpec.DoubleValue VOLITANS_MIASMA_POISON_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue VOLITANS_MIASMA_POISON_LEVEL;
    public static ForgeConfigSpec.DoubleValue VOLITANS_VENOM_GLOBULES_POISON_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue VOLITANS_VENOM_GLOBULES_POISON_LEVEL;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_GROUND_POISON_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_GROUND_POISON_LEVEL;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_AIR_WATER_POISON_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue VOLITANS_ROAR_AIR_WATER_POISON_LEVEL;
    public static ForgeConfigSpec.BooleanValue VOLITANS_AGGRESSIVE_WILD;

    // Nulljaw
    public static ForgeConfigSpec.DoubleValue NULLJAW_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue NULLJAW_ARMOR;
    public static ForgeConfigSpec.DoubleValue NULLJAW_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue NULLJAW_INVISIBILITY_DURATION_TICKS;

    // Atroxiia
    public static ForgeConfigSpec.DoubleValue ATROXIIA_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_TAMING_STUN_HEALTH;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_ARMOR;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_SLAM_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_SWIPE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_UNDERWATER_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_GUNGNIR_STAB_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_SLITHER_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_PRECISE_STRIKE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_PRECISE_STRIKE_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_PRECISE_STRIKE_STUN_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_DEVASTATING_SWEEP_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_DEVASTATING_SWEEP_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_HELHEIM_QUAKE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_HELHEIM_QUAKE_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_HELHEIM_QUAKE_SECONDARY_KNOCKBACK;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_HELHEIM_QUAKE_STUN_DURATION_TICKS;
    public static ForgeConfigSpec.DoubleValue ATROXIIA_EGG_HATCH_TIME_TICKS_NORMAL;
    public static ForgeConfigSpec.BooleanValue ATROXIIA_FROST_IMPACT_ENABLED;
    public static ForgeConfigSpec.BooleanValue ATROXIIA_AGGRESSIVE_WILD;

    // Draconian Swarm
    public static ForgeConfigSpec.IntValue SWARM_WAVE_1_COUNT;
    public static ForgeConfigSpec.IntValue SWARM_WAVE_2_COUNT;
    public static ForgeConfigSpec.IntValue SWARM_WAVE_3_COUNT;
    public static ForgeConfigSpec.DoubleValue SWARM_LATCHER_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue SWARM_LATCHER_ARMOR;
    public static ForgeConfigSpec.DoubleValue SWARM_LATCHER_CHASE_SPEED;
    public static ForgeConfigSpec.DoubleValue SWARM_LATCHER_BITE_DAMAGE;
    public static ForgeConfigSpec.DoubleValue SWARM_WINGED_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue SWARM_WINGED_ARMOR;
    public static ForgeConfigSpec.DoubleValue SWARM_WINGED_CHASE_SPEED;
    public static ForgeConfigSpec.DoubleValue SWARM_WINGED_HOOK_AND_PULL_DAMAGE;
    public static ForgeConfigSpec.DoubleValue SWARM_WINGED_DIVE_BOMB_DAMAGE;
    public static ForgeConfigSpec.DoubleValue SWARM_WHETTLED_MAX_HEALTH;
    public static ForgeConfigSpec.DoubleValue SWARM_WHETTLED_ARMOR;
    public static ForgeConfigSpec.DoubleValue SWARM_WHETTLED_CHASE_SPEED;
    public static ForgeConfigSpec.DoubleValue SWARM_WHETTLED_CLAW_ATTACK_DAMAGE;
    public static ForgeConfigSpec.DoubleValue SWARM_WHETTLED_LUNGE_DAMAGE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("sylvestria");
        SYLVESTRIA_MAX_HEALTH = builder.defineInRange("max_health", SylvestriaStatProfile.Entity.MAX_HEALTH, 1.0D, 100000.0D);
        SYLVESTRIA_ARMOR = builder.defineInRange("armor", SylvestriaStatProfile.Entity.ARMOR, 0.0D, 1000.0D);
        SYLVESTRIA_FLYING_SPEED = builder.defineInRange("flying_speed", SylvestriaStatProfile.Entity.FLYING_SPEED, 0.0D, 2.0D);
        SYLVESTRIA_CLAW_DAMAGE = builder.defineInRange("claw_damage", (double) SylvestriaStatProfile.ClawAbility.BASE_DAMAGE_PER_HIT, 0.0D, 100000.0D);
        SYLVESTRIA_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", SylvestriaStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        SYLVESTRIA_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", SylvestriaStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        SYLVESTRIA_EGG_HATCH_TIME_TICKS_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", SylvestriaStatProfile.Egg.MAX_HATCH_TICKS, 20, SylvestriaStatProfile.Egg.MAX_HATCH_TICKS);
        SYLVESTRIA_FEATHER_FLARE_STUN_TICKS = builder.defineInRange("feather_flare_stun_ticks", SylvestriaStatProfile.FeatherFlareAbility.MOB_STUN_TICKS, 0, 72000);
        SYLVESTRIA_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", SylvestriaStatProfile.Wild.TAME_CHANCE_BASE, 0.0D, 100.0D);
        SYLVESTRIA_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", SylvestriaStatProfile.Wild.TAME_CHANCE_HEARTY, 0.0D, 100.0D);
        builder.pop();

        builder.push("hakuguma");
        HAKUGUMA_MAX_HEALTH = builder.defineInRange("max_health",
                HakugumaStatProfile.Entity.MAX_HEALTH, 1.0D, 100000.0D);
        HAKUGUMA_ARMOR = builder.defineInRange("armor",
                HakugumaStatProfile.Entity.ARMOR, 0.0D, 1000.0D);
        HAKUGUMA_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed",
                HakugumaStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        HAKUGUMA_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed",
                HakugumaStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        HAKUGUMA_CLAW_DAMAGE = builder.defineInRange("claw_damage",
                HakugumaStatProfile.ClawCombo.BASE_DAMAGE, 0.0D, 100000.0D);
        HAKUGUMA_ICE_BREATH_DAMAGE = builder.defineInRange("ice_breath_damage",
                (double) HakugumaStatProfile.IceBreath.BURST_DAMAGE, 0.0D, 100000.0D);
        HAKUGUMA_JUMP_STRENGTH = builder.defineInRange(DragonAttributeConfig.JUMP_STRENGTH,
                HakugumaStatProfile.RiderController.JUMP_STRENGTH, 0.0D, DragonAttributeConfig.MAX_JUMP_STRENGTH);
        HAKUGUMA_JUMP_FORWARD_BOOST = builder.defineInRange(DragonAttributeConfig.JUMP_FORWARD_BOOST,
                HakugumaStatProfile.RiderController.JUMP_FORWARD_BOOST, 0.0D, DragonAttributeConfig.MAX_JUMP_FORWARD_BOOST);
        HAKUGUMA_TAMING_STUN_HEALTH = builder.defineInRange("taming_stun_health",
                HakugumaStatProfile.Entity.TAMING_STUN_HEALTH, 0.0D, 100000.0D);
        HAKUGUMA_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base",
                HakugumaStatProfile.Taming.CHANCE_BASE, 0.0D, 100.0D);
        HAKUGUMA_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty",
                HakugumaStatProfile.Taming.CHANCE_HEARTY, 0.0D, 100.0D);
        HAKUGUMA_EGG_HATCH_TIME_TICKS_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal",
                HakugumaStatProfile.Egg.HATCH_TICKS, 20, 72000);
        HAKUGUMA_AGGRESSIVE_WILD = builder.define("aggressive_wild", HakugumaStatProfile.Entity.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("cindervane");
        CINDERVANE_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", CindervaneStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        CINDERVANE_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", CindervaneStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        CINDERVANE_MAX_HEALTH = builder.defineInRange("max_health", CindervaneStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        CINDERVANE_ARMOR = builder.defineInRange("armor", CindervaneStatProfile.Config.ARMOR, 0.0, 100000.0);
        CINDERVANE_FLYING_SPEED = builder.defineInRange("flying_speed", CindervaneStatProfile.Config.FLYING_SPEED, 0.0, 2.0);
        CINDERVANE_BITE_DAMAGE = builder.defineInRange("bite_damage", CindervaneStatProfile.Config.BITE_DAMAGE, 0.0, 100000.0);
        CINDERVANE_TWIN_FANG_DAMAGE = builder.defineInRange("twin_fang_damage", CindervaneStatProfile.Config.TWIN_FANG_DAMAGE, 0.0, 100000.0);
        CINDERVANE_RAKING_TALONS_HIT1_DAMAGE = builder.defineInRange("raking_talons_hit1_damage", CindervaneStatProfile.Config.RAKING_TALONS_HIT1_DAMAGE, 0.0, 100000.0);
        CINDERVANE_RAKING_TALONS_HIT2_DAMAGE = builder.defineInRange("raking_talons_hit2_damage", CindervaneStatProfile.Config.RAKING_TALONS_HIT2_DAMAGE, 0.0, 100000.0);
        CINDERVANE_MAGMA_VOLLEY_DAMAGE = builder.defineInRange("magma_volley_damage", CindervaneStatProfile.Config.MAGMA_VOLLEY_DAMAGE, 0.0, 100000.0);
        CINDERVANE_MAGMA_VOLLEY_COOLDOWN_SECONDS = builder.defineInRange("magma_volley_cooldown_seconds", CindervaneStatProfile.Config.MAGMA_VOLLEY_COOLDOWN_SECONDS, 0.0, 6000.0);
        CINDERVANE_KINDLE_DAMAGE = builder.defineInRange("kindle_damage", CindervaneStatProfile.Config.KINDLE_DAMAGE, 0.0, 100000.0);
        CINDERVANE_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", CindervaneStatProfile.Config.TAMING_CHANCE_BASE, 0.0, 100.0);
        CINDERVANE_TAMING_CHANCE_CHICKEN = builder.defineInRange("taming_chance_chicken", CindervaneStatProfile.Config.TAMING_CHANCE_CHICKEN, 0.0, 100.0);
        CINDERVANE_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", CindervaneStatProfile.Config.TAMING_CHANCE_HEARTY, 0.0, 100.0);
        CINDERVANE_EGG_HATCH_CHANCE_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", CindervaneStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        CINDERVANE_MARTYRFALL_DAMAGE = builder.defineInRange("martyrfall_damage", CindervaneStatProfile.Config.MARTYRFALL_DAMAGE, 0.0, 100000.0);
        CINDERVANE_MARTYRFALL_SELF_DAMAGE_ON_CRASH = builder.defineInRange("martyrfall_self_damage_on_crash", CindervaneStatProfile.Config.MARTYRFALL_SELF_DAMAGE_ON_CRASH, 0.0, 100000.0);
        CINDERVANE_AGGRESSIVE_WILD = builder.define("aggressive_wild", CindervaneStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("raevyx");
        RAEVYX_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", RaevyxStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        RAEVYX_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", RaevyxStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        RAEVYX_MAX_HEALTH = builder.defineInRange("max_health", RaevyxStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        RAEVYX_ARMOR = builder.defineInRange("armor", RaevyxStatProfile.Config.ARMOR, 0.0, 100000.0);
        RAEVYX_FLYING_SPEED = builder.defineInRange("flying_speed", RaevyxStatProfile.Config.FLYING_SPEED, 0.0, 2.0);
        RAEVYX_DIVE_LOOP_ENABLED = builder.define("dive_loop_enabled", RaevyxStatProfile.Config.DIVE_LOOP_ENABLED);
        RAEVYX_VOLTFANG_DAMAGE = builder.defineInRange("voltfang_damage", RaevyxStatProfile.Config.VOLTFANG_DAMAGE, 0.0, 100000.0);
        RAEVYX_THUNDERLANCE_DAMAGE = builder.defineInRange("thunderlance_damage", RaevyxStatProfile.Config.THUNDERLANCE_DAMAGE, 0.0, 100000.0);
        RAEVYX_IMPALER_DAMAGE = builder.defineInRange("impaler_damage", RaevyxStatProfile.Config.IMPALER_DAMAGE, 0.0, 100000.0);
        RAEVYX_FLASHSTEP_DAMAGE = builder.defineInRange("flashstep_damage", RaevyxStatProfile.Config.FLASHSTEP_DAMAGE, 0.0, 100000.0);
        RAEVYX_THUNDERLANCE_DRAIN_PER_TICK = builder.defineInRange("thunderlance_drain_per_tick", RaevyxStatProfile.Config.THUNDERLANCE_DRAIN_PER_TICK, 0.0, 1.0);
        RAEVYX_THUNDERLANCE_REGEN_PER_TICK = builder.defineInRange("thunderlance_regen_per_tick", RaevyxStatProfile.Config.THUNDERLANCE_REGEN_PER_TICK, 0.0, 1.0);
        RAEVYX_TEMPEST_ASCENDANT_COOLDOWN_TICKS = builder.defineInRange("tempest_ascendant_cooldown_ticks", RaevyxStatProfile.Config.TEMPEST_ASCENDANT_COOLDOWN_TICKS, 20.0, 120000.0);
        RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_TICKS = builder.defineInRange("tempest_ascendant_supercharge_ticks", RaevyxStatProfile.Config.TEMPEST_ASCENDANT_SUPERCHARGE_TICKS, 20.0, 120000.0);
        RAEVYX_TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER = builder.defineInRange("tempest_ascendant_supercharge_damage_multiplier", RaevyxStatProfile.Config.TEMPEST_ASCENDANT_SUPERCHARGE_DAMAGE_MULTIPLIER, 0.0, 100.0);
        RAEVYX_TEMPEST_ASCENDANT_DURATION_TICKS = builder.defineInRange("tempest_ascendant_duration_ticks", RaevyxStatProfile.Config.TEMPEST_ASCENDANT_DURATION_TICKS, 20.0, 120000.0);
        RAEVYX_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", RaevyxStatProfile.Config.TAMING_CHANCE_BASE, 0.0, 100.0);
        RAEVYX_TAMING_CHANCE_MUTTON = builder.defineInRange("taming_chance_mutton", RaevyxStatProfile.Config.TAMING_CHANCE_MUTTON, 0.0, 100.0);
        RAEVYX_TAMING_CHANCE_PORKCHOP = builder.defineInRange("taming_chance_porkchop", RaevyxStatProfile.Config.TAMING_CHANCE_PORKCHOP, 0.0, 100.0);
        RAEVYX_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", RaevyxStatProfile.Config.TAMING_CHANCE_HEARTY, 0.0, 100.0);
        RAEVYX_TAMING_STUN_HEALTH = builder.defineInRange("taming_stun_health", RaevyxStatProfile.ForgeDefaults.TAMING_STUN_HEALTH, 0.0, 1000.0);
        RAEVYX_EGG_HATCH_TIME_TICKS_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", RaevyxStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        RAEVYX_EGG_HATCH_TIME_TICKS_THUNDER = builder.defineInRange("egg_hatch_time_ticks_thunder", RaevyxStatProfile.Config.EGG_HATCH_TIME_TICKS_THUNDER, 20.0, 72000.0);
        RAEVYX_LEGACY_TAMING = builder.define("legacy_taming", RaevyxStatProfile.Config.LEGACY_TAMING);
        RAEVYX_AGGRESSIVE_WILD = builder.define("aggressive_wild", RaevyxStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("varasuchus");
        VARASUCHUS_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", VarasuchusStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        VARASUCHUS_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", VarasuchusStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        VARASUCHUS_JUMP_STRENGTH = builder.defineInRange(DragonAttributeConfig.JUMP_STRENGTH,
                VarasuchusStatProfile.Entity.RIDER_JUMP_STRENGTH, 0.0D, DragonAttributeConfig.MAX_JUMP_STRENGTH);
        VARASUCHUS_JUMP_FORWARD_BOOST = builder.defineInRange(DragonAttributeConfig.JUMP_FORWARD_BOOST,
                VarasuchusStatProfile.Entity.RIDER_JUMP_FORWARD_BOOST, 0.0D, DragonAttributeConfig.MAX_JUMP_FORWARD_BOOST);
        VARASUCHUS_MAX_HEALTH = builder.defineInRange("max_health", VarasuchusStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        VARASUCHUS_ARMOR = builder.defineInRange("armor", VarasuchusStatProfile.Config.ARMOR, 0.0, 100000.0);
        VARASUCHUS_SWIM_SPEED = builder.defineInRange("swim_speed", VarasuchusStatProfile.Config.SWIM_SPEED, 0.1, 5.0);
        VARASUCHUS_BITE_DAMAGE = builder.defineInRange("bite_damage", VarasuchusStatProfile.Config.BITE_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_SAVAGE_BITE_DAMAGE = builder.defineInRange("savage_bite_damage", VarasuchusStatProfile.Config.SAVAGE_BITE_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_TAIL_LASH_DAMAGE = builder.defineInRange("tail_lash_damage", VarasuchusStatProfile.Config.TAIL_LASH_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_TAILGUARD_PARRY_DAMAGE = builder.defineInRange("tailguard_parry_damage", VarasuchusStatProfile.Config.TAILGUARD_PARRY_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_TAILRUSH_DAMAGE = builder.defineInRange("tailrush_damage", VarasuchusStatProfile.Config.TAILRUSH_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_SAVAGE_RUSH_DAMAGE = builder.defineInRange("savage_rush_damage", VarasuchusStatProfile.Config.SAVAGE_RUSH_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_CLAW_DAMAGE = builder.defineInRange("claw_damage", VarasuchusStatProfile.Config.CLAW_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_HORN_THRUST_DAMAGE = builder.defineInRange("horn_thrust_damage", VarasuchusStatProfile.Config.HORN_THRUST_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_HORN_THRUST_UNSHACKLED_DAMAGE = builder.defineInRange("horn_thrust_unshackled_damage", VarasuchusStatProfile.Config.HORN_THRUST_UNSHACKLED_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_ONSLAUGHT_DAMAGE = builder.defineInRange("onslaught_damage", VarasuchusStatProfile.Config.ONSLAUGHT_DAMAGE, 0.0, 100000.0);
        VARASUCHUS_TAMING_CHANCE = builder
                .comment("Taming chance in percent per completed wild bucking sequence. 100 guarantees success; 0 disables success.",
                        "Also used as the fallback food taming chance when legacy_taming is enabled.")
                .defineInRange("taming_chance", VarasuchusStatProfile.Config.TAMING_CHANCE, 0.0, 100.0);
        VARASUCHUS_TAMING_CHANCE_BEEF = builder.defineInRange("taming_chance_beef", VarasuchusStatProfile.Config.TAMING_CHANCE_BEEF, 0.0, 100.0);
        VARASUCHUS_TAMING_CHANCE_TROPICAL = builder.defineInRange("taming_chance_tropical", VarasuchusStatProfile.Config.TAMING_CHANCE_TROPICAL, 0.0, 100.0);
        VARASUCHUS_EGG_HATCH_TIME_TICKS_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", VarasuchusStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        VARASUCHUS_LEGACY_TAMING = builder.define("legacy_taming", VarasuchusStatProfile.Config.LEGACY_TAMING);
        VARASUCHUS_AGGRESSIVE_WILD = builder.define("aggressive_wild", VarasuchusStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("ignivorus");
        IGNIVORUS_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", IgnivorusStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        IGNIVORUS_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", IgnivorusStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        IGNIVORUS_MAX_HEALTH = builder.defineInRange("max_health", IgnivorusStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        IGNIVORUS_ARMOR = builder.defineInRange("armor", IgnivorusStatProfile.Config.ARMOR, 0.0, 100000.0);
        IGNIVORUS_FLYING_SPEED = builder.defineInRange("flying_speed", IgnivorusStatProfile.Config.FLYING_SPEED, 0.0, 2.0);
        IGNIVORUS_FLAMING_BITE_DAMAGE = builder.defineInRange("flaming_bite_damage", IgnivorusStatProfile.Config.FLAMING_BITE_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_BODY_SLAM_DAMAGE = builder.defineInRange("body_slam_damage", IgnivorusStatProfile.Config.BODY_SLAM_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_LEAPING_BODY_SLAM_DAMAGE = builder.defineInRange("leaping_body_slam_damage", IgnivorusStatProfile.Config.LEAPING_BODY_SLAM_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_INFERNAL_BREATH_DAMAGE = builder.defineInRange("infernal_breath_damage", IgnivorusStatProfile.Config.INFERNAL_BREATH_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_PYROCLAST_DAMAGE = builder.defineInRange("pyroclast_damage", IgnivorusStatProfile.Config.PYROCLAST_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_MAGMA_UPHEAVAL_DAMAGE = builder.defineInRange("magma_upheaval_damage", IgnivorusStatProfile.Config.MAGMA_UPHEAVAL_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_WING_SWIPE_DAMAGE = builder.defineInRange("wing_swipe_damage", IgnivorusStatProfile.Config.WING_SWIPE_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_STOMP_DAMAGE = builder.defineInRange("stomp_damage", IgnivorusStatProfile.Config.STOMP_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_CATACLYSMIC_CHARGE_DAMAGE = builder.defineInRange("cataclysmic_charge_damage", IgnivorusStatProfile.Config.CATACLYSMIC_CHARGE_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_SKYFALL_DAMAGE = builder.defineInRange("skyfall_damage", IgnivorusStatProfile.Config.SKYFALL_DAMAGE, 0.0, 100000.0);
        IGNIVORUS_SKYFALL_PENALTY_HEALTH = builder.defineInRange("skyfall_penalty_health", IgnivorusStatProfile.Config.SKYFALL_PENALTY_HEALTH, 1.0, 10000.0);
        IGNIVORUS_TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION = builder.defineInRange("titans_ascension_trigger_health_fraction", IgnivorusStatProfile.Config.TITANS_ASCENSION_TRIGGER_HEALTH_FRACTION, 0.0, 1.0);
        IGNIVORUS_INFERNAL_BREATH_DRAIN_PER_TICK = builder.defineInRange("infernal_breath_drain_per_tick", IgnivorusStatProfile.Config.INFERNAL_BREATH_DRAIN_PER_TICK, 0.0, 1.0);
        IGNIVORUS_INFERNAL_BREATH_REGEN_PER_TICK = builder.defineInRange("infernal_breath_regen_per_tick", IgnivorusStatProfile.Config.INFERNAL_BREATH_REGEN_PER_TICK, 0.0, 1.0);
        IGNIVORUS_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", IgnivorusStatProfile.Config.TAMING_CHANCE_BASE, 0.0, 100.0);
        IGNIVORUS_TAMING_CHANCE_BEEF = builder.defineInRange("taming_chance_beef", IgnivorusStatProfile.Config.TAMING_CHANCE_BEEF, 0.0, 100.0);
        IGNIVORUS_TAMING_CHANCE_MUTTON = builder.defineInRange("taming_chance_mutton", IgnivorusStatProfile.Config.TAMING_CHANCE_MUTTON, 0.0, 100.0);
        IGNIVORUS_TAMING_CHANCE_PORKCHOP = builder.defineInRange("taming_chance_porkchop", IgnivorusStatProfile.Config.TAMING_CHANCE_PORKCHOP, 0.0, 100.0);
        IGNIVORUS_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", IgnivorusStatProfile.Config.TAMING_CHANCE_HEARTY, 0.0, 100.0);
        IGNIVORUS_TAMING_STUN_HEALTH = builder.defineInRange("taming_stun_health", IgnivorusStatProfile.ForgeDefaults.TAMING_STUN_HEALTH, 0.0, 1000.0);
        IGNIVORUS_EGG_HATCH_CHANCE_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", IgnivorusStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        IGNIVORUS_LEGACY_TAMING = builder.define("legacy_taming", IgnivorusStatProfile.Config.LEGACY_TAMING);
        IGNIVORUS_AGGRESSIVE_WILD = builder.define("aggressive_wild", IgnivorusStatProfile.Config.AGGRESSIVE_WILD);
        IGNIVORUS_DOVAHKIIN_MODE = builder.define("dovahkiin_ignivorus", IgnivorusStatProfile.Config.DOVAHKIIN_IGNIVORUS);
        builder.pop();

        builder.push("stegonaut");
        STEGONAUT_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", StegonautStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        STEGONAUT_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", StegonautStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        STEGONAUT_JUMP_STRENGTH = builder.defineInRange(DragonAttributeConfig.JUMP_STRENGTH,
                StegonautStatProfile.Entity.RIDER_JUMP_STRENGTH, 0.0D, DragonAttributeConfig.MAX_JUMP_STRENGTH);
        STEGONAUT_JUMP_FORWARD_BOOST = builder.defineInRange(DragonAttributeConfig.JUMP_FORWARD_BOOST,
                StegonautStatProfile.Entity.RIDER_JUMP_FORWARD_BOOST, 0.0D, DragonAttributeConfig.MAX_JUMP_FORWARD_BOOST);
        STEGONAUT_MAX_HEALTH = builder.defineInRange("max_health", StegonautStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        STEGONAUT_ARMOR = builder.defineInRange("armor", StegonautStatProfile.Config.ARMOR, 0.0, 100000.0);
        STEGONAUT_BITE_DAMAGE = builder.defineInRange("bite_damage", StegonautStatProfile.Config.BITE_DAMAGE, 0.0, 100000.0);
        STEGONAUT_CHIN_SLAM_DAMAGE = builder.defineInRange("chin_slam_damage", StegonautStatProfile.Config.CHIN_SLAM_DAMAGE, 0.0, 100000.0);
        STEGONAUT_GROUND_EATING_DAMAGE = builder.defineInRange("ground_eating_damage", StegonautStatProfile.Config.GROUND_EATING_DAMAGE, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM_DAMAGE = builder.defineInRange("ground_slam_damage", StegonautStatProfile.Config.GROUND_SLAM_DAMAGE, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM2_DAMAGE = builder.defineInRange("ground_slam2_damage", StegonautStatProfile.Config.GROUND_SLAM2_DAMAGE, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM_PILLAR_DAMAGE = builder.defineInRange("ground_slam_pillar_damage", StegonautStatProfile.Config.GROUND_SLAM_PILLAR_DAMAGE, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM_KNOCKBACK = builder.defineInRange("ground_slam_knockback", StegonautStatProfile.Config.GROUND_SLAM_KNOCKBACK, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM2_KNOCKBACK = builder.defineInRange("ground_slam2_knockback", StegonautStatProfile.Config.GROUND_SLAM2_KNOCKBACK, 0.0, 100000.0);
        STEGONAUT_GROUND_SLAM_PILLAR_KNOCKBACK = builder.defineInRange("ground_slam_pillar_knockback", StegonautStatProfile.Config.GROUND_SLAM_PILLAR_KNOCKBACK, 0.0, 100000.0);
        STEGONAUT_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", StegonautStatProfile.Config.TAMING_CHANCE_BASE, 0.0, 100.0);
        STEGONAUT_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", StegonautStatProfile.Config.TAMING_CHANCE_HEARTY, 0.0, 100.0);
        STEGONAUT_EGG_HATCH_CHANCE_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", StegonautStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        STEGONAUT_AGGRESSIVE_WILD = builder.define("aggressive_wild", StegonautStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("volitans");
        VOLITANS_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", VolitansStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        VOLITANS_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", VolitansStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        VOLITANS_MAX_HEALTH = builder.defineInRange("max_health", VolitansStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        VOLITANS_ARMOR = builder.defineInRange("armor", VolitansStatProfile.Config.ARMOR, 0.0, 100000.0);
        VOLITANS_FLYING_SPEED = builder.defineInRange("flying_speed", VolitansStatProfile.Config.FLYING_SPEED, 0.0, 2.0);
        VOLITANS_RIDER_SWIM_SPEED = builder.defineInRange("rider_swim_speed", VolitansStatProfile.Config.RIDER_SWIM_SPEED, 0.1, 5.0);
        VOLITANS_BITE_DAMAGE = builder.defineInRange("bite_damage", VolitansStatProfile.Config.BITE_DAMAGE, 0.0, 100000.0);
        VOLITANS_CLAW_DAMAGE = builder.defineInRange("claw_damage", VolitansStatProfile.Config.CLAW_DAMAGE, 0.0, 100000.0);
        VOLITANS_HORN_GORE_DAMAGE = builder.defineInRange("horn_gore_damage", VolitansStatProfile.Config.HORN_GORE_DAMAGE, 0.0, 100000.0);
        VOLITANS_ROAR_GROUND_DAMAGE = builder.defineInRange("roar_ground_damage", VolitansStatProfile.Config.ROAR_GROUND_DAMAGE, 0.0, 100000.0);
        VOLITANS_ROAR_AIR_WATER_DAMAGE = builder.defineInRange("roar_air_water_damage", VolitansStatProfile.Config.ROAR_AIR_WATER_DAMAGE, 0.0, 100000.0);
        VOLITANS_EARTHBREACH_DAMAGE = builder.defineInRange("earthbreach_damage", VolitansStatProfile.Config.EARTHBREACH_DAMAGE, 0.0, 100000.0);
        VOLITANS_VENOM_GLOBULES_DAMAGE = builder.defineInRange("venom_globules_damage", VolitansStatProfile.Config.VENOM_GLOBULES_DAMAGE, 0.0, 100000.0);
        VOLITANS_TORRENT_DAMAGE = builder.defineInRange("torrent_damage", VolitansStatProfile.Config.TORRENT_DAMAGE, 0.0, 100000.0);
        VOLITANS_MIASMA_DAMAGE = builder.defineInRange("miasma_damage", VolitansStatProfile.Config.MIASMA_DAMAGE, 0.0, 100000.0);
        VOLITANS_TAMING_CHANCE_BASE = builder.defineInRange("taming_chance_base", VolitansStatProfile.Config.TAMING_CHANCE_BASE, 0.0, 100.0);
        VOLITANS_TAMING_CHANCE_HEARTY = builder.defineInRange("taming_chance_hearty", VolitansStatProfile.Config.TAMING_CHANCE_HEARTY, 0.0, 100.0);
        VOLITANS_TAMING_STUN_HEALTH = builder.defineInRange("taming_stun_health", VolitansStatProfile.Config.TAMING_STUN_HEALTH, 0.0, 100000.0);
        VOLITANS_EGG_HATCH_CHANCE_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", VolitansStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        VOLITANS_BREATH_ACTIVE_TICKS_MAX = builder.defineInRange("breath_active_ticks_max", VolitansStatProfile.Config.BREATH_ACTIVE_TICKS_MAX, 1.0, 24000.0);
        VOLITANS_BREATH_DRAIN_PER_TICK = builder.defineInRange("breath_drain_per_tick", VolitansStatProfile.Config.BREATH_DRAIN_PER_TICK, 0.0, 1.0);
        VOLITANS_BREATH_REGEN_PER_TICK = builder.defineInRange("breath_regen_per_tick", VolitansStatProfile.Config.BREATH_REGEN_PER_TICK, 0.0, 1.0);
        VOLITANS_MIASMA_POISON_DURATION_TICKS = builder.defineInRange("miasma_poison_duration_ticks", VolitansStatProfile.Config.MIASMA_POISON_DURATION_TICKS, 0.0, 12000.0);
        VOLITANS_MIASMA_POISON_LEVEL = builder.defineInRange("miasma_poison_level", VolitansStatProfile.Config.MIASMA_POISON_LEVEL, 0.0, 4.0);
        VOLITANS_VENOM_GLOBULES_POISON_DURATION_TICKS = builder.defineInRange("venom_globules_poison_duration_ticks", VolitansStatProfile.Config.VENOM_GLOBULES_POISON_DURATION_TICKS, 0.0, 12000.0);
        VOLITANS_VENOM_GLOBULES_POISON_LEVEL = builder.defineInRange("venom_globules_poison_level", VolitansStatProfile.Config.VENOM_GLOBULES_POISON_LEVEL, 0.0, 4.0);
        VOLITANS_ROAR_GROUND_POISON_DURATION_TICKS = builder.defineInRange("roar_ground_poison_duration_ticks", VolitansStatProfile.Config.ROAR_GROUND_POISON_DURATION_TICKS, 0.0, 12000.0);
        VOLITANS_ROAR_GROUND_POISON_LEVEL = builder.defineInRange("roar_ground_poison_level", VolitansStatProfile.Config.ROAR_GROUND_POISON_LEVEL, 0.0, 4.0);
        VOLITANS_ROAR_AIR_WATER_POISON_DURATION_TICKS = builder.defineInRange("roar_air_water_poison_duration_ticks", VolitansStatProfile.Config.ROAR_AIR_WATER_POISON_DURATION_TICKS, 0.0, 12000.0);
        VOLITANS_ROAR_AIR_WATER_POISON_LEVEL = builder.defineInRange("roar_air_water_poison_level", VolitansStatProfile.Config.ROAR_AIR_WATER_POISON_LEVEL, 0.0, 4.0);
        VOLITANS_LEGACY_TAMING = builder.define("legacy_taming", VolitansStatProfile.Config.LEGACY_TAMING);
        VOLITANS_AGGRESSIVE_WILD = builder.define("aggressive_wild", VolitansStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("nulljaw");
        NULLJAW_MAX_HEALTH = builder.defineInRange("max_health", NulljawStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        NULLJAW_ARMOR = builder.defineInRange("armor", NulljawStatProfile.Config.ARMOR, 0.0, 100000.0);
        NULLJAW_BITE_DAMAGE = builder.defineInRange("bite_damage", NulljawStatProfile.Config.BITE_DAMAGE, 0.0, 100000.0);
        NULLJAW_INVISIBILITY_DURATION_TICKS = builder.defineInRange("invisibility_duration_ticks", NulljawStatProfile.Config.INVISIBILITY_DURATION_TICKS, 1.0, 72000.0);
        builder.pop();

        builder.push("atroxiia");
        ATROXIIA_GROUND_WALK_SPEED = builder.defineInRange("ground_walk_speed", AtroxiiaStatProfile.Entity.GROUND_WALK_SPEED, 0.001D, 10.0D);
        ATROXIIA_GROUND_RUN_SPEED = builder.defineInRange("ground_run_speed", AtroxiiaStatProfile.Entity.GROUND_RUN_SPEED, 0.001D, 10.0D);
        ATROXIIA_JUMP_STRENGTH = builder.defineInRange(DragonAttributeConfig.JUMP_STRENGTH,
                AtroxiiaStatProfile.Entity.RIDER_JUMP_STRENGTH, 0.0D, DragonAttributeConfig.MAX_JUMP_STRENGTH);
        ATROXIIA_JUMP_FORWARD_BOOST = builder.defineInRange(DragonAttributeConfig.JUMP_FORWARD_BOOST,
                AtroxiiaStatProfile.Entity.RIDER_JUMP_FORWARD_BOOST, 0.0D, DragonAttributeConfig.MAX_JUMP_FORWARD_BOOST);
        ATROXIIA_MAX_HEALTH = builder.defineInRange("max_health", AtroxiiaStatProfile.Config.MAX_HEALTH, 1.0, 100000.0);
        ATROXIIA_TAMING_STUN_HEALTH = builder.defineInRange("taming_stun_health", AtroxiiaStatProfile.Config.TAMING_STUN_HEALTH, 0.0, 100000.0);
        ATROXIIA_ARMOR = builder.defineInRange("armor", AtroxiiaStatProfile.Config.ARMOR, 0.0, 100000.0);
        ATROXIIA_SLAM_DAMAGE = builder.defineInRange("slam_damage", AtroxiiaStatProfile.Config.SLAM_DAMAGE, 0.0, 100000.0);
        ATROXIIA_SWIPE_DAMAGE = builder.defineInRange("swipe_damage", AtroxiiaStatProfile.Config.SWIPE_DAMAGE, 0.0, 100000.0);
        ATROXIIA_UNDERWATER_BITE_DAMAGE = builder.defineInRange("underwater_bite_damage", AtroxiiaStatProfile.Config.UNDERWATER_BITE_DAMAGE, 0.0, 100000.0);
        ATROXIIA_GUNGNIR_STAB_DAMAGE = builder.defineInRange("gungnir_stab_damage", AtroxiiaStatProfile.Config.GUNGNIR_STAB_DAMAGE, 0.0, 100000.0);
        ATROXIIA_SLITHER_DAMAGE = builder.defineInRange("slither_damage", AtroxiiaStatProfile.Config.SLITHER_DAMAGE, 0.0, 100000.0);
        ATROXIIA_PRECISE_STRIKE_DAMAGE = builder.defineInRange("precise_strike_damage", AtroxiiaStatProfile.Config.PRECISE_STRIKE_DAMAGE, 0.0, 100000.0);
        ATROXIIA_PRECISE_STRIKE_KNOCKBACK = builder.defineInRange("precise_strike_knockback", AtroxiiaStatProfile.Config.PRECISE_STRIKE_KNOCKBACK, 0.0, 1000.0);
        ATROXIIA_PRECISE_STRIKE_STUN_DURATION_TICKS = builder.defineInRange("precise_strike_stun_duration_ticks", AtroxiiaStatProfile.Config.PRECISE_STRIKE_STUN_DURATION_TICKS, 0.0, 12000.0);
        ATROXIIA_DEVASTATING_SWEEP_DAMAGE = builder.defineInRange("devastating_sweep_damage", AtroxiiaStatProfile.Config.DEVASTATING_SWEEP_DAMAGE, 0.0, 100000.0);
        ATROXIIA_DEVASTATING_SWEEP_KNOCKBACK = builder.defineInRange("devastating_sweep_knockback", AtroxiiaStatProfile.Config.DEVASTATING_SWEEP_KNOCKBACK, 0.0, 1000.0);
        ATROXIIA_HELHEIM_QUAKE_DAMAGE = builder.defineInRange("helheim_quake_damage", AtroxiiaStatProfile.Config.HELHEIM_QUAKE_DAMAGE, 0.0, 100000.0);
        ATROXIIA_HELHEIM_QUAKE_KNOCKBACK = builder.defineInRange("helheim_quake_knockback", AtroxiiaStatProfile.Config.HELHEIM_QUAKE_KNOCKBACK, 0.0, 1000.0);
        ATROXIIA_HELHEIM_QUAKE_SECONDARY_KNOCKBACK = builder.defineInRange("helheim_quake_secondary_knockback", AtroxiiaStatProfile.Config.HELHEIM_QUAKE_SECONDARY_KNOCKBACK, 0.0, 1000.0);
        ATROXIIA_HELHEIM_QUAKE_STUN_DURATION_TICKS = builder.defineInRange("helheim_quake_stun_duration_ticks", AtroxiiaStatProfile.Config.HELHEIM_QUAKE_STUN_DURATION_TICKS, 0.0, 12000.0);
        ATROXIIA_EGG_HATCH_TIME_TICKS_NORMAL = builder.defineInRange("egg_hatch_time_ticks_normal", AtroxiiaStatProfile.Config.EGG_HATCH_TIME_TICKS_NORMAL, 20.0, 72000.0);
        ATROXIIA_FROST_IMPACT_ENABLED = builder.define("frost_impact_enabled", AtroxiiaStatProfile.Config.FROST_IMPACT_ENABLED);
        ATROXIIA_AGGRESSIVE_WILD = builder.define("aggressive_wild", AtroxiiaStatProfile.Config.AGGRESSIVE_WILD);
        builder.pop();

        builder.push("draconian_swarm");
        SWARM_WAVE_1_COUNT = builder.defineInRange("wave_1_count", 6, 1, 50);
        SWARM_WAVE_2_COUNT = builder.defineInRange("wave_2_count", 9, 1, 50);
        SWARM_WAVE_3_COUNT = builder.defineInRange("wave_3_count", 12, 1, 50);
        SWARM_LATCHER_MAX_HEALTH = builder.defineInRange("latcher_max_health", 12.0, 1.0, 100000.0);
        SWARM_LATCHER_ARMOR = builder.defineInRange("latcher_armor", 0.0, 0.0, 100000.0);
        SWARM_LATCHER_CHASE_SPEED = builder.defineInRange("latcher_chase_speed", 0.80, 0.0, 2.0);
        SWARM_LATCHER_BITE_DAMAGE = builder.defineInRange("latcher_bite_damage", 4.0, 0.0, 100000.0);
        SWARM_WINGED_MAX_HEALTH = builder.defineInRange("winged_max_health", 6.0, 1.0, 100000.0);
        SWARM_WINGED_ARMOR = builder.defineInRange("winged_armor", 0.0, 0.0, 100000.0);
        SWARM_WINGED_CHASE_SPEED = builder.defineInRange("winged_chase_speed", 1.0, 0.0, 2.0);
        SWARM_WINGED_HOOK_AND_PULL_DAMAGE = builder.defineInRange("winged_hook_and_pull_damage", 1.5, 0.0, 100000.0);
        SWARM_WINGED_DIVE_BOMB_DAMAGE = builder.defineInRange("winged_dive_bomb_damage", 2.025, 0.0, 100000.0);
        SWARM_WHETTLED_MAX_HEALTH = builder.defineInRange("whettled_max_health", 16.0, 1.0, 100000.0);
        SWARM_WHETTLED_ARMOR = builder.defineInRange("whettled_armor", 0.0, 0.0, 100000.0);
        SWARM_WHETTLED_CHASE_SPEED = builder.defineInRange("whettled_chase_speed", 0.90, 0.0, 2.0);
        SWARM_WHETTLED_CLAW_ATTACK_DAMAGE = builder.defineInRange("whettled_claw_attack_damage", 4.0, 0.0, 100000.0);
        SWARM_WHETTLED_LUNGE_DAMAGE = builder.defineInRange("whettled_lunge_damage", 9.0, 0.0, 100000.0);
        builder.pop();

        ATTRIBUTES_SPEC = builder.build();
    }

    private ForgeDragonAttributesConfig() {
    }

    public static void migrateLegacyAbilityNames() {
        Path path = Services.PLATFORM.getConfigDirectory().resolve(SaintsDragonsConfig.DRAGON_ATTRIBUTES_CONFIG_FILE);
        if (!Files.isRegularFile(path)) {
            return;
        }
        Map<String, Map<String, String>> migrations = Map.of("raevyx", Map.of(
                "bite_damage", "voltfang_damage",
                "lightning_beam_damage", "thunderlance_damage",
                "horn_gore_damage", "impaler_damage",
                "dash_damage", "flashstep_damage",
                "beam_drain_per_tick", "thunderlance_drain_per_tick",
                "beam_regen_per_tick", "thunderlance_regen_per_tick",
                "summon_storm_cooldown_ticks", "tempest_ascendant_cooldown_ticks",
                "summon_storm_supercharge_ticks", "tempest_ascendant_supercharge_ticks",
                "summon_storm_supercharge_damage_multiplier", "tempest_ascendant_supercharge_damage_multiplier",
                "summon_storm_duration_ticks", "tempest_ascendant_duration_ticks"),
                "ignivorus", Map.ofEntries(
                        Map.entry("bite_damage", "flaming_bite_damage"),
                        Map.entry("fire_breath_damage", "infernal_breath_damage"),
                        Map.entry("fireball_damage", "pyroclast_damage"),
                        Map.entry("magma_pillar_damage", "magma_upheaval_damage"),
                        Map.entry("bulldoze_damage", "cataclysmic_charge_damage"),
                        Map.entry("fire_breath_drain_per_tick", "infernal_breath_drain_per_tick"),
                        Map.entry("fire_breath_regen_per_tick", "infernal_breath_regen_per_tick"),
                        Map.entry("ultimate_trigger_health_fraction", "titans_ascension_trigger_health_fraction"),
                        Map.entry("leap_slam_damage", "leaping_body_slam_damage"),
                        Map.entry("ultimate_damage", "skyfall_damage"),
                        Map.entry("ultimate_penalty_health", "skyfall_penalty_health")),
                "cindervane", Map.of(
                        "double_bite_damage", "twin_fang_damage",
                        "slash_grab_hit1_damage", "raking_talons_hit1_damage",
                        "slash_grab_hit2_damage", "raking_talons_hit2_damage",
                        "fire_body_damage", "kindle_damage",
                        "fire_body_explosion_damage", "martyrfall_damage",
                        "fire_body_self_damage_on_crash", "martyrfall_self_damage_on_crash"),
                "volitans", Map.of(
                        "water_breath_damage", "torrent_damage",
                        "poison_breath_damage", "miasma_damage",
                        "poison_ball_damage", "venom_globules_damage",
                        "burrow_damage", "earthbreach_damage",
                        "poison_breath_poison_duration_ticks", "miasma_poison_duration_ticks",
                        "poison_breath_poison_level", "miasma_poison_level",
                        "poison_ball_poison_duration_ticks", "venom_globules_poison_duration_ticks",
                        "poison_ball_poison_level", "venom_globules_poison_level"),
                "varasuchus", Map.of(
                        "bite_phase1_damage", "bite_damage",
                        "bite_phase2_damage", "savage_bite_damage",
                        "tail_attack_damage", "tail_lash_damage",
                        "dash_tail_swipe_damage", "tailrush_damage",
                        "dash_claw_damage", "savage_rush_damage",
                        "horn_gore_phase1_damage", "horn_thrust_damage",
                        "horn_gore_phase2_damage", "horn_thrust_unshackled_damage"));
        try (CommentedFileConfig config = CommentedFileConfig.builder(path).sync().build()) {
            config.load();
            boolean changed = false;
            for (Map.Entry<String, Map<String, String>> migration : migrations.entrySet()) {
                for (Map.Entry<String, String> alias : migration.getValue().entrySet()) {
                    List<String> previousPath = List.of(migration.getKey(), alias.getKey());
                    if (!config.contains(previousPath)) {
                        continue;
                    }
                    String comment = config.getComment(previousPath);
                    Object previous = config.remove(previousPath);
                    List<String> currentPath = List.of(migration.getKey(), alias.getValue());
                    if (!config.contains(currentPath)) {
                        config.set(currentPath, previous);
                        if (comment != null) {
                            config.setComment(currentPath, comment);
                        }
                    }
                    changed = true;
                }
            }
            if (changed) {
                config.save();
            }
        } catch (Exception exception) {
            SaintsDragonsCommon.LOGGER.warn("Failed to migrate dragon ability settings at {}", path, exception);
        }
    }
}
