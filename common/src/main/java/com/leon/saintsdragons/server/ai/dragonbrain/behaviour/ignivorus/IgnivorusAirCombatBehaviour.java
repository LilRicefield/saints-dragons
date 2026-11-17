package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.AirCombatBehaviour;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;

import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatDecisionSupport;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerception;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AirCombatMovementBehaviour;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.ability.DragonAimHelper;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusInfernalBreathAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusPyroclastAbility;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class IgnivorusAirCombatBehaviour extends AirCombatMovementBehaviour<Ignivorus> {

    private AirPhase phase = AirPhase.CHASE;
    private int phaseTicks;
    private int attackSide = 1;
    private long flightHandoff;
    private long nextAttackDecision;
    private long nextApproach;
    private long routeIssuedAt;
    private long nextFireballRoute;
    private long rangedRecoveryUntil;
    private String lastDecision = "idle";
    @Nullable private Vec3 routeTarget;
    @Nullable private Vec3 approachAnchor;
    @Nullable private Vec3 runDirection;
    @Nullable private Vec3 takeoffTarget;
    @Nullable private Vec3 egressFocus;
    private boolean returningFromEgress;
    private boolean approachInbound;

    @Override
    protected void startAirCombat(DragonBrainContext<Ignivorus> context) {
        flightHandoff = context.dragon().getCombatFlightState().handoffRevision();
        phase = AirPhase.CHASE;
        phaseTicks = 0;
        rangedRecoveryUntil = 0;
        attackSide = context.dragon().getRandom().nextBoolean() ? 1 : -1;
        clearRouteState();
        lastDecision = "chase:engage";
    }

    @Override
    protected boolean checkExtraStartConditions(Ignivorus dragon, LivingEntity target) {
        return dragon.getAiAirCombatBlockReason() == null && !dragon.isTamingStunned();
    }

    @Override
    protected boolean checkExtraContinueConditions(Ignivorus dragon, LivingEntity target) {
        return checkExtraStartConditions(dragon, target);
    }

    @Override
    protected boolean canTickWithoutSight(Ignivorus dragon) {
        return (phase == AirPhase.EGRESS || phase == AirPhase.APPROACH || dragon.getCombatFlightState().isEndingSortie())
                && DragonPerception.isSightInterruption(dragon.getBrain())
                && dragon.getCombatFlightState().hasCommittedManeuver();
    }

    @Override
    protected void tickAirCombat(DragonBrainContext<Ignivorus> context,
                                 LivingEntity target, boolean hasLineOfSight) {
        Ignivorus dragon = context.dragon();
        if (flightHandoff != dragon.getCombatFlightState().handoffRevision()) startAirCombat(context);
        hasLineOfSight &= dragon.getCombatLearning().hasVisibleObservation(target);
        if (!hasLineOfSight) {
            if (dragon.getCombatFlightState().isEndingSortie()) {
                if (dragon.getActiveAbility() == null) tickLandingExit(context);
                return;
            }
            if (phase == AirPhase.EGRESS) {
                phaseTicks++;
                tickEgress(context, target, false);
            } else if (phase == AirPhase.APPROACH) {
                phaseTicks++;
                if (!approachInbound && approachAnchor != null && reachedRoute(dragon) && routeTarget != null) {
                    Vec3 destination = dragon.getAIMovement().flightSpace().fitDestination(
                            new Vec3(approachAnchor.x, routeTarget.y, approachAnchor.z));
                    issueRoute(context, destination, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
                    approachInbound = true;
                }
                if (approachAnchor != null) {
                    dragon.getLookControl().setLookAt(approachAnchor.x, approachAnchor.y, approachAnchor.z);
                }
                lastDecision = approachInbound ? "approach:reacquire-last-sight" : "approach:hold-last-course";
            }
            return;
        }
        dragon.getLookControl().setLookAt(target, AirCombatBehaviour.LOOK_TURN_DEGREES, AirCombatBehaviour.LOOK_TURN_DEGREES);
        if (dragon.isTakeoff()) {
            tickTakeoff(context, target);
            return;
        }
        if (takeoffTarget != null) {
            clearRouteState();
            phase = AirPhase.CHASE;
            phaseTicks = 0;
        }
        if (!dragon.getCombatFlightState().isEndingSortie() && trySkyfall(context, target, hasLineOfSight)) return;
        phaseTicks++;
        if (dragon.isAbilityActive(ModAbilities.IGNIVORUS_INFERNAL_BREATH)) {
            if (phase != AirPhase.BREATH_PASS) startBreathPass(context, target);
            tickBreathPass(context, target);
            return;
        }
        if (dragon.isAbilityActive(ModAbilities.IGNIVORUS_PYROCLAST)) {
            tickFireballPass(context, target, hasLineOfSight);
            return;
        }
        if (phase == AirPhase.BREATH_PASS || phase == AirPhase.FIREBALL_PASS) {
            enterEgress(context, target, "ranged-complete");
            return;
        }
        if (dragon.getActiveAbility() != null && !dragon.isAbilityActive(ModAbilities.IGNIVORUS_FLAMING_BITE)) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
            lastDecision = "hold:active-ability";
            return;
        }
        if (dragon.getCombatFlightState().isEndingSortie()) {
            tickLandingExit(context);
            return;
        }
        switch (phase) {
            case CHASE -> tickChase(context, target, hasLineOfSight);
            case APPROACH -> tickApproach(context, target, hasLineOfSight);
            case BITE_PASS -> tickBitePass(context, target, hasLineOfSight);
            case EGRESS -> tickEgress(context, target, hasLineOfSight);
            default -> { }
        }
    }

    private void tickTakeoff(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        if (takeoffTarget == null) {
            dragon.getCombatFlightState().holdFlightFor(40);
            Vec3 forward = horizontal(targetCenter(target).subtract(dragon.position()), dragon);
            var space = dragon.getAIMovement().flightSpace();
            for (Vec3 candidate : new Vec3[] {
                    dragon.position().add(forward.scale(16.0D)).add(0, 10.0D, 0),
                    dragon.position().add(0, 10.0D, 0) }) {
                Vec3 fitted = space.fitDestination(candidate);
                if (fitted != null && fitted.y >= dragon.getY() + 4.0D
                        && space.corridorClear(dragon.position(), fitted)) {
                    takeoffTarget = fitted;
                    break;
                }
            }
        }
        issueRoute(context, takeoffTarget, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.BRAKE);
        lastDecision = takeoffTarget == null ? "takeoff:no-clear-lane" : "takeoff:forward-lift";
    }

    private void tickLandingExit(DragonBrainContext<Ignivorus> context) {
        Ignivorus dragon = context.dragon();
        dragon.getCombatAim().clear();
        if (routeFailed(dragon) || reachedRoute(dragon)) {
            Vec3 heading = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.04D
                    ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
            Vec3 destination = dragon.getAIMovement().flightSpace().fitDestination(dragon.position().add(heading.scale(24)));
            issueRoute(context, destination, AirCombatBehaviour.EGRESS_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
        }
        lastDecision = "egress:find-landing-ahead";
    }

    private boolean trySkyfall(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        if (!visible || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                || !dragon.shouldTriggerWildUltimateAtCurrentHealth()
                || !canUse(dragon, ModAbilities.IGNIVORUS_ULTIMATE, true)
                || !dragon.combatManager.tryUseAbility(ModAbilities.IGNIVORUS_ULTIMATE)) return false;
        dragon.getAiCombatPacing().recordUse(ModAbilities.IGNIVORUS_ULTIMATE, 20, 140, true, 180, 100);
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
        lastDecision = "skyfall:low-health";
        return true;
    }

    private void tickChase(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        double gap = bodyGap(dragon, target);
        boolean airborneTarget = dragon.getCombatFlightState().targetNeedsFlight();
        boolean ready = rangedReady(dragon, target);
        boolean recovering = !ready && canWaitForRanged(context, target);
        Vec3 toward = horizontal(targetCenter(target).subtract(dragon.position()), dragon);
        Vec3 heading = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.04D
                ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
        if (visible && gap >= (airborneTarget ? AirCombatBehaviour.AIR_TARGET_BREATH_GAP : AirCombatBehaviour.GROUND_TARGET_BREATH_GAP) && dragon.distanceTo(target) <= AirCombatBehaviour.FIRING_RANGE
                && ready && (airborneTarget || dragon.level().getGameTime() >= nextApproach && heading.dot(toward) > 0.15D)
                && tryRangedOpening(context, target, dragon.getAiFireBreathShot(target, AirCombatBehaviour.FIRING_RANGE))) {
            return;
        }
        if (visible && dragon.shouldFavorRangedCombat(target)
                && (recovering || gap < AirCombatBehaviour.GROUND_TARGET_BREATH_GAP + dragon.getAiBreathSpacingBonus(target))
                && dragon.level().getGameTime() >= nextApproach && (ready || recovering)) {
            nextApproach = dragon.level().getGameTime() + 20;
            enterEgress(context, target, "make-firing-space");
            return;
        }
        if (visible && gap <= AirCombatBehaviour.BITE_GAP) {
            phase = AirPhase.BITE_PASS;
            phaseTicks = 0;
            runDirection = horizontal(targetCenter(target).subtract(dragon.getBoundingBox().getCenter()), dragon);
            issueRoute(context, attackPosition(dragon, target,
                    predictedFeet(dragon, target, 4).add(runDirection.scale(14)), 5),
                    AirCombatBehaviour.EGRESS_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
            tickBitePass(context, target, true);
            return;
        }
        if (!airborneTarget && visible && dragon.level().getGameTime() >= nextApproach
                && gap >= 10.0D && dragon.distanceTo(target) <= AirCombatBehaviour.FIRING_RANGE && rangedReady(dragon, target)) {
            enterApproach(context, target);
            return;
        }
        Vec3 destination = attackPosition(dragon, target, predictedFeet(dragon, target, 5),
                rangedReady(dragon, target) ? 14 : 6);
        if (destination == null) {
            issueRoute(context, null, AirCombatBehaviour.CHASE_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
            lastDecision = "chase:no-clear-destination";
            return;
        }
        boolean dive = dragon.getCombatFlightState().targetNeedsFlight()
                && shouldDiveChase(dragon, target, 10, 48);
        if (dive) {
            var clearance = dragon.getAIMovement().flightSpace().observe(destination);
            if (clearance != null && clearance.floorKnown()) {
                destination = new Vec3(destination.x, Math.max(destination.y, clearance.floor() + 6), destination.z);
            }
            dive = destination.y < dragon.getY() - 2;
        }
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.flight(dive
                ? DragonFlightRequest.dive(destination, AirCombatBehaviour.DIVE_SPEED)
                : DragonFlightRequest.chase(destination, AirCombatBehaviour.CHASE_SPEED)));
        routeTarget = destination;
        lastDecision = dive ? "chase:descending-intercept" : "chase:match-target-altitude";
    }

    private void enterApproach(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        Vec3 radial = horizontal(dragon.position().subtract(targetCenter(target)), dragon);
        Vec3 tangent = new Vec3(-radial.z, 0, radial.x).scale(attackSide);
        var expectation = dragon.getCombatLearning().expectation(target, DragonCombatLearning.Attack.BREATH, true);
        double learnedSide = switch (expectation.response()) {
            case LEFT -> 4.0D * expectation.confidence();
            case RIGHT -> -4.0D * expectation.confidence();
            default -> 0.0D;
        };
        Vec3 attackForward = radial.scale(-1);
        Vec3 learnedOffset = new Vec3(-attackForward.z, 0, attackForward.x).scale(learnedSide);
        Vec3 preferred = predictedFeet(dragon, target, 4)
                .add(radial.scale(30 + dragon.getBbWidth() * 0.5D + dragon.getAiBreathSpacingBonus(target)))
                .add(tangent.scale(12)).add(learnedOffset);
        var decisions = dragon.getCombatDecisionSupport();
        Vec3 destination = decisions == null ? attackPosition(dragon, target, preferred, 14)
                : decisions.choosePosition("fire-approach", target, preferred, dragon.getFireBreathStartAnchor(1.0F), AirCombatBehaviour.FIRING_RANGE,
                candidate -> attackPosition(dragon, target, candidate, 14));
        if (destination == null) {
            deferApproach(dragon);
            enterEgress(context, target, "no-firing-space");
            return;
        }
        phase = AirPhase.APPROACH;
        phaseTicks = 0;
        approachAnchor = targetCenter(target);
        approachInbound = false;
        runDirection = null;
        routeTarget = null;
        dragon.getCombatFlightState().holdFlightFor(AirCombatBehaviour.APPROACH_TIMEOUT);
        issueRoute(context, destination, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.BRAKE);
        lastDecision = "approach:broad-firing-angle";
    }

    private void tickApproach(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        if (dragon.getCombatFlightState().targetNeedsFlight()) {
            phase = AirPhase.CHASE;
            phaseTicks = 0;
            clearRouteState();
            tickChase(context, target, visible);
            return;
        }
        if (phaseTicks >= AirCombatBehaviour.APPROACH_TIMEOUT || routeFailed(dragon) || !visible
                || !rangedReady(dragon, target) || bodyGap(dragon, target) < AirCombatBehaviour.MIN_APPROACH_GAP
                || approachAnchor == null || targetCenter(target).distanceToSqr(approachAnchor) > AirCombatBehaviour.APPROACH_ABORT_DISTANCE_SQR) {
            var decisions = dragon.getCombatDecisionSupport();
            if (decisions != null && visible && approachAnchor != null
                    && targetCenter(target).distanceToSqr(approachAnchor) <= AirCombatBehaviour.APPROACH_ALIGN_DISTANCE_SQR) {
                if (routeFailed(dragon)) decisions.fail(DragonCombatDecisionSupport.Failure.ROUTE_FAILED, routeTarget);
                else if (phaseTicks >= AirCombatBehaviour.APPROACH_TIMEOUT) decisions.failSetup(routeTarget);
            }
            deferApproach(dragon);
            enterEgress(context, target, "approach-aborted");
            return;
        }
        Vec3 toward = horizontal(targetCenter(target).subtract(dragon.position()), dragon);
        Vec3 heading = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.04D
                ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
        boolean inbound = heading.dot(toward) > 0.15D;
        DragonCombatAim.Shot shot = inbound ? dragon.getAiFireBreathShot(target, AirCombatBehaviour.FIRING_RANGE)
                : DragonCombatAim.Shot.ALIGNING;
        if (!inbound) dragon.getCombatAim().clear();
        if (bodyGap(dragon, target) >= AirCombatBehaviour.GROUND_TARGET_BREATH_GAP && inbound
                && tryRangedOpening(context, target, shot)) return;
        if (reachedRoute(dragon)) {
            Vec3 destination = attackPosition(dragon, target, dragon.position().add(toward.scale(16)), 12);
            issueRoute(context, destination, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
            approachInbound = true;
            if (destination == null) {
                deferApproach(dragon);
                enterEgress(context, target, "no-inbound-firing-lane");
                return;
            }
        }
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.flight(DragonFlightRequest.track(routeTarget, AirCombatBehaviour.APPROACH_SPEED, 3)));
        lastDecision = inbound ? "approach:" + shot.name().toLowerCase() : "approach:turning-inbound";
    }

    private boolean tryRangedOpening(DragonBrainContext<Ignivorus> context, LivingEntity target,
                                     DragonCombatAim.Shot shot) {
        Ignivorus dragon = context.dragon();
        long now = dragon.level().getGameTime();
        if (now >= nextAttackDecision) {
            boolean breathReady = dragon.isAiAirBreathReady() && shot == DragonCombatAim.Shot.ALIGNED
                    && IgnivorusInfernalBreathAbility.canStartAiBreath(dragon, target);
            boolean favorRanged = dragon.shouldFavorRangedCombat(target);
            boolean airborneTarget = dragon.getCombatFlightState().targetNeedsFlight();
            boolean fireballReady = canUseAirFireball(dragon, target)
                    && dragon.hasAiFireballShot(target, AirCombatBehaviour.FIREBALL_SHOT_RANGE);
            if (!breathReady && !fireballReady) return false;
            nextAttackDecision = now + 16;
            double fireballWeight = dragon.getCombatLearning()
                    .expectation(target, DragonCombatLearning.Attack.PROJECTILE, true).attackWeight();
            double breathWeight = dragon.getCombatLearning()
                    .expectation(target, DragonCombatLearning.Attack.BREATH, true).attackWeight();
            double baseChance = favorRanged ? 0.50D : 0.35D;
            double fireballChance = baseChance * fireballWeight
                    / (baseChance * fireballWeight + (1.0D - baseChance) * breathWeight);
            if (fireballReady && (!breathReady || !airborneTarget && dragon.getRandom().nextFloat() < fireballChance)
                    && tryUseAirRangedAbility(dragon, ModAbilities.IGNIVORUS_PYROCLAST, AirCombatBehaviour.AIR_FIREBALL_COOLDOWN, 60, 80)) {
                phase = AirPhase.FIREBALL_PASS;
                rangedRecoveryUntil = 0;
                phaseTicks = 0;
                nextFireballRoute = 0;
                dragon.getCombatFlightState().holdFlightFor(60);
                lastDecision = airborneTarget ? "fireball:air-target-opening"
                        : favorRanged ? "fireball:ground-target-opening" : "fireball:phase2-opening";
                return true;
            }
            if (breathReady && tryUseAirRangedAbility(dragon, ModAbilities.IGNIVORUS_INFERNAL_BREATH, 0, 30, 0)) {
                startBreathPass(context, target);
                return true;
            }
        }
        return false;
    }

    private void startBreathPass(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        phase = AirPhase.BREATH_PASS;
        rangedRecoveryUntil = 0;
        phaseTicks = 0;
        dragon.getCombatFlightState().holdFlightFor(40);
        commandBreathPass(context, target);
    }

    private void commandBreathPass(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        if (!dragon.getCombatLearning().hasVisibleObservation(target)) {
            lastDecision = "breath:hold-last-course";
            return;
        }
        runDirection = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.01D
                ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
        Vec3 destination = dragon.getCombatAim().steerFlightPass(predictedFeet(dragon, target, 3), attackSide * 6.0D);
        double speed = dragon.getCombatAim().flightPassSpeed(target.position(),
                dragon.getCombatFlightState().targetVelocity(), AirCombatBehaviour.BREATH_PASS_SPEED,
                IgnivorusStatProfile.InfernalBreathAbility.AI_AIR_FIRING_DISTANCE);
        issueRoute(context, attackPosition(dragon, target, destination, 12),
                speed, DragonFlightRequest.Arrival.PASS_THROUGH);
        lastDecision = "breath:steering-pass";
    }

    private void tickFireballPass(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        DragonAbility<?> active = dragon.getActiveAbility();
        if (!(active instanceof IgnivorusPyroclastAbility fireball)) return;
        if (phase != AirPhase.FIREBALL_PASS) {
            phase = AirPhase.FIREBALL_PASS;
            phaseTicks = 0;
            nextFireballRoute = 0;
        }
        DragonCombatAim.Shot shot = fireball.updateAiAim();
        dragon.getCombatFlightState().holdFlightFor(20);
        if (!visible) {
            lastDecision = "fireball:hold-last-course";
            return;
        }
        long now = dragon.level().getGameTime();
        if (now >= nextFireballRoute) {
            nextFireballRoute = now + 10;
            Vec3 toward = horizontal(targetCenter(target).subtract(dragon.position()), dragon);
            Vec3 heading = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.04D
                    ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
            boolean turnAround = heading.dot(toward) < 0;
            Vec3 destination = turnAround
                    ? dragon.position().add(DragonAimHelper.turnDirection(heading, toward, 45).scale(22))
                    : dragon.getCombatAim().firingApproach(target, AirCombatBehaviour.APPROACH_SPEED,
                            28 + dragon.getBbWidth() * 0.5D, attackSide * 6).target();
            var decisions = dragon.getCombatDecisionSupport();
            destination = decisions == null || turnAround ? attackPosition(dragon, target, destination, 14)
                    : decisions.choosePosition("fireball-approach", target, destination, dragon.getFireBreathStartAnchor(1.0F), AirCombatBehaviour.FIRING_RANGE,
                    candidate -> attackPosition(dragon, target, candidate, 14));
            if (destination == null) {
                fireball.cancelAiCast("no-alignment-space");
                enterEgress(context, target, "fireball:no-alignment-space");
                return;
            }
            issueRoute(context, destination, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.BRAKE);
        }
        if (routeFailed(dragon)) {
            fireball.cancelAiCast("alignment-route-blocked");
            enterEgress(context, target, "fireball:alignment-route-blocked");
            return;
        }
        double speed = Math.min(AirCombatBehaviour.APPROACH_SPEED,
                (shot.needsAlignment() ? 0.4D : 0.65D) / Math.max(0.01D, dragon.getFlightSpeed()));
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.flight(DragonFlightRequest.track(routeTarget, speed, 3)));
        lastDecision = "fireball:" + shot.reason();
    }

    private void tickBreathPass(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        runDirection = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.01D
                ? dragon.getDeltaMovement() : Vec3.directionFromRotation(0, dragon.yBodyRot), dragon);
        // The ability checks the actual shot. Crossing the flight heading or
        // flying above the target no longer ends a breath that can still track it.
        String stop = routeFailed(dragon) ? "blocked-pass"
                : phaseTicks >= 170 ? "pass-complete" : null;
        if (stop != null) {
            DragonAbility<?> active = dragon.getActiveAbility();
            if (active instanceof IgnivorusInfernalBreathAbility breath) breath.finishAiPass(stop);
            enterEgress(context, target, stop);
        } else {
            commandBreathPass(context, target);
        }
    }

    private void tickBitePass(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        Vec3 toTarget = targetCenter(target).subtract(dragon.getBoundingBox().getCenter()).normalize();
        if (visible && bodyGap(dragon, target) <= AirCombatBehaviour.BITE_GAP && dragon.getLookAngle().dot(toTarget) > 0.1D
                && canUse(dragon, ModAbilities.IGNIVORUS_FLAMING_BITE, false)) {
            dragon.combatManager.tryUseAiAbility(ModAbilities.IGNIVORUS_FLAMING_BITE, false, 30, 30, 0, 24);
        }
        if (routeFailed(dragon) || reachedRoute(dragon) || phaseTicks >= 32) {
            enterEgress(context, target, "bite-pass-complete");
        } else {
            lastDecision = "bite:forward-pass";
        }
    }

    private void enterEgress(DragonBrainContext<Ignivorus> context, LivingEntity target, String reason) {
        Ignivorus dragon = context.dragon();
        dragon.getCombatAim().clear();
        phase = AirPhase.EGRESS;
        phaseTicks = 0;
        egressFocus = targetCenter(target);
        returningFromEgress = false;
        approachInbound = false;
        Vec3 heading = runDirection != null ? runDirection
                : horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.04D
                ? dragon.getDeltaMovement() : dragon.getLookAngle(), dragon);
        Vec3 tangent = new Vec3(-heading.z, 0, heading.x).scale(attackSide);
        Vec3 destination = dragon.position().add(heading.scale(28)).add(tangent.scale(8));
        if (dragon.getCombatFlightState().targetNeedsFlight()) {
            double targetY = predictedFeet(dragon, target, 0).y;
            destination = new Vec3(destination.x, targetY + Mth.clamp(dragon.getY() - targetY, -3, 3), destination.z);
        } else {
            Vec3 away = horizontal(dragon.position().subtract(egressFocus), dragon);
            Vec3 lateral = new Vec3(-away.z, 0, away.x).scale(attackSide * 8.0D);
            double spacing = 34.0D + (dragon.getBbWidth() + target.getBbWidth()) * 0.5D
                    + dragon.getAiBreathSpacingBonus(target);
            destination = egressFocus.add(away.scale(spacing)).add(lateral);
        }
        dragon.getCombatFlightState().holdFlightFor(AirCombatBehaviour.EGRESS_TIMEOUT);
        issueRoute(context, attackPosition(dragon, target, destination, 12),
                AirCombatBehaviour.EGRESS_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
        lastDecision = "egress:" + reason;
    }

    private void tickEgress(DragonBrainContext<Ignivorus> context, LivingEntity target, boolean visible) {
        Ignivorus dragon = context.dragon();
        boolean readyToReturn = routeFailed(dragon) || phaseTicks >= 55
                || phaseTicks >= 16 && reachedRoute(dragon);
        if (!visible) {
            if (readyToReturn && !returningFromEgress && egressFocus != null && routeTarget != null) {
                Vec3 destination = dragon.getAIMovement().flightSpace().fitDestination(
                        new Vec3(egressFocus.x, routeTarget.y, egressFocus.z));
                issueRoute(context, destination, AirCombatBehaviour.APPROACH_SPEED, DragonFlightRequest.Arrival.PASS_THROUGH);
                returningFromEgress = true;
            }
            if (egressFocus != null) dragon.getLookControl().setLookAt(egressFocus.x, egressFocus.y, egressFocus.z);
            lastDecision = returningFromEgress ? "egress:reacquire-last-sight" : "egress:make-firing-space";
            return;
        }
        if (returningFromEgress || readyToReturn
                || dragon.distanceTo(target) > AirCombatBehaviour.FIRING_RANGE + 12) {
            if (!rangedReady(dragon, target) && canWaitForRanged(context, target)) {
                enterEgress(context, target, "waiting-ranged-recovery");
                return;
            }
            phase = AirPhase.CHASE;
            phaseTicks = 0;
            clearRouteState();
            attackSide = -attackSide;
            if (!dragon.getCombatFlightState().targetNeedsFlight() && rangedReady(dragon, target)
                    && dragon.level().getGameTime() >= nextApproach && dragon.distanceTo(target) <= AirCombatBehaviour.FIRING_RANGE + 12) {
                enterApproach(context, target);
            } else {
                tickChase(context, target, true);
            }
        } else {
            lastDecision = "egress:make-firing-space";
        }
    }

    private void deferApproach(Ignivorus dragon) {
        nextApproach = dragon.level().getGameTime() + 120;
        dragon.getCombatFlightState().deferRangedFlightFor(120);
    }

    private int surfaceBreathTicks;

    @Override
    protected boolean trySurfaceRangedAttack(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        DragonAbility<?> active = dragon.getActiveAbility();
        if (active instanceof IgnivorusInfernalBreathAbility breath) {
            if (++surfaceBreathTicks >= 170 || dragon.getAIMovement().hasFailed()) {
                breath.finishAiPass("surface-pass-complete");
            }
            return true;
        }
        surfaceBreathTicks = 0;
        if (active instanceof IgnivorusPyroclastAbility fireball) {
            fireball.updateAiAim();
            return true;
        }
        return rangedReady(dragon, target)
                && tryRangedOpening(context, target, dragon.getAiFireBreathShot(target, AirCombatBehaviour.FIRING_RANGE));
    }

    @Override
    protected boolean trySurfaceBite(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        return context.dragon().combatManager.tryUseAiAbility(ModAbilities.IGNIVORUS_FLAMING_BITE,
                false, 30, 30, 0, 24);
    }

    private boolean rangedReady(Ignivorus dragon, LivingEntity target) {
        return !DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                && (dragon.isAiAirBreathReady()
                || canUseAirFireball(dragon, target));
    }

    private boolean canWaitForRanged(DragonBrainContext<Ignivorus> context, LivingEntity target) {
        Ignivorus dragon = context.dragon();
        long now = dragon.level().getGameTime();
        if (now < nextApproach || !dragon.shouldFavorRangedCombat(target)
                || !dragon.isAiAirRangedRecoverySoon(AirCombatBehaviour.RANGED_RECOVERY_WINDOW)) return false;
        if (rangedRecoveryUntil == 0) rangedRecoveryUntil = now + AirCombatBehaviour.RANGED_RECOVERY_WINDOW;
        return now < rangedRecoveryUntil;
    }

    private boolean canUseAirFireball(Ignivorus dragon, LivingEntity target) {
        return !dragon.isTakeoff() && !dragon.isLanding() && dragon.isAiAirFireballReady();
    }

    private boolean tryUseAirRangedAbility(Ignivorus dragon, DragonAbilityType<?, ?> ability,
                                          int cooldownTicks, int majorCooldownTicks, int repeatTicks) {
        if (!dragon.isAerial() || dragon.isTakeoff() || dragon.isLanding()
                || !dragon.getAiCombatPacing().canUseMajorFollowup(ability)) return false;
        return dragon.combatManager.tryUseAiMajorFollowup(ability, 12, cooldownTicks, majorCooldownTicks, repeatTicks);
    }

    private boolean canUse(Ignivorus dragon, DragonAbilityType<?, ?> ability, boolean major) {
        return !dragon.isTakeoff() && !dragon.isLanding()
                && dragon.combatManager.canStartAiAbility(ability, major);
    }

    private void issueRoute(DragonBrainContext<Ignivorus> context, @Nullable Vec3 destination,
                            double speed, DragonFlightRequest.Arrival arrival) {
        if (destination == null) {
            routeTarget = null;
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
            return;
        }
        if (routeTarget == null || routeTarget.distanceToSqr(destination) > 0.25D) {
            routeIssuedAt = context.dragon().level().getGameTime();
        }
        routeTarget = destination;
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.flight(DragonFlightRequest.maneuver(destination, speed, 3, arrival)));
    }

    private boolean routeFailed(Ignivorus dragon) {
        return routeTarget == null || dragon.level().getGameTime() - routeIssuedAt > 3
                && dragon.getAIMovement().hasFailed();
    }

    private boolean reachedRoute(Ignivorus dragon) {
        return routeTarget != null && dragon.position().distanceToSqr(routeTarget) <= AirCombatBehaviour.APPROACH_REACH_DISTANCE_SQR;
    }

    private Vec3 targetCenter(LivingEntity target) {
        return DragonTargetingHelper.movementAnchor(target).getBoundingBox().getCenter();
    }

    private double bodyGap(Ignivorus dragon, LivingEntity target) {
        return Math.max(0, dragon.distanceTo(target) - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D);
    }

    private Vec3 predictedFeet(Ignivorus dragon, LivingEntity target, double ticks) {
        Vec3 prediction = dragon.getCombatLearning().predictCenter(target, ticks, 12);
        if (prediction != null) {
            if (!dragon.getCombatFlightState().targetNeedsFlight()) {
                prediction = new Vec3(prediction.x, targetCenter(target).y, prediction.z);
            }
            return prediction.add(0, -dragon.getBbHeight() * 0.5D, 0);
        }
        Vec3 velocity = dragon.getCombatFlightState().targetVelocity();
        if (!dragon.getCombatFlightState().targetNeedsFlight()) velocity = velocity.multiply(1, 0, 1);
        Vec3 lead = velocity.scale(ticks);
        if (lead.lengthSqr() > 144) lead = lead.normalize().scale(12);
        return targetCenter(target).add(lead).add(0, -dragon.getBbHeight() * 0.5D, 0);
    }

    private @Nullable Vec3 attackPosition(Ignivorus dragon, LivingEntity target, Vec3 destination, double height) {
        var space = dragon.getAIMovement().flightSpace();
        double ceiling = dragon.level().getMaxBuildHeight() - dragon.getBbHeight() - 2;
        var local = space.observe(dragon.position());
        if (local != null && local.clear() && local.ceilingKnown()) {
            ceiling = Math.min(ceiling, local.ceiling() - dragon.getBbHeight() - 2);
        }
        // Observe from our current flight space, so a cave roof cannot become the new floor.
        var ahead = space.observe(new Vec3(destination.x, dragon.getY(), destination.z));
        if (ahead != null && ahead.clear() && ahead.ceilingKnown()) {
            ceiling = Math.min(ceiling, ahead.ceiling() - dragon.getBbHeight() - 2);
        }
        double wantedY = dragon.getCombatFlightState().targetNeedsFlight() ? destination.y
                : DragonTargetingHelper.movementAnchor(target).getY() + height;
        wantedY = Mth.clamp(wantedY, dragon.level().getMinBuildHeight() + 4, Math.max(
                dragon.level().getMinBuildHeight() + 4, ceiling));
        Vec3 fitted = space.fitDestination(new Vec3(destination.x, wantedY, destination.z));
        return fitted != null && fitted.y <= ceiling ? fitted : null;
    }

    private Vec3 horizontal(Vec3 direction, Ignivorus dragon) {
        Vec3 result = direction.multiply(1, 0, 1);
        if (result.lengthSqr() < 1.0E-6D) result = dragon.getLookAngle().multiply(1, 0, 1);
        return result.lengthSqr() < 1.0E-6D ? new Vec3(0, 0, 1) : result.normalize();
    }

    private void clearRouteState() {
        routeTarget = null;
        approachAnchor = null;
        runDirection = null;
        takeoffTarget = null;
        egressFocus = null;
        returningFromEgress = false;
        approachInbound = false;
    }

    @Override
    protected void stopAirCombat(DragonBrainContext<Ignivorus> context) {
        context.dragon().getCombatAim().clear();
        phase = AirPhase.CHASE;
        phaseTicks = 0;
        clearRouteState();
        lastDecision = "stopped";
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>(super.getDragonBrainDebugDetails());
        details.put("air_phase", phase.name().toLowerCase());
        details.put("air_decision", lastDecision);
        details.put("air_phase_ticks", Integer.toString(phaseTicks));
        details.put("air_route_y", routeTarget == null ? "none" : Integer.toString(Mth.floor(routeTarget.y)));
        return details;
    }

    private enum AirPhase { CHASE, APPROACH, BREATH_PASS, FIREBALL_PASS, BITE_PASS, EGRESS }
}
