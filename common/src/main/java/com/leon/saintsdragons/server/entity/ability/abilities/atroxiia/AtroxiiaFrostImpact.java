package com.leon.saintsdragons.server.entity.ability.abilities.atroxiia;

import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.server.entity.ability.DragonFrostEffects;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

final class AtroxiiaFrostImpact {
    private static final int SLOWNESS_AMPLIFIER = AtroxiiaStatProfile.FrostImpact.SLOWNESS_AMPLIFIER;
    private static final int WEAKNESS_AMPLIFIER = AtroxiiaStatProfile.FrostImpact.WEAKNESS_AMPLIFIER;
    private static final int SNOW_BURST_PARTICLES = AtroxiiaStatProfile.FrostImpact.SNOW_BURST_PARTICLES;
    private static final int CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS = AtroxiiaStatProfile.FrostImpact.CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS;

    private AtroxiiaFrostImpact() {
    }

    static void apply(Atroxiia dragon, LivingEntity target, int stunTicks) {
        apply(dragon, target, stunTicks, true);
    }

    static void apply(Atroxiia dragon, LivingEntity target, int stunTicks, boolean spawnParticles) {
        boolean enabled = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.ATROXIIA_ID)
                .abilityEnabled("frost_impact", true);
        if (!enabled) {
            return;
        }
        int duration = Math.max(1, stunTicks);
        target.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN, duration, SLOWNESS_AMPLIFIER, false, true
        ));
        target.addEffect(new MobEffectInstance(
                MobEffects.WEAKNESS, duration, WEAKNESS_AMPLIFIER, false, true
        ));
        DragonFrostEffects.freeze(target, duration);
        if (spawnParticles) DragonFrostEffects.snowBurst(target, dragon.getRandom(), SNOW_BURST_PARTICLES);

        if (target instanceof Cindervane cindervane) {
            cindervane.suppressFireBody(CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS);
        }
    }
}
