package com.leon.saintsdragons.server.debug;

import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.network.MessageDragonCombatDebug;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning.Expectation;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

// Server-thread state lives only as long as someone is watching this dragon in combat mode.
public final class DragonCombatDebug {
    private static final Map<UUID, DragonCombatDebug> WATCHED = new HashMap<>();
    private final Map<String, String> lastDecisions = new HashMap<>();
    private UUID targetId;
    private String lastResult = "none";
    private String positionChoice = "";
    private Vec3 preferred;
    private Vec3 accepted;
    private long positionTick;
    private Vec3 lastMovementGoal;
    private String lastMovementState;
    private long nextAction;
    private final Map<DragonAbility<?>, Action> actions = new WeakHashMap<>();

    private static final class Action {
        final long id;
        boolean hasTrial;

        Action(long id) { this.id = id; }
    }

    private DragonCombatDebug() {}

    static void watch(Set<UUID> ids) {
        WATCHED.keySet().retainAll(ids);
        for (UUID id : ids) WATCHED.computeIfAbsent(id, ignored -> new DragonCombatDebug());
    }

    public static @Nullable DragonCombatDebug get(DragonEntity dragon) {
        return dragon.level().isClientSide ? null : WATCHED.get(dragon.getUUID());
    }

    private static void log(DragonEntity dragon, String event, String details) {
        SaintsDragonsCommon.LOGGER.info("[Dragon Combat Debug] tick={} dragon={} uuid={} event={} {}",
                dragon.level().getGameTime(), dragon.getId(), dragon.getUUID(), event, details);
    }

    private static String targetLabel(@Nullable LivingEntity target) {
        return target == null ? "none" : target.getName().getString() + " #" + target.getId();
    }

    private void updateTarget(DragonEntity dragon) {
        LivingEntity target = dragon.getTarget();
        UUID id = target == null ? null : target.getUUID();
        if (Objects.equals(id, targetId)) return;
        log(dragon, "target", "from=" + targetId + " to=" + id + " entity=" + targetLabel(target));
        targetId = id;
        lastDecisions.clear();
        lastMovementGoal = null;
        lastMovementState = null;
        clearPosition();
    }

    public void decision(DragonEntity dragon, String subject, String reason) {
        updateTarget(dragon);
        if (targetId == null && !subject.equals("target") && !subject.equals("investigation")) return;
        if (subject.equals("sleep") || subject.equals("food") || subject.equals("find-water")) return;
        if (!reason.equals(lastDecisions.put(subject, reason))) {
            log(dragon, subject, "target=" + targetId + " reason=" + reason);
        }
    }

    public void started(DragonEntity dragon, DragonAbility<?> ability) {
        long id = ++nextAction;
        actions.put(ability, new Action(id));
        log(dragon, "ability-start", "action=" + id + " ability=" + ability.getAbilityType().name()
                + " target=" + targetLabel(dragon.getTarget()));
    }

    public void ended(DragonEntity dragon, DragonAbility<?> ability) {
        Action action = actions.remove(ability);
        if (action == null) return;
        String name = ability.getAbilityType().name();
        if (!action.hasTrial) lastResult = name + " ended (unscored)";
        log(dragon, "ability-end", "action=" + action.id + " ability=" + name);
    }

    public void trialStarted(DragonEntity dragon, long trial, UUID target, String attack, @Nullable Expectation expected) {
        Action action = actions.get(dragon.getActiveAbility());
        if (action != null) action.hasTrial = true;
        String details = "trial=" + trial + (action == null ? "" : " action=" + action.id)
                + " target=" + target + " attack=" + attack;
        if (expected == null) {
            log(dragon, "outcome-only", details + " response=insufficient-windup");
        } else {
            log(dragon, "prediction", details + " expected=" + expected.response()
                    + " confidence=" + decimal(expected.confidence()) + " observations=" + expected.observations());
        }
    }

    public void trialEvent(DragonEntity dragon, long trial, String stage) {
        log(dragon, stage, "trial=" + trial);
    }

    public void result(DragonEntity dragon, long trial, UUID target, String result, String evidence) {
        lastResult = "#" + trial + " " + result;
        log(dragon, "result", "trial=" + trial + " target=" + target + " " + result + " " + evidence);
    }

    public void adjustment(DragonEntity dragon, Expectation expected, double spacing, double lateral) {
        decision(dragon, "beam-setup", "expected=" + expected.response() + " confidence=" + decimal(expected.confidence())
                + " spacingDelta=" + decimal(spacing) + " lateralDelta=" + decimal(lateral));
    }

    public void position(DragonEntity dragon, String key, Vec3 requested, @Nullable Vec3 fitted) {
        updateTarget(dragon);
        String choice = key + (fitted == null ? " rejected" : fitted.distanceToSqr(requested) < 0.01 ? " preferred" : " adjusted");
        if (!choice.equals(positionChoice) || moved(preferred, requested) || moved(accepted, fitted)) {
            log(dragon, "firing-position", choice + " preferred=" + block(requested) + " accepted=" + block(fitted));
        }
        positionChoice = choice;
        preferred = requested;
        accepted = fitted;
        positionTick = dragon.level().getGameTime();
    }

    private void movement(DragonEntity dragon, RideableDragonBase rideable) {
        var movement = rideable.getAIMovement();
        Vec3 goal = movement.getDebugMovementTarget();
        String state = movement.getDebugMovementMode() + "/" + movement.getDebugGroundPathState();
        if (!state.equals(lastMovementState) || moved(lastMovementGoal, goal)) {
            log(dragon, "movement", "target=" + targetId + " route=" + state + " destination=" + block(goal));
            lastMovementGoal = goal;
            lastMovementState = state;
        }
    }

    private static boolean moved(@Nullable Vec3 old, @Nullable Vec3 next) {
        return old == null || next == null ? old != next : old.distanceToSqr(next) >= 16;
    }

    private static String block(@Nullable Vec3 point) {
        return point == null ? "none" : BlockPos.containing(point).toShortString();
    }

    private static String decimal(double value) { return String.format(Locale.ROOT, "%.2f", value); }

    private void clearPosition() {
        positionChoice = "";
        preferred = accepted = null;
    }

    static MessageDragonCombatDebug snapshot(DragonEntity dragon) {
        DragonCombatDebug trace = WATCHED.get(dragon.getUUID());
        trace.updateTarget(dragon);
        if (dragon.level().getGameTime() - trace.positionTick > 60) trace.clearPosition();
        var brain = dragon.getBrain();
        String tactic = brain.checkMemory(DragonMemories.TACTICAL_COMMITMENT, MemoryStatus.VALUE_PRESENT)
                ? brain.getMemory(DragonMemories.TACTICAL_COMMITMENT).orElseThrow().tactic().name() : "none";
        String movement = dragon instanceof RideableDragonBase rideable
                ? rideable.getAIMovement().getDebugMovementMode() : dragon.getLocomotionMode().name();
        String intent = tactic + " / " + movement;
        var action = dragon.getActiveAbility();
        String ability = action == null ? "none" : action.getAbilityType().name();
        if (action != null && action.getCurrentSection() != null) ability += " / " + action.getCurrentSection().sectionType;
        if (dragon.getTarget() != null) {
            trace.decision(dragon, "intent", intent);
            if (dragon instanceof Raevyx raevyx) {
                trace.decision(dragon, "beam", raevyx.getAiBeamStatus());
            } else if (dragon instanceof Ignivorus ignivorus) {
                trace.decision(dragon, "phase", ignivorus.getAiPhaseDecision());
                trace.decision(dragon, "breath", ignivorus.getAiFireBreathDecision());
                trace.decision(dragon, "fireball", ignivorus.getAiFireballDecision());
            }
            if (dragon instanceof RideableDragonBase rideable) trace.movement(dragon, rideable);
        }
        return new MessageDragonCombatDebug(dragon.getId(), targetLabel(dragon.getTarget()), intent, ability,
                trace.lastResult, trace.preferred, trace.accepted);
    }
}
