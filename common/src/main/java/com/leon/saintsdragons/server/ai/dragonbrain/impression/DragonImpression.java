package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class DragonImpression {
    private static final float LASTING = 0.02F;

    private final UUID id;
    private final ResourceLocation type;
    private float alarm;
    private float grudge;
    private float trust;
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

    void raiseGrudge(float amount, DragonEvidence cause, long now) {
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

    boolean isLasting() {
        return grudge > LASTING || trust > LASTING;
    }

    float salience() {
        return Math.max(alarm, Math.max(grudge, trust));
    }

    private static float retained(long elapsed, int halfLife) {
        return halfLife <= 0 ? 0.0F : (float) Math.pow(0.5D, (double) elapsed / halfLife);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Type", type.toString());
        tag.putFloat("Grudge", grudge);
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

    static @Nullable DragonImpression load(CompoundTag tag) {
        if (!tag.hasUUID("Id")) return null;
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("Type"));
        DragonImpression impression = new DragonImpression(tag.getUUID("Id"),
                type == null ? BuiltInRegistries.ENTITY_TYPE.getDefaultKey() : type, tag.getLong("UpdatedAt"));
        impression.grudge = Mth.clamp(tag.getFloat("Grudge"), 0.0F, 1.0F);
        impression.trust = Mth.clamp(tag.getFloat("Trust"), 0.0F, 1.0F);
        impression.feedings = Math.max(0, tag.getInt("Feedings"));
        impression.lastFedAt = tag.contains("LastFedAt") ? tag.getLong("LastFedAt") : Long.MIN_VALUE;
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
