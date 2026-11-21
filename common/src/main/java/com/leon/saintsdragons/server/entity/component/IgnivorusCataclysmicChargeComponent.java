package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.CataclysmicChargeAbility;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class IgnivorusCataclysmicChargeComponent {
    private final Ignivorus dragon;
    private Phase phase = Phase.NONE;
    private LivingEntity target;
    private Vec3 destination = Vec3.ZERO;
    private long movementCommand = -1;
    private int phaseTicks;
    private int primaryHitTick = -1;
    private long learningTrial;
    private String decision = "idle";

    public IgnivorusCataclysmicChargeComponent(Ignivorus dragon) {
        this.dragon = dragon;
    }

    public boolean isActive() {
        return phase != Phase.NONE;
    }

    public boolean isCharging() {
        return phase == Phase.CHARGE;
    }

    public boolean isFollowingChargePath() {
        var movement = dragon.getAIMovement();
        return isCharging() && movement.isMovementCommandCurrent(movementCommand) && movement.isFollowingGroundPath();
    }

    public boolean canStart(LivingEntity opponent) {
        if (dragon.level().isClientSide || isActive() || dragon.isVehicle() || dragon.isPassenger()
                || dragon.isBaby() || dragon.isPhase2Active() || dragon.isAerial() || !dragon.isGroundedForAction()
                || dragon.isInWaterOrBubble() || dragon.isInLava() || dragon.isIncapacitated()
                || dragon.isOrderedToSit() || dragon.isSleepLocked() || dragon.isAiSpecialCombatActive()
                || dragon.areRiderControlsLocked() || dragon.isBulldozing() || dragon.isLeaping()
                || dragon.isLeapImpactRecovering() || dragon.isWaitingForWildPhase2Entry()
                || dragon.getActiveAbility() != null || dragon.getBulldozeCooldownTicks() > 0
                || dragon.getAiCombatPacing().getCadenceCooldownTicks() > 0
                || !dragon.isTargetValid(opponent) || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, opponent)
                || DragonTargetingHelper.isMovementAnchorInWater(opponent)
                || !dragon.getSensing().hasLineOfSight(opponent)) return false;
        Entity anchor = DragonTargetingHelper.movementAnchor(opponent);
        double gap = dragon.distanceTo(anchor) - (dragon.getBbWidth() + anchor.getBbWidth()) * 0.5D;
        return anchor.onGround() && Math.abs(anchor.getY() - dragon.getY()) <= CataclysmicChargeAbility.AI_MAX_HEIGHT_DIFFERENCE
                && gap >= CataclysmicChargeAbility.AI_MIN_GAP && gap <= CataclysmicChargeAbility.AI_MAX_GAP;
    }

    public boolean start(LivingEntity opponent) {
        if (!canStart(opponent) || !dragon.beginCataclysmicCharge()) return false;
        target = opponent;
        phase = Phase.ENTER;
        phaseTicks = 0;
        primaryHitTick = -1;
        face(DragonTargetingHelper.movementAnchor(opponent).position().subtract(dragon.position()));
        decision = "enter";
        learningTrial = dragon.getCombatLearning().beginAttack(DragonCombatLearning.Attack.MELEE, opponent,
                CataclysmicChargeAbility.ENTER_TICKS + CataclysmicChargeAbility.AI_STANCE_TICKS);
        dragon.getAiCombatPacing().setGlobalActionLock(CataclysmicChargeAbility.ENTER_TICKS + CataclysmicChargeAbility.AI_STANCE_TICKS);
        return true;
    }

    public void tick() {
        if (!isActive() || dragon.level().isClientSide) return;
        if (!dragon.isAlive() || dragon.isDying() || dragon.isIncapacitated() || dragon.isVehicle()
                || dragon.isPassenger() || dragon.isPhase2Active() || dragon.isAerial()
                || dragon.isInWaterOrBubble() || dragon.isInLava() || dragon.isSleepLocked() || dragon.isOrderedToSit()
                || dragon.isAiSpecialCombatActive() || dragon.getActiveAbility() != null) {
            abort("interrupted");
            return;
        }
        phaseTicks++;
        if (phase == Phase.EXIT) {
            dragon.setGroundMoveStateFromAI(0);
            if (phaseTicks >= CataclysmicChargeAbility.EXIT_TICKS) {
                phase = Phase.NONE;
                target = null;
                dragon.getAiCombatPacing().setCadenceCooldownMin(CataclysmicChargeAbility.AI_POST_RECOVERY_TICKS);
            }
            return;
        }
        if (!dragon.isTargetValid(target) || target != dragon.getTarget() || !dragon.isGroundedForAction()) {
            requestExit("target-or-ground-lost");
            return;
        }
        if (phase == Phase.ENTER) {
            dragon.setGroundMoveStateFromAI(0);
            if (phaseTicks >= CataclysmicChargeAbility.ENTER_TICKS) {
                phase = Phase.STANCE;
                phaseTicks = 0;
                decision = "stance";
            }
            return;
        }
        if (phase == Phase.STANCE) {
            dragon.setGroundMoveStateFromAI(0);
            if (phaseTicks < CataclysmicChargeAbility.AI_STANCE_TICKS) return;
            if (!dragon.getSensing().hasLineOfSight(target)
                    || DragonTargetingHelper.isMovementAnchorInWater(target)) {
                requestExit("no-charge-lane");
                return;
            }
            Entity anchor = DragonTargetingHelper.movementAnchor(target);
            if (Math.abs(anchor.getY() - dragon.getY()) > CataclysmicChargeAbility.AI_MAX_HEIGHT_DIFFERENCE) {
                requestExit("target-left-charge-lane");
                return;
            }
            Vec3 lead = anchor.getDeltaMovement().multiply(1, 0, 1).scale(CataclysmicChargeAbility.AI_PREDICTION_TICKS);
            if (lead.lengthSqr() > CataclysmicChargeAbility.AI_MAX_PREDICTION_DISTANCE * CataclysmicChargeAbility.AI_MAX_PREDICTION_DISTANCE) {
                lead = lead.normalize().scale(CataclysmicChargeAbility.AI_MAX_PREDICTION_DISTANCE);
            }
            destination = anchor.position().add(lead);
            phase = Phase.CHARGE;
            dragon.getCombatLearning().releaseAttack(learningTrial);
            phaseTicks = 0;
            decision = "charging";
        }
        if (primaryHitTick >= 0 && phaseTicks - primaryHitTick >= CataclysmicChargeAbility.AI_FOLLOW_THROUGH_TICKS) {
            requestExit("target-hit");
            return;
        }
        if (phaseTicks >= CataclysmicChargeAbility.AI_CHARGE_MAX_TICKS) {
            requestExit("duration-limit");
            return;
        }
        if (movementCommand < 0) return;
        var movement = dragon.getAIMovement();
        if (!movement.isMovementCommandCurrent(movementCommand)) {
            requestExit("movement-replaced");
        } else if (movement.hasArrived()) {
            requestExit("pass-complete");
        } else if (movement.hasFailed() || !movement.isPathing()) {
            requestExit("route-failed");
        }
    }

    public void requestChargeMovement() {
        if (!isCharging() || movementCommand >= 0) return;
        var movement = dragon.getAIMovement();
        if (movement.requestGroundMovement(DragonGroundRequest.complete(
                destination, true, DragonGroundRequest.Arrival.atPosition(1.0D)))) {
            movementCommand = movement.getMovementCommandGeneration();
        } else {
            requestExit("route-rejected");
        }
    }

    private void stopChargeMovement() {
        if (movementCommand < 0) return;
        dragon.getAIMovement().stopIfMovementCommandCurrent(movementCommand);
        movementCommand = -1;
    }

    public void onHit(LivingEntity victim) {
        if (isCharging()) dragon.getCombatLearning().recordHit(learningTrial, victim);
        if (isCharging() && victim == target && primaryHitTick < 0) primaryHitTick = phaseTicks;
    }

    public void requestExit(String reason) {
        if (!isActive() || phase == Phase.EXIT) return;
        stopChargeMovement();
        boolean completedPass = phase == Phase.CHARGE && (primaryHitTick >= 0
                || "pass-complete".equals(reason) || "duration-limit".equals(reason));
        dragon.getCombatLearning().finishAttack(learningTrial,
                completedPass ? DragonCombatLearning.Outcome.COMPLETED : DragonCombatLearning.Outcome.CANCELLED);
        learningTrial = 0;
        phase = Phase.EXIT;
        phaseTicks = 0;
        decision = "exit:" + reason;
        dragon.endCataclysmicCharge(CataclysmicChargeAbility.AI_COOLDOWN_TICKS);
        dragon.setGroundMoveStateFromAI(0);
    }

    public void abort(String reason) {
        if (!isActive()) return;
        stopChargeMovement();
        dragon.getCombatLearning().finishAttack(learningTrial, DragonCombatLearning.Outcome.CANCELLED);
        learningTrial = 0;
        phase = Phase.NONE;
        target = null;
        decision = "aborted:" + reason;
        dragon.cancelCataclysmicCharge(CataclysmicChargeAbility.AI_COOLDOWN_TICKS);
    }

    public void reset() {
        stopChargeMovement();
        dragon.getCombatLearning().finishAttack(learningTrial, DragonCombatLearning.Outcome.CANCELLED);
        learningTrial = 0;
        phase = Phase.NONE;
        target = null;
        decision = "idle";
    }

    public String debugSummary() {
        return decision + ",phase=" + phase.name().toLowerCase(java.util.Locale.ROOT) + ",ticks=" + phaseTicks
                + ",cooldown=" + dragon.getBulldozeCooldownTicks();
    }

    private void face(Vec3 heading) {
        float yaw = (float) (Math.atan2(heading.z, heading.x) * (180.0D / Math.PI)) - 90.0F;
        dragon.setYRot(yaw);
        dragon.yBodyRot = yaw;
        dragon.yHeadRot = yaw;
    }

    private enum Phase {
        NONE,
        ENTER,
        STANCE,
        CHARGE,
        EXIT
    }
}
