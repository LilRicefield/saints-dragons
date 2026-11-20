package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.volitans;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

public class VolitansGroundCombatBehaviour extends DragonBehaviour<Volitans> {
    public static final double BITE_RANGE = VolitansStatProfile.GroundCombatBehaviour.BITE_RANGE;
    public static final double CHASE_STOP_RANGE = VolitansStatProfile.GroundCombatBehaviour.CHASE_STOP_RANGE;
    private static final double CLAW_RANGE = VolitansStatProfile.GroundCombatBehaviour.CLAW_RANGE;
    public static final double GORE_RANGE = VolitansStatProfile.GroundCombatBehaviour.GORE_RANGE;
    private static final double POISON_BALL_MIN_RANGE = VolitansStatProfile.GroundCombatBehaviour.POISON_BALL_MIN_RANGE;
    private static final double POISON_BALL_MAX_RANGE = VolitansStatProfile.GroundCombatBehaviour.POISON_BALL_MAX_RANGE;
    private static final double ROAR_OPEN_RANGE = VolitansStatProfile.GroundCombatBehaviour.ROAR_OPEN_RANGE;
    private static final double BURROW_MIN_RANGE = VolitansStatProfile.GroundCombatBehaviour.BURROW_MIN_RANGE;
    private static final double BURROW_MAX_RANGE = VolitansStatProfile.GroundCombatBehaviour.BURROW_MAX_RANGE;
    private static final int MELEE_CADENCE_TICKS = VolitansStatProfile.GroundCombatBehaviour.MELEE_CADENCE_TICKS;
    private static final int INITIAL_CHASE_COMMIT_TICKS = VolitansStatProfile.GroundCombatBehaviour.INITIAL_CHASE_COMMIT_TICKS;
    private static final int RETREAT_CHASE_COMMIT_TICKS = VolitansStatProfile.GroundCombatBehaviour.RETREAT_CHASE_COMMIT_TICKS;
    private static final int POST_ABILITY_CHASE_COMMIT_TICKS = VolitansStatProfile.GroundCombatBehaviour.POST_ABILITY_CHASE_COMMIT_TICKS;
    private static final int FAILED_PRESSURE_CHASE_COMMIT_TICKS = VolitansStatProfile.GroundCombatBehaviour.FAILED_PRESSURE_CHASE_COMMIT_TICKS;
    private static final int PRESSURE_STABLE_TICKS = VolitansStatProfile.GroundCombatBehaviour.PRESSURE_STABLE_TICKS;
    private static final int PRESSURE_DECISION_INTERVAL_TICKS = VolitansStatProfile.GroundCombatBehaviour.PRESSURE_DECISION_INTERVAL_TICKS;
    private static final int ROAR_OPENER_WINDOW_TICKS = VolitansStatProfile.GroundCombatBehaviour.ROAR_OPENER_WINDOW_TICKS;
    private static final int BURROW_ROUTE_STALL_TICKS = VolitansStatProfile.GroundCombatBehaviour.BURROW_ROUTE_STALL_TICKS;
    private static final double TARGET_STABLE_SPEED = VolitansStatProfile.GroundCombatBehaviour.TARGET_STABLE_SPEED;
    private static final double STABLE_GAP_DELTA = VolitansStatProfile.GroundCombatBehaviour.STABLE_GAP_DELTA;
    private static final double RETREATING_SPEED = VolitansStatProfile.GroundCombatBehaviour.RETREATING_SPEED;

    private static final int BURROW_LOST_SIGHT_TICKS = VolitansStatProfile.GroundCombatBehaviour.BURROW_LOST_SIGHT_TICKS;

    private Volitans dragon;
    private DragonBrainContext<Volitans> currentContext;
    private int burrowCooldown = 0;
    private long nextBurrowDecision;
    private int retreatTicks;
    private Vec3 lastVisibleGroundTarget;
    private Vec3 burrowProgressOrigin;
    private long burrowProgressTick;
    private String burrowDecision = "idle";
    private String burrowExitReason = "none";
    private long burrowLostSightAt = -1L;
    private int poisonBallHoldTicks = 0;
    private boolean usedRoarOpener = false;
    private int roarOpenerWindowTicks;
    private int chaseCommitTicks;
    private int pressureDecisionCooldown;
    private int stableRangeTicks;
    private boolean wasAbilityHoldingLastTick = false;
    private boolean wasBurrowAbilityHoldingLastTick = false;
    private double previousGap = Double.NaN;
    private double lastGap = -1.0D;
    private double lastGapDelta;
    private double lastTargetAwaySpeed;
    private boolean lastLineOfSight;
    private CombatCommitment commitment = CombatCommitment.CHASE;
    private String lastDecision = "idle";

    public VolitansGroundCombatBehaviour() {
        super(Map.of(DragonMemories.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT));
    }

    @Override
    public boolean continuesCommittedActionWithoutSight() {
        return getStatus() == Status.RUNNING && dragon != null && dragon.isAbilityActive(ModAbilities.VOLITANS_EARTHBREACH);
    }

    @Override
    protected boolean canStart(DragonBrainContext<Volitans> context) {
        this.dragon = context.dragon();
        if (dragon.isAiSpecialCombatActive() || dragon.isAiSpecialCombatReserved()) {
            return false;
        }
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (!canFightTarget(target)) {
            return false;
        }
        return !dragon.isFlying() && !dragon.isTakeoff() && !dragon.isLanding() && !dragon.isHovering();
    }

    @Override
    protected boolean canContinue(DragonBrainContext<Volitans> context) {
        this.dragon = context.dragon();
        if (dragon.isAiSpecialCombatActive() || dragon.isAiSpecialCombatReserved()) {
            return false;
        }
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (dragon.isAerial() || dragon.isInWaterOrBubble() || !dragon.isTargetValid(target)) {
            return false;
        }
        if (dragon.isGroundCombatAbilityActive() || dragon.isGroundMobilityActive()) {
            return true;
        }
        if (!canFightTarget(target)) {
            return false;
        }
        if (dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering()) {
            return false;
        }
        return !dragon.getCombatFlightState().wantsFlight();
    }

    @Override
    protected void start(DragonBrainContext<Volitans> context) {
        this.dragon = context.dragon();
        dragon.setAggressive(true);
        usedRoarOpener = false;
        roarOpenerWindowTicks = ROAR_OPENER_WINDOW_TICKS;
        chaseCommitTicks = INITIAL_CHASE_COMMIT_TICKS;
        pressureDecisionCooldown = 0;
        stableRangeTicks = 0;
        wasAbilityHoldingLastTick = false;
        wasBurrowAbilityHoldingLastTick = false;
        previousGap = Double.NaN;
        retreatTicks = 0;
        lastVisibleGroundTarget = null;
        lastGap = -1.0D;
        lastGapDelta = 0.0D;
        lastTargetAwaySpeed = 0.0D;
        lastLineOfSight = false;
        commitment = CombatCommitment.CHASE;
        lastDecision = "chase:engaged";
    }

    @Override
    protected void stop(DragonBrainContext<Volitans> context) {
        dragon.setAggressive(false);
        poisonBallHoldTicks = 0;
        chaseCommitTicks = 0;
        pressureDecisionCooldown = 0;
        stableRangeTicks = 0;
        roarOpenerWindowTicks = 0;
        wasAbilityHoldingLastTick = false;
        wasBurrowAbilityHoldingLastTick = false;
        previousGap = Double.NaN;
        commitment = CombatCommitment.CHASE;
        lastDecision = "stopped";
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            dragon.requestPoisonBallRelease();
        }
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_EARTHBREACH)) {
            requestBurrowExit(false, "combat-stopped");
        }
        currentContext = null;
    }

    @Override
    protected void tick(DragonBrainContext<Volitans> context) {
        this.currentContext = context;
        if (burrowCooldown > 0) {
            burrowCooldown--;
        }
        if (pressureDecisionCooldown > 0) {
            pressureDecisionCooldown--;
        }
        if (roarOpenerWindowTicks > 0) {
            roarOpenerWindowTicks--;
        } else {
            usedRoarOpener = true;
        }

        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (!dragon.isTargetValid(target)) {
            releaseHeldAbilityWithoutTarget();
            lastDecision = "invalid-target";
            return;
        }

        boolean hasLineOfSight = context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)
                && dragon.getSensing().hasLineOfSight(target);
        if (continuesCommittedActionWithoutSight() && !hasLineOfSight) {
            handleActiveAbility(target, Double.POSITIVE_INFINITY, false);
            wasAbilityHoldingLastTick = true;
            lastLineOfSight = false;
            lastGap = -1.0D;
            lastGapDelta = 0.0D;
            previousGap = Double.NaN;
            stableRangeTicks = 0;
            lastTargetAwaySpeed = 0.0D;
            commitment = dragon.isBurrowing() ? CombatCommitment.BURROW : CombatCommitment.ABILITY;
            lastDecision = dragon.isBurrowing() ? "burrow:last-known-position" : "burrow:finishing";
            return;
        }
        double gap = getGapToTarget(target);
        TargetMotion targetMotion = updateTargetMotion(target, gap, hasLineOfSight);
        if (hasLineOfSight) {
            dragon.getLookControl().setLookAt(target, 30.0F, 30.0F);
            lastVisibleGroundTarget = DragonTargetingHelper.movementAnchor(target).position();
            retreatTicks = targetMotion.awaySpeed() >= RETREATING_SPEED ? Math.min(60, retreatTicks + 1) : Math.max(0, retreatTicks - 2);
        }

        if (handleActiveAbility(target, gap, hasLineOfSight)) {
            wasAbilityHoldingLastTick = true;
            commitment = dragon.isBurrowing()
                    ? CombatCommitment.BURROW
                    : dragon.isGroundMobilityActive() ? CombatCommitment.MOBILITY : CombatCommitment.ABILITY;
            lastDecision = dragon.isBurrowing() ? "burrow:pursuing"
                    : dragon.isGroundMobilityActive() ? "mobility:committed" : "ability:committed";
            return;
        }
        if (wasAbilityHoldingLastTick) {
            wasAbilityHoldingLastTick = false;
            chaseCommitTicks = Math.max(chaseCommitTicks, POST_ABILITY_CHASE_COMMIT_TICKS);
            if (wasBurrowAbilityHoldingLastTick) {
                dragon.getAiCombatPacing().setGlobalActionLock(10);
                wasBurrowAbilityHoldingLastTick = false;
            }
        }

        if (gap <= GORE_RANGE) {
            chaseCommitTicks = 0;
            commitment = CombatCommitment.MELEE;
            if (dragon.getAiCombatPacing().getCadenceCooldownTicks() <= 0
                    && !dragon.isGroundCombatAbilityActive()
                    && tryMelee(target, gap, targetMotion.awaySpeed())) {
                lastDecision = "melee:started";
            } else {
                lastDecision = "melee:holding-range";
            }
            return;
        }

        if (tryBurrowApproach(context, gap)) {
            commitment = CombatCommitment.BURROW;
            lastDecision = "burrow:" + burrowDecision;
            return;
        }

        if (tryGroundDash(target, gap, hasLineOfSight, targetMotion.openingDistance())) {
            claimMovementForAbility();
            commitment = CombatCommitment.MOBILITY;
            lastDecision = "dash:closing-distance";
            return;
        }

        if (hasLineOfSight && dragon.getBreathCombat().tryStart(target)) {
            claimMovementForAbility();
            commitment = CombatCommitment.PRESSURE;
            lastDecision = "pressure:breath";
            return;
        }

        if (!hasLineOfSight) {
            commitToChase(RETREAT_CHASE_COMMIT_TICKS, "chase:no-line-of-sight");
            return;
        }

        if (targetMotion.openingDistance()) {
            commitToChase(RETREAT_CHASE_COMMIT_TICKS, "chase:target-retreating");
        }
        if (chaseCommitTicks > 0) {
            chaseCommitTicks--;
            commitment = CombatCommitment.CHASE;
            if (!targetMotion.openingDistance()) {
                lastDecision = "chase:committed";
            }
            return;
        }

        if (pressureDecisionCooldown > 0 || stableRangeTicks < PRESSURE_STABLE_TICKS) {
            commitment = CombatCommitment.CHASE;
            lastDecision = pressureDecisionCooldown > 0
                    ? "chase:decision-cooldown"
                    : "chase:stabilizing-target";
            return;
        }

        pressureDecisionCooldown = PRESSURE_DECISION_INTERVAL_TICKS;
        if (tryRoarOpener(gap)) {
            commitment = CombatCommitment.PRESSURE;
            lastDecision = "pressure:roar-opener";
            return;
        }
        if (tryPoisonBall(gap)) {
            commitment = CombatCommitment.PRESSURE;
            lastDecision = "pressure:poison-ball";
            return;
        }

        commitToChase(FAILED_PRESSURE_CHASE_COMMIT_TICKS, "chase:no-pressure-opening");
    }

    private boolean canFightTarget(LivingEntity target) {
        if (!dragon.isTargetValid(target)) {
            return false;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (dragon.isVehicle() || dragon.isOrderedToSit() || dragon.isBaby()) {
            return false;
        }
        if (dragon.distanceToSqr(target) > getMaxAggroDistanceSqr()) {
            return false;
        }
        if (dragon.isInWaterOrBubble() || dragon.isUnderWater()) {
            return false;
        }
        return !dragon.getCombatFlightState().wantsFlight();
    }

    private boolean handleActiveAbility(LivingEntity target, double gap, boolean hasLineOfSight) {
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            holdForCommittedAbility();
            if (--poisonBallHoldTicks <= 0 || !hasLineOfSight || gap < 5.0D || gap > 28.0D) {
                dragon.requestPoisonBallRelease();
            }
            return true;
        }
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)) {
            holdForCommittedAbility();
            return true;
        }
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_EARTHBREACH)) {
            wasBurrowAbilityHoldingLastTick = true;
            if (!dragon.isTargetValid(target) || dragon.distanceToSqr(target) > getMaxAggroDistanceSqr()) {
                requestBurrowExit(false, "invalid-or-distant-target");
                return true;
            }
            if (dragon.isBurrowing()) {
                Vec3 destination = lastVisibleGroundTarget;
                if (hasLineOfSight) {
                    dragon.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    destination = DragonTargetingHelper.movementAnchor(target).position();
                    lastVisibleGroundTarget = destination;
                }
                if (destination == null) {
                    requestBurrowExit(false, "no-known-destination");
                    return true;
                }
                dragon.getAIMovement().requestGroundMovement(DragonGroundRequest.complete(
                        destination, true, DragonGroundRequest.Arrival.near(dragon)));
                long now = dragon.level().getGameTime();
                if (burrowProgressOrigin == null || dragon.position().distanceToSqr(burrowProgressOrigin) > 2.25D) {
                    burrowProgressOrigin = dragon.position();
                    burrowProgressTick = now;
                }
                if (hasLineOfSight) burrowLostSightAt = -1L;
                else if (burrowLostSightAt < 0L) burrowLostSightAt = now;
                boolean targetReachable = hasLineOfSight && !DragonTargetingHelper.movementAnchor(target).isInWaterOrBubble()
                        && Math.abs(destination.y - dragon.getY()) < 6;
                if (targetReachable && gap <= 4.75D) requestBurrowExit(true, "target-in-burst-range");
                else if (now - burrowProgressTick >= 50) requestBurrowExit(false, "movement-stalled");
                else if (!hasLineOfSight && DragonGroundRequest.Arrival.near(dragon).reached(dragon.position(), destination)) {
                    requestBurrowExit(false, "last-known-position-reached");
                } else if (!hasLineOfSight && now - burrowLostSightAt >= BURROW_LOST_SIGHT_TICKS) {
                    requestBurrowExit(false, "lost-sight-timeout");
                } else if (hasLineOfSight && !targetReachable) {
                    requestBurrowExit(false, "target-elevation-or-medium");
                }
            } else {
                burrowProgressOrigin = null;
                holdForCommittedAbility();
            }
            return true;
        }
        if (dragon.isGroundCombatAbilityActive()) {
            holdForCommittedAbility();
            return true;
        }
        if (dragon.isGroundMobilityActive()) {
            claimMovementForAbility();
            return true;
        }
        return false;
    }

    private boolean tryGroundDash(LivingEntity target, double gap, boolean hasLineOfSight, boolean targetRetreating) {
        if (!hasLineOfSight || !dragon.onGround()
                || gap < VolitansStatProfile.GroundCombatBehaviour.DASH_MIN_RANGE
                || gap > VolitansStatProfile.GroundCombatBehaviour.DASH_MAX_RANGE
                || dragon.getAiCombatPacing().getCadenceCooldownTicks() > 0
                || dragon.isGroundCombatAbilityActive() || dragon.isGroundMobilityActive()
                || dragon.areRiderControlsLocked()
                || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                || DragonTargetingHelper.isMovementAnchorInWater(target)
                || Math.abs(DragonTargetingHelper.movementAnchor(target).getY() - dragon.getY())
                        > VolitansStatProfile.GroundCombatBehaviour.DASH_MAX_HEIGHT_DIFFERENCE) {
            return false;
        }
        float chance = targetRetreating ? VolitansStatProfile.GroundCombatBehaviour.RETREATING_DASH_CHANCE
                : VolitansStatProfile.GroundCombatBehaviour.DASH_CHANCE;
        return dragon.getRandom().nextFloat() < chance && dragon.tryAiGroundForwardDash(target);
    }

    private boolean tryRoarOpener(double gap) {
        if (usedRoarOpener
                || roarOpenerWindowTicks <= 0
                || dragon.isGroundCombatAbilityActive()
                || gap < 5.0D
                || gap > ROAR_OPEN_RANGE
                || !canUseAiAbility(ModAbilities.VOLITANS_ROAR, true)) {
            return false;
        }
        if (startAiAbility(ModAbilities.VOLITANS_ROAR, true, 24, 200, 120, 48)) {
            usedRoarOpener = true;
            return true;
        }
        return false;
    }

    private boolean tryPoisonBall(double gap) {
        if (!canUseAiAbility(ModAbilities.VOLITANS_VENOM_GLOBULES, true)
                || dragon.isGroundCombatAbilityActive()) {
            return false;
        }
        if (gap < POISON_BALL_MIN_RANGE || gap > POISON_BALL_MAX_RANGE) {
            return false;
        }
        if (!startAiAbility(ModAbilities.VOLITANS_VENOM_GLOBULES, true, 16, 110, 90, 36)) {
            return false;
        }
        poisonBallHoldTicks = 18 + dragon.getRandom().nextInt(8);
        return true;
    }

    private boolean tryBurrowApproach(DragonBrainContext<Volitans> context, double gap) {
        if (dragon.getAiCombatPacing().getCadenceCooldownTicks() > 0
                || burrowCooldown > 0
                || dragon.isGroundCombatAbilityActive()
                || dragon.isGroundMobilityActive()) {
            return false;
        }
        if (gap < BURROW_MIN_RANGE || gap > BURROW_MAX_RANGE) {
            return false;
        }

        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null || !dragon.onGround() || !lastLineOfSight
                || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                || DragonTargetingHelper.isMovementAnchorInWater(target)
                || !DragonTargetingHelper.movementAnchor(target).onGround()
                || Math.abs(target.getY() - dragon.getY()) > 6
                || !canUseAiAbility(ModAbilities.VOLITANS_EARTHBREACH, true)) return false;
        if (context.gameTime() < nextBurrowDecision) return false;
        nextBurrowDecision = context.gameTime() + 20;
        long unreachableSince = context.memories()
                .get(DragonMemories.CANT_REACH_WALK_TARGET_SINCE)
                .orElse(Long.MAX_VALUE);
        boolean routeStalled = unreachableSince != Long.MAX_VALUE
                && context.gameTime() - unreachableSince >= BURROW_ROUTE_STALL_TICKS;
        boolean underPressure = dragon.hurtTime > 0 || (dragon.getLastHurtByMob() != null
                && dragon.tickCount - dragon.getLastHurtByMobTimestamp() < 40);
        boolean retreating = retreatTicks >= 20;
        boolean distant = gap >= 16;
        double chance = routeStalled ? 1.0D : underPressure || retreating ? 0.7D : distant ? 0.3D : 0;
        if (dragon.getRandom().nextDouble() >= chance) return false;
        burrowDecision = routeStalled ? "route-stalled" : underPressure ? "under-pressure" : retreating ? "intercept-retreat" : "close-distance";
        if (!startAiAbility(ModAbilities.VOLITANS_EARTHBREACH, true, 14, 0, 80, 28)) {
            return false;
        }
        burrowCooldown = 160 + dragon.getRandom().nextInt(61);
        burrowProgressOrigin = null;
        burrowLostSightAt = -1L;
        burrowExitReason = "none";
        return true;
    }

    private boolean tryMelee(LivingEntity target, double gap, double targetAwaySpeed) {
        if (dragon.getAiCombatPacing().getCadenceCooldownTicks() > 0
                || dragon.isGroundCombatAbilityActive()) {
            return false;
        }

        if (gap <= BITE_RANGE) {
            if (DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)) {
                return tryMeleeAbility(ModAbilities.VOLITANS_BITE);
            }
            if (targetAwaySpeed >= RETREATING_SPEED
                    && tryMeleeAbility(ModAbilities.VOLITANS_HORN_GORE)) {
                return true;
            }

            float roll = dragon.getRandom().nextFloat();
            if (roll < 0.5F) {
                return tryMeleeAbility(ModAbilities.VOLITANS_CLAW)
                        || tryMeleeAbility(ModAbilities.VOLITANS_BITE)
                        || tryMeleeAbility(ModAbilities.VOLITANS_HORN_GORE);
            }
            return tryMeleeAbility(ModAbilities.VOLITANS_BITE)
                    || tryMeleeAbility(ModAbilities.VOLITANS_CLAW)
                    || tryMeleeAbility(ModAbilities.VOLITANS_HORN_GORE);
        }

        if (gap <= CLAW_RANGE) {
            return tryMeleeAbility(ModAbilities.VOLITANS_CLAW)
                    || tryMeleeAbility(ModAbilities.VOLITANS_HORN_GORE);
        }

        return gap <= GORE_RANGE && tryMeleeAbility(ModAbilities.VOLITANS_HORN_GORE);
    }

    private boolean tryMeleeAbility(
            DragonAbilityType<?, ?> abilityType) {
        return canUseAiAbility(abilityType, false)
                && startAiAbility(
                abilityType,
                false,
                MELEE_CADENCE_TICKS,
                MELEE_CADENCE_TICKS,
                0,
                24
        );
    }

    private boolean canUseAiAbility(DragonAbilityType<?, ?> abilityType, boolean majorAbility) {
        return dragon.combatManager.canStartAiAbility(abilityType, majorAbility);
    }

    private boolean startAiAbility(DragonAbilityType<?, ?> abilityType,
                                   boolean majorAbility,
                                   int cadenceTicks,
                                   int abilityCooldownTicks,
                                   int majorCooldownTicks,
                                   int repeatLockoutTicks) {
        boolean started = dragon.combatManager.tryUseAiAbility(
                abilityType,
                majorAbility,
                cadenceTicks,
                abilityCooldownTicks,
                majorCooldownTicks,
                repeatLockoutTicks
        );
        if (started) {
            claimMovementForAbility();
        }
        return started;
    }

    private double getGapToTarget(LivingEntity target) {
        double centerDistance = dragon.distanceTo(target);
        double combinedRadii = (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
        return Math.max(0.0D, centerDistance - combinedRadii);
    }

    private double getMaxAggroDistanceSqr() {
        double followRange = dragon.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (followRange <= 0.0D) {
            followRange = 32.0D;
        }
        return followRange * followRange;
    }

    public boolean isGroundMovementLocked() {
        return dragon != null && (dragon.isGroundCombatAbilityActive() || dragon.isGroundMobilityActive());
    }

    private TargetMotion updateTargetMotion(LivingEntity target, double gap, boolean hasLineOfSight) {
        double gapDelta = Double.isFinite(previousGap) ? gap - previousGap : 0.0D;
        previousGap = gap;

        Entity movementAnchor = DragonTargetingHelper.movementAnchor(target);
        Vec3 toTarget = movementAnchor.position().subtract(dragon.position());
        Vec3 horizontalDirection = new Vec3(toTarget.x, 0.0D, toTarget.z);
        Vec3 targetVelocity = movementAnchor.getDeltaMovement();
        Vec3 horizontalVelocity = new Vec3(targetVelocity.x, 0.0D, targetVelocity.z);
        double horizontalSpeed = horizontalVelocity.length();
        double awaySpeed = horizontalDirection.lengthSqr() > 1.0E-6D
                ? horizontalVelocity.dot(horizontalDirection.normalize())
                : 0.0D;
        boolean openingDistance = gapDelta > STABLE_GAP_DELTA || awaySpeed >= RETREATING_SPEED;
        boolean stable = hasLineOfSight
                && gapDelta <= STABLE_GAP_DELTA
                && horizontalSpeed <= TARGET_STABLE_SPEED;

        stableRangeTicks = stable
                ? Math.min(PRESSURE_STABLE_TICKS * 2, stableRangeTicks + 1)
                : 0;
        lastGap = gap;
        lastGapDelta = gapDelta;
        lastTargetAwaySpeed = awaySpeed;
        lastLineOfSight = hasLineOfSight;
        return new TargetMotion(gapDelta, awaySpeed, horizontalSpeed, openingDistance);
    }

    private void commitToChase(int ticks, String reason) {
        chaseCommitTicks = Math.max(chaseCommitTicks, ticks);
        commitment = CombatCommitment.CHASE;
        lastDecision = reason;
    }

    private void holdForCommittedAbility() {
        claimMovementForAbility();
    }

    private void releaseHeldAbilityWithoutTarget() {
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_VENOM_GLOBULES)) {
            dragon.requestPoisonBallRelease();
        }
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_TORRENT_MIASMA)) {
            dragon.forceEndActiveAbility();
        }
        if (dragon.isAbilityActive(ModAbilities.VOLITANS_EARTHBREACH)) {
            requestBurrowExit(false, "invalid-target");
        }
    }

    private void requestBurrowExit(boolean withBurst, String reason) {
        burrowExitReason = reason;
        dragon.combatManager.recordAiDecision("burrow-exit", reason);
        dragon.requestBurrowExit(withBurst);
    }

    private void claimMovementForAbility() {
        if (currentContext != null) {
            currentContext.memories().erase(DragonMemories.MOVEMENT_INTENT);
            currentContext.memories().erase(DragonMemories.WALK_TARGET);
            currentContext.memories().erase(DragonMemories.PATH);
        }
        dragon.getAIMovement().stop();
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("commitment", commitment.name().toLowerCase());
        details.put("decision", lastDecision);
        details.put("gap", String.format("%.2f", lastGap));
        details.put("gap_delta", String.format("%.3f", lastGapDelta));
        details.put("target_away_speed", String.format("%.3f", lastTargetAwaySpeed));
        details.put("stable_ticks", Integer.toString(stableRangeTicks));
        details.put("chase_commit_ticks", Integer.toString(chaseCommitTicks));
        details.put("pressure_cooldown", Integer.toString(pressureDecisionCooldown));
        details.put("line_of_sight", Boolean.toString(lastLineOfSight));
        details.put("burrow_reason", burrowDecision);
        details.put("burrow_exit", burrowExitReason);
        details.put("burrow_cooldown", Integer.toString(burrowCooldown));
        details.put("retreat_ticks", Integer.toString(retreatTicks));
        if (dragon != null) details.put("breath", dragon.getBreathCombat().debugSummary());
        return Map.copyOf(details);
    }

    private enum CombatCommitment {
        CHASE,
        MOBILITY,
        MELEE,
        PRESSURE,
        BURROW,
        ABILITY
    }

    private record TargetMotion(double gapDelta,
                                double awaySpeed,
                                double horizontalSpeed,
                                boolean openingDistance) {
    }
}
