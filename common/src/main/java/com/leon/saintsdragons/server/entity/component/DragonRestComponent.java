package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonRestNeeds;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonRestTuning;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonAwarenessMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonRestPlaces;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class DragonRestComponent {
    public static final String DOZED = "dozed";
    public static final String DONE = "done";
    public static final String DISTURBED = "disturbed";
    public static final String THREATENED = "threatened";
    public static final String INTERRUPTED = "interrupted";
    public static final String REPLACED = "replaced";
    public static final int UNSETTLED_TICKS = 20 * 60 * 2;
    public static final double UNSETTLED_RADIUS = 12.0D;
    private static final int LEASE_TICKS = 40;
    private static final int CROWD_SAMPLE_TICKS = 20;
    private static final double CROWD_RADIUS = 5.0D;
    private static final float CROWD_ANNOYANCE = 0.04F;
    private static final float FAMILIAR_CROWD_WEIGHT = 0.1F;
    private static final float SOUND_ANNOYANCE_PER_DISTURBANCE = 1.0F / 40.0F;
    private static final double RUN_SPEED_SQR = 0.2D * 0.2D;
    private static final double WALK_SPEED_SQR = 0.02D * 0.02D;
    private static final String TIREDNESS_KEY = "DragonRestTiredness";

    private final DragonEntity dragon;
    private final EntityDataAccessor<Boolean> dataResting;
    private final DragonRestPlaces places = new DragonRestPlaces();
    private float tiredness;
    private boolean resting;
    private boolean lingering;
    private boolean mayDoze;
    private long startedAt;
    private long until;
    private long leaseUntil;
    private float desire;
    private float annoyance;
    @Nullable
    private BlockPos unsettledAt;
    @Nullable
    private String unsettledIn;
    private long unsettledUntil;
    @Nullable
    private DragonSensoryObservation lastSound;
    private String lastOutcome = "none";

    public DragonRestComponent(DragonEntity dragon, EntityDataAccessor<Boolean> dataResting) {
        this.dragon = dragon;
        this.dataResting = dataResting;
    }

    public void tick() {
        if (dragon.level().isClientSide) return;
        long now = dragon.level().getGameTime();
        boolean fighting = isFighting();
        tiredness = DragonRestNeeds.tire(tiredness, activity(), fighting, dragon.getRestTuning());
        if (!resting) return;
        if (fighting) {
            end(now, THREATENED);
            return;
        }
        if (now > leaseUntil || dragon.isVehicle() || dragon.isPassenger() || dragon.isAerial()
                || !dragon.canMaintainRestingPose()) {
            end(now, INTERRUPTED);
            return;
        }
        listen();
        if ((now - startedAt) % CROWD_SAMPLE_TICKS == 0) sampleCrowd(now);
    }

    public boolean begin(long now, int ticks, float restDesire, boolean linger) {
        if (!dragon.supportsResting() || dragon.level().isClientSide) return false;
        resting = true;
        lingering = linger;
        startedAt = now;
        until = now + Math.max(20, ticks);
        leaseUntil = now + LEASE_TICKS;
        desire = restDesire;
        annoyance = 0.0F;
        lastSound = heardSound();
        mayDoze = DragonRestNeeds.mayDoze(isSafeHere(now), peaceHere(now), dragon.getSleepPressure(),
                dragon.getRandom().nextFloat());
        sync();
        return true;
    }

    public void hold(long now) {
        if (resting) leaseUntil = now + LEASE_TICKS;
    }

    public void end(long now, String outcome) {
        if (!resting) return;
        float completion = until <= startedAt ? 1.0F : Mth.clamp((float) (now - startedAt) / (until - startedAt), 0.0F, 1.0F);
        float felt = annoyance;
        if (DOZED.equals(outcome)) completion = 1.0F;
        if (THREATENED.equals(outcome) || DISTURBED.equals(outcome)) felt = Math.max(felt, 1.0F);
        places.rested(dimension(), dragon.blockPosition(), completion, felt, now);
        resting = false;
        lingering = false;
        mayDoze = false;
        annoyance = 0.0F;
        lastOutcome = outcome;
        sync();
    }

    public boolean lingerAfterWake(boolean startled, boolean wakesSeated) {
        if (resting || !dragon.supportsResting() || dragon.level().isClientSide) return false;
        DragonRestTuning tuning = dragon.getRestTuning();
        long now = dragon.level().getGameTime();
        float stillWanted = startled || !wakesSeated ? 0.0F : desire(now);
        if (stillWanted > 0.0F) return begin(now, plannedTicks(now), stillWanted, true);
        if (!DragonRestNeeds.lingersAfterWake(startled, wakesSeated, dragon.getRandom().nextFloat(), tuning.wakeLingerChance())
                || !isSafeHere(now)) {
            return false;
        }
        return begin(now, DragonRestNeeds.lingerTicks(dragon.getRandom().nextFloat(), tuning),
                DragonRestNeeds.LINGER_DESIRE, true);
    }

    public void startled(long now) {
        places.rested(dimension(), dragon.blockPosition(), 0.0F, 1.0F, now);
        unsettledIn = dimension();
        unsettledAt = dragon.blockPosition();
        unsettledUntil = now + UNSETTLED_TICKS;
    }

    public boolean isUnsettledHere(long now) {
        return unsettledAt != null && now < unsettledUntil && dimension().equals(unsettledIn)
                && dragon.blockPosition().closerThan(unsettledAt, UNSETTLED_RADIUS);
    }

    public void attacked(long now) {
        places.attacked(dimension(), dragon.blockPosition(), now);
    }

    public float desire(long now) {
        boolean hungry = dragon.isDrivenByHunger();
        if (resting) return hungry ? DragonRestNeeds.RESTING_DESIRE : Math.max(desire, DragonRestNeeds.RESTING_DESIRE);
        if (isUnsettledHere(now)) return 0.0F;
        float wanted = DragonRestNeeds.desire(need(), isSafeHere(now), isPeacefulHere(now));
        return hungry ? Math.min(wanted, DragonRestNeeds.RESTING_DESIRE) : wanted;
    }

    public int plannedTicks(long now) {
        return DragonRestNeeds.plannedTicks(need(), isSafeHere(now), isPeacefulHere(now),
                dragon.getRandom().nextFloat(), dragon.getRestTuning());
    }

    public float need() {
        return DragonRestNeeds.need(tiredness, dragon.getSleepPressure());
    }

    public float tiredness() {
        return tiredness;
    }

    public void setTiredness(float value) {
        tiredness = Float.isFinite(value) ? Mth.clamp(value, 0.0F, 1.0F) : 0.0F;
    }

    public boolean isResting() {
        return dragon.level() != null && dragon.level().isClientSide ? dragon.getEntityData().get(dataResting) : resting;
    }

    public boolean isLingering() {
        return resting && lingering;
    }

    public boolean isDue(long now) {
        return resting && now >= until;
    }

    public long until() {
        return until;
    }

    public float annoyance() {
        return annoyance;
    }

    public boolean canDoze(long now) {
        return resting && mayDoze && isSafeHere(now);
    }

    public boolean isSafeHere(long now) {
        return places.isSafe(dimension(), dragon.blockPosition(), now);
    }

    public boolean isPeacefulHere(long now) {
        return places.isPeaceful(dimension(), dragon.blockPosition(), now);
    }

    public float peaceHere(long now) {
        return places.peace(dimension(), dragon.blockPosition(), now);
    }

    public DragonRestPlaces places() {
        return places;
    }

    public String describe(long now) {
        String state = resting ? "resting" + (lingering ? "-linger" : "") + (mayDoze ? "+doze" : "")
                : isUnsettledHere(now) ? "awake-unsettled" : "awake";
        return String.format(Locale.ROOT, "tired=%.2f need=%.2f %s annoy=%.2f place=%s last=%s",
                tiredness, need(), state, annoyance,
                places.describe(dimension(), dragon.blockPosition(), now), lastOutcome);
    }

    public void save(CompoundTag tag, long now) {
        tag.putFloat(TIREDNESS_KEY, tiredness);
        places.save(tag, now);
    }

    public void load(CompoundTag tag, long now) {
        setTiredness(tag.getFloat(TIREDNESS_KEY));
        places.load(tag, now);
        resting = false;
        lingering = false;
        mayDoze = false;
    }

    private boolean isFighting() {
        LivingEntity target = dragon.getTarget();
        return dragon.isAggressive() || target != null && target.isAlive();
    }

    private DragonRestNeeds.Activity activity() {
        if (dragon.isSleeping() || dragon.isSleepingEntering()) return DragonRestNeeds.Activity.SLEEPING;
        if (resting || dragon.isOrderedToSit() && dragon.getSitProgress() >= dragon.maxSitTicks()) {
            return DragonRestNeeds.Activity.RESTING;
        }
        if (dragon.isAerial()) return DragonRestNeeds.Activity.FLYING;
        double speed = dragon.getDeltaMovement().horizontalDistanceSqr();
        if (speed > RUN_SPEED_SQR) return DragonRestNeeds.Activity.RUNNING;
        return speed > WALK_SPEED_SQR ? DragonRestNeeds.Activity.WALKING : DragonRestNeeds.Activity.IDLE;
    }

    @Nullable
    private DragonSensoryObservation heardSound() {
        if (!dragon.getBrain().checkMemory(DragonMemories.HEARD_STIMULUS, MemoryStatus.REGISTERED)) return null;
        return dragon.getBrain().getMemory(DragonMemories.HEARD_STIMULUS).orElse(null);
    }

    private void listen() {
        DragonSensoryObservation sound = heardSound();
        if (sound == null || sound == lastSound) return;
        lastSound = sound;
        if (sound.sourceUuid() != null && dragon.level() instanceof ServerLevel level) {
            Entity source = level.getEntity(sound.sourceUuid());
            if (source == dragon || source != null && (dragon.isAlly(source) || DragonTargetingHelper.isVillageDefender(source)
                    || source instanceof LivingEntity living && dragon.isOwnedBy(living))) {
                return;
            }
        }
        annoyance += dragon.getSleepDisturbanceFor(sound) * SOUND_ANNOYANCE_PER_DISTURBANCE;
    }

    private void sampleCrowd(long now) {
        DragonAwarenessMemory awareness = DragonAwarenessMemory.get(dragon);
        double radius = CROWD_RADIUS + dragon.getBbWidth() * 0.5D;
        for (LivingEntity other : dragon.level().getEntitiesOfClass(LivingEntity.class,
                dragon.getBoundingBox().inflate(radius), entity -> entity != dragon && entity.isAlive())) {
            if (dragon.isAlly(other) || DragonTargetingHelper.isVillageDefender(other)
                    || dragon.isOwnedBy(other) || other.getVehicle() == dragon
                    || other instanceof Player player && player.isSpectator()) {
                continue;
            }
            annoyance += CROWD_ANNOYANCE * (awareness.isFamiliar(other.getUUID(), other.getType(), now)
                    ? FAMILIAR_CROWD_WEIGHT : 1.0F);
        }
    }

    private String dimension() {
        return dragon.level().dimension().location().toString();
    }

    private void sync() {
        dragon.getEntityData().set(dataResting, resting);
    }
}
