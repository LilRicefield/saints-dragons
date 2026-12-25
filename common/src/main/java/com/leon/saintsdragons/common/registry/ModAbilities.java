package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.server.entity.ability.DieAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.HurtAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaClawComboAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaIceBreathAbility;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.ability.abilities.sylvestria.SylvestriaClawAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.sylvestria.SylvestriaFeatherFlareAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.sylvestria.SylvestriaWarningAbility;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaDevastatingSweepAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaGungnirStabAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaHelheimQuakeAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaPreciseStrikeAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaSlitherAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaSlamAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaSwipeAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.atroxiia.AtroxiiaUnderwaterBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.cindervane.CindervaneBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.cindervane.CindervaneTwinFangAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.cindervane.CindervaneKindleAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.cindervane.CindervaneRakingTalonsAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.cindervane.CindervaneFireballVolleyAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusFlamingBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusBodySlamAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusInfernalBreathAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusPyroclastAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusMagmaUpheavalAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusStompAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusSkyfallAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusWingSwipeAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.nulljaw.NulljawBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.nulljaw.NulljawForwardTeleportAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxThunderlanceAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxVoltfangAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxEarthSplitterAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxImpalerAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxStormsWrathAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxTempestAscendantAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.stegonaut.StegonautBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.stegonaut.StegonautChinSlamAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.stegonaut.StegonautGroundEatingAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.stegonaut.StegonautGroundSlamAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusSavageBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusClawAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusHornThrustAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusUnshackledAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusTailguardAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusOnslaughtAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.varasuchus.VarasuchusTailLashAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansBiteAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansTorrentMiasmaAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansEarthbreachAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansClawAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansHornGoreAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansVenomGlobulesAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansRoarAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.volitans.VolitansVenomfallAbility;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.nulljaw.Nulljaw;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.world.entity.LivingEntity;

public final class ModAbilities {
    public static final DragonAbilityType<Sylvestria, SylvestriaClawAbility> SYLVESTRIA_CLAW = register("sylvestria_claw", SylvestriaClawAbility::new);
    public static final DragonAbilityType<Sylvestria, SylvestriaFeatherFlareAbility> SYLVESTRIA_FEATHER_FLARE = register("sylvestria_feather_flare", SylvestriaFeatherFlareAbility::new);
    public static final DragonAbilityType<Sylvestria, SylvestriaWarningAbility> SYLVESTRIA_WARNING = register("sylvestria_warning", SylvestriaWarningAbility::new);
    public static final DragonAbilityType<Sylvestria, HurtAbility<Sylvestria>> SYLVESTRIA_HURT = register("sylvestria_hurt", HurtAbility::new);
    public static final DragonAbilityType<Sylvestria, DieAbility<Sylvestria>> SYLVESTRIA_DIE = register("sylvestria_die", DieAbility::new);

    public static final DragonAbilityType<Atroxiia, AtroxiiaSlamAbility> ATROXIIA_SLAM = register("atroxiia_slam", AtroxiiaSlamAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaSwipeAbility> ATROXIIA_SWIPE = register("atroxiia_swipe", AtroxiiaSwipeAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaGungnirStabAbility> ATROXIIA_GUNGNIR_STAB = register("atroxiia_gungnir_stab", AtroxiiaGungnirStabAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaPreciseStrikeAbility> ATROXIIA_PRECISE_STRIKE = register("atroxiia_precise_strike", AtroxiiaPreciseStrikeAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaDevastatingSweepAbility> ATROXIIA_DEVASTATING_SWEEP = register("atroxiia_devastating_sweep", AtroxiiaDevastatingSweepAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaHelheimQuakeAbility> ATROXIIA_HELHEIM_QUAKE = register("atroxiia_helheim_quake", AtroxiiaHelheimQuakeAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaUnderwaterBiteAbility> ATROXIIA_UNDERWATER_BITE = register("atroxiia_underwater_bite", AtroxiiaUnderwaterBiteAbility::new);
    public static final DragonAbilityType<Atroxiia, AtroxiiaSlitherAbility> ATROXIIA_SLITHER = register("atroxiia_slither", AtroxiiaSlitherAbility::new);
    public static final DragonAbilityType<Atroxiia, HurtAbility<Atroxiia>> ATROXIIA_HURT = register("atroxiia_hurt", HurtAbility::new);
    public static final DragonAbilityType<Atroxiia, DieAbility<Atroxiia>> ATROXIIA_DIE = register("atroxiia_die", DieAbility::new);

    public static final DragonAbilityType<Raevyx, RaevyxVoltfangAbility> RAEVYX_VOLTFANG = register("raevyx_voltfang", "raevyx_bite", RaevyxVoltfangAbility::new, true);
    public static final DragonAbilityType<Raevyx, RaevyxImpalerAbility> RAEVYX_IMPALER = register("raevyx_impaler", "raevyx_horn_gore", RaevyxImpalerAbility::new);
    public static final DragonAbilityType<Raevyx, RaevyxThunderlanceAbility> RAEVYX_THUNDERLANCE = register("raevyx_thunderlance", "raevyx_lightning_beam", RaevyxThunderlanceAbility::new);
    public static final DragonAbilityType<Raevyx, RaevyxStormsWrathAbility> RAEVYX_STORMS_WRATH = register("raevyx_storms_wrath", "raevyx_roar", RaevyxStormsWrathAbility::new);
    public static final DragonAbilityType<Raevyx, RaevyxTempestAscendantAbility> RAEVYX_TEMPEST_ASCENDANT = register("raevyx_tempest_ascendant", "raevyx_summon_storm", RaevyxTempestAscendantAbility::new);
    public static final DragonAbilityType<Raevyx, RaevyxEarthSplitterAbility> RAEVYX_EARTH_SPLITTER = register("raevyx_earth_splitter", "raevyx_ground_rend", RaevyxEarthSplitterAbility::new);
    public static final DragonAbilityType<Raevyx, HurtAbility<Raevyx>> RAEVYX_HURT = register("raevyx_hurt", HurtAbility::new);
    public static final DragonAbilityType<Raevyx, DieAbility<Raevyx>> RAEVYX_DIE = register("raevyx_die", DieAbility::new);

    public static final DragonAbilityType<Ignivorus, IgnivorusInfernalBreathAbility> IGNIVORUS_INFERNAL_BREATH = register("ignivorus_infernal_breath", "ignivorus_fire_breath", IgnivorusInfernalBreathAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusFlamingBiteAbility> IGNIVORUS_FLAMING_BITE = register("ignivorus_flaming_bite", "ignivorus_bite", IgnivorusFlamingBiteAbility::new, true);
    public static final DragonAbilityType<Ignivorus, IgnivorusMagmaUpheavalAbility> IGNIVORUS_MAGMA_UPHEAVAL = register("ignivorus_magma_upheaval", "ignivorus_roar", IgnivorusMagmaUpheavalAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusPyroclastAbility> IGNIVORUS_PYROCLAST = register("ignivorus_pyroclast", "ignivorus_fireball", IgnivorusPyroclastAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusBodySlamAbility> IGNIVORUS_BODY_SLAM = register("ignivorus_body_slam", IgnivorusBodySlamAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusWingSwipeAbility> IGNIVORUS_WING_SWIPE = register("ignivorus_wing_swipe", IgnivorusWingSwipeAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusStompAbility> IGNIVORUS_STOMP = register("ignivorus_stomp", IgnivorusStompAbility::new);
    public static final DragonAbilityType<Ignivorus, IgnivorusSkyfallAbility> IGNIVORUS_SKYFALL = register("ignivorus_skyfall", "ignivorus_ultimate", IgnivorusSkyfallAbility::new);
    public static final DragonAbilityType<Ignivorus, HurtAbility<Ignivorus>> IGNIVORUS_HURT = register("ignivorus_hurt", HurtAbility::new);
    public static final DragonAbilityType<Ignivorus, DieAbility<Ignivorus>> IGNIVORUS_DIE = register("ignivorus_die", DieAbility::new);

    public static final DragonAbilityType<Cindervane, CindervaneBiteAbility> CINDERVANE_BITE = register("cindervane_bite", CindervaneBiteAbility::new);
    public static final DragonAbilityType<Cindervane, CindervaneRakingTalonsAbility> CINDERVANE_RAKING_TALONS = register("cindervane_raking_talons", "cindervane_slash_grab", CindervaneRakingTalonsAbility::new);
    public static final DragonAbilityType<Cindervane, CindervaneKindleAbility> CINDERVANE_KINDLE = register("cindervane_kindle", "cindervane_fire_body", CindervaneKindleAbility::new);
    public static final DragonAbilityType<Cindervane, CindervaneTwinFangAbility> CINDERVANE_TWIN_FANG = register("cindervane_twin_fang", "cindervane_double_bite", CindervaneTwinFangAbility::new, true);
    public static final DragonAbilityType<Cindervane, CindervaneFireballVolleyAbility> CINDERVANE_MAGMA_VOLLEY = register("cindervane_magma_volley", CindervaneFireballVolleyAbility::new);
    public static final DragonAbilityType<Cindervane, HurtAbility<Cindervane>> CINDERVANE_HURT = register("cindervane_hurt", HurtAbility::new);
    public static final DragonAbilityType<Cindervane, DieAbility<Cindervane>> CINDERVANE_DIE = register("cindervane_die", DieAbility::new);

    public static final DragonAbilityType<Varasuchus, VarasuchusBiteAbility> VARASUCHUS_BITE = register("varasuchus_bite", VarasuchusBiteAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusBiteAbility> VARASUCHUS_BASKING_BITE = register("varasuchus_basking_bite", VarasuchusBiteAbility::baskingBite);
    public static final DragonAbilityType<Varasuchus, VarasuchusSavageBiteAbility> VARASUCHUS_SAVAGE_BITE = register("varasuchus_savage_bite", "varasuchus_bite2", VarasuchusSavageBiteAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusClawAbility> VARASUCHUS_CLAW = register("varasuchus_claw", VarasuchusClawAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusHornThrustAbility> VARASUCHUS_HORN_THRUST = register("varasuchus_horn_thrust", "varasuchus_horn_gore", VarasuchusHornThrustAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusTailLashAbility> VARASUCHUS_TAIL_LASH = register("varasuchus_tail_lash", "varasuchus_tail_attack", VarasuchusTailLashAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusTailguardAbility> VARASUCHUS_TAILGUARD = register("varasuchus_tailguard", VarasuchusTailguardAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusOnslaughtAbility> VARASUCHUS_ONSLAUGHT = register("varasuchus_onslaught", "varasuchus_slash_barrage", VarasuchusOnslaughtAbility::new);
    public static final DragonAbilityType<Varasuchus, VarasuchusUnshackledAbility> VARASUCHUS_UNSHACKLED = register("varasuchus_unshackled", "varasuchus_phase_shift", VarasuchusUnshackledAbility::new);
    public static final DragonAbilityType<Varasuchus, HurtAbility<Varasuchus>> VARASUCHUS_HURT = register("varasuchus_hurt", HurtAbility::new);
    public static final DragonAbilityType<Varasuchus, DieAbility<Varasuchus>> VARASUCHUS_DIE = register("varasuchus_die", DieAbility::new);

    public static final DragonAbilityType<Volitans, VolitansBiteAbility> VOLITANS_BITE = register("volitans_bite", VolitansBiteAbility::new);
    public static final DragonAbilityType<Volitans, VolitansClawAbility> VOLITANS_CLAW = register("volitans_claw", VolitansClawAbility::new);
    public static final DragonAbilityType<Volitans, VolitansHornGoreAbility> VOLITANS_HORN_GORE = register("volitans_horn_gore", VolitansHornGoreAbility::new);
    public static final DragonAbilityType<Volitans, VolitansRoarAbility> VOLITANS_ROAR = register("volitans_roar", VolitansRoarAbility::new);
    public static final DragonAbilityType<Volitans, VolitansEarthbreachAbility> VOLITANS_EARTHBREACH = register("volitans_earthbreach", "volitans_burrow", VolitansEarthbreachAbility::new);
    public static final DragonAbilityType<Volitans, VolitansVenomGlobulesAbility> VOLITANS_VENOM_GLOBULES = register("volitans_venom_globules", "volitans_poison_ball", VolitansVenomGlobulesAbility::new);
    public static final DragonAbilityType<Volitans, VolitansTorrentMiasmaAbility> VOLITANS_TORRENT_MIASMA = register("volitans_torrent_miasma", "volitans_breath", VolitansTorrentMiasmaAbility::new);
    public static final DragonAbilityType<Volitans, VolitansVenomfallAbility> VOLITANS_VENOMFALL = register("volitans_venomfall", "volitans_ultimate", VolitansVenomfallAbility::new);
    public static final DragonAbilityType<Volitans, HurtAbility<Volitans>> VOLITANS_HURT = register("volitans_hurt", HurtAbility::new);
    public static final DragonAbilityType<Volitans, DieAbility<Volitans>> VOLITANS_DIE = register("volitans_die", DieAbility::new);

    public static final DragonAbilityType<Stegonaut, StegonautBiteAbility> STEGONAUT_BITE = register("stegonaut_bite", StegonautBiteAbility::new);
    public static final DragonAbilityType<Stegonaut, StegonautChinSlamAbility> STEGONAUT_CHIN_SLAM = register("stegonaut_chin_slam", StegonautChinSlamAbility::new);
    public static final DragonAbilityType<Stegonaut, StegonautGroundEatingAbility> STEGONAUT_GROUND_EATING = register("stegonaut_ground_eating", StegonautGroundEatingAbility::new);
    public static final DragonAbilityType<Stegonaut, StegonautGroundSlamAbility> STEGONAUT_GROUND_SLAM = register("stegonaut_ground_slam", StegonautGroundSlamAbility::new);
    public static final DragonAbilityType<Stegonaut, HurtAbility<Stegonaut>> STEGONAUT_HURT = register("stegonaut_hurt", HurtAbility::new);
    public static final DragonAbilityType<Stegonaut, DieAbility<Stegonaut>> STEGONAUT_DIE = register("stegonaut_die", DieAbility::new);

    public static final DragonAbilityType<Hakuguma, HakugumaClawComboAbility> HAKUGUMA_CLAW_COMBO =
            register("hakuguma_claw_combo", HakugumaClawComboAbility::new);
    public static final DragonAbilityType<Hakuguma, HakugumaIceBreathAbility> HAKUGUMA_ICE_BREATH =
            register("hakuguma_ice_breath", HakugumaIceBreathAbility::new);
    public static final DragonAbilityType<Hakuguma, HurtAbility<Hakuguma>> HAKUGUMA_HURT = register("hakuguma_hurt", HurtAbility::new);
    public static final DragonAbilityType<Hakuguma, DieAbility<Hakuguma>> HAKUGUMA_DIE = register("hakuguma_die", DieAbility::new);

    public static final DragonAbilityType<Nulljaw, NulljawBiteAbility> NULLJAW_BITE = register("nulljaw_bite", NulljawBiteAbility::new);
    public static final DragonAbilityType<Nulljaw, NulljawForwardTeleportAbility> NULLJAW_FORWARD_TELEPORT = register("nulljaw_forward_teleport", NulljawForwardTeleportAbility::new);
    public static final DragonAbilityType<Nulljaw, HurtAbility<Nulljaw>> NULLJAW_HURT = register("nulljaw_hurt", HurtAbility::new);

    private ModAbilities() {
    }

    public static void register() {
    }

    private static <M extends LivingEntity, T extends DragonAbility<M>> DragonAbilityType<M, T> register(
            String name, String legacyName, DragonAbilityType.IFactory<M, T> factory) {
        return register(name, legacyName, factory, false);
    }

    private static <M extends LivingEntity, T extends DragonAbility<M>> DragonAbilityType<M, T> register(
            String name, String legacyName, DragonAbilityType.IFactory<M, T> factory, boolean biteAttack) {
        DragonAbilityType<M, T> type = AbilityRegistry.register(new DragonAbilityType<>(name, factory, biteAttack));
        AbilityRegistry.register(legacyName, type);
        return type;
    }

    private static <M extends LivingEntity, T extends DragonAbility<M>> DragonAbilityType<M, T> register(
            String name,
            DragonAbilityType.IFactory<M, T> factory
    ) {
        return AbilityRegistry.register(new DragonAbilityType<>(name, factory));
    }
}
