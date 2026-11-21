package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record DragonImpressionProfile(
        int observationInterval,
        double noticeRange,
        double personalSpace,
        float approachAlarm,
        float crowdAlarm,
        float calmTrust,
        float calmTrustCap,
        float feedTrust,
        int feedingMemoryTicks,
        float hurtAlarm,
        float hurtGrudge,
        float hurtTrustLoss,
        float trustShield,
        int alarmHalfLife,
        int grudgeHalfLife,
        int trustHalfLife,
        float waryLine,
        float fearLine,
        float trustLine,
        List<Instinct> instincts
) {
    public static final DragonImpressionProfile ENCOUNTERS = new DragonImpressionProfile(
            10, 48.0D, 0.0D, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0,
            0.5F, 0.45F, 0.0F, 0.0F, 100, 24000, 24000,
            0.08F, 0.55F, 1.0F, List.of());

    public record Instinct(TagKey<EntityType<?>> types, float dread, double range) {
    }

    public @Nullable Instinct instinct(EntityType<?> type) {
        for (Instinct instinct : instincts) {
            if (type.is(instinct.types())) return instinct;
        }
        return null;
    }

    public double range(EntityType<?> type) {
        Instinct instinct = instinct(type);
        return instinct == null ? noticeRange : Math.max(noticeRange, instinct.range());
    }
}
