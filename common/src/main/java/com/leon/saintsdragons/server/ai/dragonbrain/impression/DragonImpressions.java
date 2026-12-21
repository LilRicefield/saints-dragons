package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonAwarenessMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVision;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.interfaces.PackMember;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class DragonImpressions {
    private static final int CAPACITY = 24;
    private static final long FORGET_UNSEEN_TICKS = 20L * 30L;
    private static final long MAX_OBSERVATION_GAP = 40L;
    private static final long PENDING_HURT_TICKS = 20L;
    private static final float FORGET_BELOW = 0.02F;
    private static final float HURT_FLOOR = 0.25F;
    private static final float NOTICE_FLOOR = 0.05F;
    private static final long NOTICE_HOLD_TICKS = 40L;
    private static final long SIGHT_GAP_TICKS = 40L;
    private static final long GLANCE_TICKS = 160L;
    private static final String SAVE_KEY = "DragonImpressions";

    private final DragonEntity dragon;
    private final DragonImpressionProfile profile;
    private final Map<UUID, DragonImpression> known = new LinkedHashMap<>();
    private final Map<UUID, Long> lastSighted = new HashMap<>();
    private final Map<UUID, Long> sightedSince = new HashMap<>();
    private @Nullable PendingHurt pendingHurt;
    private long nextObservationAt = Long.MIN_VALUE;
    private long lastObservationAt = Long.MIN_VALUE;
    private @Nullable LivingEntity watched;
    private @Nullable Vec3 watchedPosition;
    private @Nullable LivingEntity noticed;
    private float noticedScore;
    private @Nullable LivingEntity held;
    private @Nullable Vec3 heldPosition;
    private long heldUntil = Long.MIN_VALUE;

    public DragonImpressions(DragonEntity dragon, DragonImpressionProfile profile) {
        this.dragon = dragon;
        this.profile = profile;
    }

    private record PendingHurt(UUID attacker, int hurtTick, long at, float severity, float damageTaken, boolean projectile) {
    }

    public record Fear(LivingEntity entity, DragonImpression impression, DragonEvidence cause) {
    }

    public DragonImpressionProfile profile() {
        return profile;
    }

    public void tick() {
        if (!(dragon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (pendingHurt != null && now - pendingHurt.at() > PENDING_HURT_TICKS) pendingHurt = null;
        if (now < nextObservationAt || profile == DragonImpressionProfile.ENCOUNTERS && known.isEmpty()) return;
        long elapsed = lastObservationAt == Long.MIN_VALUE ? profile.observationInterval()
                : Math.min(MAX_OBSERVATION_GAP, now - lastObservationAt);
        lastObservationAt = now;
        nextObservationAt = now + profile.observationInterval();
        if (profile == DragonImpressionProfile.ENCOUNTERS) {
            tickEncounterImpressions(level, now);
            return;
        }
        for (DragonImpression impression : known.values()) impression.decay(now, profile);
        noticed = null;
        noticedScore = 0.0F;
        LivingEntity glance = null;
        double glanceDistance = Double.MAX_VALUE;
        for (DragonVision.Observation seen : dragon.getVision().recentObservations()) {
            if (!(level.getEntity(seen.uuid()) instanceof LivingEntity living) || !regards(living)
                    || !dragon.getVision().recognizes(living)) continue;
            double distance = dragon.distanceToSqr(living);
            double range = profile.range(living.getType());
            if (distance <= range * range) observe(living, elapsed, now);
            if (newlySighted(living, now) && !DragonDemeanor.isCalm(living) && distance < glanceDistance) {
                glance = living;
                glanceDistance = distance;
            }
        }
        lastSighted.values().removeIf(at -> now - at > SIGHT_GAP_TICKS);
        sightedSince.keySet().retainAll(lastSighted.keySet());
        prune(now);
        if (noticedScore >= NOTICE_FLOOR || glance != null) {
            held = noticedScore >= NOTICE_FLOOR ? noticed : glance;
            heldPosition = held.getEyePosition();
            heldUntil = now + NOTICE_HOLD_TICKS;
        } else if (held != null && now >= heldUntil) {
            held = null;
            heldPosition = null;
        } else if (held != null && dragon.getVision().recognizes(held)) {
            heldPosition = held.getEyePosition();
        }
        Fear wary = strongest(level, profile.waryLine());
        watched = wary != null ? wary.entity() : held;
        watchedPosition = wary != null ? wary.entity().getEyePosition() : heldPosition;
    }

    private void tickEncounterImpressions(ServerLevel level, long now) {
        watched = null;
        watchedPosition = null;
        float strongest = 0.0F;
        double range = profile.noticeRange();
        for (DragonImpression impression : known.values()) {
            impression.decay(now, profile);
            if (!(level.getEntity(impression.id()) instanceof LivingEntity living)
                    || !dragon.getVision().recognizes(living) || dragon.distanceToSqr(living) > range * range) continue;
            impression.track(living.position(), now);
            impression.noteDemeanor(dragon.distanceTo(living), 0.0F);
            float threat = impression.threat(profile);
            if (threat >= profile.waryLine() && threat > strongest && !dragon.isAlly(living)) {
                watched = living;
                watchedPosition = living.getEyePosition();
                strongest = threat;
            }
        }
        prune(now);
    }

    private boolean newlySighted(LivingEntity living, long now) {
        Long last = lastSighted.put(living.getUUID(), now);
        if (last == null || now - last > SIGHT_GAP_TICKS) {
            boolean familiar = DragonAwarenessMemory.get(dragon).isFamiliar(living.getUUID(), living.getType(), now);
            sightedSince.put(living.getUUID(), familiar ? now - GLANCE_TICKS : now);
        }
        return now - sightedSince.getOrDefault(living.getUUID(), now) < GLANCE_TICKS;
    }

    private boolean regards(LivingEntity living) {
        return known.containsKey(living.getUUID()) || living instanceof Player || profile.instinct(living.getType()) != null;
    }

    private boolean safePresence(LivingEntity living) {
        return dragon.isSafeImpressionPresence(living);
    }

    private void observe(LivingEntity living, long elapsed, long now) {
        DragonImpression impression = impression(living, now);
        boolean tracked = impression.lastPositionAt() != Long.MIN_VALUE
                && now - impression.lastPositionAt() <= MAX_OBSERVATION_GAP;
        DragonDemeanor demeanor = DragonDemeanor.read(dragon, living, tracked ? impression.lastPosition() : null,
                tracked ? Math.max(1L, now - impression.lastPositionAt()) : 1L);
        impression.track(living.position(), now);
        boolean safe = safePresence(living);
        DragonImpressionProfile.Instinct instinct = profile.instinct(living.getType());
        if (!safe && instinct != null && demeanor.distance() <= instinct.range()) {
            impression.holdAlarm(instinct.dread(), DragonEvidence.DREAD, now);
        }
        float nearness = (float) Mth.clamp(1.0D - demeanor.distance() / profile.noticeRange(), 0.0D, 1.0D);
        float wariness = 1.0F + impression.grudge();
        float push = safe ? 0.0F : demeanor.pushiness();
        impression.noteDemeanor(demeanor.distance(), push);
        float crowding = !safe && !demeanor.calm() && demeanor.distance() < profile.personalSpace()
                ? (float) (1.0D - demeanor.distance() / profile.personalSpace()) : 0.0F;
        if (push > 0.0F) {
            impression.raiseAlarm(profile.approachAlarm() * push * nearness * wariness * elapsed,
                    DragonEvidence.APPROACHED, now);
        } else if (crowding > 0.0F) {
            impression.raiseAlarm(profile.crowdAlarm() * crowding * wariness * elapsed, DragonEvidence.CROWDED, now);
        } else if (demeanor.calm() && nearness > 0.0F) {
            impression.raiseTrust(profile.calmTrust() * elapsed, profile.calmTrustCap(), DragonEvidence.CALM, now);
        }
        float attention = Math.max(push * nearness, crowding);
        if (attention > noticedScore) {
            noticedScore = attention;
            noticed = living;
        }
    }

    public @Nullable Fear mostFeared() {
        return dragon.level() instanceof ServerLevel level ? strongest(level, profile.fearLine()) : null;
    }

    public @Nullable Fear mostFeared(Predicate<LivingEntity> allowed) {
        return dragon.level() instanceof ServerLevel level ? strongest(level, profile.fearLine(), allowed) : null;
    }

    public @Nullable LivingEntity watched() {
        return watched != null && watched.isAlive() && !watched.isRemoved()
                && watched.level() == dragon.level() ? watched : null;
    }

    public @Nullable Vec3 watchedPosition() {
        return watched() == null ? null : watchedPosition;
    }

    private @Nullable Fear strongest(ServerLevel level, float line) {
        return strongest(level, line, entity -> true);
    }

    private @Nullable Fear strongest(ServerLevel level, float line, Predicate<LivingEntity> allowed) {
        Fear worst = null;
        float most = 0.0F;
        for (DragonImpression impression : known.values()) {
            float threat = impression.threat(profile);
            if (impression.seenAt() != lastObservationAt || threat < line || threat <= most) continue;
            if (!(level.getEntity(impression.id()) instanceof LivingEntity living) || !living.isAlive()) continue;
            if (!allowed.test(living)) continue;
            if (safePresence(living) && impression.cause(profile) != DragonEvidence.HURT) continue;
            worst = new Fear(living, impression, impression.cause(profile));
            most = threat;
        }
        return worst;
    }

    public DragonState stanceOf(Entity entity) {
        DragonImpression impression = known.get(entity.getUUID());
        return impression == null ? DragonState.NEUTRAL : impression.stance(profile);
    }

    public float trustOf(Entity entity) {
        DragonImpression impression = known.get(entity.getUUID());
        return impression == null ? 0.0F : impression.trust();
    }

    public void noteCombatContact(LivingEntity opponent, long now) {
        UUID id = opponent.getUUID();
        if (pendingHurt != null && pendingHurt.attacker().equals(id)
                && dragon.getLastHurtByMob() == opponent && dragon.getLastHurtByMobTimestamp() == pendingHurt.hurtTick()
                && now - pendingHurt.at() <= PENDING_HURT_TICKS && dragon.canTarget(opponent)) {
            dragon.getEncounters().recordHurt(id, pendingHurt.projectile(), pendingHurt.severity(),
                    pendingHurt.damageTaken(), pendingHurt.hurtTick(), pendingHurt.at());
            if (profile == DragonImpressionProfile.ENCOUNTERS) {
                recordHurtImpression(opponent, pendingHurt.severity(), pendingHurt.projectile(), pendingHurt.at());
            }
            impression(opponent, now).rememberOpponent(now);
            pendingHurt = null;
        }
        dragon.getEncounters().noteCombatContact(id, now);
        DragonImpression impression = known.get(id);
        if (impression != null) impression.noteCombatContact(now);
    }

    public void rememberEvent(LivingEntity actor, DragonEvidence kind, @Nullable UUID affected) {
        if (!(dragon.level() instanceof ServerLevel) || actor.level() != dragon.level()) return;
        long now = dragon.level().getGameTime();
        impression(actor, now).recordEvent(kind, now, affected);
    }

    public @Nullable DragonImpression.Event recentEvent(UUID actor, DragonEvidence kind, long withinTicks) {
        DragonImpression impression = known.get(actor);
        return impression == null ? null : impression.recentEvent(kind, dragon.level().getGameTime(), withinTicks);
    }

    public @Nullable DragonImpression.Event latestEvent(DragonEvidence kind, long withinTicks) {
        long now = dragon.level().getGameTime();
        DragonImpression.Event latest = null;
        for (DragonImpression impression : known.values()) {
            DragonImpression.Event event = impression.recentEvent(kind, now, withinTicks);
            if (event != null && (latest == null || event.at() > latest.at())) latest = event;
        }
        return latest;
    }

    public boolean remembersEnemy(UUID id) {
        DragonImpression impression = known.get(id);
        return impression != null && impression.isRememberedEnemy(dragon.level().getGameTime());
    }

    public boolean recognizesPastAggressor(UUID id) {
        DragonImpression impression = known.get(id);
        return impression != null && (impression.isRememberedEnemy(dragon.level().getGameTime())
                || impression.grudge() >= profile.waryLine());
    }

    public @Nullable LivingEntity recognizedEnemy(ServerLevel level, Predicate<LivingEntity> eligible) {
        LivingEntity best = null;
        float strongest = -1.0F;
        long now = level.getGameTime();
        for (DragonImpression impression : known.values()) {
            if (!impression.isRememberedEnemy(now) || impression.grudge() <= strongest) continue;
            if (level.getEntity(impression.id()) instanceof LivingEntity living
                    && dragon.getVision().recognizes(living) && eligible.test(living)) {
                best = living;
                strongest = impression.grudge();
            }
        }
        return best;
    }

    public void recordHurt(LivingEntity attacker, float amount, float damageTaken, boolean projectile) {
        if (attacker == dragon || !(dragon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        float severity = Mth.clamp(amount / Math.max(1.0F, dragon.getMaxHealth() * 0.25F), HURT_FLOOR, 1.0F);
        pendingHurt = null;
        if (!dragon.isAlly(attacker) && !dragon.isOwnedBy(attacker)) {
            DragonAwarenessMemory.get(dragon).rememberHarm(attacker.getUUID(), attacker.getType(), severity, now);
            dragon.getRestComponent().attacked(now);
        }
        if (attacker instanceof Player player && !player.isCreative() && !player.isSpectator()
                && dragon instanceof PackMember<?> member && !dragon.isTame() && !dragon.isBaby()
                && !dragon.isOrderedToSit() && dragon.getCommand() != 1) {
            recordPackWitnesses(level, member, player, severity, now);
        }
        if (dragon.canTarget(attacker)) {
            impression(attacker, now).rememberOpponent(now);
            dragon.getEncounters().recordHurt(attacker.getUUID(), projectile, severity, damageTaken, dragon.tickCount, now);
        } else {
            if (!dragon.isAlly(attacker)) {
                pendingHurt = new PendingHurt(attacker.getUUID(), dragon.tickCount, now, severity, damageTaken, projectile);
            }
            if (profile == DragonImpressionProfile.ENCOUNTERS) return;
        }
        recordHurtImpression(attacker, severity, projectile, now);
    }

    private void recordPackWitnesses(ServerLevel level, PackMember<?> member, Player attacker, float severity, long now) {
        double radius = member.getPackSearchRadius();
        for (DragonEntity witness : level.getEntitiesOfClass(DragonEntity.class, dragon.getBoundingBox().inflate(radius),
                other -> other instanceof PackMember<?> packmate && packmate.canParticipateInPack() && packmate.sharesPackWith(dragon))) {
            if (witness.distanceToSqr(dragon) > radius * radius || witness.isAlly(attacker)
                    || !witness.getVision().witnessesAttack(attacker, dragon)) continue;
            DragonImpressions memory = witness.getImpressions();
            DragonImpression impression = memory.impression(attacker, now);
            impression.decay(now, memory.profile);
            impression.rememberPackmateHurt(severity, memory.profile.hurtGrudge(), now, dragon.getUUID());
        }
    }

    private void recordHurtImpression(LivingEntity attacker, float severity, boolean projectile, long now) {
        DragonImpression impression = impression(attacker, now);
        impression.decay(now, profile);
        impression.holdAlarm(profile.hurtAlarm(), DragonEvidence.HURT, now);
        impression.rememberHurt(severity, profile.hurtGrudge(), projectile, now, dragon.getUUID());
        impression.loseTrust(profile.hurtTrustLoss());
        impression.resetFeedings();
    }

    public void recordStartle(LivingEntity startler) {
        long now = dragon.level().getGameTime();
        DragonImpression impression = impression(startler, now);
        impression.decay(now, profile);
        impression.holdAlarm(profile.fearLine(), DragonEvidence.STARTLED, now);
        rememberEvent(startler, DragonEvidence.STARTLED, dragon.getUUID());
    }

    public void recordFeeding(LivingEntity feeder) {
        long now = dragon.level().getGameTime();
        DragonImpression impression = impression(feeder, now);
        impression.decay(now, profile);
        impression.recordFeeding(now);
        rememberEvent(feeder, DragonEvidence.FED, dragon.getUUID());
        impression.raiseTrust(profile.feedTrust(), 1.0F, DragonEvidence.FED, now);
        if (feeder instanceof Player) {
            dragon.keepFromDespawning();
        }
    }

    public int recentFeedings(@Nullable UUID id, long window) {
        DragonImpression impression = id == null ? null : known.get(id);
        return impression == null ? 0 : impression.recentFeedings(dragon.level().getGameTime(), window);
    }

    public long lastFedAt(UUID id) {
        DragonImpression impression = known.get(id);
        return impression == null ? Long.MIN_VALUE : impression.lastFedAt();
    }

    public void resetFeedings(@Nullable UUID id) {
        DragonImpression impression = id == null ? null : known.get(id);
        if (impression != null) impression.resetFeedings();
    }

    public void restoreFeedings(UUID id, EntityType<?> type, int count, long fedAt) {
        long now = dragon.level().getGameTime();
        DragonImpression impression = known.computeIfAbsent(id,
                key -> new DragonImpression(key, BuiltInRegistries.ENTITY_TYPE.getKey(type), now));
        impression.decay(now, profile);
        impression.restoreFeedings(count, fedAt);
        if (count > 0 && fedAt != Long.MIN_VALUE) impression.recordEvent(DragonEvidence.FED, fedAt, dragon.getUUID());
        impression.raiseTrust(profile.feedTrust() * count, 1.0F, DragonEvidence.FED, fedAt);
        impression.decay(now, profile);
    }

    private DragonImpression impression(LivingEntity entity, long now) {
        return known.computeIfAbsent(entity.getUUID(),
                id -> new DragonImpression(id, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), now));
    }

    private void prune(long now) {
        known.values().removeIf(impression -> !impression.isLasting(now) && impression.alarm() < FORGET_BELOW
                && (impression.seenAt() == Long.MIN_VALUE || now - impression.seenAt() > FORGET_UNSEEN_TICKS));
        while (known.size() > CAPACITY) {
            UUID weakest = known.values().stream()
                    .min(Comparator.comparing((DragonImpression entry) -> entry.isRememberedEnemy(now))
                            .thenComparing(entry -> entry.isLasting(now))
                            .thenComparing(entry -> entry.seenAt() != Long.MIN_VALUE && entry.seenAt() == lastObservationAt)
                            .thenComparingDouble(DragonImpression::salience))
                    .orElseThrow().id();
            known.remove(weakest);
        }
    }

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        long now = dragon.level().getGameTime();
        for (DragonImpression impression : known.values()) {
            if (impression.isLasting(now)) list.add(impression.save(now));
        }
        if (!list.isEmpty()) tag.put(SAVE_KEY, list);
        else tag.remove(SAVE_KEY);
    }

    public void load(CompoundTag tag) {
        known.clear();
        pendingHurt = null;
        watched = noticed = held = null;
        watchedPosition = heldPosition = null;
        lastSighted.clear();
        sightedSince.clear();
        nextObservationAt = lastObservationAt = heldUntil = Long.MIN_VALUE;
        ListTag list = tag.getList(SAVE_KEY, Tag.TAG_COMPOUND);
        long now = dragon.level().getGameTime();
        for (int i = 0; i < list.size(); i++) {
            DragonImpression impression = DragonImpression.load(list.getCompound(i), dragon.getUUID());
            if (impression != null) {
                impression.decay(now, profile);
                known.put(impression.id(), impression);
            }
        }
        prune(now);
        for (DragonImpression impression : known.values()) {
            impression.restoreEncounter(dragon.getEncounters(), now);
        }
    }

    public String debugSummary() {
        if (known.isEmpty() || !(dragon.level() instanceof ServerLevel level)) return "none";
        long now = level.getGameTime();
        LivingEntity current = watched();
        String watching = current == null ? "" : "watching=" + current.getName().getString() + "; ";
        DragonImpression.Event witness = latestEvent(DragonEvidence.HURT_PACKMATE, DragonImpression.EVENT_MEMORY_TICKS);
        String pack = witness == null ? "" : "; witnessed=hurt_packmate attacker=" + witness.actor()
                + " victim=" + witness.affected() + " age=" + (now - witness.at()) + "t";
        return watching + known.values().stream()
                .sorted(Comparator.comparingDouble(impression -> -impression.salience()))
                .limit(3)
                .map(impression -> describe(level, impression, now))
                .collect(Collectors.joining("; ")) + pack;
    }

    private String describe(ServerLevel level, DragonImpression impression, long now) {
        Entity entity = level.getEntity(impression.id());
        String name = entity == null ? impression.type().getPath() : entity.getName().getString();
        long causeAt = impression.causeAt(profile);
        String age = causeAt == Long.MIN_VALUE ? "" : " " + Math.max(0L, now - causeAt) / 20L + "s";
        boolean inSight = impression.seenAt() == lastObservationAt && impression.lastDistance() >= 0.0D;
        String sight = inSight ? String.format(Locale.ROOT, " d=%.1f p=%.2f", impression.lastDistance(), impression.lastPush())
                : " unseen";
        String fed = impression.feedings() > 0 ? " f=" + impression.feedings() : "";
        return String.format(Locale.ROOT, "%s %s (%s%s) a=%.2f g=%.2f t=%.2f encounters=%d hostileMemory=%dt%s%s", name,
                impression.stance(profile).label(), impression.cause(profile).label(), age,
                impression.alarm(), impression.grudge(), impression.trust(), impression.hostileEncounters(),
                impression.opponentMemoryRemaining(now), sight, fed);
    }
}
