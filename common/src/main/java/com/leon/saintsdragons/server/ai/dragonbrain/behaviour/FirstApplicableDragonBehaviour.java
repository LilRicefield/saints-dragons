package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonIdleFocus;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonIdleAssessment;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonIdleArbitration;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.component.DragonRestComponent;
import net.minecraft.world.entity.ai.behavior.Behavior;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public final class FirstApplicableDragonBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final int INTERRUPTION_CHECK_INTERVAL_TICKS = 10;
    private static final int FOCUS_TTL_TICKS = 40;
    private final List<DragonBehaviour<T>> behaviours;
    private long nextInterruptionCheckAt;
    private long nextIdleEvaluationAt;
    private long committedUntil;
    private long evaluatedAt;
    private String arbitration = "none";
    private String decision = "none";
    private String scores = "none";
    private String focus = "none";
    private String runningSource;
    private float runningDesire;
    @Nullable
    private DragonBehaviour<T> running;

    @SafeVarargs
    public FirstApplicableDragonBehaviour(boolean usesScent, DragonBehaviour<T>... behaviours) {
        List<DragonBehaviour<T>> ordered = new ArrayList<>(behaviours.length + 4);
        ordered.add(new DragonMaintainPersonalSpaceBehaviour<>());
        if (usesScent) ordered.add(new DragonScentAssessmentBehaviour<>());
        ordered.add(new DragonInvestigateTargetBehaviour<>());
        ordered.add(new DragonFallAsleepBehaviour<>());
        ordered.addAll(Arrays.asList(behaviours));
        this.behaviours = List.copyOf(ordered);
    }

    public List<DragonBehaviour<T>> childBehaviours() {
        return behaviours;
    }

    @Nullable
    public DragonBehaviour<T> runningBehaviour() {
        return running;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        if (hasCommittedAction(context.dragon())) {
            return false;
        }
        boolean leavingSeat = leavesSeatToBreed(context.dragon());
        if (leavingSeat || context.memories().has(DragonMemories.BREED_TARGET)) {
            return (leavingSeat || !controlReservedByState(context)) && tryStartReservedBreeding(context);
        }
        String reserved = reservationReason(context);
        if (reserved != null) {
            publishReservedFocus(context, reserved);
            return false;
        }
        long gameTime = context.gameTime();
        if (context.dragon().isRestingSeated()) {
            return resumeRest(context);
        }
        for (var candidate : DragonIdleArbitration.rank(assessCandidates(context))) {
            if (candidate.behaviour().tryStart(context.level(), context.dragon(), gameTime)) {
                acceptRunning(context, candidate.behaviour());
                if (context.observingDecisions()) recordDecision(context, "started:" + running.getClass().getSimpleName());
                return true;
            }
        }
        return false;
    }

    private boolean resumeRest(DragonBrainContext<T> context) {
        for (DragonBehaviour<T> behaviour : behaviours) {
            if (behaviour instanceof DragonRestBehaviour<?>
                    && behaviour.tryStart(context.level(), context.dragon(), context.gameTime())) {
                acceptRunning(context, behaviour);
                if (context.observingDecisions()) recordDecision(context, "started:resumed-rest");
                return true;
            }
        }
        context.dragon().getRestComponent().end(context.gameTime(), DragonRestComponent.REPLACED);
        return false;
    }

    private void publishReservedFocus(DragonBrainContext<T> context, String reason) {
        T dragon = context.dragon();
        switch (reason) {
            case "food-pursuit" -> publishFocus(context, 0.6F + 0.35F * (1.0F
                    - dragon.getHunger() / (float) Math.max(1, dragon.getMaxHunger())), reason);
            case "breeding-reserved" -> publishFocus(context, 0.88F, reason);
            default -> {
            }
        }
    }

    private void publishFocus(DragonBrainContext<T> context, float desire, String source) {
        publishFocus(context, desire, source, false);
    }

    private void publishFocus(DragonBrainContext<T> context, float desire, String source, boolean allowsNapping) {
        if (context.observingBrain()) focus = String.format(Locale.ROOT, "%s=%.2f", source, desire);
        context.dragon().getBrain().setMemoryWithExpiry(DragonMemories.IDLE_FOCUS,
                new DragonIdleFocus(desire, source, allowsNapping), FOCUS_TTL_TICKS);
    }

    private static String shortName(DragonBehaviour<?> behaviour) {
        return behaviour.getClass().getSimpleName().replace("Dragon", "").replace("Behaviour", "");
    }

    private List<DragonIdleArbitration.Candidate<DragonBehaviour<T>>> assessCandidates(DragonBrainContext<T> context) {
        var candidates = behaviours.stream()
                .map(behaviour -> new DragonIdleArbitration.Candidate<>(behaviour,
                        behaviour == running ? DragonIdleAssessment.ready(behaviour.idleDesire(context))
                                : behaviour.assessIdle(context)))
                .toList();
        if (context.observingBrain()) {
            evaluatedAt = context.gameTime();
            scores = candidates.stream()
                    .map(candidate -> String.format(Locale.ROOT, "%s=%.2f[%s]", shortName(candidate.behaviour()),
                            candidate.assessment().desire(), candidate.behaviour() == running ? "running" : candidate.assessment().reason()))
                    .collect(Collectors.joining(","));
        }
        return candidates;
    }

    private void acceptRunning(DragonBrainContext<T> context, DragonBehaviour<T> behaviour) {
        running = behaviour;
        runningSource = shortName(behaviour);
        runningDesire = DragonIdleAssessment.ready(behaviour.idleDesire(context)).desire();
        committedUntil = context.gameTime() + Math.max(0, behaviour.idleCommitmentTicks());
        nextIdleEvaluationAt = context.gameTime() + DragonIdleArbitration.EVALUATION_INTERVAL_TICKS;
        arbitration = "selected";
        publishFocus(context, runningDesire, runningSource, running.allowsNapping(context));
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return !controlReserved(context)
                && running != null
                && running.getStatus() == Behavior.Status.RUNNING;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        if (running == null) {
            return;
        }
        String reserved = reservationReason(context);
        if (reserved != null) {
            if (context.observingDecisions()) recordDecision(context, "interrupted:" + reserved);
            publishReservedFocus(context, reserved);
            relinquishControl(context);
            return;
        }
        runningDesire = DragonIdleAssessment.ready(running.idleDesire(context)).desire();
        publishFocus(context, runningDesire, runningSource, running.allowsNapping(context));
        if (hasCommittedAction(context.dragon())) {
            if (context.observingDecisions() && !"paused:committed-action".equals(decision)) {
                recordDecision(context, "paused:committed-action");
            }
            return;
        }
        if (context.observingDecisions() && "paused:committed-action".equals(decision)) {
            recordDecision(context, "resumed:" + running.getClass().getSimpleName());
        }
        if (tryInterrupt(context) || tryIdleReplacement(context)) {
            if (running == null) {
                doStop(context.level(), context.dragon(), context.gameTime());
            }
            return;
        }
        running.tickOrStop(context.level(), context.dragon(), context.gameTime());
        if (running.getStatus() == Behavior.Status.STOPPED) {
            if (context.observingDecisions()) recordDecision(context, "ended:" + running.getClass().getSimpleName());
            running = null;
            doStop(context.level(), context.dragon(), context.gameTime());
        }
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        if (running != null && context.observingDecisions()) {
            String reason = reservationReason(context);
            if (reason == null) {
                reason = activity() != null && !context.dragon().getBrain().getActiveActivities().contains(activity())
                        ? "activity-changed" : "child-ended";
            }
            recordDecision(context, "interrupted:" + reason + ":" + running.getClass().getSimpleName());
        }
        relinquishControl(context);
    }

    private boolean tryIdleReplacement(DragonBrainContext<T> context) {
        if (context.gameTime() < nextIdleEvaluationAt) return false;
        nextIdleEvaluationAt = context.gameTime() + DragonIdleArbitration.EVALUATION_INTERVAL_TICKS;
        String previous = runningSource;
        var result = DragonIdleArbitration.reconsider(running, runningDesire, context.gameTime(), committedUntil,
                running.canYieldIdle(context), assessCandidates(context), new DragonIdleArbitration.Handoff<DragonBehaviour<T>>() {
                    @Override
                    public boolean prepare(DragonBehaviour<T> candidate) {
                        return candidate.prepareIdleReplacement(context);
                    }

                    @Override
                    public void stopCurrent() {
                        relinquishControl(context);
                    }

                    @Override
                    public boolean start(DragonBehaviour<T> candidate) {
                        return candidate.tryStart(context.level(), context.dragon(), context.gameTime());
                    }
                });
        arbitration = result.reason();
        if (!result.stoppedPrevious()) return false;
        if (result.replacement() != null) {
            acceptRunning(context, result.replacement());
            arbitration = result.reason();
            if (context.observingDecisions()) recordDecision(context, "handoff:desire:" + previous + "->" + runningSource);
        } else {
            if (context.observingDecisions()) recordDecision(context, "handoff-unavailable:desire:from=" + previous);
        }
        return true;
    }

    private boolean tryInterrupt(DragonBrainContext<T> context) {
        if (context.gameTime() < nextInterruptionCheckAt) {
            return false;
        }
        nextInterruptionCheckAt = context.gameTime() + INTERRUPTION_CHECK_INTERVAL_TICKS;
        DragonBehaviour<T> replacement = null;
        DragonBehaviourInterruption requested = DragonBehaviourInterruption.NONE;
        for (DragonBehaviour<T> behaviour : behaviours) {
            DragonBehaviourInterruption interruption = behaviour.interruptionType();
            if (behaviour != running && interruption.outranks(requested)
                    && running.canYieldTo(context, interruption)
                    && behaviour.cooldownRemaining(context.gameTime()) == 0L
                    && behaviour.requestsInterruption(context)) {
                replacement = behaviour;
                requested = interruption;
            }
        }
        if (replacement == null) {
            return false;
        }
        String previous = running.getClass().getSimpleName();
        relinquishControl(context);
        if (replacement.tryStart(context.level(), context.dragon(), context.gameTime())) {
            acceptRunning(context, replacement);
            if (context.observingDecisions()) recordDecision(context, "handoff:" + requested.reason() + ":" + previous
                    + "->" + replacement.getClass().getSimpleName());
        } else {
            if (context.observingDecisions()) recordDecision(context, "handoff-unavailable:" + requested.reason() + ":from=" + previous);
        }
        return true;
    }

    private void recordDecision(DragonBrainContext<T> context, String reason) {
        decision = reason;
        context.dragon().combatManager.recordAiDecision("behaviour", reason);
    }

    private boolean controlReserved(DragonBrainContext<T> context) {
        return reservationReason(context) != null;
    }

    @Nullable
    private String reservationReason(DragonBrainContext<T> context) {
        String stateReason = stateReservationReason(context);
        if (stateReason != null) {
            return stateReason;
        }
        return context.memories().has(DragonMemories.BREED_TARGET)
                && !(running instanceof DragonBreedBehaviour<?>)
                && !hasCommittedAction(context.dragon()) ? "breeding-reserved" : null;
    }

    private boolean controlReservedByState(DragonBrainContext<T> context) {
        return stateReservationReason(context) != null;
    }

    private boolean leavesSeatToBreed(T dragon) {
        return dragon.isTame() && dragon.isInLove() && dragon.isOrderedToSit() && dragon.getCommand() == 1
                && dragon.isAlive() && !dragon.isDying() && !dragon.isVehicle() && !dragon.isPassenger()
                && !dragon.isInSitTransition() && !dragon.isSleepLocked();
    }

    @Nullable
    private String stateReservationReason(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!dragon.isAlive() || dragon.isDying()) return "dying";
        if (dragon.isVehicle() || dragon.isPassenger()) return "rider-control";
        dragon.clearStaleSittingPoseForMovement();
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) return "sleep";
        if (!(running instanceof DragonBreedBehaviour<?>)
                && (dragon.isOrderedToSit() || dragon.isRisingToForage() || !dragon.isRestingSeated()
                && (dragon.isInSittingPose() || dragon.isInSitTransition()))) return "sit-command";
        return dragon.isHuntFoodPursuitActive() ? "food-pursuit" : null;
    }

    private boolean tryStartReservedBreeding(DragonBrainContext<T> context) {
        long gameTime = context.gameTime();
        for (DragonBehaviour<T> behaviour : behaviours) {
            if (behaviour instanceof DragonBreedBehaviour<?>
                    && behaviour.tryStart(context.level(), context.dragon(), gameTime)) {
                acceptRunning(context, behaviour);
                if (context.observingDecisions()) recordDecision(context, "started:reserved-breeding");
                return true;
            }
        }
        DragonBreedBehaviour.releaseReservation(context.dragon());
        return false;
    }

    private void relinquishControl(DragonBrainContext<T> context) {
        if (running == null) {
            return;
        }
        DragonMovementIntent reservedIntent = context.dragon().isHuntFoodPursuitActive()
                ? context.memories().get(DragonMemories.MOVEMENT_INTENT).orElse(null)
                : null;
        running.doStop(context.level(), context.dragon(), context.gameTime());
        running = null;
        if (reservedIntent != null) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT, reservedIntent);
        }
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        if (running == null) {
            return Map.of("active_child", "none", "decision", decision, "scores", scores, "focus", focus,
                    "arbitration", arbitration);
        }
        return Map.of(
                "active_child", running.getClass().getSimpleName(),
                "decision", decision,
                "scores", scores,
                "focus", focus,
                "arbitration", arbitration,
                "committed_until", Long.toString(committedUntil),
                "evaluated_at", Long.toString(evaluatedAt),
                "child_details", running.getDragonBrainDebugDetails().toString()
        );
    }
}
