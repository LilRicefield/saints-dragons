package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public final class DragonKindMemory {
    public static final int CAPACITY = 16;
    public static final float FAMILIAR = 0.6F;
    public static final float WARY = 0.2F;
    private static final float LESSON = 0.25F;
    private static final float EXTINCTION = 0.05F;
    private static final float HARM_BASE = 0.2F;
    private static final float HARM_PER_SEVERITY = 0.4F;
    private static final float DISHABITUATION = 0.5F;
    private static final float FORGET_BELOW = 0.05F;
    private static final long EXPOSURE_GRACE_TICKS = 20L * 60L;
    private static final long FAMILIARITY_HALF_LIFE_TICKS = 24000L * 8L;
    private static final long WARINESS_HALF_LIFE_TICKS = 24000L * 5L;
    private static final String SAVE_KEY = "DragonKindMemory";

    private final Map<EntityType<?>, Kind> kinds = new LinkedHashMap<>();

    public void exposed(@Nullable EntityType<?> type, long now) {
        Kind kind = settled(type, now);
        if (kind != null) kind.seenAt = Math.max(kind.seenAt, now);
    }

    public void learnHarmless(@Nullable EntityType<?> type, long now) {
        if (!tracks(type)) return;
        Kind kind = kind(type, now);
        kind.familiarity = Math.min(1.0F, kind.familiarity + LESSON * (1.0F - kind.wariness));
        kind.wariness = Math.max(0.0F, kind.wariness - EXTINCTION);
        trim(type, now);
    }

    public void harm(@Nullable EntityType<?> type, float severity, long now) {
        if (!tracks(type)) return;
        Kind kind = kind(type, now);
        kind.wariness = Math.min(1.0F, kind.wariness + HARM_BASE + HARM_PER_SEVERITY * Mth.clamp(severity, 0.0F, 1.0F));
        kind.familiarity *= DISHABITUATION;
        trim(type, now);
    }

    public boolean isFamiliar(@Nullable EntityType<?> type, long now) {
        Kind kind = settled(type, now);
        return kind != null && kind.familiarity >= FAMILIAR && kind.wariness < WARY;
    }

    public boolean isWary(@Nullable EntityType<?> type, long now) {
        return wariness(type, now) >= WARY;
    }

    public float wariness(@Nullable EntityType<?> type, long now) {
        Kind kind = settled(type, now);
        return kind == null ? 0.0F : kind.wariness;
    }

    public float familiarity(@Nullable EntityType<?> type, long now) {
        Kind kind = settled(type, now);
        return kind == null ? 0.0F : kind.familiarity;
    }

    public int size() {
        return kinds.size();
    }

    public void clear() {
        kinds.clear();
    }

    public String summary(long now, int limit) {
        if (kinds.isEmpty()) return "none";
        return kinds.entrySet().stream()
                .map(entry -> Map.<EntityType<?>, Kind>entry(entry.getKey(), entry.getValue().preview(now)))
                .sorted(Comparator.comparingDouble((Map.Entry<EntityType<?>, Kind> entry) -> -entry.getValue().significance()))
                .limit(limit)
                .map(entry -> String.format(Locale.ROOT, "%s f=%.2f w=%.2f",
                        BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()).getPath(),
                        entry.getValue().familiarity, entry.getValue().wariness))
                .collect(Collectors.joining(", "));
    }

    public void save(CompoundTag tag, long now) {
        ListTag list = new ListTag();
        for (Map.Entry<EntityType<?>, Kind> entry : kinds.entrySet()) {
            Kind kind = entry.getValue();
            kind.settle(now);
            if (kind.forgotten()) continue;
            CompoundTag saved = new CompoundTag();
            saved.putString("Type", BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()).toString());
            saved.putFloat("Familiarity", kind.familiarity);
            saved.putFloat("Wariness", kind.wariness);
            saved.putLong("SeenAt", kind.seenAt);
            saved.putLong("DecayedAt", kind.decayedAt);
            list.add(saved);
        }
        if (list.isEmpty()) tag.remove(SAVE_KEY);
        else tag.put(SAVE_KEY, list);
    }

    public void load(CompoundTag tag, long now) {
        kinds.clear();
        ListTag list = tag.getList(SAVE_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag saved = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(saved.getString("Type"));
            EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (!tracks(type) || kinds.containsKey(type)) continue;
            Kind kind = new Kind(Math.min(now, saved.getLong("SeenAt")));
            kind.decayedAt = Math.max(kind.seenAt, Math.min(now, saved.getLong("DecayedAt")));
            kind.familiarity = finite(saved.getFloat("Familiarity"));
            kind.wariness = finite(saved.getFloat("Wariness"));
            kind.settle(now);
            kinds.put(type, kind);
        }
        trim(null, now);
    }

    private static float finite(float value) {
        return Float.isFinite(value) ? Mth.clamp(value, 0.0F, 1.0F) : 0.0F;
    }

    private static boolean tracks(@Nullable EntityType<?> type) {
        return type != null && type != EntityType.PLAYER;
    }

    private Kind kind(EntityType<?> type, long now) {
        Kind kind = kinds.computeIfAbsent(type, ignored -> new Kind(now));
        kind.settle(now);
        kind.seenAt = Math.max(kind.seenAt, now);
        return kind;
    }

    private @Nullable Kind settled(@Nullable EntityType<?> type, long now) {
        Kind kind = type == null ? null : kinds.get(type);
        if (kind != null) kind.settle(now);
        return kind;
    }

    private void trim(@Nullable EntityType<?> keep, long now) {
        // Eviction must use current values even when nobody is inspecting this dragon.
        for (Kind kind : kinds.values()) kind.settle(now);
        kinds.entrySet().removeIf(entry -> entry.getKey() != keep && entry.getValue().forgotten());
        while (kinds.size() > CAPACITY) {
            EntityType<?> weakest = kinds.entrySet().stream()
                    .filter(entry -> entry.getKey() != keep)
                    .min(Comparator.comparingDouble((Map.Entry<EntityType<?>, Kind> entry) -> entry.getValue().significance())
                            .thenComparingLong(entry -> entry.getValue().seenAt))
                    .orElseThrow().getKey();
            kinds.remove(weakest);
        }
    }

    private static float halve(long ticks, long halfLife) {
        return (float) Math.pow(0.5D, (double) ticks / halfLife);
    }

    private static final class Kind {
        private float familiarity;
        private float wariness;
        private long seenAt;
        private long decayedAt;

        private Kind(long now) {
            this.seenAt = now;
            this.decayedAt = now;
        }

        private Kind preview(long now) {
            Kind copy = new Kind(decayedAt);
            copy.seenAt = seenAt;
            copy.familiarity = familiarity;
            copy.wariness = wariness;
            copy.settle(now);
            return copy;
        }

        private void settle(long now) {
            if (now <= decayedAt) return;
            long absentFrom = Math.max(decayedAt, seenAt + EXPOSURE_GRACE_TICKS);
            if (now > absentFrom) familiarity *= halve(now - absentFrom, FAMILIARITY_HALF_LIFE_TICKS);
            wariness *= halve(now - decayedAt, WARINESS_HALF_LIFE_TICKS);
            decayedAt = now;
        }

        private boolean forgotten() {
            return familiarity < FORGET_BELOW && wariness < FORGET_BELOW;
        }

        private float significance() {
            return Math.max(familiarity, wariness * 2.0F);
        }
    }
}
