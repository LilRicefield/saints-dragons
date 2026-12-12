package com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.base.DragonEntity.DragonSleepPreferences;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

public final class VarasuchusBaskingHandler {
    public enum Phase { NONE, BASKING, EXIT_TO_SIT, SEATED, BITE }

    private static final Phase[] PHASES = Phase.values();

    private final Varasuchus dragon;
    private final EntityDataAccessor<Integer> phaseData;
    private long phaseStarted;
    private long threatSince = -1;
    private boolean baskedThisRest;

    public VarasuchusBaskingHandler(Varasuchus dragon, EntityDataAccessor<Integer> phaseData) {
        this.dragon = dragon;
        this.phaseData = phaseData;
    }

    public Phase phase() {
        return PHASES[dragon.getEntityData().get(phaseData)];
    }

    public void tick() {
        long now = dragon.level().getGameTime();
        if (!dragon.isRestingSeated()) baskedThisRest = false;

        Phase phase = phase();
        if (phase == Phase.NONE) {
            if (canBegin()) {
                baskedThisRest = true;
                threatSince = -1;
                changePhase(Phase.BASKING, now);
            }
            return;
        }
        if (!hasBaskingFooting() || dragon.isIncapacitated() || dragon.isDying()
                || dragon.isVehicle() || dragon.isPassenger()) {
            changePhase(Phase.NONE, now);
            return;
        }

        long elapsed = now - phaseStarted;
        switch (phase) {
            case BASKING -> tickBasking(now, elapsed);
            case EXIT_TO_SIT -> {
                if (elapsed >= VarasuchusStatProfile.Basking.EXIT_TICKS) changePhase(Phase.SEATED, now);
            }
            case SEATED -> {
                if (elapsed >= VarasuchusStatProfile.Basking.BLEND_TICKS) changePhase(Phase.NONE, now);
            }
            case BITE -> {
                if (elapsed >= VarasuchusStatProfile.Basking.BITE_TICKS
                        || !dragon.isAbilityActive(ModAbilities.VARASUCHUS_BASKING_BITE)) {
                    changePhase(Phase.NONE, now);
                }
            }
            default -> { }
        }
    }

    private boolean canBegin() {
        return !baskedThisRest && dragon.isRestingSeated() && !dragon.isRestLingering()
                && !dragon.isOrderedToSit() && hasBaskingFooting() && isSunny()
                && !dragon.isPhaseTwoActive() && !dragon.wantsToSleep()
                && dragon.getSitProgress() >= dragon.maxSitTicks() && dragon.canPlaySeatedIdle()
                && !dragon.isPlayingSeatedVocal();
    }

    private void tickBasking(long now, long elapsed) {
        LivingEntity target = dragon.getTarget();
        boolean threatened = DragonMeleeGeometry.isDirectAiTargetValid(dragon, target) && !dragon.isOrderedToSit();
        if (!threatened) threatSince = -1;
        else if (threatSince < 0) threatSince = now;
        if (elapsed < VarasuchusStatProfile.Basking.ENTER_TICKS) return;

        if (threatened) {
            if (now - threatSince < VarasuchusStatProfile.Basking.THREAT_WAIT_TICKS) return;

            int cadence = VarasuchusStatProfile.CombatBehaviour.MELEE_CADENCE_TICKS;
            if (canSnapAt(dragon, target) && dragon.combatManager.tryUseAiAbility(
                    ModAbilities.VARASUCHUS_BASKING_BITE, false, cadence, cadence, 0, 24)) {
                changePhase(Phase.BITE, now);
                return;
            }
        } else if (dragon.isRestingSeated() && !dragon.isOrderedToSit() && !dragon.wantsToSleep()
                && isSunny() && elapsed < VarasuchusStatProfile.Basking.MAX_BASK_TICKS) {
            return;
        }
        changePhase(Phase.EXIT_TO_SIT, now);
    }

    public static boolean canSnapAt(Varasuchus dragon, LivingEntity target) {
        return DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)
                && dragon.distanceTo(target) <= VarasuchusStatProfile.CombatBehaviour.BITE_RANGE
                        + (dragon.getBbWidth() + target.getBbWidth()) * 0.5D
                && dragon.getSensing().hasLineOfSight(target);
    }

    private boolean hasBaskingFooting() {
        return !dragon.isInWaterOrBubble() && !dragon.isInLava() && dragon.canMaintainRestingPose();
    }

    private boolean isSunny() {
        return DragonSleepPreferences.isNaturalDay(dragon.level()) && dragon.level().canSeeSky(dragon.blockPosition());
    }

    private void changePhase(Phase phase, long now) {
        phaseStarted = now;
        dragon.getEntityData().set(phaseData, phase.ordinal());
        dragon.combatManager.recordAiDecision("basking", phase.name().toLowerCase(Locale.ROOT));
    }
}
