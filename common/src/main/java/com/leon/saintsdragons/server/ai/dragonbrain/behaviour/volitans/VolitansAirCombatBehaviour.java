package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.volitans;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.entity.component.VolitansBreathCombatComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AirCombatMovementBehaviour;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.world.entity.LivingEntity;

import java.util.LinkedHashMap;
import java.util.Map;

public class VolitansAirCombatBehaviour extends AirCombatMovementBehaviour<Volitans> {
    private static final double MELEE_RANGE = VolitansStatProfile.AirCombatBehaviour.MELEE_RANGE;
    private static final double POISON_MAX_RANGE = VolitansStatProfile.AirCombatBehaviour.POISON_MAX_RANGE;
    private static final double ROAR_MAX_RANGE = VolitansStatProfile.AirCombatBehaviour.ROAR_MAX_RANGE;
    private static final double CHASE_HEIGHT_OFFSET = VolitansStatProfile.AirCombatBehaviour.CHASE_HEIGHT_OFFSET;
    private static final double CHASE_SPEED = VolitansStatProfile.AirCombatBehaviour.CHASE_SPEED;
    private static final double DIVE_CHASE_SPEED = VolitansStatProfile.AirCombatBehaviour.DIVE_CHASE_SPEED;
    private static final double DIVE_CHASE_MIN_HEIGHT_ADVANTAGE = VolitansStatProfile.AirCombatBehaviour.DIVE_CHASE_MIN_HEIGHT_ADVANTAGE;
    private static final double DIVE_CHASE_MAX_HORIZONTAL_DISTANCE = VolitansStatProfile.AirCombatBehaviour.DIVE_CHASE_MAX_HORIZONTAL_DISTANCE;
    private static final double POSITION_SPEED = VolitansStatProfile.AirCombatBehaviour.POSITION_SPEED;
    private static final double BITE_APPROACH_DISTANCE = VolitansStatProfile.AirCombatBehaviour.BITE_APPROACH_DISTANCE;
    private static final int MELEE_CADENCE_TICKS = VolitansStatProfile.AirCombatBehaviour.MELEE_CADENCE_TICKS;

    private int attackCooldown;
    private int breathApproachTicks;
    private Vec3 takeoffTarget;
    private Volitans currentDragon;
    private String lastDecision = "idle";
    private int poisonHoldTicks;
    private long nextRangedSetup;
    private long rangedRecoveryUntil;
    private Vec3 recoveryTarget;

    @Override
    protected boolean checkExtraStartConditions(Volitans dragon, LivingEntity target) {
        return canUseAirCombat(dragon);
    }

    @Override
    protected boolean checkExtraContinueConditions(Volitans dragon, LivingEntity target) {
        return canUseAirCombat(dragon);
    }

    @Override
    protected void tickAirCombat(DragonBrainContext<Volitans> context,
                                 LivingEntity target,
                                 boolean hasLineOfSight) {
        Volitans dragon = context.dragon();
        currentDragon = dragon;
        hasLineOfSight &= dragon.getCombatLearning().hasVisibleObservation(target);
        if (!hasLineOfSight) return;
        if (dragon.isTakeoff()) {
            tickTakeoff(context, target);
            return;
        }
        takeoffTarget = null;
        if (attackCooldown > 0) {
            attackCooldown--;
        }

        double distance = dragon.distanceTo(target);
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            setBreathApproachIntent(context, target);
            if (--poisonHoldTicks <= 0 || !hasLineOfSight || distance < 8.0D || distance > 36.0D) {
                dragon.requestPoisonBallRelease();
            }
            return;
        }

        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)) {
            setBreathApproachIntent(context, target);
            breathApproachTicks = 0;
            lastDecision = "breath:steering-pass";
            return;
        }

        if (dragon.isAbilityActive(ModAbilities.VOLITANS_ROAR)) {
            setAbilityApproachIntent(context, target, POSITION_SPEED * 0.85D);
            return;
        }

        double gap = Math.max(0, distance - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D);
        if (dragon.getActiveAbility() != null) {
            setAbilityApproachIntent(context, target, POSITION_SPEED);
            lastDecision = "ability:committed-pass";
            return;
        }
        if (dragon.getBreathCombat().tryStart(target)) {
            breathApproachTicks = 0;
            rangedRecoveryUntil = 0;
            setBreathApproachIntent(context, target);
            lastDecision = "breath:starting";
            return;
        }
        if (gap >= 6 && tryPoisonOpening(context, target, true)) return;
        if (dragon.getBreathCombat().makingSpace()) {
            setBreathApproachIntent(context, target);
            lastDecision = "breath:making-space";
            return;
        }
        boolean rangedReady = dragon.getBreathCombat().ready(target) || dragon.isAiAirPoisonBallReady();
        if (gap > 2 && context.gameTime() >= nextRangedSetup && rangedReady
                && distance <= VolitansBreathCombatComponent.FIRING_RANGE + 8) {
            if (++breathApproachTicks <= 60) {
                dragon.getCombatFlightState().holdFlightFor(20);
                setBreathApproachIntent(context, target);
                lastDecision = context.gameTime() < nextRangedSetup ? "ranged:lane-unavailable" : "ranged:find-firing-lane";
                return;
            }
            nextRangedSetup = context.gameTime() + 60;
            dragon.getCombatFlightState().deferRangedFlightFor(60);
            breathApproachTicks = 0;
        } else {
            breathApproachTicks = 0;
        }
        if (!rangedReady && gap > 2 && waitForRangedRecovery(context, target)) return;
        if (gap <= MELEE_RANGE) {
            lastDecision = "melee:closing";
            if (attackCooldown <= 0 && dragon.getAiCombatPacing().getCadenceCooldownTicks() <= 0) tryMelee(dragon, target);
            setMeleePositionIntent(context, target, 0.0D, BITE_APPROACH_DISTANCE, 1.2D, 0.7D);
            return;
        }

        if (attackCooldown <= 0
                && distance <= ROAR_MAX_RANGE
                && hasLineOfSight
                && canUseAiAbility(dragon, ModAbilities.VOLITANS_ROAR, true)
                && startAiAbility(dragon, ModAbilities.VOLITANS_ROAR, true, 12, 140, 120, 48)) {
            setAbilityApproachIntent(context, target, POSITION_SPEED * 0.9D);
            return;
        }

        lastDecision = "chase";
        if (shouldDiveChase(
                dragon,
                target,
                DIVE_CHASE_MIN_HEIGHT_ADVANTAGE,
                DIVE_CHASE_MAX_HORIZONTAL_DISTANCE
        )) {
            setDivingChaseIntent(context, target, 3.0D, -0.25D, 0.08D, 0.12D, DIVE_CHASE_SPEED);
        } else {
            setPredictedChaseIntent(context, target, 4.0D,
                    dragon.getCombatFlightState().targetNeedsFlight() ? CHASE_HEIGHT_OFFSET : 8.0D,
                    0.0D, 0.0D, CHASE_SPEED);
        }
    }

    @Override
    protected void stopAirCombat(DragonBrainContext<Volitans> context) {
        Volitans dragon = context.dragon();
        dragon.setAiSpecialCombatReserved(false);
        attackCooldown = 0;
        breathApproachTicks = 0;
        nextRangedSetup = 0;
        rangedRecoveryUntil = 0;
        recoveryTarget = null;
        takeoffTarget = null;
        lastDecision = "stopped";
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            dragon.requestPoisonBallRelease();
        }
    }

    @Override
    protected boolean trySurfaceRangedAttack(DragonBrainContext<Volitans> context, LivingEntity target) {
        Volitans dragon = context.dragon();
        if (attackCooldown > 0) attackCooldown--;
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)) return true;
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            if (--poisonHoldTicks <= 0 || dragon.distanceTo(target) < 8 || dragon.distanceTo(target) > 36) {
                dragon.requestPoisonBallRelease();
            }
            return true;
        }
        if (dragon.getBreathCombat().tryStart(target)) return true;
        return dragon.distanceTo(target) >= 12 && tryPoisonOpening(context, target, false);
    }

    private boolean tryPoisonOpening(DragonBrainContext<Volitans> context, LivingEntity target, boolean steer) {
        Volitans dragon = context.dragon();
        if (attackCooldown > 0 || !dragon.isAiAirPoisonBallReady()
                || !dragon.hasAiAirPoisonBallShot(target, POISON_MAX_RANGE)
                || !startAiAbility(dragon, ModAbilities.VOLITANS_VENOM_GLOBULES, true, 14, 120, 90, 36)) return false;
        poisonHoldTicks = 20 + dragon.getRandom().nextInt(8);
        breathApproachTicks = 0;
        rangedRecoveryUntil = 0;
        dragon.getCombatFlightState().holdFlightFor(60);
        if (steer) setBreathApproachIntent(context, target);
        lastDecision = "poison:clear-shot";
        return true;
    }

    private boolean waitForRangedRecovery(DragonBrainContext<Volitans> context, LivingEntity target) {
        Volitans dragon = context.dragon();
        if (context.gameTime() < nextRangedSetup || dragon.getCombatFlightState().targetNeedsFlight()
                || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                || !dragon.getBreathCombat().recoveringSoon(target, 60)
                && dragon.getAiCombatPacing().getRecoveryTicks(ModAbilities.VOLITANS_VENOM_GLOBULES, false) > 60) return false;
        if (rangedRecoveryUntil == 0) {
            rangedRecoveryUntil = context.gameTime() + 60;
            recoveryTarget = null;
            dragon.getCombatFlightState().holdFlightFor(60);
        }
        if (context.gameTime() >= rangedRecoveryUntil) return false;
        dragon.getAiBreathShot(target);
        if (recoveryTarget == null || dragon.position().distanceToSqr(recoveryTarget) < 16) {
            Vec3 radial = dragon.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            if (radial.lengthSqr() < 1.0E-6D) radial = Vec3.directionFromRotation(0, dragon.yBodyRot);
            Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
            recoveryTarget = dragon.getAIMovement().flightSpace().fitDestination(
                    new Vec3(target.getX() + radial.x * 20 + tangent.x * 12, dragon.getY(),
                            target.getZ() + radial.z * 20 + tangent.z * 12));
        }
        if (recoveryTarget == null) return false;
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.flight(DragonFlightRequest.maneuver(recoveryTarget, POSITION_SPEED, 3,
                        DragonFlightRequest.Arrival.PASS_THROUGH)));
        lastDecision = "ranged:recovery-circuit";
        return true;
    }

    @Override
    protected boolean trySurfaceBite(DragonBrainContext<Volitans> context, LivingEntity target) {
        return startAiAbility(context.dragon(), ModAbilities.VOLITANS_BITE,
                false, MELEE_CADENCE_TICKS, MELEE_CADENCE_TICKS, 0, 24);
    }

    private void tryMelee(Volitans dragon, LivingEntity target) {
        if (DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)) {
            if (canUseAiAbility(dragon, ModAbilities.VOLITANS_BITE, false)) {
                startAiAbility(
                        dragon,
                        ModAbilities.VOLITANS_BITE,
                        false,
                        MELEE_CADENCE_TICKS,
                        MELEE_CADENCE_TICKS,
                        0,
                        24
                );
            }
            return;
        }

        float roll = dragon.getRandom().nextFloat();
        if (roll < 0.40F && canUseAiAbility(dragon, ModAbilities.VOLITANS_BITE, false)) {
            startMeleeAbility(dragon, ModAbilities.VOLITANS_BITE);
        } else if (roll < 0.72F && canUseAiAbility(dragon, ModAbilities.VOLITANS_CLAW, false)) {
            startMeleeAbility(dragon, ModAbilities.VOLITANS_CLAW);
        } else if (canUseAiAbility(dragon, ModAbilities.VOLITANS_HORN_GORE, false)) {
            startMeleeAbility(dragon, ModAbilities.VOLITANS_HORN_GORE);
        }
    }

    private void startMeleeAbility(Volitans dragon, DragonAbilityType<?, ?> abilityType) {
        startAiAbility(
                dragon,
                abilityType,
                false,
                MELEE_CADENCE_TICKS,
                MELEE_CADENCE_TICKS,
                0,
                24
        );
    }

    private void setAbilityApproachIntent(DragonBrainContext<Volitans> context,
                                          LivingEntity target,
                                          double speed) {
        setPredictedChaseIntent(context, target, 5.0D, CHASE_HEIGHT_OFFSET, 0.12D, 0.5D, speed);
    }

    private void setBreathApproachIntent(DragonBrainContext<Volitans> context, LivingEntity target) {
        Volitans dragon = context.dragon();
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)
                && !dragon.getCombatLearning().hasVisibleObservation(target)) return;
        Vec3 destination = dragon.getBreathCombat().movingDestination(target, true);
        var space = dragon.getAIMovement().flightSpace();
        double floor = dragon.level().getMinBuildHeight() + 4;
        double ceiling = dragon.level().getMaxBuildHeight() - dragon.getBbHeight() - 2;
        var local = space.observe(dragon.position());
        if (local != null && local.clear() && local.ceilingKnown()) {
            ceiling = Math.min(ceiling, local.ceiling() - dragon.getBbHeight() - 2);
        }
        var ahead = space.observe(new Vec3(destination.x, dragon.getY(), destination.z));
        if (ahead != null && ahead.clear() && ahead.ceilingKnown()) {
            ceiling = Math.min(ceiling, ahead.ceiling() - dragon.getBbHeight() - 2);
        }
        double y = dragon.getCombatFlightState().targetNeedsFlight() ? destination.y
                : DragonTargetingHelper.movementAnchor(target).getY() + 8;
        Vec3 preferred = new Vec3(destination.x, Mth.clamp(y, floor, Math.max(floor, ceiling)), destination.z);
        Vec3 fitted;
        boolean passing = dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA) || dragon.getBreathCombat().makingSpace();
        var decisions = dragon.getCombatDecisionSupport();
        if (!passing && decisions != null) {
            double maximumY = ceiling;
            fitted = decisions.choosePosition("water-air-approach", target, preferred, dragon.getBreathOrigin(),
                    VolitansBreathCombatComponent.FIRING_RANGE, candidate -> {
                        Vec3 fit = space.fitDestination(candidate);
                        return fit != null && fit.y <= maximumY ? fit : null;
                    });
        } else {
            fitted = space.fitDestination(preferred);
        }
        if (fitted == null || fitted.y > ceiling) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
            // Give the normal chase/landing planner the next opening if this firing lane is unusable.
            breathApproachTicks = 60;
            nextRangedSetup = context.gameTime() + 60;
            dragon.getCombatFlightState().deferRangedFlightFor(60);
            return;
        }
        boolean closingAirTarget = !passing && dragon.getCombatFlightState().targetNeedsFlight()
                && dragon.getCombatFlightState().targetVelocity().horizontalDistanceSqr() > 0.04D
                && dragon.position().distanceToSqr(fitted) > 144.0D;
        double speed = passing ? Mth.clamp(0.42D + dragon.getCombatFlightState().targetVelocity().length(), 0.42D, 1.25D)
                / Math.max(0.01D, dragon.getFlightSpeed()) : closingAirTarget ? CHASE_SPEED : POSITION_SPEED;
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)) {
            speed = dragon.getCombatAim().flightPassSpeed(target.position(),
                    dragon.getCombatFlightState().targetVelocity(), speed,
                    VolitansStatProfile.TorrentMiasmaAbility.AI_AIR_FIRING_DISTANCE);
        }
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.flight(
                DragonFlightRequest.maneuver(fitted, speed, 3,
                        passing || closingAirTarget ? DragonFlightRequest.Arrival.PASS_THROUGH : DragonFlightRequest.Arrival.BRAKE)));
    }

    private void tickTakeoff(DragonBrainContext<Volitans> context, LivingEntity target) {
        Volitans dragon = context.dragon();
        if (takeoffTarget == null) {
            Vec3 direction = target.position().subtract(dragon.position()).multiply(1, 0, 1).normalize();
            var space = dragon.getAIMovement().flightSpace();
            for (Vec3 candidate : new Vec3[] {
                    dragon.position().add(direction.scale(14)).add(0, 8, 0),
                    dragon.position().add(0, 8, 0) }) {
                Vec3 fitted = space.fitDestination(candidate);
                if (fitted != null && fitted.y >= dragon.getY() + 3 && space.corridorClear(dragon.position(), fitted)) {
                    takeoffTarget = fitted;
                    break;
                }
            }
        }
        context.memories().set(DragonMemories.MOVEMENT_INTENT, takeoffTarget == null
                ? DragonMovementIntent.holdPosition()
                : DragonMovementIntent.flight(DragonFlightRequest.track(takeoffTarget, POSITION_SPEED, 3)));
        lastDecision = "takeoff";
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>(super.getDragonBrainDebugDetails());
        details.put("decision", lastDecision);
        if (currentDragon != null) details.put("breath", currentDragon.getBreathCombat().debugSummary());
        return Map.copyOf(details);
    }

    private boolean canUseAirCombat(Volitans dragon) {
        return dragon.getAiAirCombatBlockReason() == null;
    }

    private boolean canUseAiAbility(Volitans dragon,
                                    DragonAbilityType<?, ?> abilityType,
                                    boolean majorAbility) {
        return abilityType == ModAbilities.VOLITANS_VENOM_GLOBULES && dragon.isAerial()
                ? dragon.combatManager.getAiStartBlockReason(abilityType, false) == null
                : dragon.combatManager.canStartAiAbility(abilityType, majorAbility);
    }

    private boolean startAiAbility(Volitans dragon,
                                   DragonAbilityType<?, ?> abilityType,
                                   boolean majorAbility,
                                   int cadenceTicks,
                                   int abilityCooldownTicks,
                                   int majorCooldownTicks,
                                   int repeatLockoutTicks) {
        boolean started = abilityType == ModAbilities.VOLITANS_VENOM_GLOBULES && dragon.isAerial()
                ? dragon.combatManager.tryUseAiMajorFollowup(abilityType, cadenceTicks, abilityCooldownTicks,
                        majorCooldownTicks, repeatLockoutTicks)
                : dragon.combatManager.tryUseAiAbility(
                abilityType,
                majorAbility,
                cadenceTicks,
                abilityCooldownTicks,
                majorCooldownTicks,
                repeatLockoutTicks
        );
        if (started) {
            attackCooldown = Math.max(attackCooldown, cadenceTicks);
        }
        return started;
    }
}
