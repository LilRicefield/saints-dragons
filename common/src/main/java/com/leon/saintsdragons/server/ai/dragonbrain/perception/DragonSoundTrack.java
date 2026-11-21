package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public record DragonSoundTrack(UUID sourceUuid, DragonSensoryObservation.Kind kind, Vec3 estimate, Vec3 velocity, int steps, double uncertainty, long updatedAt) {
    public Vec3 predict(long gameTime, int leadTicks, double maxLead) {
        double ticks = Math.max(0L, gameTime - updatedAt) + Math.max(0, leadTicks);
        Vec3 lead = velocity.scale(ticks);
        double length = lead.length();
        return length > maxLead ? estimate.add(lead.scale(maxLead / length)) : estimate.add(lead);
    }
}
