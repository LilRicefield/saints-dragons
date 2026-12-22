package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.draconianswarm.AbstractDraconianSwarmEntity;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonEncounterMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonInvestigation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerception;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonAwarenessMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerceptionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetTrack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public abstract class DragonTargetingBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final String PROJECTILE_THREAT_SOURCE = "projectile_threat";
    private static final int PROJECTILE_THREAT_PRIORITY = 4;
    private static final String DRACONIAN_SWARM_SOURCE = "draconian_swarm";
    private static final int DRACONIAN_SWARM_PRIORITY = 3;
    private static final int DRACONIAN_SWARM_POLL_INTERVAL_TICKS = 10;
    private static final int MEMORY_SCAN_INTERVAL = 5;
    private static final String RETALIATION_SOURCE = "retaliation";
    private static final String PROTECT_BABY_SOURCE = "protect_baby";
    private static final int COMBAT_EVENT_TICKS = 100;

    private final DragonPursuitSafety pursuitSafety = new DragonPursuitSafety();
    private long nextMemoryScan;
    private int recentAttackerCount;
    private @Nullable DragonSensoryObservation rememberedLead;
    private @Nullable DragonSensoryObservation distantHit;
    private @Nullable UUID distantAttacker;
    private int lastOwnerHurtTimestamp = Integer.MIN_VALUE;
    private int lastOwnerAttackTimestamp = Integer.MIN_VALUE;
    private UUID lastDefenseOwner;
    private int lastSelfHurtTimestamp = Integer.MIN_VALUE;
    private String source = "none";
    private int sourcePriority = Integer.MAX_VALUE;
    private UUID lastAssignedTarget;
    private int draconianSwarmPollCooldown;
    private long targetCommittedUntil;
    private long lastEvaluationAt;
    private String targetDecision = "none";
    private boolean foodSearchAllowed;

    public final boolean permitsFoodSearch() {
        return foodSearchAllowed;
    }

    protected DragonTargetingBehaviour() {
        super(false);
    }

    @Override
    protected final boolean canStart(DragonBrainContext<T> context) {
        return isTargetingEnabled(context.dragon());
    }

    @Override
    protected final boolean canContinue(DragonBrainContext<T> context) {
        return isTargetingEnabled(context.dragon());
    }

    @Override
    protected final void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        foodSearchAllowed = false;
        lastEvaluationAt = context.gameTime();
        pursuitSafety.beginTick(context.gameTime());
        rememberedLead = null;
        distantHit = null;
        if (!isChasingDistantAttacker(dragon, context.gameTime())) distantAttacker = null;
        LivingEntity wakeTarget = context.memories().get(DragonMemories.WAKE_TARGET).orElse(null);
        if (wakeTarget != null && !isUsableTarget(dragon, wakeTarget)) {
            context.memories().erase(DragonMemories.WAKE_TARGET);
            wakeTarget = null;
        }

        if (!canAcquireTargets(dragon)) {
            if (dragon.isSleepingExiting()) {
                return;
            }
            clearTarget(context);
            pursuitSafety.resetTracking();
            return;
        }

        TargetChoice wakeChoice = null;
        if (wakeTarget != null
                && dragon.isWildAggressionEnabled()
                && dragon.getVision().recognizes(wakeTarget)
                && pursuitSafety.canReacquire(dragon, DragonTargetingHelper.combatTarget(wakeTarget), context.gameTime())) {
            wakeChoice = targetChoice(wakeTarget, "heard_intruder", 3);
            context.memories().erase(DragonMemories.WAKE_TARGET);
        }

        LivingEntity current = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        LivingEntity assigned = dragon.getAssignedCombatTarget();
        if (assigned != null && isUsableTarget(dragon, assigned)
                && canRetainTarget(dragon, assigned, "assigned")
                && (!assigned.getUUID().equals(lastAssignedTarget) || current != assigned
                || !"assigned".equals(source) || sourcePriority != -1)) {
            pursuitSafety.allowFreshThreat(assigned);
            lastAssignedTarget = assigned.getUUID();
            targetDecision = "external-assignment";
            setTarget(context, new TargetChoice(assigned, "assigned", -1, dragon.getAssignedCombatObservation()));
            return;
        }
        if (isUsableTarget(dragon, current)) {
            String abandonmentReason = pursuitSafety.abandonmentReason(context, current);
            if (abandonmentReason != null) {
                if (DragonPursuitSafety.isNavigationFailure(abandonmentReason)
                        && retainsVisibleTargetThroughNavigationFailure(
                        context,
                        current,
                        source,
                        abandonmentReason
                )) {
                    pursuitSafety.recoverVisiblePursuit(
                            context.gameTime(),
                            current,
                            dragon.distanceTo(current)
                    );
                } else {
                    abandonTarget(context, current, abandonmentReason);
                    return;
                }
            }
        } else {
            pursuitSafety.resetTracking();
        }

        LivingEntity assignedTarget = dragon.getTarget();
        if (current == null
                && assignedTarget != null
                && !pursuitSafety.canReacquire(dragon, assignedTarget, context.gameTime())) {
            DragonTargetLifecycle.clearCombatTarget(context.memories(), dragon, false);
        }
        TargetChoice rememberedChoice = null;
        if (current == null) {
            LivingEntity rememberedTarget = DragonTargetMemory.findVisibleReacquisition(
                    dragon, dragon.getBrain(), context.gameTime());
            if (rememberedTarget != null && dragon.getEncounters().get(rememberedTarget.getUUID(), context.gameTime()) == null
                    && !dragon.getImpressions().recognizesPastAggressor(rememberedTarget.getUUID())
                    && isUsableTarget(dragon, rememberedTarget) && canRetainTarget(dragon, rememberedTarget, "memory_reacquisition")
                    && pursuitSafety.canReacquire(dragon, rememberedTarget, context.gameTime())) {
                rememberedChoice = targetChoice(rememberedTarget, "memory_reacquisition", Integer.MAX_VALUE - 1);
            }
        }
        if (current == null && wakeChoice == null && rememberedChoice == null
                && !hasPendingOwnerDefense(dragon)
                && pursuitSafety.shouldThrottleAcquisition(dragon, context.gameTime())) {
            return;
        }

        TargetChoice choice = findPriorityTarget(context);
        foodSearchAllowed = !suppressesTargetRetention(context);
        if (rememberedChoice != null && choice == null) {
            choice = rememberedChoice;
        }
        if (wakeChoice != null && (choice == null || wakeChoice.priority() < choice.priority())) {
            choice = wakeChoice;
        }
        TargetChoice draconianSwarm = findDraconianSwarmTarget(context);
        if (draconianSwarm != null
                && (choice == null || draconianSwarm.priority() < choice.priority())) {
            choice = draconianSwarm;
        }
        TargetChoice projectileThreat = findProjectileThreat(context);
        if (projectileThreat != null
                && (choice == null || projectileThreat.priority() < choice.priority())) {
            choice = projectileThreat;
        }
        if (choice != null && choice.observation() != null) {
            pursuitSafety.allowFreshThreat(DragonTargetingHelper.combatTarget(choice.target()));
        }
        if (choice != null && !pursuitSafety.canReacquire(dragon, DragonTargetingHelper.combatTarget(choice.target()), context.gameTime())) {
            choice = null;
        }
        if (choice != null) {
            if (isUsableTarget(dragon, current) && canRetainTarget(dragon, current, source)) {
                LivingEntity candidate = DragonTargetingHelper.combatTarget(choice.target());
                if (candidate == current && choice.priority() >= sourcePriority) {
                    rememberChoiceEvidence(context, current, choice.observation());
                    targetDecision = "same-target";
                    syncTarget(context, current);
                    return;
                }
                String retentionReason = candidate == current ? null : retentionReason(context, current, choice);
                if (retentionReason != null) {
                    targetDecision = "retained:" + retentionReason;
                    if (DragonPathDebugTracker.observingDecisions(dragon)) {
                        dragon.combatManager.recordAiDecision("target", targetDecision
                                + ":candidate=" + candidate.getId());
                    }
                    syncTarget(context, current);
                    return;
                }
                targetDecision = candidate == current ? "source-promoted"
                        : choice.priority() < sourcePriority ? "higher-priority"
                        : isImmediateTargetChoice(choice) ? "fresh-threat" : "better-target";
            } else {
                targetDecision = current == null ? "acquired" : "previous-ineligible";
            }
            setTarget(context, choice);
            return;
        }
        if (suppressesTargetRetention(context) && !dragon.hasAssignedCombatTarget() && !isRetaliating()) {
            clearTarget(context);
            return;
        }

        current = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (isUsableTarget(dragon, current) && canRetainTarget(dragon, current, source)) {
            syncTarget(context, current);
            return;
        }
        clearTarget(context);
        followLead(context);
    }

    private void followLead(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        DragonSensoryObservation lead = distantHit != null ? distantHit : rememberedLead;
        if (lead == null
                || distantHit == null && DragonTargetMemory.hasSearchable(dragon.getBrain(), context.gameTime())
                || !DragonInvestigation.remember(dragon, lead)) {
            return;
        }
        DragonTargetMemory.observe(dragon.getBrain(), lead, true, context.gameTime());
        if (distantHit != null) distantAttacker = lead.sourceUuid();
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("investigation",
                    (distantHit != null ? "distant-hit:" : "resumed:") + lead.kind());
        }
    }

    private boolean isChasingDistantAttacker(T dragon, long now) {
        DragonTargetTrack track = DragonTargetMemory.get(dragon.getBrain());
        return distantAttacker != null && track != null && distantAttacker.equals(track.sourceUuid())
                && DragonTargetMemory.hasSearchable(track, now);
    }

    protected boolean isTargetingEnabled(T dragon) {
        return true;
    }

    protected abstract boolean canAcquireTargets(T dragon);

    @Nullable
    protected abstract TargetChoice findPriorityTarget(DragonBrainContext<T> context);

    /** Poll only when the species reaches owner defense in its priority order. */
    @Nullable
    protected final TargetChoice pollOwnerDefense(T dragon, int hurtPriority, int attackPriority) {
        LivingEntity owner = dragon.getOwner();
        if (owner == null || !dragon.isTame()) {
            return null;
        }
        if (!owner.getUUID().equals(lastDefenseOwner)) {
            lastDefenseOwner = owner.getUUID();
            lastOwnerHurtTimestamp = Integer.MIN_VALUE;
            lastOwnerAttackTimestamp = Integer.MIN_VALUE;
        }
        LivingEntity threat = owner.getLastHurtByMob();
        int timestamp = owner.getLastHurtByMobTimestamp();
        TargetChoice choice = timestamp != lastOwnerHurtTimestamp
                ? ownerDefenseChoice(dragon, owner, threat, timestamp, "owner_hurt", hurtPriority) : null;
        if (choice != null) {
            lastOwnerHurtTimestamp = timestamp;
            return choice;
        }
        threat = owner.getLastHurtMob();
        timestamp = owner.getLastHurtMobTimestamp();
        choice = timestamp != lastOwnerAttackTimestamp
                ? ownerDefenseChoice(dragon, owner, threat, timestamp, "owner_attacked", attackPriority) : null;
        if (choice != null) {
            lastOwnerAttackTimestamp = timestamp;
            return choice;
        }
        return null;
    }

    private boolean hasPendingOwnerDefense(T dragon) {
        LivingEntity owner = dragon.getOwner();
        if (owner == null || !dragon.isTame()) return false;
        boolean changedOwner = !owner.getUUID().equals(lastDefenseOwner);
        return (changedOwner || owner.getLastHurtByMobTimestamp() != lastOwnerHurtTimestamp)
                && ownerDefenseChoice(dragon, owner, owner.getLastHurtByMob(),
                owner.getLastHurtByMobTimestamp(), "owner_hurt", 0) != null
                || (changedOwner || owner.getLastHurtMobTimestamp() != lastOwnerAttackTimestamp)
                && ownerDefenseChoice(dragon, owner, owner.getLastHurtMob(),
                owner.getLastHurtMobTimestamp(), "owner_attacked", 1) != null;
    }

    @Nullable
    private TargetChoice ownerDefenseChoice(T dragon, LivingEntity owner, @Nullable LivingEntity threat,
                                            int timestamp, String source, int priority) {
        long age = (long) owner.tickCount - timestamp;
        if (age < 0L || age > COMBAT_EVENT_TICKS || !isUsableTarget(dragon, threat)) return null;
        double range = Math.max(32.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        LivingEntity target = DragonTargetingHelper.combatTarget(threat);
        if (dragon.distanceToSqr(owner) > range * range || !canRetainTarget(dragon, target, source)) return null;
        return locatedChoice(dragon, threat, source, priority, age);
    }

    private TargetChoice locatedChoice(T dragon, LivingEntity threat, String source, int priority, long age) {
        return new TargetChoice(threat, source, priority, combatObservation(dragon, threat, age));
    }

    private DragonSensoryObservation combatObservation(T dragon, LivingEntity threat, long age) {
        LivingEntity target = DragonTargetingHelper.combatTarget(threat);
        return new DragonSensoryObservation(target.getBoundingBox().getCenter(), target.getUUID(),
                DragonSensoryObservation.Kind.COMBAT, 1.0F, dragon.level().getGameTime() - age);
    }

    @Nullable
    protected final TargetChoice babyDefense(T dragon, List<? extends DragonEntity> babies,
                                             @Nullable LivingEntity threat, int priority) {
        if (threat == null) return null;
        int age = Integer.MAX_VALUE;
        for (DragonEntity baby : babies) {
            if (baby.getLastDamager() == threat) age = Math.min(age, baby.tickCount - baby.getLastDamagerTimestamp());
        }
        if (age >= 0 && age <= COMBAT_EVENT_TICKS) {
            return locatedChoice(dragon, threat, PROTECT_BABY_SOURCE, priority, age);
        }
        LivingEntity current = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        return DragonTargetingHelper.combatTarget(threat) == current || perceives(dragon, threat)
                ? targetChoice(threat, PROTECT_BABY_SOURCE, priority) : null;
    }

    protected final boolean isRetaliating() {
        return RETALIATION_SOURCE.equals(source) || distantHit != null || distantAttacker != null;
    }

    private boolean perceives(T dragon, LivingEntity entity) {
        return dragon.getVision().canSee(entity) || DragonPerception.feelsAttacker(dragon, entity);
    }

    private boolean isTracingShot(T dragon, LivingEntity attacker, long now) {
        DragonEncounterMemory.Encounter encounter = dragon.getEncounters().get(attacker.getUUID(), now);
        return encounter != null && encounter.projectile() && dragon.getVision().projectileEvidence() != null;
    }

    private void rememberChoiceEvidence(DragonBrainContext<T> context, LivingEntity target,
                                        @Nullable DragonSensoryObservation observation) {
        if (observation == null || !target.getUUID().equals(observation.sourceUuid())
                || context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(false)) return;
        DragonTargetMemory.observe(context.dragon().getBrain(), observation, true, context.gameTime());
        DragonInvestigation.remember(context.dragon(), observation);
    }

    /** Consume an eligible event only when the species reaches its retaliation branch. */
    @Nullable
    protected final TargetChoice pollRetaliation(T dragon, int priority) {
        if (!(dragon.level() instanceof ServerLevel level)) return null;
        long now = level.getGameTime();
        LivingEntity attacker = dragon.getLastHurtByMob();
        int timestamp = dragon.getLastHurtByMobTimestamp();
        int age = dragon.tickCount - timestamp;
        boolean fresh = timestamp != lastSelfHurtTimestamp && age >= 0 && age <= COMBAT_EVENT_TICKS
                && isUsableTarget(dragon, attacker) && canReactToRetaliation(dragon, attacker, timestamp);
        if (fresh && !perceives(dragon, attacker) && isTracingShot(dragon, attacker, now)) {
            lastSelfHurtTimestamp = timestamp;
            fresh = false;
        }
        LivingEntity current = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        boolean retaining = isUsableTarget(dragon, current) && canRetainTarget(dragon, current, source);
        boolean lostTarget = !retaining && !"none".equals(source);
        if (!fresh && !lostTarget && now < nextMemoryScan) return null;
        nextMemoryScan = now + MEMORY_SCAN_INTERVAL;
        var encounters = dragon.getEncounters().recent(now);
        recentAttackerCount = encounters.size();
        if (retaining && (sourcePriority < priority || dragon.isExecutingCombatAction())) return null;
        if (fresh) lastSelfHurtTimestamp = timestamp;

        LivingEntity opponent = retaining && current == dragon.getTarget() ? dragon.getCombatTargetSource() : current;
        LivingEntity freshAttacker = fresh ? attacker : null;
        UUID strongest = dragon.getEncounters().strongestRecentAttacker(now,
                retaining && opponent != null ? opponent.getUUID() : null,
                encounter -> canFightRecentAttacker(dragon, level, encounter, freshAttacker, opponent, now));
        if (strongest != null && level.getEntity(strongest) instanceof LivingEntity threat) {
            return threat == freshAttacker ? locatedChoice(dragon, threat, RETALIATION_SOURCE, priority, age)
                    : targetChoice(threat, RETALIATION_SOURCE, priority);
        }
        if (fresh && canRetainTarget(dragon, attacker, RETALIATION_SOURCE)) {
            return locatedChoice(dragon, attacker, RETALIATION_SOURCE, priority, age);
        }
        if (retaining && sourcePriority == priority) return null;
        TargetChoice remembered = rememberedAttacker(dragon, priority, level, now, retaining ? current : null, encounters);
        if (remembered == null && fresh && !retaining) noteDistantHit(dragon, attacker, age);
        return remembered;
    }

    private void noteDistantHit(T dragon, LivingEntity attacker, long age) {
        DragonSensoryObservation lead = combatObservation(dragon, attacker, age);
        if (!canInvestigateAttacker(dragon, attacker, lead)) return;
        pursuitSafety.allowFreshThreat(DragonTargetingHelper.combatTarget(attacker));
        distantHit = lead;
    }

    private boolean canFightRecentAttacker(T dragon, ServerLevel level, DragonEncounterMemory.Encounter encounter,
                                           @Nullable LivingEntity freshAttacker, @Nullable LivingEntity opponent, long now) {
        if (!(level.getEntity(encounter.id()) instanceof LivingEntity candidate) || !isUsableTarget(dragon, candidate)
                || !canReactToRetaliation(dragon, candidate, encounter.hurtTick())
                || !canRetainTarget(dragon, candidate, "retaliation")) return false;
        boolean perceived = candidate == freshAttacker || candidate == opponent && dragon.getVision().canSee(candidate)
                || dragon.getVision().recognizes(candidate) || DragonPerception.feelsAttacker(dragon, candidate);
        LivingEntity target = DragonTargetingHelper.combatTarget(candidate);
        return perceived && dragon.canTarget(target) && pursuitSafety.canReacquire(dragon, target, now);
    }

    @Nullable
    private TargetChoice rememberedAttacker(T dragon, int priority, ServerLevel level, long now,
                                            @Nullable LivingEntity current, Collection<DragonEncounterMemory.Encounter> encounters) {

        LivingEntity best = null;
        LivingEntity distant = null;
        String cause = "none";
        double bestScore = -1.0D;
        double bestDistant = -1.0D;
        double bestLead = -1.0D;
        for (DragonEncounterMemory.Encounter encounter : encounters) {
            if (!(level.getEntity(encounter.id()) instanceof LivingEntity attacker)
                    || !dragon.canTarget(attacker) || !canReactToRetaliation(dragon, attacker, encounter.hurtTick())
                    || !pursuitSafety.canReacquire(dragon, DragonTargetingHelper.combatTarget(attacker), now)) continue;
            double priorityScore = encounter.priority(now);
            if (dragon.getVision().recognizes(attacker) || DragonPerception.feelsAttacker(dragon, attacker)) {
                if (!isUsableTarget(dragon, attacker)) continue;
                if (!canRetainTarget(dragon, attacker, "retaliation")) {
                    if (current == null && priorityScore > bestDistant) {
                        distant = attacker;
                        bestDistant = priorityScore;
                    }
                    continue;
                }
                double score = priorityScore + 0.25D / (1.0D + dragon.distanceTo(attacker));
                if (score > bestScore) {
                    best = attacker;
                    bestScore = score;
                    cause = encounter.projectile() ? "projectile" : "direct";
                }
            } else if (current == null) {
                DragonSensoryObservation lead = encounter.searchLead(now);
                if (lead == null || !canInvestigateAttacker(dragon, attacker, lead)) continue;
                double range = Math.max(16.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
                if (dragon.distanceToSqr(lead.position()) > range * range) continue;
                double score = priorityScore + lead.confidence() / (1.0D + (now - lead.observedAt()) / 20.0D);
                if (score > bestLead) {
                    rememberedLead = lead;
                    bestLead = score;
                }
            }
        }
        if (best == null) {
            best = dragon.getImpressions().recognizedEnemy(level,
                    target -> isUsableTarget(dragon, target) && dragon.canTarget(target)
                            && canReactToRetaliation(dragon, target, -1)
                            && canRetainTarget(dragon, target, "retaliation")
                            && pursuitSafety.canReacquire(dragon, DragonTargetingHelper.combatTarget(target), now));
            cause = "remembered-enemy";
        }
        if (best == null) {
            if (distant != null) noteDistantHit(dragon, distant, 0L);
            return null;
        }
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("target", "remembered:" + cause + ":" + best.getId());
        }
        return targetChoice(best, "retaliation", priority);
    }

    protected boolean canInvestigateAttacker(T dragon, LivingEntity attacker, DragonSensoryObservation lead) {
        return isUsableTarget(dragon, attacker);
    }

    protected boolean canReactToRetaliation(T dragon, @Nullable LivingEntity attacker, int timestamp) {
        return true;
    }

    protected boolean isUsableTarget(T dragon, @Nullable LivingEntity target) {
        return DragonTargetLifecycle.isValidTarget(dragon, target) && dragon.canTarget(target);
    }

    protected abstract boolean canRetainTarget(T dragon, LivingEntity target, String source);

    protected int targetCommitmentTicks(T dragon) {
        return 40;
    }

    protected boolean isImmediateTargetChoice(TargetChoice choice) {
        return switch (choice.source()) {
            case "owner_hurt", "owner_attacked", "retaliation", "protect_baby" -> true;
            case "pack_defense" -> choice.priority() < sourcePriority;
            default -> false;
        };
    }

    @Nullable
    private String retentionReason(DragonBrainContext<T> context, LivingEntity current, TargetChoice choice) {
        if (choice.priority() > sourcePriority) {
            return "higher-priority-current";
        }
        if (isImmediateTargetChoice(choice)) {
            return null;
        }
        if (PROJECTILE_THREAT_SOURCE.equals(source) && PROJECTILE_THREAT_SOURCE.equals(choice.source())) {
            return "projectile-commitment";
        }
        T dragon = context.dragon();
        if (hasCommittedAction(dragon)) {
            return "committed-action";
        }
        if (choice.priority() < sourcePriority) {
            return null;
        }
        if (context.gameTime() < targetCommittedUntil) {
            return "commitment-window";
        }
        LivingEntity candidate = DragonTargetingHelper.combatTarget(choice.target());
        if (!dragon.getVision().recognizes(candidate)) {
            return "candidate-unseen";
        }
        if (!context.memories().get(DragonMemories.TARGET_VISIBLE).orElse(true)) {
            return null;
        }
        double currentDistance = dragon.distanceTo(current);
        double candidateDistance = dragon.distanceTo(candidate);
        return candidateDistance <= currentDistance * 0.75D && currentDistance - candidateDistance >= 4.0D
                ? null : "no-meaningful-improvement";
    }

    protected boolean suppressesTargetRetention(DragonBrainContext<T> context) {
        return false;
    }

    protected boolean retainsVisibleTargetThroughNavigationFailure(DragonBrainContext<T> context,
                                                                   LivingEntity target,
                                                                   String source,
                                                                   String reason) {
        return false;
    }

    protected void prepareTargetChange(T dragon,
                                       @Nullable LivingEntity oldTarget,
                                       LivingEntity newTarget,
                                       String oldSource,
                                       String newSource) {
    }

    protected void targetChanged(T dragon,
                                 @Nullable LivingEntity oldTarget,
                                 LivingEntity newTarget,
                                 String oldSource,
                                 String newSource) {
    }

    protected void targetCleared(T dragon, @Nullable LivingEntity oldTarget, String oldSource) {
    }

    protected Map<String, String> additionalDebugDetails() {
        return Map.of();
    }

    protected final TargetChoice targetChoice(LivingEntity target, String source) {
        return targetChoice(target, source, 0);
    }

    protected final TargetChoice targetChoice(LivingEntity target, String source, int priority) {
        return new TargetChoice(target, source, priority);
    }

    @Nullable
    private TargetChoice findProjectileThreat(DragonBrainContext<T> context) {
        DragonAwarenessMemory awareness = DragonAwarenessMemory.get(context.dragon());
        UUID sourceUuid = awareness.projectileThreatSource(context.gameTime());
        if (sourceUuid == null) {
            return null;
        }
        Entity sourceEntity = context.level().getEntity(sourceUuid);
        if (!(sourceEntity instanceof LivingEntity source)
                || !isUsableTarget(context.dragon(), source)) {
            awareness.consumeProjectileThreat(sourceUuid);
            return null;
        }
        return context.dragon().getVision().recognizes(source)
                ? targetChoice(source, PROJECTILE_THREAT_SOURCE, PROJECTILE_THREAT_PRIORITY) : null;
    }

    @Nullable
    private TargetChoice findDraconianSwarmTarget(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        double range = Math.max(32.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        double rangeSqr = range * range;
        LivingEntity current = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (current instanceof AbstractDraconianSwarmEntity
                && isUsableTarget(dragon, current)
                && dragon.distanceToSqr(current) <= rangeSqr) {
            return targetChoice(current, DRACONIAN_SWARM_SOURCE, DRACONIAN_SWARM_PRIORITY);
        }

        if (draconianSwarmPollCooldown > 0) {
            draconianSwarmPollCooldown--;
            return null;
        }
        draconianSwarmPollCooldown = DRACONIAN_SWARM_POLL_INTERVAL_TICKS;

        List<AbstractDraconianSwarmEntity> candidates = context.level().getEntitiesOfClass(
                AbstractDraconianSwarmEntity.class,
                dragon.getBoundingBox().inflate(range),
                candidate -> isUsableTarget(dragon, candidate)
                        && dragon.distanceToSqr(candidate) <= rangeSqr
                        && dragon.getVision().recognizes(candidate)
        );
        return candidates.stream()
                .min(Comparator.comparingDouble(dragon::distanceToSqr))
                .map(target -> targetChoice(
                        target,
                        DRACONIAN_SWARM_SOURCE,
                        DRACONIAN_SWARM_PRIORITY
                ))
                .orElse(null);
    }

    private void setTarget(DragonBrainContext<T> context, TargetChoice choice) {
        LivingEntity target = choice.target();
        String newSource = choice.source();
        int newPriority = choice.priority();
        T dragon = context.dragon();
        LivingEntity oldTarget = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        String oldSource = source;
        prepareTargetChange(dragon, oldTarget, target, oldSource, newSource);
        dragon.setBrainTarget(target);
        target = dragon.getTarget();
        if (target == null) {
            clearTarget(context);
            return;
        }
        boolean changed = oldTarget != target || !oldSource.equals(newSource);
        source = newSource;
        sourcePriority = newPriority;
        context.memories().set(DragonMemories.ATTACK_TARGET, target);
        if (oldTarget != target) {
            targetCommittedUntil = context.gameTime() + Math.max(0, targetCommitmentTicks(dragon));
            DragonSensoryObservation investigation = context.memories()
                    .get(DragonMemories.INVESTIGATION_TARGET)
                    .orElse(null);
            boolean investigationMatchesTarget = investigation != null
                    && target.getUUID().equals(investigation.sourceUuid());
            if (!investigationMatchesTarget) {
                context.memories().erase(DragonMemories.INVESTIGATION_TARGET);
            }
            context.memories().erase(DragonMemories.HEARD_TARGET);
            DragonPerception.refreshTargetVisibility(dragon.getBrain(), dragon, context.gameTime());
        }
        rememberChoiceEvidence(context, target, choice.observation());
        syncTarget(context, target);
        if (changed) {
            if (DragonPathDebugTracker.observingDecisions(dragon)) {
                dragon.combatManager.recordAiDecision("target", "selected:" + newSource
                        + ":" + targetDecision + ":from=" + (oldTarget == null ? -1 : oldTarget.getId()));
            }
            targetChanged(dragon, oldTarget, target, oldSource, newSource);
        }
    }

    private void syncTarget(DragonBrainContext<T> context, LivingEntity target) {
        T dragon = context.dragon();
        if (dragon.getTarget() != target) {
            dragon.setBrainTarget(target);
        }
        if (dragon instanceof DragonAirCombatSettingsProvider provider) {
            context.memories().set(
                    DragonMemories.TARGET_AIRBORNE,
                    DragonTargetingHelper.isTargetAirborne(
                            target,
                            provider.getAiTargetAirborneHeight(target)
                    ) && !DragonTargetingHelper.isMovementAnchorInWater(target)
            );
        } else {
            context.memories().erase(DragonMemories.TARGET_AIRBORNE);
        }
    }

    private void clearTarget(DragonBrainContext<T> context) {
        clearTarget(context, true);
    }

    private void clearTarget(DragonBrainContext<T> context, boolean rememberEvidence) {
        T dragon = context.dragon();
        LivingEntity oldTarget = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        LivingEntity entityTarget = dragon.getTarget();
        String oldSource = source;
        LivingEntity clearedTarget = oldTarget != null ? oldTarget : entityTarget;
        if (entityTarget == null && "none".equals(oldSource) && dragon.isTargetValid(oldTarget)
                && DragonTargetMemory.shouldPreserveCompatibilityTarget(context.memories(), oldTarget, context.gameTime())) {
            return;
        }
        if (clearedTarget != null) {
            targetDecision = "cleared:" + oldSource;
            dragon.combatManager.recordAiDecision("target", targetDecision);
        }
        if (rememberEvidence && isUsableTarget(dragon, clearedTarget)) {
            rememberTargetEvidence(context, clearedTarget);
        }
        source = "none";
        sourcePriority = Integer.MAX_VALUE;
        lastAssignedTarget = null;
        targetCommittedUntil = 0L;
        DragonTargetLifecycle.clearCombatTarget(context.memories(), dragon, false);
        if (oldTarget != null || !"none".equals(oldSource)) {
            targetCleared(dragon, oldTarget, oldSource);
        }
    }

    private void abandonTarget(DragonBrainContext<T> context,
                               LivingEntity target,
                               String reason) {
        pursuitSafety.recordAbandonment(context.gameTime(), target, reason);
        DragonTargetMemory.finishSearch(context.dragon(), target.getUUID(), context.gameTime());
        if (context.observingDecisions()) {
            context.dragon().combatManager.recordAiDecision("target", "abandoned:" + reason);
        }
        clearTarget(context, false);
        targetDecision = "abandoned:" + reason;
        if (context.memories().get(DragonMemories.INVESTIGATION_TARGET)
                .filter(lead -> target.getUUID().equals(lead.sourceUuid())).isPresent()) {
            context.memories().erase(DragonMemories.INVESTIGATION_TARGET);
        }
        context.memories().erase(DragonMemories.WALK_TARGET);
        context.memories().erase(DragonMemories.PATH);
        context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        context.memories().erase(DragonMemories.GROUND_ROUTE_ABANDONED);
        context.memories().erase(DragonMemories.TACTICAL_LANDING_POSITION);
        context.memories().erase(DragonMemories.TACTICAL_COMMITMENT);
        context.dragon().getAIMovement().stopAndClearAllMovement();
    }

    public final String getPursuitDebugSummary() {
        return pursuitSafety.debugSummary();
    }

    private void rememberTargetEvidence(DragonBrainContext<T> context, LivingEntity target) {
        DragonSensoryObservation lastSeen = context.memories()
                .get(DragonMemories.LAST_SEEN_TARGET)
                .filter(observation -> target.getUUID().equals(observation.sourceUuid()))
                .orElse(null);
        DragonSensoryObservation heard = context.memories()
                .get(DragonMemories.HEARD_TARGET)
                .filter(observation -> target.getUUID().equals(observation.sourceUuid()))
                .orElse(null);
        DragonSensoryObservation freshest = lastSeen;
        if (heard != null && (freshest == null || heard.observedAt() > freshest.observedAt())) {
            freshest = heard;
        }
        if (freshest != null) {
            DragonInvestigation.remember(context.dragon(), freshest);
        }
    }

    @Override
    public final Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("source", source);
        details.put("priority", sourcePriority == Integer.MAX_VALUE ? "none" : Integer.toString(sourcePriority));
        details.put("commitment_ticks", Long.toString(Math.max(0L, targetCommittedUntil - lastEvaluationAt)));
        details.put("target_decision", targetDecision);
        details.put("pursuit", pursuitSafety.stateDebugSummary());
        details.put("abandoned", pursuitSafety.abandonedDebugSummary());
        details.put("remembered_attackers", Integer.toString(recentAttackerCount));
        details.putAll(additionalDebugDetails());
        return Map.copyOf(details);
    }

    protected record TargetChoice(LivingEntity target, String source, int priority,
                                   @Nullable DragonSensoryObservation observation) {
        protected TargetChoice(LivingEntity target, String source, int priority) {
            this(target, source, priority, null);
        }
    }
}
