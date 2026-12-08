package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class DragonAwarenessMemory {
    private static final int MAX_FAMILIAR_SOURCES = 24;
    private static final long FAMILIARITY_FORGET_TICKS = 20L * 60L * 2L;
    private static final long PASSIVE_QUIET_RESET_TICKS = 20L * 30L;
    private static final long PRUNE_INTERVAL_TICKS = 20L * 10L;
    private static final float ATTENTION_SWITCH_MARGIN = 0.12F;
    private static final long PROJECTILE_PRESSURE_WINDOW_TICKS = 20L * 3L;
    private static final long PROJECTILE_THREAT_TICKS = 20L * 10L;
    private static final int PROJECTILE_THREAT_IMPACTS = 2;
    private static final int MAX_RECENT_PROJECTILES_PER_SOURCE = 8;
    private static final int MAX_SOUND_TRACKS = 8;
    private static final long SOUND_TRACK_FORGET_TICKS = 20L * 3L;
    private static final long STEP_GAP_TICKS = 30L;
    private static final double MAX_TRACK_SPEED = 0.6D;
    private static final float SIGHT_FAMILIARITY_PER_TICK = 1.0F / 60.0F;
    private static final float FAMILIAR = 0.5F;
    private static final float MIN_CAUTIOUS_LEARNING = 0.25F;
    private static final float NEAR_MISS_SEVERITY = 0.0F;

    private final Map<UUID, Familiarity> familiarity =
            new LinkedHashMap<>(MAX_FAMILIAR_SOURCES, 0.75F, true);
    private final Map<DragonSensoryObservation.Kind, Long> anonymousCooldowns =
            new EnumMap<>(DragonSensoryObservation.Kind.class);
    private final Map<UUID, SoundTrack> soundTracks =
            new LinkedHashMap<>(MAX_SOUND_TRACKS, 0.75F, true);
    private final DragonKindMemory kinds;

    @Nullable
    private Attention attention;
    @Nullable
    private UUID projectileThreatSource;
    private long projectileThreatUntil = Long.MIN_VALUE;
    private long lastPrunedAt = Long.MIN_VALUE;

    public DragonAwarenessMemory(DragonKindMemory kinds) {
        this.kinds = kinds;
    }

    public static DragonAwarenessMemory get(DragonEntity dragon) {
        DragonAwarenessMemory memory = dragon.getBrain()
                .getMemory(DragonMemories.AWARENESS)
                .orElse(null);
        if (memory == null) {
            memory = new DragonAwarenessMemory(dragon.getKindMemory());
            dragon.getBrain().setMemory(DragonMemories.AWARENESS, memory);
        }
        return memory;
    }

    public boolean rememberSound(DragonSensoryObservation observation,
                                 @Nullable EntityType<?> sourceType,
                                 boolean threatening,
                                 long gameTime) {
        return rememberObservation(observation, sourceType, threatening, gameTime);
    }

    public void see(UUID sourceUuid, EntityType<?> type, long ticks, long gameTime) {
        prune(gameTime);
        Familiarity record = familiarity.computeIfAbsent(sourceUuid, ignored -> new Familiarity());
        trimOldestSources();
        record.type = type;
        record.lastObservedAt = gameTime;
        kinds.exposed(type, gameTime);
        if (isThreat(record, gameTime)) {
            return;
        }
        boolean wasFamiliar = record.familiarity >= FAMILIAR;
        float caution = Math.max(MIN_CAUTIOUS_LEARNING, 1.0F - kinds.wariness(type, gameTime));
        record.familiarity = Math.min(1.0F, record.familiarity + ticks * SIGHT_FAMILIARITY_PER_TICK * caution);
        if (!wasFamiliar && record.familiarity >= FAMILIAR) {
            kinds.learnHarmless(type, gameTime);
        }
    }

    public void rememberHarm(UUID sourceUuid, EntityType<?> type, float severity, long gameTime) {
        Familiarity record = familiarity.computeIfAbsent(sourceUuid, ignored -> new Familiarity());
        record.type = type;
        markThreat(record, gameTime);
        record.lastObservedAt = gameTime;
        trimOldestSources();
        kinds.harm(type, severity, gameTime);
    }

    public boolean isFamiliar(UUID sourceUuid, @Nullable EntityType<?> type, long gameTime) {
        Familiarity record = familiarity.get(sourceUuid);
        if (record != null && gameTime - record.lastObservedAt < FAMILIARITY_FORGET_TICKS) {
            if (isThreat(record, gameTime)) {
                return false;
            }
            if (record.familiarity >= FAMILIAR) {
                return true;
            }
            if (type == null) {
                type = record.type;
            }
        }
        return kinds.isFamiliar(type, gameTime);
    }

    @Nullable
    public DragonSoundTrack trackSound(DragonSensoryObservation observation, double uncertainty) {
        UUID sourceUuid = observation.sourceUuid();
        if (sourceUuid == null) {
            return null;
        }
        long gameTime = observation.observedAt();
        SoundTrack track = soundTracks.get(sourceUuid);
        if (track == null || gameTime - track.updatedAt > SOUND_TRACK_FORGET_TICKS) {
            track = new SoundTrack(observation.position(), uncertainty, gameTime);
            soundTracks.put(sourceUuid, track);
            while (soundTracks.size() > MAX_SOUND_TRACKS) {
                Iterator<UUID> eldest = soundTracks.keySet().iterator();
                eldest.next();
                eldest.remove();
            }
        } else {
            track.update(observation.position(), uncertainty, gameTime);
        }
        track.kind = observation.kind();
        return track.snapshot(sourceUuid);
    }

    @Nullable
    public DragonSoundTrack soundTrack(@Nullable UUID sourceUuid, long gameTime) {
        SoundTrack track = sourceUuid == null ? null : soundTracks.get(sourceUuid);
        if (track == null) {
            return null;
        }
        if (gameTime - track.updatedAt > SOUND_TRACK_FORGET_TICKS) {
            soundTracks.remove(sourceUuid);
            return null;
        }
        return track.snapshot(sourceUuid);
    }

    public boolean rememberScent(DragonSensoryObservation observation, long gameTime) {
        UUID sourceUuid = observation.sourceUuid();
        Familiarity record = sourceUuid == null ? null : familiarity.get(sourceUuid);
        if (record != null && gameTime < record.nextPassiveAttentionAt) {
            return false;
        }
        return rememberObservation(observation, null, false, gameTime);
    }

    private boolean rememberObservation(DragonSensoryObservation observation,
                                        @Nullable EntityType<?> sourceType,
                                        boolean threatening,
                                        long gameTime) {
        prune(gameTime);
        boolean passive = isPassive(observation.kind());
        UUID sourceUuid = observation.sourceUuid();

        if (sourceUuid != null) {
            Familiarity record = familiarity.computeIfAbsent(sourceUuid, ignored -> new Familiarity());
            trimOldestSources();
            long quietTicks = record.lastObservedAt == Long.MIN_VALUE
                    ? Long.MAX_VALUE
                    : gameTime - record.lastObservedAt;
            if (quietTicks >= PASSIVE_QUIET_RESET_TICKS) {
                record.harmlessObservations = Math.max(0, record.harmlessObservations - 3);
            }
            record.lastObservedAt = gameTime;
            if (sourceType != null) {
                record.type = sourceType;
            }

            if (threatening) {
                markThreat(record, gameTime);
            } else if (passive) {
                record.harmlessObservations = Math.min(12, record.harmlessObservations + 1);
                if (isFamiliar(sourceUuid, record.type, gameTime) || gameTime < record.nextPassiveAttentionAt) {
                    return false;
                }
                record.nextPassiveAttentionAt = gameTime + passiveCooldown(
                        kinds.isWary(record.type, gameTime) ? 1 : record.harmlessObservations);
            }
        } else if (passive) {
            long nextAttentionAt = anonymousCooldowns.getOrDefault(observation.kind(), Long.MIN_VALUE);
            if (gameTime < nextAttentionAt) {
                return false;
            }
            anonymousCooldowns.put(observation.kind(), gameTime + 80L);
        }

        if (observation.confidence() < attentionThreshold(observation.kind())) {
            return false;
        }
        proposeAttention(observation, threatening, gameTime);
        return true;
    }

    public void rememberThreat(UUID sourceUuid, long gameTime) {
        Familiarity record = familiarity.computeIfAbsent(sourceUuid, ignored -> new Familiarity());
        markThreat(record, gameTime);
        record.lastObservedAt = gameTime;
        trimOldestSources();
    }

    private void markThreat(Familiarity record, long gameTime) {
        record.harmlessObservations = 0;
        record.nextPassiveAttentionAt = gameTime;
        record.familiarity = 0.0F;
        record.threatAt = gameTime;
    }

    private static boolean isThreat(Familiarity record, long gameTime) {
        return record.threatAt != Long.MIN_VALUE && gameTime - record.threatAt < FAMILIARITY_FORGET_TICKS;
    }

    public void rememberProjectileImpact(UUID sourceUuid,
                                         @Nullable UUID projectileUuid,
                                         long gameTime) {
        Familiarity record = familiarity.computeIfAbsent(sourceUuid, ignored -> new Familiarity());
        trimOldestSources();
        if (projectileUuid != null) {
            record.recentProjectileImpacts.entrySet().removeIf(
                    entry -> gameTime - entry.getValue() > PROJECTILE_PRESSURE_WINDOW_TICKS
            );
            if (record.recentProjectileImpacts.putIfAbsent(projectileUuid, gameTime) != null) {
                return;
            }
            while (record.recentProjectileImpacts.size() > MAX_RECENT_PROJECTILES_PER_SOURCE) {
                Iterator<UUID> oldest = record.recentProjectileImpacts.keySet().iterator();
                oldest.next();
                oldest.remove();
            }
        } else if (record.lastProjectileImpactAt != Long.MIN_VALUE
                && gameTime - record.lastProjectileImpactAt <= 3L) {
            return;
        }
        if (record.projectilePressureStartedAt == Long.MIN_VALUE
                || gameTime - record.projectilePressureStartedAt > PROJECTILE_PRESSURE_WINDOW_TICKS) {
            record.projectilePressureStartedAt = gameTime;
            record.projectileImpacts = 0;
        }
        record.lastProjectileImpactAt = gameTime;
        record.lastObservedAt = gameTime;
        record.projectileImpacts++;
        if (record.projectileImpacts >= PROJECTILE_THREAT_IMPACTS) {
            expireProjectileThreat(gameTime);
            if (projectileThreatSource == null || sourceUuid.equals(projectileThreatSource)) {
                projectileThreatSource = sourceUuid;
                projectileThreatUntil = gameTime + PROJECTILE_THREAT_TICKS;
            }
            rememberThreat(sourceUuid, gameTime);
            kinds.harm(record.type, NEAR_MISS_SEVERITY, gameTime);
        }
    }

    public boolean isProjectileThreat(@Nullable UUID sourceUuid, long gameTime) {
        expireProjectileThreat(gameTime);
        return sourceUuid != null && sourceUuid.equals(projectileThreatSource);
    }

    @Nullable
    public UUID projectileThreatSource(long gameTime) {
        expireProjectileThreat(gameTime);
        return projectileThreatSource;
    }

    public void consumeProjectileThreat(UUID sourceUuid) {
        if (sourceUuid.equals(projectileThreatSource)) {
            projectileThreatSource = null;
            projectileThreatUntil = Long.MIN_VALUE;
        }
    }

    @Nullable
    public DragonSensoryObservation attention(long gameTime) {
        if (attention == null) {
            return null;
        }
        if (gameTime >= attention.endsAt) {
            attention = null;
            return null;
        }
        return attention.observation;
    }

    public boolean hasAttention(long gameTime) {
        return attention(gameTime) != null;
    }

    public float passiveDisturbanceMultiplier(DragonSensoryObservation observation, long gameTime) {
        if (!isPassive(observation.kind()) || observation.sourceUuid() == null) {
            return 1.0F;
        }
        Familiarity record = familiarity.get(observation.sourceUuid());
        if (record == null || gameTime - record.lastObservedAt >= PASSIVE_QUIET_RESET_TICKS) {
            return 1.0F;
        }
        if (kinds.isWary(record.type, gameTime)) {
            return 1.0F;
        }
        if (record.familiarity >= FAMILIAR && !isThreat(record, gameTime)) {
            return 0.12F;
        }
        return switch (record.harmlessObservations) {
            case 0, 1 -> 1.0F;
            case 2 -> 0.65F;
            case 3 -> 0.35F;
            default -> 0.12F;
        };
    }

    public int familiarSourceCount() {
        return (int)familiarity.values().stream()
                .filter(record -> record.harmlessObservations > 0 || record.familiarity >= FAMILIAR)
                .count();
    }

    public int rememberedSourceCount() {
        return familiarity.size();
    }


    private void proposeAttention(DragonSensoryObservation observation,
                                  boolean threatening,
                                  long gameTime) {
        int duration = attentionDuration(observation.kind());
        if (duration <= 0) {
            return;
        }

        float score = attentionPriority(observation.kind())
                + observation.confidence() * 0.35F
                + (threatening ? 0.25F : 0.0F);
        if (attention != null && gameTime < attention.endsAt) {
            boolean sameSource = observation.sourceUuid() != null
                    && observation.sourceUuid().equals(attention.observation.sourceUuid());
            if (!sameSource && score < attention.score + ATTENTION_SWITCH_MARGIN) {
                return;
            }
            if (sameSource && isPassive(observation.kind())) {
                return;
            }
        }
        attention = new Attention(observation, gameTime + duration, score);
    }

    private void prune(long gameTime) {
        expireProjectileThreat(gameTime);
        if (lastPrunedAt != Long.MIN_VALUE && gameTime - lastPrunedAt < PRUNE_INTERVAL_TICKS) {
            return;
        }
        lastPrunedAt = gameTime;
        Iterator<Familiarity> iterator = familiarity.values().iterator();
        while (iterator.hasNext()) {
            Familiarity record = iterator.next();
            if (gameTime - record.lastObservedAt >= FAMILIARITY_FORGET_TICKS) {
                iterator.remove();
            }
        }
        trimOldestSources();
    }

    private void expireProjectileThreat(long gameTime) {
        if (projectileThreatSource != null && gameTime >= projectileThreatUntil) {
            projectileThreatSource = null;
            projectileThreatUntil = Long.MIN_VALUE;
        }
    }

    private void trimOldestSources() {
        while (familiarity.size() > MAX_FAMILIAR_SOURCES) {
            Iterator<UUID> eldest = familiarity.keySet().iterator();
            if (!eldest.hasNext()) {
                break;
            }
            eldest.next();
            eldest.remove();
        }
    }

    private static boolean isPassive(DragonSensoryObservation.Kind kind) {
        return kind == DragonSensoryObservation.Kind.STEP
                || kind == DragonSensoryObservation.Kind.SCENT
                || kind == DragonSensoryObservation.Kind.SPLASH
                || kind == DragonSensoryObservation.Kind.IMPACT;
    }

    private static int passiveCooldown(int harmlessObservations) {
        if (harmlessObservations <= 1) {
            return 20 * 5;
        }
        if (harmlessObservations == 2) {
            return 20 * 10;
        }
        return 20 * 30;
    }

    private static int attentionDuration(DragonSensoryObservation.Kind kind) {
        return switch (kind) {
            case SCENT -> 18;
            case STEP -> 10;
            case SPLASH -> 14;
            case IMPACT -> 16;
            case BLOCK, SIGHT -> 20;
            case TELEPORT -> 24;
            case PROJECTILE -> 28;
            case COMBAT -> 32;
            case ROAR -> 34;
            case EXPLOSION -> 40;
            case OTHER -> 0;
        };
    }

    private static float attentionThreshold(DragonSensoryObservation.Kind kind) {
        return switch (kind) {
            case SCENT -> 0.20F;
            case STEP -> 0.18F;
            case SPLASH -> 0.15F;
            case IMPACT -> 0.12F;
            default -> 0.08F;
        };
    }

    private static float attentionPriority(DragonSensoryObservation.Kind kind) {
        return switch (kind) {
            case SCENT -> 0.25F;
            case STEP -> 0.20F;
            case SPLASH -> 0.30F;
            case IMPACT -> 0.40F;
            case BLOCK -> 0.50F;
            case SIGHT -> 0.55F;
            case TELEPORT -> 0.65F;
            case ROAR -> 0.75F;
            case COMBAT -> 0.80F;
            case PROJECTILE -> 0.85F;
            case EXPLOSION -> 1.00F;
            case OTHER -> 0.0F;
        };
    }

    private static final class Familiarity {
        private long lastObservedAt = Long.MIN_VALUE;
        private long nextPassiveAttentionAt = Long.MIN_VALUE;
        private int harmlessObservations;
        private long projectilePressureStartedAt = Long.MIN_VALUE;
        private long lastProjectileImpactAt = Long.MIN_VALUE;
        private final Map<UUID, Long> recentProjectileImpacts = new LinkedHashMap<>();
        private int projectileImpacts;
        private float familiarity;
        @Nullable
        private EntityType<?> type;
        private long threatAt = Long.MIN_VALUE;
    }

    private record Attention(DragonSensoryObservation observation, long endsAt, float score) {
    }

    private static final class SoundTrack {
        private DragonSensoryObservation.Kind kind;
        private Vec3 estimate;
        private Vec3 velocity = Vec3.ZERO;
        private double uncertainty;
        private int steps = 1;
        private long updatedAt;

        private SoundTrack(Vec3 position, double uncertainty, long gameTime) {
            this.estimate = position;
            this.uncertainty = uncertainty;
            this.updatedAt = gameTime;
        }

        private void update(Vec3 heard, double heardUncertainty, long gameTime) {
            long elapsed = Math.max(1L, gameTime - updatedAt);
            Vec3 predicted = estimate.add(velocity.scale(elapsed));
            double gain = Mth.clamp(1.0D / (1.0D + heardUncertainty), 0.25D, 0.85D);
            Vec3 next = predicted.add(heard.subtract(predicted).scale(gain));
            Vec3 measured = next.subtract(estimate).scale(1.0D / elapsed);
            velocity = velocity.scale(0.6D).add(measured.scale(0.4D)).multiply(1.0D, 0.25D, 1.0D);
            double speed = velocity.length();
            if (speed > MAX_TRACK_SPEED) {
                velocity = velocity.scale(MAX_TRACK_SPEED / speed);
            }
            estimate = next;
            uncertainty = uncertainty * (1.0D - gain) + heardUncertainty * gain;
            steps = elapsed <= STEP_GAP_TICKS ? steps + 1 : 1;
            updatedAt = gameTime;
        }

        private DragonSoundTrack snapshot(UUID sourceUuid) {
            return new DragonSoundTrack(sourceUuid, kind, estimate, velocity, steps, uncertainty, updatedAt);
        }
    }
}
