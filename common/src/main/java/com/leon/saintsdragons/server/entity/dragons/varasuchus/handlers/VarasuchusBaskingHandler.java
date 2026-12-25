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
    private boolean lyingInWait;

    public VarasuchusBaskingHandler(Varasuchus dragon, EntityDataAccessor<Integer> phaseData) {
        this.dragon = dragon;
        this.phaseData = phaseData;
    }

    public Phase phase() {
        return PHASES[dragon.getEntityData().get(phaseData)];
    }

    public void tick() {
        long now = dragon.level().getGameTime();
        Phase phase = phase();
        if (phase == Phase.NONE) {
            if (!dragon.isRestingSeated()) baskedThisRest = false;
            if (canBegin()) {
                baskedThisRest = true;
                lyingInWait = false;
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
                if (elapsed >= VarasuchusStatProfile.Basking.BLEND_TICKS + VarasuchusStatProfile.Basking.EXIT_TICKS) {
                    changePhase(Phase.SEATED, now);
                }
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
        if (threatened && !dragon.isTame()) lyingInWait = true;
        if (elapsed < VarasuchusStatProfile.Basking.BLEND_TICKS + VarasuchusStatProfile.Basking.ENTER_TICKS) return;

        if (threatened) {
            if (canSnapAt(dragon, target)) {
                int cadence = VarasuchusStatProfile.CombatBehaviour.MELEE_CADENCE_TICKS;
                if (dragon.combatManager.tryUseAiAbility(
                        ModAbilities.VARASUCHUS_BASKING_BITE, false, cadence, cadence, 0, 24)) {
                    changePhase(Phase.BITE, now);
                    return;
                }
                if (dragon.getActiveAbility() != null) return;
            }
            if (now - threatSince < VarasuchusStatProfile.Basking.THREAT_WAIT_TICKS) return;
            if (dragon.isTame() || isTooClose(dragon, target) && !canSnapAt(dragon, target)) {
                changePhase(Phase.EXIT_TO_SIT, now);
                return;
            }
        }
        if (!wasHurtWithin(elapsed) && (lyingInWait || dragon.isRestingSeated()) && !dragon.isOrderedToSit()
                && !dragon.wantsToSleep() && isSunny() && elapsed < VarasuchusStatProfile.Basking.MAX_BASK_TICKS) {
            return;
        }
        changePhase(Phase.EXIT_TO_SIT, now);
    }

    private boolean wasHurtWithin(long ticks) {
        int hurtAt = Math.max(dragon.getLastDamagerTimestamp(), dragon.getLastHurtByMobTimestamp());
        return hurtAt > 0 && dragon.tickCount - hurtAt < ticks;
    }

    public static boolean canSnapAt(Varasuchus dragon, LivingEntity target) {
        return isTooClose(dragon, target)
                && DragonMeleeGeometry.isForwardTarget(DragonMeleeGeometry.bodyForwardAttack(dragon), target,
                        snapReach(dragon, target), 0.0D,
                        Math.cos(Math.toRadians(VarasuchusStatProfile.BiteAbility.ANGLE_DEGREES)),
                        VarasuchusStatProfile.BiteAbility.CLOSE_HIT_RANGE);
    }

    private static boolean isTooClose(Varasuchus dragon, LivingEntity target) {
        return DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)
                && dragon.distanceTo(target) <= snapReach(dragon, target)
                && dragon.getSensing().hasLineOfSight(target);
    }

    private static double snapReach(Varasuchus dragon, LivingEntity target) {
        return VarasuchusStatProfile.CombatBehaviour.BITE_RANGE
                + (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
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
