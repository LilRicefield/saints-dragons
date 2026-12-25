package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.platform.RegistryHelper;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

public final class ModSounds {
    private static final RegistryHelper.RegistryWrapper<SoundEvent> REGISTER =
            Services.PLATFORM.getRegistryHelper()
                    .create(Registries.SOUND_EVENT, () -> BuiltInRegistries.SOUND_EVENT, SaintsDragonsCommon.MOD_ID);

    public static final Supplier<SoundEvent> DRACONIC_CRUCIBLE_OPEN = registerSound("draconic_crucible_open");
    public static final Supplier<SoundEvent> DRACONIC_CRUCIBLE_CLOSE = registerSound("draconic_crucible_close");
    public static final Supplier<SoundEvent> DRACONIC_CRUCIBLE_SMELTING = registerSound("draconic_crucible_smelting");
    public static final Supplier<SoundEvent> BRUSHING = registerSound("brushing");
    public static final Supplier<SoundEvent> PLUCKING = registerSound("plucking");

    public static final Supplier<SoundEvent> IVY_TRADE_START = registerSound("ivy_trade_start");
    public static final Supplier<SoundEvent> IVY_TRADE_STOP = registerSound("ivy_trade_stop");
    public static final Supplier<SoundEvent> IVY_REACTION_TO_EGG = registerSound("ivy_reaction_to_egg");
    public static final Supplier<SoundEvent> IVY_VOICE_BLIP = registerSound("ivy_voice_blip");
    public static final Supplier<SoundEvent> IVY_EAT = registerSound("ivy_eat");
    public static final Supplier<SoundEvent> IVY_DRINK = registerSound("ivy_drink");
    public static final Supplier<SoundEvent> IVY_DODGE = registerSound("ivy_dodge");
    public static final Supplier<SoundEvent> IVY_LEFT_JAB = registerSound("ivy_left_jab");
    public static final Supplier<SoundEvent> IVY_RIGHT_HOOK = registerSound("ivy_right_hook");
    public static final Supplier<SoundEvent> IVY_JAB_JAB_HOOK = registerSound("ivy_jab_jab_hook");
    public static final Supplier<SoundEvent> IVY_LEFT_JAB_RIGHT_CROSS = registerSound("ivy_left_jab_right_cross");
    public static final Supplier<SoundEvent> IVY_JAB_JAB_SWING = registerSound("ivy_jab_jab_swing");
    public static final Supplier<SoundEvent> IVY_LEFT_JAB_RIGHT_SWING = registerSound("ivy_left_jab_right_swing");
    public static final Supplier<SoundEvent> IVY_RIGHT_HOOK_UPPERCUT = registerSound("ivy_right_hook_uppercut");
    public static final Supplier<SoundEvent> IVY_DODGE_LIVER_SHOT = registerSound("ivy_dodge_liver_shot");
    public static final Supplier<SoundEvent> IVY_DASH_FORWARD_RIGHT_CROSS = registerSound("ivy_dash_forward_right_cross");
    public static final Supplier<SoundEvent> IVY_ORTHODOX_THROW_PROJECTILES = registerSound("ivy_orthodox_throw_projectiles");
    public static final Supplier<SoundEvent> IVY_ORTHODOX_RETREAT_TO_DRINK = registerSound("ivy_orthodox_retreat_to_drink");
    public static final Supplier<SoundEvent> IVY_ORTHODOX_RETREAT_TO_EAT = registerSound("ivy_orthodox_retreat_to_eat");
    public static final Supplier<SoundEvent> IVY_SWORD_BRANDISHES = registerSound("ivy_sword_brandishes");
    public static final Supplier<SoundEvent> IVY_SWORD_UNSHEATHE = registerSound("ivy_sword_unsheathe");
    public static final Supplier<SoundEvent> IVY_SWORD_TO_ORTHODOX = registerSound("ivy_sword_to_orthodox");
    public static final Supplier<SoundEvent> IVY_SWORD_SLASH_STAB_STAB = registerSound("ivy_sword_slash_stab_stab");
    public static final Supplier<SoundEvent> IVY_SWORD_QUICK_STAB = registerSound("ivy_sword_quick_stab");
    public static final Supplier<SoundEvent> IVY_SWORD_SWING = registerSound("ivy_sword_swing");
    public static final Supplier<SoundEvent> IVY_SWORD_SWING_SLASH = registerSound("ivy_sword_swing_slash");
    public static final Supplier<SoundEvent> IVY_SWORD_RETREAT_TO_EAT = registerSound("ivy_sword_retreat_to_eat");
    public static final Supplier<SoundEvent> IVY_SWORD_RETREAT_TO_DRINK = registerSound("ivy_sword_retreat_to_drink");
    public static final Supplier<SoundEvent> IVY_SWORD_DODGE_PARRY = registerSound("ivy_sword_dodge_parry");
    public static final Supplier<SoundEvent> IVY_DASH_FORWARD_SPIN_SLASH = registerSound("ivy_dash_forward_spin_slash");
    public static final Supplier<SoundEvent> IVY_EMBARRASSED = registerSound("ivy_embarrassed");
    public static final Supplier<SoundEvent> IVY_SIGH = registerSound("ivy_sigh");
    public static final Supplier<SoundEvent> IVY_HMM_TRADER = registerSound("ivy_hmm_trader");
    public static final Supplier<SoundEvent> IVY_HMM_GARDENER = registerSound("ivy_hmm_gardener");
    public static final Supplier<SoundEvent> IVY_ABOUT_TO_DIE = registerSound("ivy_about_to_die");
    public static final Supplier<SoundEvent> IVY_ACTUALLY_DIE = registerSound("ivy_actually_die");
    public static final Supplier<SoundEvent> IVY_DIE = registerSound("ivy_die");
    public static final Supplier<SoundEvent> BLEEDING_BOLT = registerSound("bleeding_bolt");
    public static final Supplier<SoundEvent> MOSSBACK_MUSIC = registerSound("mossback_music");
    public static final Supplier<SoundEvent> DRACONIC_CODEX_FLIP = registerSound("draconic_codex_flip");
    public static final Supplier<SoundEvent> TRAIT_ACQUIRED = registerSound("trait_acquired");
    public static final Supplier<SoundEvent> TIER_1_ACQUIRED = registerSound("tier_1_acquired");
    public static final Supplier<SoundEvent> TIER_2_ACQUIRED = registerSound("tier_2_acquired");
    public static final Supplier<SoundEvent> TIER_3_ACQUIRED = registerSound("tier_3_acquired");
    public static final Supplier<SoundEvent> TIER_4_ACQUIRED = registerSound("tier_4_acquired");
    public static final Supplier<SoundEvent> TIER_5_ACQUIRED = registerSound("tier_5_acquired");
    public static final Supplier<SoundEvent> SCROLLING = registerSound("scrolling");
    public static final Supplier<SoundEvent> DRAGON_DIVE_LOOP = registerSound("dragon_dive_loop");
    public static final Supplier<SoundEvent> DRAGONLORD_ARMOR_DOUBLE_JUMP = registerSound("dragonlord_armor_double_jump");
    public static final Supplier<SoundEvent> DRAGONLORD_ARMOR_FLAP = registerSound("dragonlord_armor_flap");
    public static final Supplier<SoundEvent> DRAGONLORD_ARMOR_IMPACT = registerSound("dragonlord_armor_impact");
    public static final Supplier<SoundEvent> BLOOD_TEMPEST_ARMOR_DODGE = registerSound("blood_tempest_armor_dodge");
    public static final Supplier<SoundEvent> BLOOD_TEMPEST_ARMOR_ABILITY = registerSound("blood_tempest_armor_ability");

    // Draconian Swarm
    public static final Supplier<SoundEvent> LATCHER_BITE = registerSound("latcher_bite");
    public static final Supplier<SoundEvent> DRACONIAN_SWARM_HURT = registerSound("draconian_swarm_hurt");
    public static final Supplier<SoundEvent> DRACONIAN_SWARM_DEATH = registerSound("draconian_swarm_death");
    public static final Supplier<SoundEvent> DRACONIAN_SWARM_IDLE_0 = registerSound("draconian_swarm_idle0");
    public static final Supplier<SoundEvent> DRACONIAN_SWARM_IDLE_1 = registerSound("draconian_swarm_idle1");
    public static final Supplier<SoundEvent> DRACONIAN_SWARM_IDLE_2 = registerSound("draconian_swarm_idle2");
    public static final Supplier<SoundEvent> DRACONIAN_NUCLEUS_SUMMON = registerSound("draconian_nucleus_summon");
    public static final Supplier<SoundEvent> DRACONIAN_NUCLEUS_SUMMON_PHASE_2_AND_3 =
            registerSound("draconian_nucleus_summon_phase_2_and_3");
    public static final Supplier<SoundEvent> SWARM_BATTLE_LOOP = registerSound("swarm_battle_loop");
    public static final Supplier<SoundEvent> WHETTLED_STRIKE = registerSound("whettled_strike");
    public static final Supplier<SoundEvent> WHETTLED_STRIKE_2 = registerSound("whettled_strike2");

    //Mossy
    public static final Supplier<SoundEvent> BARBED_PAGIF_IDLE = registerSound("barbed_pagif_idle");
    public static final Supplier<SoundEvent> BARBED_PAGIF_HURT = registerSound("barbed_pagif_hurt");
    public static final Supplier<SoundEvent> BARBED_PAGIF_DIE = registerSound("barbed_pagif_die");
    public static final Supplier<SoundEvent> BARBED_PAGIF_BITE = registerSound("barbed_pagif_bite");
    public static final Supplier<SoundEvent> BARBED_PAGIF_WATER_ATTACK = registerSound("barbed_pagif_water_attack");

    public static final Supplier<SoundEvent> MOSSBACK_HURT = registerSound("mossback_hurt");
    public static final Supplier<SoundEvent> MOSSBACK_DIE = registerSound("mossback_die");
    public static final Supplier<SoundEvent> MOSSBACK_LANDED = registerSound("mossback_landed");
    public static final Supplier<SoundEvent> MOSSBACK_TOXIN = registerSound("mossback_toxin");
    public static final Supplier<SoundEvent> MOSSBACK_STEP = registerSound("mossback_step");

    // Atroxiia
    public static final Supplier<SoundEvent> ATROXIIA_DOWN = registerSound("atroxiia_down");
    public static final Supplier<SoundEvent> ATROXIIA_FALL_ASLEEP = registerSound("atroxiia_fall_asleep");
    public static final Supplier<SoundEvent> ATROXIIA_WAKE_UP = registerSound("atroxiia_wake_up");
    public static final Supplier<SoundEvent> ATROXIIA_UP = registerSound("atroxiia_up");
    public static final Supplier<SoundEvent> ATROXIIA_GRUMBLE_1 = registerSound("atroxiia_grumble1");
    public static final Supplier<SoundEvent> ATROXIIA_GRUMBLE_2 = registerSound("atroxiia_grumble2");
    public static final Supplier<SoundEvent> ATROXIIA_GRUMBLE_3 = registerSound("atroxiia_grumble3");
    public static final Supplier<SoundEvent> ATROXIIA_FLEX = registerSound("atroxiia_flex");
    public static final Supplier<SoundEvent> ATROXIIA_SLAM = registerSound("atroxiia_slam");
    public static final Supplier<SoundEvent> ATROXIIA_UNDERWATER_BITE = registerSound("atroxiia_underwater_bite");
    public static final Supplier<SoundEvent> ATROXIIA_STEP = registerSound("atroxiia_step");
    public static final Supplier<SoundEvent> ATROXIIA_SWIPE = registerSound("atroxiia_swipe");
    public static final Supplier<SoundEvent> ATROXIIA_GUNGNIR_STAB = registerSound("atroxiia_gungnir_stab");
    public static final Supplier<SoundEvent> ATROXIIA_SLITHER = registerSound("atroxiia_slither");
    public static final Supplier<SoundEvent> ATROXIIA_PRECISE_STRIKE = registerSound("atroxiia_precise_strike");
    public static final Supplier<SoundEvent> ATROXIIA_DEVASTATING_SWEEP = registerSound("atroxiia_devastating_sweep");
    public static final Supplier<SoundEvent> ATROXIIA_HELHEIM_QUAKE_1 = registerSound("atroxiia_helheim_quake1");
    public static final Supplier<SoundEvent> ATROXIIA_HELHEIM_QUAKE_2 = registerSound("atroxiia_helheim_quake2");
    public static final Supplier<SoundEvent> ATROXIIA_HURT = registerSound("atroxiia_hurt");
    public static final Supplier<SoundEvent> ATROXIIA_DIE = registerSound("atroxiia_die");
    public static final Supplier<SoundEvent> ATROXIIA_EAT = registerSound("atroxiia_eat");

    // Stegonaut
    public static final Supplier<SoundEvent> STEGONAUT_DOWN = registerSound("stegonaut_down");
    public static final Supplier<SoundEvent> STEGONAUT_FALL_ASLEEP = registerSound("stegonaut_fall_asleep");
    public static final Supplier<SoundEvent> STEGONAUT_WAKE_UP = registerSound("stegonaut_wake_up");
    public static final Supplier<SoundEvent> STEGONAUT_UP = registerSound("stegonaut_up");
    public static final Supplier<SoundEvent> STEGONAUT_GRUMBLE_1 = registerSound("stegonaut_grumble1");
    public static final Supplier<SoundEvent> STEGONAUT_GRUMBLE_2 = registerSound("stegonaut_grumble2");
    public static final Supplier<SoundEvent> STEGONAUT_GRUMBLE_3 = registerSound("stegonaut_grumble3");
    public static final Supplier<SoundEvent> STEGONAUT_FLEX = registerSound("stegonaut_flex");
    public static final Supplier<SoundEvent> STEGONAUT_HURT = registerSound("stegonaut_hurt");
    public static final Supplier<SoundEvent> STEGONAUT_DIE = registerSound("stegonaut_die");
    public static final Supplier<SoundEvent> STEGONAUT_EAT = registerSound("stegonaut_eat");
    public static final Supplier<SoundEvent> STEGONAUT_CHEW_AND_SPIT = registerSound("stegonaut_chew_and_spit");
    public static final Supplier<SoundEvent> STEGONAUT_CHIN_SLAM = registerSound("stegonaut_chin_slam");
    public static final Supplier<SoundEvent> STEGONAUT_BITE = registerSound("stegonaut_bite");
    public static final Supplier<SoundEvent> STEGONAUT_GROUND_EATING_SHOOT = registerSound("stegonaut_ground_eating_shoot");
    public static final Supplier<SoundEvent> STEGONAUT_GROUND_EATING_CANCEL = registerSound("stegonaut_ground_eating_cancel");
    public static final Supplier<SoundEvent> STEGONAUT_GROUND_EATING = registerSound("stegonaut_ground_eating");
    public static final Supplier<SoundEvent> STEGONAUT_SLAM = registerSound("stegonaut_slam");
    public static final Supplier<SoundEvent> STEGONAUT_SLAM2 = registerSound("stegonaut_slam2");
    public static final Supplier<SoundEvent> STEGONAUT_STEP = registerSound("stegonaut_step");

    // Raevyx
    public static final Supplier<SoundEvent> RAEVYX_ROAR = registerSound("raevyx_roar");
    public static final Supplier<SoundEvent> RAEVYX_FLEX = registerSound("raevyx_flex");
    public static final Supplier<SoundEvent> RAEVYX_SUMMON_STORM = registerSound("raevyx_summon_storm");
    public static final Supplier<SoundEvent> RAEVYX_SUMMON_STORM_AIR = registerSound("raevyx_summon_storm_air");
    public static final Supplier<SoundEvent> RAEVYX_LANDED = registerSound("raevyx_landed");
    public static final Supplier<SoundEvent> RAEVYX_HURT = registerSound("raevyx_hurt");
    public static final Supplier<SoundEvent> RAEVYX_BITE = registerSound("raevyx_bite");
    public static final Supplier<SoundEvent> RAEVYX_HORNGORE = registerSound("raevyx_horngore");
    public static final Supplier<SoundEvent> RAEVYX_DIE = registerSound("raevyx_die");
    public static final Supplier<SoundEvent> RAEVYX_FLAP = registerSound("raevyx_flap");
    public static final Supplier<SoundEvent> RAEVYX_GRUMBLE_1 = registerSound("raevyx_grumble_1");
    public static final Supplier<SoundEvent> RAEVYX_GRUMBLE_2 = registerSound("raevyx_grumble_2");
    public static final Supplier<SoundEvent> RAEVYX_GRUMBLE_3 = registerSound("raevyx_grumble_3");
    public static final Supplier<SoundEvent> RAEVYX_TAKEOFF = registerSound("raevyx_takeoff");
    public static final Supplier<SoundEvent> RAEVYX_LIGHTNING_BEAM_START = registerSound("raevyx_lightning_beam_start");
    public static final Supplier<SoundEvent> RAEVYX_LIGHTNING_BEAMING = registerSound("raevyx_lightning_beaming");
    public static final Supplier<SoundEvent> RAEVYX_LIGHTNING_BEAM_STOP = registerSound("raevyx_lightning_beam_stop");
    public static final Supplier<SoundEvent> RAEVYX_EAT = registerSound("raevyx_eat");
    public static final Supplier<SoundEvent> RAEVYX_DODGE = registerSound("raevyx_dodge");
    public static final Supplier<SoundEvent> RAEVYX_DODGE_AIR = registerSound("raevyx_dodge_air");
    public static final Supplier<SoundEvent> RAEVYX_DASH = registerSound("raevyx_dash");
    public static final Supplier<SoundEvent> RAEVYX_GROUND_REND = registerSound("raevyx_ground_rend");
    public static final Supplier<SoundEvent> RAEVYX_DIVE_LOOP = registerSound("raevyx_dive_loop");
    public static final Supplier<SoundEvent> RAEVYX_DIVE_IMPACT = registerSound("raevyx_dive_impact");
    public static final Supplier<SoundEvent> RAEVYX_STEP = registerSound("raevyx_step");
    public static final Supplier<SoundEvent> RAEVYX_DOWN = registerSound("raevyx_down");
    public static final Supplier<SoundEvent> RAEVYX_FALL_ASLEEP = registerSound("raevyx_fall_asleep");
    public static final Supplier<SoundEvent> RAEVYX_WAKE_UP = registerSound("raevyx_wake_up");
    public static final Supplier<SoundEvent> RAEVYX_UP = registerSound("raevyx_up");
    public static final Supplier<SoundEvent> RAEVYX_SIT_IDLE = registerSound("raevyx_sit_idle");
    public static final Supplier<SoundEvent> RAEVYX_SIT_YAWN = registerSound("raevyx_sit_yawn");
    public static final Supplier<SoundEvent> RAEVYX_SELF_GROOM = registerSound("raevyx_self_groom");

    // Cindervane
    public static final Supplier<SoundEvent> CINDERVANE_DOWN = registerSound("cindervane_down");
    public static final Supplier<SoundEvent> CINDERVANE_FALL_ASLEEP = registerSound("cindervane_fall_asleep");
    public static final Supplier<SoundEvent> CINDERVANE_WAKE_UP = registerSound("cindervane_wake_up");
    public static final Supplier<SoundEvent> CINDERVANE_UP = registerSound("cindervane_up");
    public static final Supplier<SoundEvent> CINDERVANE_GRUMBLE_1 = registerSound("cindervane_grumble1");
    public static final Supplier<SoundEvent> CINDERVANE_GRUMBLE_2 = registerSound("cindervane_grumble2");
    public static final Supplier<SoundEvent> CINDERVANE_GRUMBLE_3 = registerSound("cindervane_grumble3");
    public static final Supplier<SoundEvent> CINDERVANE_FLEX = registerSound("cindervane_flex");
    public static final Supplier<SoundEvent> CINDERVANE_HURT = registerSound("cindervane_hurt");
    public static final Supplier<SoundEvent> CINDERVANE_BITE = registerSound("cindervane_bite");
    public static final Supplier<SoundEvent> CINDERVANE_DOUBLE_BITE = registerSound("cindervane_double_bite");
    public static final Supplier<SoundEvent> CINDERVANE_SLASH = registerSound("cindervane_slash");
    public static final Supplier<SoundEvent> CINDERVANE_DIE = registerSound("cindervane_die");
    public static final Supplier<SoundEvent> CINDERVANE_FLAP = registerSound("cindervane_flap");
    public static final Supplier<SoundEvent> CINDERVANE_TAKEOFF = registerSound("cindervane_takeoff");
    public static final Supplier<SoundEvent> CINDERVANE_LANDED = registerSound("cindervane_landed");
    public static final Supplier<SoundEvent> CINDERVANE_EAT = registerSound("cindervane_eat");
    public static final Supplier<SoundEvent> CINDERVANE_MAGMA_VOLLEY = registerSound("cindervane_magma_volley");
    public static final Supplier<SoundEvent> CINDERVANE_FIRE_BODY_EXPLOSION = registerSound("cindervane_fire_body_explosion");
    public static final Supplier<SoundEvent> CINDERVANE_FIRE_BODY_START = registerSound("cindervane_fire_body_start");
    public static final Supplier<SoundEvent> CINDERVANE_FIRE_BODY_LOOP = registerSound("cindervane_fire_body_loop");
    public static final Supplier<SoundEvent> CINDERVANE_STEP = registerSound("cindervane_step");

    // Varasuchus
    public static final Supplier<SoundEvent> VARASUCHUS_DOWN = registerSound("varasuchus_down");
    public static final Supplier<SoundEvent> VARASUCHUS_FALL_ASLEEP = registerSound("varasuchus_fall_asleep");
    public static final Supplier<SoundEvent> VARASUCHUS_WAKE_UP = registerSound("varasuchus_wake_up");
    public static final Supplier<SoundEvent> VARASUCHUS_UP = registerSound("varasuchus_up");
    public static final Supplier<SoundEvent> VARASUCHUS_GRUMBLE_1 = registerSound("varasuchus_grumble1");
    public static final Supplier<SoundEvent> VARASUCHUS_GRUMBLE_2 = registerSound("varasuchus_grumble2");
    public static final Supplier<SoundEvent> VARASUCHUS_GRUMBLE_3 = registerSound("varasuchus_grumble3");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE1 = registerSound("varasuchus_phase1");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE1_UNDERWATER = registerSound("varasuchus_phase1_underwater");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE2 = registerSound("varasuchus_phase2");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE2_UNDERWATER = registerSound("varasuchus_phase2_underwater");
    public static final Supplier<SoundEvent> VARASUCHUS_ROAR = registerSound("varasuchus_roar");
    public static final Supplier<SoundEvent> VARASUCHUS_BUCKING = registerSound("varasuchus_bucking");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE2_BUCKING = registerSound("varasuchus_phase2_bucking");
    public static final Supplier<SoundEvent> VARASUCHUSCLAW = registerSound("varasuchus_claw");
    public static final Supplier<SoundEvent> VARASUCHUS_DASH_TAIL_SWIPE = registerSound("varasuchus_dash_tail_swipe");
    public static final Supplier<SoundEvent> VARASUCHUS_TAIL_ATTACK = registerSound("varasuchus_tail_attack");
    public static final Supplier<SoundEvent> VARASUCHUS_PHASE2_DASH = registerSound("varasuchus_phase2_dash");
    public static final Supplier<SoundEvent> VARASUCHUS_SLASH_BARRAGE = registerSound("varasuchus_slash_barrage");
    public static final Supplier<SoundEvent> VARASUCHUS_BITE1 = registerSound("varasuchus_bite1");
    public static final Supplier<SoundEvent> VARASUCHUS_BITE2 = registerSound("varasuchus_bite2");
    public static final Supplier<SoundEvent> VARASUCHUS_HORNGORE = registerSound("varasuchus_horngore");
    public static final Supplier<SoundEvent> VARASUCHUS_HURT = registerSound("varasuchus_hurt");
    public static final Supplier<SoundEvent> VARASUCHUS_DIE = registerSound("varasuchus_die");
    public static final Supplier<SoundEvent> VARASUCHUS_EAT = registerSound("varasuchus_eat");
    public static final Supplier<SoundEvent> VARASUCHUS_FLEX = registerSound("varasuchus_flex");
    public static final Supplier<SoundEvent> VARASUCHUS_FLEX2 = registerSound("varasuchus_flex2");
    public static final Supplier<SoundEvent> VARASUCHUS_SELF_GROOM = registerSound("varasuchus_self_groom");
    public static final Supplier<SoundEvent> VARASUCHUS_EXIT_BASKING = registerSound("varasuchus_exit_basking");
    public static final Supplier<SoundEvent> VARASUCHUS_BASKING_BITE = registerSound("varasuchus_exit_basking_and_bite");
    public static final Supplier<SoundEvent> VARASUCHUS_GUARDING = registerSound("varasuchus_guarding");
    public static final Supplier<SoundEvent> VARASUCHUS_GUARDING_UNDERWATER = registerSound("varasuchus_guarding_underwater");
    public static final Supplier<SoundEvent> VARASUCHUS_PARRY = registerSound("varasuchus_parry");
    public static final Supplier<SoundEvent> VARASUCHUS_STEP = registerSound("varasuchus_step");

    // Ignivorus
    public static final Supplier<SoundEvent> IGNIVORUS_ROAR = registerSound("ignivorus_roar");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_ROAR = registerSound("ignivorus_zero_roar");
    public static final Supplier<SoundEvent> IGNIVORUS_FLEX = registerSound("ignivorus_flex");
    public static final Supplier<SoundEvent> IGNIVORUS_FLEX2 = registerSound("ignivorus_flex2");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_FLEX = registerSound("ignivorus_zero_flex");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_FLEX2 = registerSound("ignivorus_zero_flex2");
    public static final Supplier<SoundEvent> IGNIVORUS_BITE = registerSound("ignivorus_bite");
    public static final Supplier<SoundEvent> IGNIVORUS_MAGMA_PILLAR = registerSound("ignivorus_magma_pillar");
    public static final Supplier<SoundEvent> IGNIVORUS_BODY_SLAM = registerSound("ignivorus_body_slam");
    public static final Supplier<SoundEvent> IGNIVORUS_HURT = registerSound("ignivorus_hurt");
    public static final Supplier<SoundEvent> IGNIVORUS_DIE = registerSound("ignivorus_die");
    public static final Supplier<SoundEvent> IGNIVORUS_FIRE_BREATH_START = registerSound("ignivorus_fire_breath_start");
    public static final Supplier<SoundEvent> IGNIVORUS_FIRE_BREATHING = registerSound("ignivorus_fire_breathing");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_FIRE_BREATH_START = registerSound("ignivorus_zero_fire_breath_start");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_FIRE_BREATHING = registerSound("ignivorus_zero_fire_breathing");
    public static final Supplier<SoundEvent> IGNIVORUS_FIRE_BREATH_END = registerSound("ignivorus_fire_breath_end");
    public static final Supplier<SoundEvent> IGNIVORUS_YOL = registerSound("ignivorus_yol");
    public static final Supplier<SoundEvent> IGNIVORUS_TOOR_SHUL = registerSound("ignivorus_toor_shul");
    public static final Supplier<SoundEvent> IGNIVORUS_TAKEOFF = registerSound("ignivorus_takeoff");
    public static final Supplier<SoundEvent> IGNIVORUS_FLAP = registerSound("ignivorus_flap");
    public static final Supplier<SoundEvent> IGNIVORUS_GRUMBLE_1 = registerSound("ignivorus_grumble1");
    public static final Supplier<SoundEvent> IGNIVORUS_GRUMBLE_2 = registerSound("ignivorus_grumble2");
    public static final Supplier<SoundEvent> IGNIVORUS_GRUMBLE_3 = registerSound("ignivorus_grumble3");
    public static final Supplier<SoundEvent> IGNIVORUS_DOWN = registerSound("ignivorus_down");
    public static final Supplier<SoundEvent> IGNIVORUS_FALL_ASLEEP = registerSound("ignivorus_fall_asleep");
    public static final Supplier<SoundEvent> IGNIVORUS_WAKE_UP = registerSound("ignivorus_wake_up");
    public static final Supplier<SoundEvent> IGNIVORUS_UP = registerSound("ignivorus_up");
    public static final Supplier<SoundEvent> IGNIVORUS_SIT_CALLING = registerSound("ignivorus_sit_calling");
    public static final Supplier<SoundEvent> IGNIVORUS_SIT_YAWNING = registerSound("ignivorus_sit_yawning");
    public static final Supplier<SoundEvent> IGNIVORUS_SELF_GROOM = registerSound("ignivorus_self_groom");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_GRUMBLE_1 = registerSound("ignivorus_zero_grumble1");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_GRUMBLE_2 = registerSound("ignivorus_zero_grumble2");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_GRUMBLE_3 = registerSound("ignivorus_zero_grumble3");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_1 = registerSound("ignivorus_idle1");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_2 = registerSound("ignivorus_idle2");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_3 = registerSound("ignivorus_idle3");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_4 = registerSound("ignivorus_idle4");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_5 = registerSound("ignivorus_idle5");
    public static final Supplier<SoundEvent> IGNIVORUS_IDLE_6 = registerSound("ignivorus_idle6");
    public static final Supplier<SoundEvent> IGNIVORUS_SKYFALL = registerSound("ignivorus_skyfall");
    public static final Supplier<SoundEvent> IGNIVORUS_SKYFALL_PHASE2 = registerSound("ignivorus_skyfall_phase2");
    public static final Supplier<SoundEvent> IGNIVORUS_SKYFALL_AIR = registerSound("ignivorus_skyfall_air");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_SKYFALL = registerSound("ignivorus_zero_skyfall");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_SKYFALL_PHASE2 = registerSound("ignivorus_zero_skyfall_phase2");
    public static final Supplier<SoundEvent> IGNIVORUS_ZERO_SKYFALL_AIR = registerSound("ignivorus_zero_skyfall_air");
    public static final Supplier<SoundEvent> IGNIVORUS_LANDED = registerSound("ignivorus_landed");
    public static final Supplier<SoundEvent> IGNIVORUS_PHASE2_LANDED = registerSound("ignivorus_phase2_landed");
    public static final Supplier<SoundEvent> IGNIVORUS_EAT = registerSound("ignivorus_eat");
    public static final Supplier<SoundEvent> IGNIVORUS_BULLDOZER_ENTER = registerSound("ignivorus_bulldozer_enter");
    public static final Supplier<SoundEvent> IGNIVORUS_BULLDOZER_EXIT = registerSound("ignivorus_bulldozer_exit");
    public static final Supplier<SoundEvent> IGNIVORUS_WING_SWIPE = registerSound("ignivorus_wing_swipe");
    public static final Supplier<SoundEvent> IGNIVORUS_PHASE2_ENTER = registerSound("ignivorus_phase2_enter");
    public static final Supplier<SoundEvent> IGNIVORUS_PHASE2_EXIT = registerSound("ignivorus_phase2_exit");
    public static final Supplier<SoundEvent> IGNIVORUS_STOMP = registerSound("ignivorus_stomp");
    public static final Supplier<SoundEvent> IGNIVORUS_IMPACT = registerSound("ignivorus_impact");
    public static final Supplier<SoundEvent> IGNIVORUS_LEAP = registerSound("ignivorus_leap");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL1_CHARGE = registerSound("ignivorus_level1_charge");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL1_SHOOTS = registerSound("ignivorus_level1_shoots");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL2_CHARGE = registerSound("ignivorus_level2_charge");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL2_SHOOTS = registerSound("ignivorus_level2_shoots");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL3_CHARGE = registerSound("ignivorus_level3_charge");
    public static final Supplier<SoundEvent> IGNIVORUS_LEVEL3_SHOOTS = registerSound("ignivorus_level3_shoots");
    public static final Supplier<SoundEvent> IGNIVORUS_STEP = registerSound("ignivorus_step");

    // Volitans
    public static final Supplier<SoundEvent> VOLITANS_ROAR = registerSound("volitans_roar");
    public static final Supplier<SoundEvent> VOLITANS_ROAR_AIR_WATER = registerSound("volitans_roar_air_water");
    public static final Supplier<SoundEvent> VOLITANS_BITE = registerSound("volitans_bite");
    public static final Supplier<SoundEvent> VOLITANS_HORN_GORE = registerSound("volitans_horn_gore");
    public static final Supplier<SoundEvent> VOLITANS_CLAWS = registerSound("volitans_claws");
    public static final Supplier<SoundEvent> VOLITANS_BREATH_START = registerSound("volitans_breath_start");
    public static final Supplier<SoundEvent> VOLITANS_BREATHING = registerSound("volitans_breathing");
    public static final Supplier<SoundEvent> VOLITANS_BREATH_END = registerSound("volitans_breath_end");
    public static final Supplier<SoundEvent> VOLITANS_ENTER_BURROW = registerSound("volitans_enter_burrow");
    public static final Supplier<SoundEvent> VOLITANS_BURROW_IDLE = registerSound("volitans_burrow_idle");
    public static final Supplier<SoundEvent> VOLITANS_BURROW_MOVE = registerSound("volitans_burrow_move");
    public static final Supplier<SoundEvent> VOLITANS_BURROW_EXIT = registerSound("volitans_burrow_exit");
    public static final Supplier<SoundEvent> VOLITANS_GRUMBLE_1 = registerSound("volitans_grumble1");
    public static final Supplier<SoundEvent> VOLITANS_GRUMBLE_2 = registerSound("volitans_grumble2");
    public static final Supplier<SoundEvent> VOLITANS_GRUMBLE_3 = registerSound("volitans_grumble3");
    public static final Supplier<SoundEvent> VOLITANS_DOWN = registerSound("volitans_down");
    public static final Supplier<SoundEvent> VOLITANS_FALL_ASLEEP = registerSound("volitans_fall_asleep");
    public static final Supplier<SoundEvent> VOLITANS_WAKE_UP = registerSound("volitans_wake_up");
    public static final Supplier<SoundEvent> VOLITANS_UP = registerSound("volitans_up");
    public static final Supplier<SoundEvent> VOLITANS_SIT_IDLE = registerSound("volitans_sit_idle");
    public static final Supplier<SoundEvent> VOLITANS_SIT_YAWN = registerSound("volitans_sit_yawn");
    public static final Supplier<SoundEvent> VOLITANS_SELF_GROOM = registerSound("volitans_self_groom");
    public static final Supplier<SoundEvent> VOLITANS_FLAP = registerSound("volitans_flap");
    public static final Supplier<SoundEvent> VOLITANS_EAT = registerSound("volitans_eat");
    public static final Supplier<SoundEvent> VOLITANS_POISON_BALL_READY = registerSound("volitans_poison_ball_ready");
    public static final Supplier<SoundEvent> VOLITANS_POISON_BALL_SHOOT = registerSound("volitans_poison_ball_shoot");
    public static final Supplier<SoundEvent> VOLITANS_DASH_FORWARD = registerSound("volitans_dash_forward");
    public static final Supplier<SoundEvent> VOLITANS_DASH_BACKWARDS = registerSound("volitans_dash_backwards");
    public static final Supplier<SoundEvent> VOLITANS_DODGE = registerSound("volitans_dodge");
    public static final Supplier<SoundEvent> VOLITANS_HURT = registerSound("volitans_hurt");
    public static final Supplier<SoundEvent> VOLITANS_DIE = registerSound("volitans_die");
    public static final Supplier<SoundEvent> VOLITANS_TAKEOFF = registerSound("volitans_takeoff");
    public static final Supplier<SoundEvent> VOLITANS_LANDED = registerSound("volitans_landed");
    public static final Supplier<SoundEvent> VOLITANS_SLAMMING = registerSound("volitans_slamming");
    public static final Supplier<SoundEvent> VOLITANS_SLAMMED = registerSound("volitans_slammed");
    public static final Supplier<SoundEvent> VOLITANS_STEP = registerSound("volitans_step");

    // Nulljaw
    public static final Supplier<SoundEvent> NULLJAW_GRUMBLE_1 = registerSound("nulljaw_grumble1");
    public static final Supplier<SoundEvent> NULLJAW_GRUMBLE_2 = registerSound("nulljaw_grumble2");
    public static final Supplier<SoundEvent> NULLJAW_GRUMBLE_3 = registerSound("nulljaw_grumble3");
    public static final Supplier<SoundEvent> NULLJAW_HURT = registerSound("nulljaw_hurt");
    public static final Supplier<SoundEvent> NULLJAW_DIE = registerSound("nulljaw_die");
    public static final Supplier<SoundEvent> NULLJAW_EAT = registerSound("nulljaw_eat");
    public static final Supplier<SoundEvent> NULLJAW_BITE = registerSound("nulljaw_bite");

    // Sylvie
    public static final Supplier<SoundEvent> SYLVESTRIA_STEP1 = registerSound("sylvestria_step1");
    public static final Supplier<SoundEvent> SYLVESTRIA_STEP2 = registerSound("sylvestria_step2");
    public static final Supplier<SoundEvent> SYLVESTRIA_RUN = registerSound("sylvestria_run");
    public static final Supplier<SoundEvent> SYLVESTRIA_FLAP = registerSound("sylvestria_flap");
    public static final Supplier<SoundEvent> SYLVESTRIA_TAKEOFF = registerSound("sylvestria_takeoff");
    public static final Supplier<SoundEvent> SYLVESTRIA_LANDED = registerSound("sylvestria_landed");
    public static final Supplier<SoundEvent> SYLVESTRIA_FEATHER_FLARE = registerSound("sylvestria_feather_flare");
    public static final Supplier<SoundEvent> SYLVESTRIA_WARNING = registerSound("sylvestria_warning");
    public static final Supplier<SoundEvent> SYLVESTRIA_FEATHER_FLARE_AIR = registerSound("sylvestria_feather_flare_air");
    public static final Supplier<SoundEvent> SYLVESTRIA_CLAWING = registerSound("sylvestria_clawing");
    public static final Supplier<SoundEvent> SYLVESTRIA_CLAWING_AIR = registerSound("sylvestria_clawing_air");
    public static final Supplier<SoundEvent> SYLVESTRIA_DOWN = registerSound("sylvestria_down");
    public static final Supplier<SoundEvent> SYLVESTRIA_FALL_ASLEEP = registerSound("sylvestria_fall_asleep");
    public static final Supplier<SoundEvent> SYLVESTRIA_WAKE_UP = registerSound("sylvestria_wake_up");
    public static final Supplier<SoundEvent> SYLVESTRIA_UP = registerSound("sylvestria_up");
    public static final Supplier<SoundEvent> SYLVESTRIA_HURT = registerSound("sylvestria_hurt");
    public static final Supplier<SoundEvent> SYLVESTRIA_DIE = registerSound("sylvestria_die");
    public static final Supplier<SoundEvent> SYLVESTRIA_EAT = registerSound("sylvestria_eat");
    public static final Supplier<SoundEvent> SYLVESTRIA_GRUMBLE_1 = registerSound("sylvestria_grumble1");

    //Haku
    public static final Supplier<SoundEvent> HAKUGUMA_STEP = registerSound("hakuguma_step");
    public static final Supplier<SoundEvent> HAKUGUMA_ICE_BREATH = registerSound("hakuguma_ice_breath");
    public static final Supplier<SoundEvent> HAKUGUMA_CLAW_RIGHT_START = registerSound("hakuguma_claw_right_start");
    public static final Supplier<SoundEvent> HAKUGUMA_CLAW_RIGHT_TO_CLAW_LEFT = registerSound("hakuguma_claw_right_to_claw_left");
    public static final Supplier<SoundEvent> HAKUGUMA_CLAW_LEFT_TO_CLAW_RIGHT = registerSound("hakuguma_claw_left_to_claw_right");
    public static final Supplier<SoundEvent> HAKUGUMA_CLAW_RIGHT_END = registerSound("hakuguma_claw_right_end");
    public static final Supplier<SoundEvent> HAKUGUMA_CLAW_LEFT_END = registerSound("hakuguma_claw_left_end");
    public static final Supplier<SoundEvent> HAKUGUMA_DOWN = registerSound("hakuguma_down");
    public static final Supplier<SoundEvent> HAKUGUMA_FALL_ASLEEP = registerSound("hakuguma_fall_asleep");
    public static final Supplier<SoundEvent> HAKUGUMA_WAKE_UP = registerSound("hakuguma_wake_up");
    public static final Supplier<SoundEvent> HAKUGUMA_UP = registerSound("hakuguma_up");
    public static final Supplier<SoundEvent> HAKUGUMA_DIE = registerSound("hakuguma_die");
    public static final Supplier<SoundEvent> HAKUGUMA_HURT = registerSound("hakuguma_hurt");
    public static final Supplier<SoundEvent> HAKUGUMA_EAT = registerSound("hakuguma_eat");
    public static final Supplier<SoundEvent> HAKUGUMA_GRUMBLE_1 = registerSound("hakuguma_grumble1");

    private static Supplier<SoundEvent> registerSound(String name) {
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(SaintsDragonsCommon.rl(name)));
    }

    public static void register() {
        REGISTER.register();
    }
}
