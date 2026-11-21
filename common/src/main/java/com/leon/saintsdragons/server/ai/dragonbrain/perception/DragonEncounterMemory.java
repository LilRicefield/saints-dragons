package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.UUID;

public final class DragonEncounterMemory {
    public static final int RETENTION_TICKS = 20 * 90;
    private static final int LEAD_TICKS = 20 * 12;
    private static final int CAPACITY = 8;
    private final LinkedHashMap<UUID, Encounter> attackers = new LinkedHashMap<>();

    public void recordHurt(UUID id, boolean projectile, float severity, int hurtTick, long now) {
        Encounter encounter = attackers.remove(id);
        if (encounter == null || now - encounter.lastContactAt >= RETENTION_TICKS) encounter = new Encounter(id);
        encounter.projectile = projectile;
        encounter.severity = Math.max(severity, encounter.severity);
        encounter.hurtTick = hurtTick;
        encounter.lastContactAt = now;
        attackers.put(id, encounter);
        if (attackers.size() > CAPACITY) {
            Encounter oldest = attackers.values().stream().min(Comparator.comparingLong(e -> e.lastContactAt)).orElseThrow();
            attackers.remove(oldest.id());
        }
    }

    public @Nullable Encounter get(@Nullable UUID id, long now) {
        Encounter encounter = attackers.get(id);
        return encounter != null && now - encounter.lastContactAt < RETENTION_TICKS ? encounter : null;
    }

    public void noteCombatContact(UUID id, long now) {
        Encounter encounter = get(id, now);
        if (encounter != null) encounter.lastContactAt = now;
    }

    public Collection<Encounter> recent(long now) {
        attackers.values().removeIf(encounter -> now - encounter.lastContactAt >= RETENTION_TICKS);
        return attackers.values();
    }

    public void clear() {
        attackers.clear();
    }

    public static final class Encounter {
        private final UUID id;
        private long lastContactAt;
        private int hurtTick;
        private float severity;
        private boolean projectile;
        private @Nullable DragonSensoryObservation sight;
        private @Nullable DragonSensoryObservation sound;
        private Vec3 sightHeading = Vec3.ZERO;
        private Vec3 soundHeading = Vec3.ZERO;
        private long searchedThrough = Long.MIN_VALUE;

        private Encounter(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return id;
        }

        public int hurtTick() {
            return hurtTick;
        }

        public boolean projectile() {
            return projectile;
        }

        public double priority(long now) {
            return severity + 1.0D - (double)(now - lastContactAt) / RETENTION_TICKS;
        }

        public void see(Vec3 position, long now) {
            if (sight != null && sight.observedAt() >= now) return;
            sightHeading = sight == null ? Vec3.ZERO
                    : DragonTargetTrack.observedHeading(sight.position(), sight.observedAt(), position, now);
            sight = new DragonSensoryObservation(position, id, DragonSensoryObservation.Kind.SIGHT, 1.0F, now);
        }

        public void hear(DragonSensoryObservation observation, DragonSoundTrack track) {
            if (track.steps() < 2 || sound != null && observation.observedAt() <= sound.observedAt()) return;
            sound = new DragonSensoryObservation(track.estimate(), id, observation.kind(),
                    observation.confidence(), observation.observedAt());
            Vec3 forward = track.velocity().multiply(1.0D, 0.0D, 1.0D);
            soundHeading = forward.lengthSqr() >= 0.0025D ? forward.normalize() : Vec3.ZERO;
        }

        public @Nullable DragonSensoryObservation searchLead(long now) {
            DragonSensoryObservation latest = sound != null && (sight == null || sound.observedAt() > sight.observedAt())
                    ? sound : sight;
            return latest != null && latest.observedAt() > searchedThrough && now - latest.observedAt() < LEAD_TICKS
                    ? latest : null;
        }

        public Vec3 heading(DragonSensoryObservation lead) {
            if (lead.kind() == DragonSensoryObservation.Kind.SIGHT && sight != null
                    && Math.abs(lead.observedAt() - sight.observedAt()) <= 4L) return sightHeading;
            if (sound != null && sound.kind() == lead.kind()
                    && Math.abs(lead.observedAt() - sound.observedAt()) <= 4L) return soundHeading;
            return Vec3.ZERO;
        }

        public void searched(long observedAt) {
            searchedThrough = Math.max(searchedThrough, observedAt);
        }
    }
}
