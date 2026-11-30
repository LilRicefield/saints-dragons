package com.leon.saintsdragons.server.ai.dragonbrain.learning;

import com.leon.saintsdragons.server.debug.DragonCombatDebug;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatDecisionSupport;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatFlightState;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.UUID;

public final class DragonCombatLearning {
    private static final int COAST_TICKS = 10;
    private static final int MAX_SPECIES = 8;
    private static final int STRIKE_WINDOW_TICKS = 2;
    private static final int MIN_RESPONSE_WINDUP_TICKS = 6;
    private static final double TARGET_HALF_LIFE_TICKS = 600.0D;
    private static final double SPECIES_HALF_LIFE_TICKS = 6000.0D;
    private static final double OWN_EVIDENCE = 4.0D;
    private static final double SPECIES_CONFIDENCE_SCALE = 0.75D;
    private static final double FLANK_EVIDENCE = 4.0D;

    public enum Attack { BEAM, BREATH, PROJECTILE, MELEE }
    public enum Response { NONE, CLOSE, RETREAT, LEFT, RIGHT }
    public enum Outcome { COMPLETED, RESPONSE_ONLY, BLOCKED, CANCELLED }

    public record Profile(Attack primaryAttack, int sampleTicks, int memoryTicks, int maximumTargets,
                          double maximumObservedSpeed, double maximumPredictionTicks, double maximumLead) {
        public Profile {
            if (primaryAttack == null || sampleTicks < 1 || memoryTicks < sampleTicks || maximumTargets < 1
                    || !Double.isFinite(maximumObservedSpeed) || maximumObservedSpeed <= 0
                    || !Double.isFinite(maximumPredictionTicks) || maximumPredictionTicks < 0
                    || !Double.isFinite(maximumLead) || maximumLead < 0) {
                throw new IllegalArgumentException("Invalid combat learning profile");
            }
        }

        public static Profile standard() { return standard(Attack.BEAM); }

        public static Profile standard(Attack attack) { return new Profile(attack, 2, 1200, 8, 6.0D, 8.0D, 12.0D); }
    }

    public record Expectation(Response response, double confidence, int observations,
                              double successRate, int outcomes, double predictionAccuracy, int predictions) {
        private static final Expectation UNKNOWN = new Expectation(Response.NONE, 0, 0, 0.5D, 0, 0.5D, 0);

        public double spacingBonus() {
            return response == Response.CLOSE ? 8.0D * confidence : 0.0D;
        }

        public double attackWeight() {
            return outcomes < 3 ? 1.0D : Mth.clamp(0.8D + successRate * 0.4D, 0.8D, 1.2D);
        }

        private static Expectation blend(Expectation own, Expectation kind) {
            // Hit/miss evidence from quick attacks says nothing about this target's response to a tell.
            double responseWeight = targetWeight(own.observations(), kind.observations());
            double outcomeWeight = targetWeight(own.outcomes(), kind.outcomes());
            double predictionWeight = targetWeight(own.predictions(), kind.predictions());
            double ownConfidence = own.confidence() * responseWeight;
            double kindConfidence = kind.confidence() * (1.0D - responseWeight) * SPECIES_CONFIDENCE_SCALE;
            return new Expectation(ownConfidence >= kindConfidence ? own.response() : kind.response(),
                    Math.max(ownConfidence, kindConfidence),
                    responseWeight == 1.0D ? own.observations() : Math.max(own.observations(), kind.observations()),
                    Mth.lerp(outcomeWeight, kind.successRate(), own.successRate()),
                    outcomeWeight == 1.0D ? own.outcomes() : Math.max(own.outcomes(), kind.outcomes()),
                    Mth.lerp(predictionWeight, kind.predictionAccuracy(), own.predictionAccuracy()),
                    predictionWeight == 1.0D ? own.predictions() : Math.max(own.predictions(), kind.predictions()));
        }

        private static double targetWeight(int targetSamples, int speciesSamples) {
            return speciesSamples == 0 ? 1.0D : Math.min(1.0D, targetSamples / OWN_EVIDENCE);
        }
    }

    private final DragonEntity dragon;
    private final Profile profile;
    private final LinkedHashMap<UUID, TargetMemory> targets = new LinkedHashMap<>(8, 0.75F, true);
    private final LinkedHashMap<EntityType<?>, SpeciesMemory> species = new LinkedHashMap<>(8, 0.75F, true);
    private UUID currentTarget;
    private boolean visible;
    private long lastTick = Long.MIN_VALUE;
    private int lastStrikeSeen = Integer.MIN_VALUE;
    private long nextToken;
    private Trial trial;
    private final LinkedHashMap<Long, PendingResult> pendingResults = new LinkedHashMap<>();
    private String lastResult = "none";

    public DragonCombatLearning(DragonEntity dragon, Profile profile) {
        this.dragon = dragon;
        this.profile = profile;
    }

    private long now() { return dragon.level().getGameTime(); }

    public Attack primaryAttack() { return profile.primaryAttack(); }

    private boolean available() {
        return !dragon.level().isClientSide && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isOrderedToSit()
                && !dragon.isSleeping() && !dragon.isSleepTransitioning()
                && (!(dragon instanceof DragonCombatLearner learner) || learner.canLearnCombat());
    }

    public void observe(@Nullable LivingEntity target, boolean canSee) {
        long now = now();
        if (now == lastTick) return;
        lastTick = now;
        targets.values().removeIf(memory -> now - memory.lastSeen > profile.memoryTicks());
        if (!available()) {
            clear();
            return;
        }
        observeStrike(now);
        for (var iterator = pendingResults.values().iterator(); iterator.hasNext();) {
            PendingResult pending = iterator.next();
            if (!canSee || target == null || target != dragon.getTarget()
                    || !pending.trial.target.equals(target.getUUID())) pending.trial.obscured = true;
            if (now >= pending.deadline) {
                iterator.remove();
                finishTrial(pending.trial, pending.outcome);
            }
        }
        if (target == null || target != dragon.getTarget() || !dragon.isTargetValid(target)) {
            stopTracking();
            return;
        }
        UUID id = target.getUUID();
        if (!id.equals(currentTarget)) {
            stopTracking();
            currentTarget = id;
        }
        visible = canSee;
        TargetMemory memory = visible ? remember(target, now) : targets.get(id);
        if (!visible) {
            if (trial != null) trial.obscured = true;
            if (memory != null && memory.track.sampleTick != Long.MIN_VALUE
                    && now - memory.track.sampleTick > COAST_TICKS) memory.track.resetMotion();
            return;
        }
        Track track = memory.track;
        if (trial != null && !trial.released && target.hurtTime > 0) trial.responseConfounded = true;
        if (track.sampleTick != Long.MIN_VALUE && now - track.sampleTick < profile.sampleTicks()) return;

        var anchor = DragonTargetingHelper.movementAnchor(target);
        // Track the combatant's hitbox; a non-living vehicle is only used to detect mount changes.
        Vec3 observed = target.getBoundingBox().getCenter();
        if (!finite(observed)) {
            stopTracking();
            track.resetMotion();
            track.movementAnchor = null;
            return;
        }
        boolean anchorChanged = !anchor.getUUID().equals(track.movementAnchor);
        if (anchorChanged) {
            if (trial != null) finishAttack(trial.token, Outcome.CANCELLED);
            pendingResults.values().forEach(pending -> pending.trial.obscured = true);
            track.resetMotion();
            track.movementAnchor = anchor.getUUID();
        }
        long elapsed = track.sampleTick == Long.MIN_VALUE ? 0 : now - track.sampleTick;
        if (track.position == null || elapsed > COAST_TICKS) {
            if (trial != null) trial.obscured = true;
            track.resetMotion();
        } else {
            Vec3 measured = observed.subtract(track.position).scale(1.0D / Math.max(1, elapsed));
            if (measured.length() > profile.maximumObservedSpeed()) {
                if (trial != null) finishAttack(trial.token, Outcome.CANCELLED);
                pendingResults.values().forEach(pending -> pending.trial.obscured = true);
                track.resetMotion();
            } else {
                double error = measured.subtract(track.velocity).length();
                double agreement = 1.0D - Mth.clamp(error / (0.15D + measured.length()), 0, 1);
                track.motionConfidence = track.samples < 2 ? 0 : Mth.lerp(0.4D, track.motionConfidence, agreement);
                track.velocity = track.samples < 2 ? measured : track.velocity.lerp(measured, 0.65D);
            }
        }
        track.position = observed;
        track.sampleTick = now;
        track.samples = Math.min(track.samples + 1, 100);
        if (trial != null && !trial.released && !trial.obscured) {
            trial.lastPosition = observed;
            trial.lastObservation = now;
            if (now - trial.startedAt >= trial.windupTicks) captureResponse(trial);
        }
    }

    private TargetMemory remember(LivingEntity target, long now) {
        TargetMemory memory = targets.computeIfAbsent(target.getUUID(), ignored -> new TargetMemory());
        memory.lastSeen = now;
        while (targets.size() > profile.maximumTargets()) targets.remove(targets.keySet().iterator().next());
        speciesFor(target.getType());
        return memory;
    }

    private SpeciesMemory speciesFor(EntityType<?> type) {
        SpeciesMemory memory = species.computeIfAbsent(type, ignored -> new SpeciesMemory());
        while (species.size() > MAX_SPECIES) species.remove(species.keySet().iterator().next());
        return memory;
    }

    private void observeStrike(long now) {
        LivingEntity attacker = dragon.getLastHurtByMob();
        int struckAt = dragon.getLastHurtByMobTimestamp();
        if (attacker == null || struckAt == lastStrikeSeen) return;
        lastStrikeSeen = struckAt;
        if (dragon.tickCount - struckAt > STRIKE_WINDOW_TICKS || !attacker.isAlive()
                || attacker.level() != dragon.level()) return;
        Vec3 forward = Vec3.directionFromRotation(dragon.getXRot(), dragon.getYHeadRot()).normalize();
        boolean behind = !dragon.getVisionProfile().contains(dragon.getEyePosition(), forward,
                attacker.getBoundingBox().getCenter(), false);
        speciesFor(attacker.getType()).strike(now, behind);
    }

    private @Nullable Track currentTrack() {
        TargetMemory memory = currentTarget == null ? null : targets.get(currentTarget);
        return memory == null ? null : memory.track;
    }

    public boolean hasVisibleObservation(LivingEntity target) {
        Track track = currentTrack();
        return available() && visible && target != null && target == dragon.getTarget()
                && target.isAlive() && target.level() == dragon.level() && lastTick == now()
                && target.getUUID().equals(currentTarget) && track != null && track.position != null
                && track.sampleTick != Long.MIN_VALUE && now() - track.sampleTick <= profile.sampleTicks();
    }

    public @Nullable Vec3 predictCenter(LivingEntity target, double ticksAhead, double maximumLead) {
        if (!hasVisibleObservation(target) || !Double.isFinite(ticksAhead) || !Double.isFinite(maximumLead)) return null;
        Track track = currentTrack();
        // Sampling and confidence limit reaction speed. Extrapolate only observations already seen.
        double confidence = track.motionConfidence * Math.min(1.0D, track.samples / 4.0D);
        double horizon = Mth.clamp(ticksAhead, 0, profile.maximumPredictionTicks());
        Vec3 lead = track.velocity.scale((now() - track.sampleTick + horizon) * confidence);
        double limit = Math.min(profile.maximumLead(), Math.max(0, maximumLead));
        if (lead.lengthSqr() > limit * limit) lead = lead.normalize().scale(limit);
        return track.position.add(lead);
    }

    public Expectation expectation(LivingEntity target, Attack attack, boolean aerial) {
        if (!hasVisibleObservation(target)) return Expectation.UNKNOWN;
        TargetMemory memory = targets.get(currentTarget);
        Habits own = memory == null ? null : memory.habits.get(attack, aerial, false);
        SpeciesMemory kind = species.get(target.getType());
        Habits pooled = kind == null ? null : kind.habits.get(attack, aerial, false);
        return Expectation.blend(own == null ? Expectation.UNKNOWN : own.expectation(now()),
                pooled == null ? Expectation.UNKNOWN : pooled.expectation(now()));
    }

    public double flankPressure(@Nullable LivingEntity target) {
        if (target == null || !available()) return 0.0D;
        SpeciesMemory kind = species.get(target.getType());
        return kind == null ? 0.0D : kind.flankPressure(now());
    }

    public long beginAttack(Attack attack, LivingEntity target, int windupTicks) {
        if (trial != null) traceDiscarded(trial, "superseded");
        trial = null;
        Track track = currentTrack();
        if (!hasVisibleObservation(target) || track.samples < 3) return 0;
        Vec3 forward = track.position.subtract(dragon.position()).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < 1.0E-6D) return 0;
        // Quick attacks still get a trial for hit/miss scoring. Only a readable tell gets a response prediction.
        boolean aerial = dragon.isAerial();
        Expectation expected = windupTicks >= MIN_RESPONSE_WINDUP_TICKS ? expectation(target, attack, aerial) : null;
        trial = new Trial(++nextToken, currentTarget, target.getType(), attack, aerial, now(),
                Math.max(1, windupTicks), track.position, track.velocity, forward, expected);
        trial.responseConfounded = target.hurtTime > 0;
        var trace = DragonCombatDebug.get(dragon);
        if (trace != null) trace.trialStarted(dragon, trial.token, trial.target, attack.name(), trial.expected);
        return trial.token;
    }

    public void releaseAttack(long token) {
        if (!matches(token)) return;
        captureResponse(trial);
        if (!trial.released) {
            var trace = DragonCombatDebug.get(dragon);
            if (trace != null) trace.trialEvent(dragon, token, "release");
        }
        trial.released = true;
    }

    public void recordHit(long token, LivingEntity target) {
        Trial attack = findTrial(token);
        if (attack == null || target == null || !attack.target.equals(target.getUUID()) || !available()) return;
        if (!attack.hit && attack.aerial && (attack.attack == Attack.BREATH || attack.attack == Attack.PROJECTILE)) {
            DragonCombatFlightState flight = DragonCombatFlightState.get(dragon);
            if (flight != null) flight.recordRangedHit(target.getUUID());
        }
        if (!attack.hit) {
            var trace = DragonCombatDebug.get(dragon);
            if (trace != null) trace.trialEvent(dragon, token, "hit");
        }
        attack.hit = true;
    }

    public void recordContact(long token) {
        Trial attack = findTrial(token);
        if (attack != null) attack.contact = true;
    }

    public void recordContact(long token, LivingEntity target) {
        Trial attack = findTrial(token);
        if (attack != null && target != null && attack.target.equals(target.getUUID())) attack.contact = true;
    }

    public void deferAttackResult(long token, Outcome outcome, int waitTicks) {
        if (!matches(token)) return;
        captureResponse(trial);
        var trace = DragonCombatDebug.get(dragon);
        if (trace != null) trace.trialEvent(dragon, token, "awaiting-impact");
        pendingResults.put(token, new PendingResult(trial, outcome, now() + Mth.clamp(waitTicks, 1, 240)));
        trial = null;
        // A released stream or projectile can outlive its ability, including another attack starting.
        while (pendingResults.size() > 4) {
            finishAttack(pendingResults.keySet().iterator().next(), Outcome.CANCELLED);
        }
    }

    private @Nullable Trial findTrial(long token) {
        if (token == 0) return null;
        if (matches(token)) return trial;
        PendingResult pending = pendingResults.get(token);
        return pending == null ? null : pending.trial;
    }

    public void finishAttack(long token, Outcome outcome) {
        Trial ended = findTrial(token);
        if (ended == null) return;
        if (matches(token)) trial = null;
        else pendingResults.remove(token);
        finishTrial(ended, outcome);
    }

    private void finishTrial(Trial ended, Outcome outcome) {
        var trace = DragonCombatDebug.get(dragon);
        if (!available()) {
            if (trace != null) trace.result(dragon, ended.token, ended.target, "unscored", "learner inactive");
            return;
        }
        captureResponse(ended);
        if (outcome == Outcome.CANCELLED && !ended.hit) {
            lastResult = ended.attack.name().toLowerCase(Locale.ROOT) + ":cancelled";
            if (trace != null) trace.result(dragon, ended.token, ended.target, lastResult, "unscored");
            var decisions = DragonCombatDecisionSupport.get(dragon);
            if (decisions != null) decisions.attackResult(ended.target, outcome, false, false);
            return;
        }
        TargetMemory memory = targets.get(ended.target);
        SpeciesMemory kind = species.get(ended.targetType);
        if (memory == null && kind == null) {
            if (trace != null) trace.result(dragon, ended.token, ended.target, "unscored", "memory expired");
            return;
        }
        boolean learnedResponse = outcome != Outcome.CANCELLED && ended.response != null
                && !ended.obscured && !ended.responseConfounded;
        boolean scored = ended.hit || (outcome == Outcome.COMPLETED && ended.released
                && !ended.obscured && !ended.contact);
        if (memory != null) record(memory.habits.get(ended.attack, ended.aerial, true), ended, learnedResponse, scored);
        if (kind != null) record(kind.habits.get(ended.attack, ended.aerial, true), ended, learnedResponse, scored);
        var decisions = DragonCombatDecisionSupport.get(dragon);
        if (decisions != null) decisions.attackResult(ended.target, outcome, ended.hit, scored);
        lastResult = ended.attack.name().toLowerCase(Locale.ROOT) + ":"
                + (ended.hit ? "hit" : scored ? "miss" : "unscored")
                + ",end=" + outcome.name().toLowerCase(Locale.ROOT)
                + ",response=" + ended.responseSummary(learnedResponse, outcome);
        if (trace != null) trace.result(dragon, ended.token, ended.target, lastResult,
                "expected=" + (ended.expected == null ? "skipped" : ended.expected.response())
                        + " observed=" + ended.response + " learned=" + learnedResponse
                        + " observedWindupTicks=" + (ended.lastObservation - ended.startedAt)
                        + " scored=" + scored + " obscured=" + ended.obscured + " confounded=" + ended.responseConfounded
                        + " released=" + ended.released + " contact=" + ended.contact);
    }

    private void record(Habits habits, Trial ended, boolean learnedResponse, boolean scored) {
        habits.decay(now());
        if (learnedResponse) {
            habits.responses[ended.response.ordinal()]++;
            habits.observations++;
            if (ended.expected != null && ended.expected.confidence() > 0) {
                habits.predictions++;
                habits.predictionWeight++;
                if (ended.response == ended.expected.response()) habits.correctPredictions++;
            }
        }
        if (scored) {
            habits.outcomes++;
            if (ended.hit) habits.hits++;
            else habits.misses++;
        }
    }

    private boolean matches(long token) { return token != 0 && trial != null && trial.token == token; }

    private void captureResponse(Trial attack) {
        // Recent damage can force movement; do not learn that knockback as a deliberate response.
        if (attack.expected == null || attack.response != null || attack.obscured || attack.responseConfounded
                || !attack.hasObservedWindup()) return;
        double elapsed = attack.lastObservation - attack.startedAt;
        Vec3 movement = attack.lastPosition.subtract(attack.startPosition);
        Vec3 change = movement.subtract(attack.startVelocity.scale(elapsed));
        double forward = movement.dot(attack.forward);
        double forwardChange = change.dot(attack.forward);
        double side = movement.dot(attack.side);
        double sideChange = change.dot(attack.side);
        attack.response = Response.NONE;
        // Movement already underway before the tell is not automatically labelled a dodge.
        if (forward < -2.0D && forwardChange < -1.0D) attack.response = Response.CLOSE;
        else if (forward > 2.0D && forwardChange > 1.0D) attack.response = Response.RETREAT;
        else if (Math.abs(side) > 1.25D && Math.abs(sideChange) > 1.25D && side * sideChange > 0)
            attack.response = side > 0 ? Response.LEFT : Response.RIGHT;
    }

    public String debugSummary() {
        if (!available()) return "inactive";
        LivingEntity target = dragon.getTarget();
        Track track = currentTrack();
        Expectation expectation = expectation(target, primaryAttack(), dragon.isAerial());
        Expectation melee = expectation(target, Attack.MELEE, dragon.isAerial());
        Expectation projectile = expectation(target, Attack.PROJECTILE, dragon.isAerial());
        return String.format(Locale.ROOT,
                "sight=%s,samples=%d,motion=%.2f,targets=%d,species=%d,attack=%s,expected=%s:%.2f,trials=%d,success=%.2f,outcomes=%d,prediction=%.2f/%d,melee=%s:%.2f/%.2f/%d,projectile=%s:%.2f/%.2f/%d,flank=%.2f,pending=%d,last=%s",
                hasVisibleObservation(target), track == null ? 0 : track.samples,
                track == null ? 0.0D : track.motionConfidence, targets.size(), species.size(), primaryAttack(),
                expectation.response(), expectation.confidence(),
                expectation.observations(), expectation.successRate(), expectation.outcomes(),
                expectation.predictionAccuracy(), expectation.predictions(),
                melee.response(), melee.confidence(), melee.successRate(), melee.outcomes(),
                projectile.response(), projectile.confidence(), projectile.successRate(), projectile.outcomes(),
                flankPressure(target), pendingResults.size(), lastResult);
    }

    private void stopTracking() {
        if (trial != null) finishAttack(trial.token, Outcome.CANCELLED);
        currentTarget = null;
        visible = false;
        trial = null;
    }

    private void traceDiscarded(Trial discarded, String reason) {
        var trace = DragonCombatDebug.get(dragon);
        if (trace != null) trace.result(dragon, discarded.token, discarded.target, "unscored", reason);
    }

    public void clear() {
        targets.clear();
        if (!pendingResults.isEmpty()) {
            for (PendingResult pending : pendingResults.values()) traceDiscarded(pending.trial, "learner cleared");
        }
        pendingResults.clear();
        stopTracking();
        lastResult = "none";
    }

    private static boolean finite(Vec3 value) {
        return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
    }

    private record PendingResult(Trial trial, Outcome outcome, long deadline) { }

    private static final class Track {
        Vec3 position;
        Vec3 velocity = Vec3.ZERO;
        long sampleTick = Long.MIN_VALUE;
        int samples;
        double motionConfidence;
        UUID movementAnchor;

        void resetMotion() {
            position = null;
            velocity = Vec3.ZERO;
            sampleTick = Long.MIN_VALUE;
            motionConfidence = 0;
            samples = 0;
        }
    }

    private static final class TargetMemory {
        long lastSeen;
        final Track track = new Track();
        final HabitBook habits = new HabitBook(TARGET_HALF_LIFE_TICKS);
    }

    private static final class SpeciesMemory {
        final HabitBook habits = new HabitBook(SPECIES_HALF_LIFE_TICKS);
        double behind;
        double front;
        long decayedAt;

        void strike(long now, boolean fromBehind) {
            decay(now);
            if (fromBehind) behind++;
            else front++;
        }

        double flankPressure(long now) {
            decay(now);
            double total = behind + front;
            return total <= 0 ? 0.0D : behind / total * Math.min(1.0D, total / FLANK_EVIDENCE);
        }

        private void decay(long now) {
            if (now == decayedAt) return;
            double factor = Math.pow(0.5D, Math.max(0, now - decayedAt) / SPECIES_HALF_LIFE_TICKS);
            behind *= factor;
            front *= factor;
            decayedAt = now;
        }
    }

    private static final class HabitBook {
        private final double halfLife;
        private final EnumMap<Attack, Habits[]> attacks = new EnumMap<>(Attack.class);

        HabitBook(double halfLife) {
            this.halfLife = halfLife;
        }

        Habits get(Attack attack, boolean aerial, boolean create) {
            Habits[] contexts = attacks.get(attack);
            if (contexts == null && create) {
                contexts = new Habits[2];
                attacks.put(attack, contexts);
            }
            if (contexts == null) return null;
            int index = aerial ? 1 : 0;
            if (contexts[index] == null && create) contexts[index] = new Habits(halfLife);
            return contexts[index];
        }
    }

    private static final class Habits {
        final double halfLife;
        final double[] responses = new double[Response.values().length];
        int observations;
        int outcomes;
        int predictions;
        double predictionWeight;
        double correctPredictions;
        double hits;
        double misses;
        long decayedAt;

        Habits(double halfLife) {
            this.halfLife = halfLife;
        }

        void decay(long now) {
            if (now == decayedAt) return;
            double factor = Math.pow(0.5D, Math.max(0, now - decayedAt) / halfLife);
            for (int i = 0; i < responses.length; i++) responses[i] *= factor;
            hits *= factor;
            misses *= factor;
            predictionWeight *= factor;
            correctPredictions *= factor;
            decayedAt = now;
        }

        Expectation expectation(long now) {
            decay(now);
            double total = 0;
            double best = 0;
            double runnerUp = 0;
            Response response = Response.NONE;
            for (Response candidate : Response.values()) {
                double count = responses[candidate.ordinal()];
                total += count;
                if (count > best) {
                    runnerUp = best;
                    best = count;
                    response = candidate;
                } else runnerUp = Math.max(runnerUp, count);
            }
            double confidence = observations >= 3 && total >= 1.5D && best >= total * 0.6D
                    ? Math.min(0.8D, (best - runnerUp) / (total + 2.0D)) : 0;
            double accuracy = (correctPredictions + 1.0D) / (predictionWeight + 2.0D);
            confidence *= 0.5D + 0.5D * accuracy;
            return new Expectation(response, confidence, observations, (hits + 1.0D) / (hits + misses + 2.0D),
                    outcomes, accuracy, predictions);
        }
    }

    private static final class Trial {
        final long token;
        final UUID target;
        final EntityType<?> targetType;
        final Attack attack;
        final boolean aerial;
        final long startedAt;
        final int windupTicks;
        final Vec3 startPosition;
        final Vec3 startVelocity;
        final Vec3 forward;
        final Vec3 side;
        final @Nullable Expectation expected;
        Vec3 lastPosition;
        long lastObservation;
        Response response;
        boolean obscured;
        boolean responseConfounded;
        boolean released;
        boolean hit;
        boolean contact;

        Trial(long token, UUID target, EntityType<?> targetType, Attack attack, boolean aerial, long startedAt,
              int windupTicks, Vec3 position, Vec3 velocity, Vec3 forward, @Nullable Expectation expected) {
            this.token = token;
            this.target = target;
            this.targetType = targetType;
            this.attack = attack;
            this.aerial = aerial;
            this.startedAt = startedAt;
            this.windupTicks = windupTicks;
            this.startPosition = this.lastPosition = position;
            this.startVelocity = velocity;
            this.forward = forward;
            this.side = new Vec3(-forward.z, 0, forward.x);
            this.expected = expected;
            this.lastObservation = startedAt;
        }

        boolean hasObservedWindup() {
            return lastObservation - startedAt >= MIN_RESPONSE_WINDUP_TICKS;
        }

        String responseSummary(boolean learned, Outcome outcome) {
            if (learned) return response.name().toLowerCase(Locale.ROOT);
            if (expected == null) return "insufficient-windup";
            if (outcome == Outcome.CANCELLED) return "cancelled";
            if (obscured) return "obscured";
            if (responseConfounded) return "confounded";
            return hasObservedWindup() ? "unknown" : "insufficient-windup";
        }
    }
}
