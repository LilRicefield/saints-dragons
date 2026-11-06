package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVision;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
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

    public record Fear(LivingEntity entity, DragonImpression impression, DragonEvidence cause) {
    }

    public DragonImpressionProfile profile() {
        return profile;
    }

    public void tick() {
        if (!(dragon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (now < nextObservationAt) return;
        long elapsed = lastObservationAt == Long.MIN_VALUE ? profile.observationInterval()
                : Math.min(MAX_OBSERVATION_GAP, now - lastObservationAt);
        lastObservationAt = now;
        nextObservationAt = now + profile.observationInterval();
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

    private boolean newlySighted(LivingEntity living, long now) {
        Long last = lastSighted.put(living.getUUID(), now);
        if (last == null || now - last > SIGHT_GAP_TICKS) sightedSince.put(living.getUUID(), now);
        return now - sightedSince.getOrDefault(living.getUUID(), now) < GLANCE_TICKS;
    }

    private boolean regards(LivingEntity living) {
        return living instanceof Player || profile.instinct(living.getType()) != null
                || known.containsKey(living.getUUID());
    }

    private boolean safePresence(LivingEntity living) {
        return dragon instanceof DragonImpressionKeeper keeper && keeper.isSafeImpressionPresence(living);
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

    public void recordHurt(LivingEntity attacker, float amount) {
        if (attacker == dragon || !(dragon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        DragonImpression impression = impression(attacker, now);
        impression.decay(now, profile);
        float severity = Mth.clamp(amount / Math.max(1.0F, dragon.getMaxHealth() * 0.25F), HURT_FLOOR, 1.0F);
        impression.holdAlarm(profile.hurtAlarm(), DragonEvidence.HURT, now);
        impression.raiseGrudge(profile.hurtGrudge() * severity, DragonEvidence.HURT, now);
        impression.loseTrust(profile.hurtTrustLoss());
        impression.resetFeedings();
    }

    public void recordStartle(LivingEntity startler) {
        long now = dragon.level().getGameTime();
        DragonImpression impression = impression(startler, now);
        impression.decay(now, profile);
        impression.holdAlarm(profile.fearLine(), DragonEvidence.STARTLED, now);
    }

    public void recordFeeding(LivingEntity feeder) {
        long now = dragon.level().getGameTime();
        DragonImpression impression = impression(feeder, now);
        impression.decay(now, profile);
        impression.recordFeeding(now);
        impression.raiseTrust(profile.feedTrust(), 1.0F, DragonEvidence.FED, now);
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
        impression.raiseTrust(profile.feedTrust() * count, 1.0F, DragonEvidence.FED, fedAt);
        impression.decay(now, profile);
    }

    private DragonImpression impression(LivingEntity entity, long now) {
        return known.computeIfAbsent(entity.getUUID(),
                id -> new DragonImpression(id, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), now));
    }

    private void prune(long now) {
        known.values().removeIf(impression -> !impression.isLasting() && impression.alarm() < FORGET_BELOW
                && (impression.seenAt() == Long.MIN_VALUE || now - impression.seenAt() > FORGET_UNSEEN_TICKS));
        while (known.size() > CAPACITY) {
            UUID weakest = known.values().stream()
                    .filter(impression -> impression.seenAt() != lastObservationAt)
                    .min(Comparator.comparingDouble(DragonImpression::salience))
                    .map(DragonImpression::id)
                    .orElse(known.keySet().iterator().next());
            known.remove(weakest);
        }
    }

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (DragonImpression impression : known.values()) {
            if (impression.isLasting()) list.add(impression.save());
        }
        tag.put(SAVE_KEY, list);
    }

    public void load(CompoundTag tag) {
        known.clear();
        watched = noticed = held = null;
        watchedPosition = heldPosition = null;
        lastSighted.clear();
        sightedSince.clear();
        nextObservationAt = lastObservationAt = heldUntil = Long.MIN_VALUE;
        ListTag list = tag.getList(SAVE_KEY, Tag.TAG_COMPOUND);
        long now = dragon.level().getGameTime();
        for (int i = 0; i < list.size(); i++) {
            DragonImpression impression = DragonImpression.load(list.getCompound(i));
            if (impression != null) {
                impression.decay(now, profile);
                known.put(impression.id(), impression);
            }
        }
    }

    public String debugSummary() {
        if (known.isEmpty() || !(dragon.level() instanceof ServerLevel level)) return "none";
        long now = level.getGameTime();
        LivingEntity current = watched();
        String watching = current == null ? "" : "watching=" + current.getName().getString() + "; ";
        return watching + known.values().stream()
                .sorted(Comparator.comparingDouble(impression -> -impression.salience()))
                .limit(3)
                .map(impression -> describe(level, impression, now))
                .collect(Collectors.joining("; "));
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
        return String.format(Locale.ROOT, "%s %s (%s%s) a=%.2f g=%.2f t=%.2f%s%s", name,
                impression.stance(profile).label(), impression.cause(profile).label(), age,
                impression.alarm(), impression.grudge(), impression.trust(), sight, fed);
    }
}
