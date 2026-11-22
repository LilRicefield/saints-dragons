package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonEncounterMemory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.UUID;

public final class DragonImpression {
    static final int EVENT_MEMORY_TICKS = 18 * 60 * 20;
    private static final float LASTING = 0.02F;

    public record Event(UUID actor, long at, @Nullable UUID affected) {
    }

    private final UUID id;
    private final ResourceLocation type;
    private float alarm;
    private float grudge;
    private float trust;
    private int hostileEncounters;
    private float encounterSeverity;
    private long lastHurtAt = Long.MIN_VALUE;
    private long lastCombatContactAt = Long.MIN_VALUE;
    private boolean projectileHurt;
    private long hostileUntil = Long.MIN_VALUE;
    private final EnumMap<DragonEvidence, Event> events = new EnumMap<>(DragonEvidence.class);
    private int feedings;
    private long lastFedAt = Long.MIN_VALUE;
    private long updatedAt;
    private long seenAt = Long.MIN_VALUE;
    private @Nullable Vec3 lastPosition;
    private long lastPositionAt = Long.MIN_VALUE;
    private DragonEvidence alarmCause = DragonEvidence.APPROACHED;
    private DragonEvidence grudgeCause = DragonEvidence.HURT;
    private DragonEvidence trustCause = DragonEvidence.CALM;
    private long alarmAt = Long.MIN_VALUE;
    private long grudgeAt = Long.MIN_VALUE;
    private long trustAt = Long.MIN_VALUE;
    private double lastDistance = -1.0D;
    private float lastPush;

    DragonImpression(UUID id, ResourceLocation type, long now) {
        this.id = id;
        this.type = type;
        this.updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public ResourceLocation type() {
        return type;
    }

    public float alarm() {
        return alarm;
    }

    public float grudge() {
        return grudge;
    }

    public float trust() {
        return trust;
    }

    public long seenAt() {
        return seenAt;
    }

    public long lastFedAt() {
        return lastFedAt;
    }

    public int feedings() {
        return feedings;
    }

    public double lastDistance() {
        return lastDistance;
    }

    public float lastPush() {
        return lastPush;
    }

    public int recentFeedings(long now, long window) {
        return lastFedAt != Long.MIN_VALUE && now - lastFedAt < window ? feedings : 0;
    }

    public float threat(DragonImpressionProfile profile) {
        return Math.max(alarm * (1.0F - trust * profile.trustShield()), grudge);
    }

    public DragonState stance(DragonImpressionProfile profile) {
        float threat = threat(profile);
        if (threat >= profile.fearLine()) return DragonState.AFRAID;
        if (threat >= profile.waryLine()) return DragonState.WARY;
        if (trust >= profile.trustLine()) return DragonState.TRUSTING;
        return DragonState.NEUTRAL;
    }

    public DragonEvidence cause(DragonImpressionProfile profile) {
        float shielded = alarm * (1.0F - trust * profile.trustShield());
        if (grudge > LASTING && grudge >= shielded) return grudgeCause;
        if (shielded >= profile.waryLine() || shielded > trust) return alarmCause;
        return trustCause;
    }

    public long causeAt(DragonImpressionProfile profile) {
        DragonEvidence cause = cause(profile);
        return cause == grudgeCause && grudge > LASTING ? grudgeAt : cause == alarmCause ? alarmAt : trustAt;
    }

    @Nullable Vec3 lastPosition() {
        return lastPosition;
    }

    long lastPositionAt() {
        return lastPositionAt;
    }

    void track(Vec3 position, long now) {
        lastPosition = position;
        lastPositionAt = now;
        seenAt = now;
    }

    void noteDemeanor(double distance, float push) {
        lastDistance = distance;
        lastPush = push;
    }

    void decay(long now, DragonImpressionProfile profile) {
        if (lastFedAt != Long.MIN_VALUE && now - lastFedAt >= profile.feedingMemoryTicks()) {
            resetFeedings();
        }
        long elapsed = now - updatedAt;
        if (elapsed <= 0) return;
        alarm *= retained(elapsed, profile.alarmHalfLife());
        grudge *= retained(elapsed, profile.grudgeHalfLife());
        trust *= retained(elapsed, profile.trustHalfLife());
        updatedAt = now;
    }

    void raiseAlarm(float amount, DragonEvidence cause, long now) {
        if (amount <= 0.0F) return;
        alarm = Mth.clamp(alarm + amount, 0.0F, 1.0F);
        alarmCause = cause;
        alarmAt = now;
    }

    void holdAlarm(float floor, DragonEvidence cause, long now) {
        if (floor <= alarm) return;
        alarm = Mth.clamp(floor, 0.0F, 1.0F);
        alarmCause = cause;
        alarmAt = now;
    }

    boolean isRememberedEnemy(long now) {
        return now < hostileUntil || hostileEncounters >= 2 && grudge >= 0.20F;
    }

    void rememberOpponent(long now) {
        hostileUntil = Math.max(hostileUntil, now + EVENT_MEMORY_TICKS);
    }

    void recordEvent(DragonEvidence kind, long now, @Nullable UUID affected) {
        Event previous = events.get(kind);
        if (previous == null || previous.at() <= now) events.put(kind, new Event(id, now, affected));
    }

    long opponentMemoryRemaining(long now) {
        return hostileUntil > now ? hostileUntil - now : 0L;
    }

    @Nullable Event recentEvent(DragonEvidence kind, long now, long window) {
        Event event = events.get(kind);
        return event != null && event.at() <= now && now - event.at() < Math.min(window, EVENT_MEMORY_TICKS)
                ? event : null;
    }

    int hostileEncounters() {
        return hostileEncounters;
    }

    void noteCombatContact(long now) {
        if (isRememberedEnemy(now)) rememberOpponent(now);
        if (lastCombatContactAt != Long.MIN_VALUE && now - lastCombatContactAt < DragonEncounterMemory.RETENTION_TICKS) {
            lastCombatContactAt = now;
        }
    }

    void restoreEncounter(DragonEncounterMemory encounters, long now) {
        if (lastHurtAt != Long.MIN_VALUE && lastHurtAt <= lastCombatContactAt && lastCombatContactAt <= now
                && now - lastCombatContactAt < DragonEncounterMemory.RETENTION_TICKS) {
            encounters.recordHurt(id, projectileHurt, encounterSeverity, 0.0F, -1, lastCombatContactAt);
        }
    }

    void rememberHurt(float severity, float weight, boolean projectile, long now, UUID victim) {
        scoreHostileEvent(DragonEvidence.HURT, severity, weight, now, victim);
        lastHurtAt = lastCombatContactAt = now;
        projectileHurt = projectile;
    }

    void rememberPackmateHurt(float severity, float weight, long now, UUID victim) {
        scoreHostileEvent(DragonEvidence.HURT_PACKMATE, severity * 0.5F, weight, now, victim);
        rememberOpponent(now);
    }

    private void scoreHostileEvent(DragonEvidence kind, float severity, float weight, long now, UUID victim) {
        if ((lastCombatContactAt == Long.MIN_VALUE || now - lastCombatContactAt >= DragonEncounterMemory.RETENTION_TICKS)
                && recentEvent(DragonEvidence.HURT_PACKMATE, now, DragonEncounterMemory.RETENTION_TICKS) == null) {
            hostileEncounters = grudge <= LASTING ? 1 : Math.min(255, hostileEncounters + 1);
            encounterSeverity = 0.0F;
        }
        recordEvent(kind, now, victim);
        raiseGrudge(weight * Math.max(0.0F, severity - encounterSeverity), kind, now);
        encounterSeverity = Math.max(encounterSeverity, severity);
    }

    private void raiseGrudge(float amount, DragonEvidence cause, long now) {
        if (amount <= 0.0F) return;
        grudge = Mth.clamp(grudge + amount, 0.0F, 1.0F);
        grudgeCause = cause;
        grudgeAt = now;
    }

    void raiseTrust(float amount, float cap, DragonEvidence cause, long now) {
        if (amount <= 0.0F || trust >= cap) return;
        trust = Math.min(cap, trust + amount);
        trustCause = cause;
        trustAt = now;
    }

    void loseTrust(float amount) {
        trust = Math.max(0.0F, trust - amount);
    }

    void recordFeeding(long now) {
        feedings++;
        lastFedAt = now;
    }

    void resetFeedings() {
        feedings = 0;
        lastFedAt = Long.MIN_VALUE;
    }

    void restoreFeedings(int count, long fedAt) {
        feedings = Math.max(feedings, count);
        lastFedAt = Math.max(lastFedAt, fedAt);
    }

    boolean isLasting(long now) {
        if (grudge > LASTING || trust > LASTING || now < hostileUntil) return true;
        for (Event event : events.values()) {
            if (event.at() <= now && now - event.at() < EVENT_MEMORY_TICKS) return true;
        }
        return false;
    }

    float salience() {
        return Math.max(alarm, Math.max(grudge, trust));
    }

    private static float retained(long elapsed, int halfLife) {
        return halfLife <= 0 ? 0.0F : (float) Math.pow(0.5D, (double) elapsed / halfLife);
    }

    CompoundTag save(long now) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Type", type.toString());
        tag.putFloat("Grudge", grudge);
        tag.putInt("HostileEncounters", hostileEncounters);
        tag.putFloat("EncounterSeverity", encounterSeverity);
        tag.putLong("LastHurtAt", lastHurtAt);
        tag.putLong("LastCombatContactAt", lastCombatContactAt);
        tag.putBoolean("ProjectileHurt", projectileHurt);
        tag.putLong("HostileUntil", hostileUntil);
        CompoundTag recent = new CompoundTag();
        events.forEach((kind, event) -> {
            if (recentEvent(kind, now, EVENT_MEMORY_TICKS) == null) return;
            CompoundTag entry = new CompoundTag();
            entry.putLong("At", event.at());
            if (event.affected() != null) entry.putUUID("Affected", event.affected());
            recent.put(kind.name(), entry);
        });
        if (!recent.isEmpty()) tag.put("RecentEvents", recent);
        tag.putFloat("Trust", trust);
        tag.putInt("Feedings", feedings);
        tag.putLong("LastFedAt", lastFedAt);
        tag.putLong("UpdatedAt", updatedAt);
        tag.putString("GrudgeCause", grudgeCause.name());
        tag.putString("TrustCause", trustCause.name());
        tag.putLong("GrudgeAt", grudgeAt);
        tag.putLong("TrustAt", trustAt);
        return tag;
    }

    static @Nullable DragonImpression load(CompoundTag tag, UUID observer) {
        if (!tag.hasUUID("Id")) return null;
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("Type"));
        DragonImpression impression = new DragonImpression(tag.getUUID("Id"),
                type == null ? BuiltInRegistries.ENTITY_TYPE.getDefaultKey() : type, tag.getLong("UpdatedAt"));
        impression.grudge = Mth.clamp(tag.getFloat("Grudge"), 0.0F, 1.0F);
        impression.hostileEncounters = tag.contains("HostileEncounters") ? Mth.clamp(tag.getInt("HostileEncounters"), 0, 255)
                : impression.grudge > LASTING ? 1 : 0;
        impression.encounterSeverity = Mth.clamp(tag.getFloat("EncounterSeverity"), 0.0F, 1.0F);
        if (tag.contains("LastHurtAt")) {
            impression.lastHurtAt = tag.getLong("LastHurtAt");
        } else if (DragonEvidence.HURT.name().equals(tag.getString("GrudgeCause")) && tag.contains("GrudgeAt")) {
            impression.lastHurtAt = tag.getLong("GrudgeAt");
        }
        impression.lastCombatContactAt = tag.contains("LastCombatContactAt") ? tag.getLong("LastCombatContactAt") : impression.lastHurtAt;
        impression.projectileHurt = tag.getBoolean("ProjectileHurt");
        impression.hostileUntil = tag.contains("HostileUntil") ? tag.getLong("HostileUntil")
                : impression.lastHurtAt != Long.MIN_VALUE ? impression.lastCombatContactAt + EVENT_MEMORY_TICKS : Long.MIN_VALUE;
        CompoundTag recent = tag.getCompound("RecentEvents");
        for (DragonEvidence kind : DragonEvidence.values()) {
            CompoundTag entry = recent.getCompound(kind.name());
            if (entry.contains("At")) {
                impression.recordEvent(kind, entry.getLong("At"), entry.hasUUID("Affected") ? entry.getUUID("Affected") : null);
            }
        }
        impression.trust = Mth.clamp(tag.getFloat("Trust"), 0.0F, 1.0F);
        impression.feedings = Math.max(0, tag.getInt("Feedings"));
        impression.lastFedAt = tag.contains("LastFedAt") ? tag.getLong("LastFedAt") : Long.MIN_VALUE;
        if (!tag.contains("HostileUntil")) {
            if (impression.lastHurtAt != Long.MIN_VALUE) impression.recordEvent(DragonEvidence.HURT, impression.lastHurtAt, observer);
            if (impression.lastFedAt != Long.MIN_VALUE) impression.recordEvent(DragonEvidence.FED, impression.lastFedAt, observer);
        }
        impression.grudgeCause = evidence(tag.getString("GrudgeCause"), DragonEvidence.HURT);
        impression.trustCause = evidence(tag.getString("TrustCause"), DragonEvidence.CALM);
        impression.grudgeAt = tag.contains("GrudgeAt") ? tag.getLong("GrudgeAt") : Long.MIN_VALUE;
        impression.trustAt = tag.contains("TrustAt") ? tag.getLong("TrustAt") : Long.MIN_VALUE;
        return impression;
    }

    private static DragonEvidence evidence(String name, DragonEvidence fallback) {
        for (DragonEvidence evidence : DragonEvidence.values()) {
            if (evidence.name().equals(name)) return evidence;
        }
        return fallback;
    }
}
