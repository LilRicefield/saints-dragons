package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonIdleFocus;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonAwarenessMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class DragonSleepComponent {
    private static final float NAP_FOCUS_LIMIT = 0.3F;
    private static final int RECENT_COMBAT_SLEEP_BLOCK_TICKS = 20 * 30;
    private static final float MAX_SLEEP_PRESSURE = 100.0F;
    private static final float READY_SLEEP_PRESSURE = 65.0F;
    private static final float CRITICAL_SLEEP_PRESSURE = 92.0F;
    private static final float RESTED_SLEEP_PRESSURE = 15.0F;
    private static final int SOUND_ALERT_TICKS = 20 * 20;
    private static final float MAX_SLEEP_DISTURBANCE = 100.0F;
    private static final float WAKE_SLEEP_DISTURBANCE = 40.0F;
    private static final float SLEEP_DISTURBANCE_DECAY_PER_TICK = 0.05F;
    private static final float AWAKE_DISTURBANCE_DECAY_PER_TICK = 0.20F;
    private static final int DISTURBANCE_SAMPLE_INTERVAL_TICKS = 10;
    private static final float AWAKE_PRESSURE_PER_TICK = MAX_SLEEP_PRESSURE / (20.0F * 60.0F * 15.0F);
    private static final float REST_PRESSURE_PER_TICK = MAX_SLEEP_PRESSURE / (20.0F * 60.0F * 6.0F);
    private static final int NAP_MIN_DURATION_TICKS = 20 * 60 * 2;
    private static final int NAP_MAX_DURATION_TICKS = 20 * 60 * 4;
    private static final int NAP_QUIET_TICKS = 20 * 60;
    private static final int NAP_FOOTING_GRACE_TICKS = 20;
    private static final int NAP_COOLDOWN_TICKS = 20 * 60 * 5;
    private static final float NAP_MIN_SLEEP_PRESSURE = 20.0F;
    private static final float NAP_REST_PRESSURE_MULTIPLIER = 0.25F;
    private static final float NAP_WAKE_DISTURBANCE = 20.0F;
    private static final double NAP_OWNER_DISTANCE_SQR = 8.0D * 8.0D;
    private static final int STARTLE_TICKS = 20 * 10;
    private final DragonEntity dragon;
    private final EntityDataAccessor<Boolean> dataSleeping;
    private final EntityDataAccessor<Boolean> dataSleepingEntering;
    private final EntityDataAccessor<Boolean> dataSleepingExiting;
    private final EntityDataAccessor<Boolean> dataNapping;
    private boolean sleeping = false;
    private boolean sleepingEntering = false;
    private boolean sleepingExiting = false;
    private boolean sleepTransitioning = false;
    private boolean sleepFallAsleepTriggered = false;
    private boolean sleepSitUpTriggered = false;
    private boolean sleepLoopTriggered = false;
    private boolean sleepLocked = false;
    private boolean exhaustionSleep = false;
    private boolean startledWake = false;
    private int sleepCommandSnapshot = -1;
    private int sleepTransitionTicks = 0;
    private int sleepAmbientCooldownTicks = 0;
    private int sleepReentryCooldownTicks = 0;
    private int sleepActionCooldown = 0;
    private int napTicksRemaining = 0;
    private int napCooldownTicks = 0;
    private int napQuietTicks = 0;
    private int napFootingGapTicks = 0;
    private float sleepPressure;
    private float sleepDisturbance;
    private long lastDisturbanceTick = Long.MIN_VALUE;
    private DragonSensoryObservation lastHandledSound;
    private String lastDisturbanceCause = "none";
    private String lastDecision = "initializing";
    private SleepPhase currentPhase = SleepPhase.IDLE;
    private SleepKind sleepKind = SleepKind.NORMAL;
    private boolean updatingSleepCommand;
    private boolean pendingSleepRestore;

    public DragonSleepComponent(DragonEntity dragon,
                                EntityDataAccessor<Boolean> dataSleeping,
                                EntityDataAccessor<Boolean> dataSleepingEntering,
                                EntityDataAccessor<Boolean> dataSleepingExiting,
                                EntityDataAccessor<Boolean> dataNapping) {
        this.dragon = dragon;
        this.dataSleeping = dataSleeping;
        this.dataSleepingEntering = dataSleepingEntering;
        this.dataSleepingExiting = dataSleepingExiting;
        this.dataNapping = dataNapping;
        if (shouldSleepBasedOnConditions()) {
            delaySleep(60, 80);
            sleepPressure = READY_SLEEP_PRESSURE + dragon.getRandom().nextFloat() * 10.0F;
        } else {
            delaySleep(100, 300);
            sleepPressure = dragon.getRandom().nextFloat() * 20.0F;
        }
    }

    public void tick() {
        if (dragon.level().isClientSide) return;
        if (wakeIfUnsupported()) {
            tickSleepCooldowns();
            return;
        }
        restorePendingSleep();
        tickNapQuietTime();
        if (!dragon.usesBrainSleepBehaviour()) {
            tickSleepDecisions(false);
        }
        tickSleepTransitions();
        tickSleepCooldowns();
    }

    private boolean wakeIfUnsupported() {
        if (!isSleepLocked() || dragon.canMaintainRestingPose()) return false;
        var motion = dragon.getDeltaMovement();
        int command = sleepCommandSnapshot >= 0 ? sleepCommandSnapshot : dragon.getCommand();
        try {
            wakeUpImmediately();
            AnimationHelper.stopRestAnimation(dragon);
            dragon.clearUnsupportedRestPose();
            dragon.setCommand(command);
            dragon.setOrderedToSit(command == 1);
            suppressSleep(100);
            lastDecision = "waking:lost-support";
        } finally {
            dragon.setDeltaMovement(motion);
        }
        return true;
    }

    public void tickBrainDecisions() {
        if (dragon.level().isClientSide || !dragon.usesBrainSleepBehaviour()) {
            return;
        }
        if (wakeIfUnsupported()) {
            publishBrainState(false);
            return;
        }
        restorePendingSleep();
        if (!supportsRest()) {
            lastDecision = "unsupported";
            publishBrainState(false);
            return;
        }

        updateSleepPressure();
        updateSleepDisturbance();
        if (!handleRememberedSound()) {
            tickSleepDecisions(true);
        }
        publishBrainState(dragon.isSleeping()
                || dragon.isSleepingEntering()
                || wantsToSleep());
    }

    public float getSleepPressure() {
        return sleepPressure;
    }

    public float getSleepDisturbance() {
        return sleepDisturbance;
    }

    public float getSleepDisturbanceThreshold() {
        return isNapping() ? NAP_WAKE_DISTURBANCE : WAKE_SLEEP_DISTURBANCE;
    }

    public boolean isNapping() {
        return dragon.level().isClientSide ? dragon.getEntityData().get(dataNapping) : sleepKind == SleepKind.NAP;
    }

    public int getNapTicksRemaining() {
        return napTicksRemaining;
    }

    public int getNapQuietTicks() {
        return napQuietTicks;
    }

    public int getNapCooldownTicks() {
        return napCooldownTicks;
    }

    private boolean supportsRest() {
        return dragon.supportsSleep() || dragon.supportsNaps();
    }

    public String getLastDisturbanceCause() {
        return lastDisturbanceCause;
    }

    public boolean wantsToSleep() {
        if (!dragon.supportsSleep()) {
            return false;
        }
        if (dragon.isTame()) {
            return shouldFollowOwnerSleepNow();
        }
        if (dragon.isSleepSuppressed()) {
            return false;
        }
        if (!dragon.usesBrainSleepBehaviour()) {
            return dragon.getSleepPreferences().canSleepDuringConditions(dragon.level());
        }
        if (sleepPressure < adjustedSleepThreshold()) {
            return false;
        }
        return dragon.getSleepPreferences().canSleepDuringConditions(dragon.level())
                || sleepPressure >= CRITICAL_SLEEP_PRESSURE;
    }

    public String getLastDecision() {
        return lastDecision;
    }

    public boolean isSleeping() {
        return dragon.level() != null && dragon.level().isClientSide
                ? dragon.getEntityData().get(dataSleeping)
                : sleeping;
    }

    public boolean isSleepingEntering() {
        return dragon.level() != null && dragon.level().isClientSide
                ? dragon.getEntityData().get(dataSleepingEntering)
                : sleepingEntering;
    }

    public boolean isSleepingExiting() {
        return dragon.level() != null && dragon.level().isClientSide
                ? dragon.getEntityData().get(dataSleepingExiting)
                : sleepingExiting;
    }

    public boolean isSleepTransitioning() {
        if (dragon.level() != null && dragon.level().isClientSide) {
            return isSleepingEntering() || isSleepingExiting();
        }
        return sleepTransitioning || sleepingEntering || sleepingExiting;
    }

    public boolean isSleepLocked() {
        return sleepLocked || sleeping || sleepingEntering || sleepingExiting || sleepTransitioning;
    }

    public int getAmbientCooldownTicks() {
        return sleepAmbientCooldownTicks;
    }

    public void bumpAmbientCooldown(int ticks) {
        sleepAmbientCooldownTicks = Math.max(sleepAmbientCooldownTicks, ticks);
    }

    public void clearCooldowns() {
        sleepAmbientCooldownTicks = 0;
        sleepReentryCooldownTicks = 0;
    }

    private void tickSleepDecisions(boolean useSleepPressure) {
        if (dragon.level().isClientSide) {
            return;
        }
        if (!supportsRest()) {
            return;
        }

        if (sleepActionCooldown > 0) {
            sleepActionCooldown--;
        }

        if (!dragon.isTame() && dragon.isOrderedToSit() && !dragon.isSleeping() && !dragon.isSleepTransitioning()) {
            dragon.setOrderedToSit(false);
            if (dragon.getCommand() == 1) {
                dragon.setCommand(0);
            }
            if (dragon.getSitProgress() > 0f || dragon.getPrevSitProgress() > 0f) {
                dragon.clearSitProgress();
            }
        }

        updatePhase();

        if (isNapping() && (sleeping || sleepingEntering) && shouldWakeFromNap() && tryWakeUp()) {
            currentPhase = SleepPhase.EXITING;
        }

        if (dragon.isTame()) {
            handleTamedDragonSleep();
        }

        if (currentPhase == SleepPhase.IDLE) {
            if (shouldAttemptSleep(useSleepPressure) && tryStartSleeping()) {
                currentPhase = SleepPhase.ENTERING;
                lastDecision = "entering-sleep";
            } else if (tryStartNapping()) {
                currentPhase = SleepPhase.ENTERING;
                lastDecision = "entering-nap";
            } else {
                lastDecision = explainSleepBlock(useSleepPressure);
            }
        } else if (currentPhase == SleepPhase.SLEEPING) {
            boolean shouldWake = shouldWakeUp(useSleepPressure);
            if (shouldWake && tryWakeUp()) {
                currentPhase = SleepPhase.EXITING;
                lastDecision = "waking";
            } else {
                lastDecision = isNapping() ? "napping" : "sleeping";
            }
        } else if (currentPhase == SleepPhase.ENTERING) {
            lastDecision = isNapping() ? "entering-nap" : "entering-sleep";
        } else if (currentPhase == SleepPhase.EXITING) {
            lastDecision = "waking";
        } else {
            lastDecision = explainSleepBlock(useSleepPressure);
        }
    }

    private void updatePhase() {
        if (dragon.isSleepTransitioning()) {
            if (dragon.isSleepingExiting()) {
                currentPhase = SleepPhase.EXITING;
            } else if (dragon.isSleepingEntering()) {
                currentPhase = SleepPhase.ENTERING;
            }
        } else if (dragon.isSleeping()) {
            currentPhase = SleepPhase.SLEEPING;
        } else if (currentPhase != SleepPhase.IDLE) {
            currentPhase = SleepPhase.IDLE;
            delaySleep(40, 60);
        }
    }

    private void handleTamedDragonSleep() {
        if (isNapping()) return;
        if (shouldFollowOwnerSleepNow()) {
            sleepActionCooldown = 0;
            sleepReentryCooldownTicks = 0;
            return;
        }

        if (dragon.isSleeping() || dragon.isSleepTransitioning()) {
            sleepActionCooldown = 0;
            tryWakeUp();
        }
    }

    private boolean shouldSleepBasedOnConditions() {
        if (!dragon.supportsSleep()) {
            return false;
        }

        if (dragon.isTame()) {
            return shouldFollowOwnerSleepNow();
        }

        DragonEntity.DragonSleepPreferences prefs = dragon.getSleepPreferences();
        if (!prefs.canSleepDuringConditions(dragon.level())) {
            return false;
        }

        return true;
    }

    private boolean shouldFollowOwnerSleepNow() {

        return dragon.isTame()
                && !DragonEntity.DragonSleepPreferences.isNaturalDay(dragon.level())
                && isOwnerSleeping();
    }

    private boolean shouldAttemptSleep(boolean useSleepPressure) {
        if (!dragon.supportsSleep()) {
            return false;
        }
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) {
            return false;
        }
        if (sleepActionCooldown > 0) {
            return false;
        }
        if (!dragon.canSleepNow()) {
            return false;
        }
        if (!canSleepInCurrentEnvironment()) {
            return false;
        }

        if (dragon.isTame()) {
            return shouldFollowOwnerSleepNow();
        }
        return !useSleepPressure && dragon.getSleepPreferences().canSleepDuringConditions(dragon.level());
    }

    @Nullable
    public String pressureSleepRejection() {
        if (!dragon.supportsSleep()) return "unsupported";
        if (dragon.isTame()) return "tamed";
        if (!dragon.usesBrainSleepBehaviour()) return "no-brain-sleep";
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) return "sleeping";
        if (sleepActionCooldown > 0) return "cooldown";
        if (!dragon.canSleepNow()) return "species-rule";
        if (!canSleepInCurrentEnvironment()) return "unsafe-or-unsettled";
        if (sleepPressure < adjustedSleepThreshold()) return "pressure-low";
        return wantsToSleep() ? null : "circadian-awake";
    }

    private boolean shouldWakeUp(boolean useSleepPressure) {
        if (!dragon.isSleeping()) return false;
        if (isNapping()) return shouldWakeFromNap();
        if (!dragon.supportsSleep()) return false;
        if (!dragon.canSleepNow()) return true;
        if (!canSleepInCurrentEnvironment()) return true;

        if (dragon.isTame()) {
            return !shouldFollowOwnerSleepNow();
        }

        DragonEntity.DragonSleepPreferences prefs = dragon.getSleepPreferences();
        if (useSleepPressure) {
            if (sleepPressure <= RESTED_SLEEP_PRESSURE) return true;
            if (dragon.isDrivenByHunger()
                    && sleepPressure < (exhaustionSleep ? READY_SLEEP_PRESSURE : CRITICAL_SLEEP_PRESSURE)) return true;
            if (!prefs.canSleepDuringConditions(dragon.level())
                    && !exhaustionSleep
                    && sleepPressure < CRITICAL_SLEEP_PRESSURE) return true;
        } else if (!prefs.canSleepDuringConditions(dragon.level())) {
            return true;
        }

        return false;
    }

    public float sleepDesire() {
        float threshold = adjustedSleepThreshold();
        if (sleepPressure < threshold) return 0.0F;
        return Math.min(1.0F, 0.5F + 0.5F * (sleepPressure - threshold)
                / Math.max(1.0F, CRITICAL_SLEEP_PRESSURE - threshold));
    }

    @Nullable
    private DragonIdleFocus idleFocus() {
        if (!dragon.getBrain().checkMemory(DragonMemories.IDLE_FOCUS, MemoryStatus.REGISTERED)) return null;
        return dragon.getBrain().getMemory(DragonMemories.IDLE_FOCUS).orElse(null);
    }

    @Nullable
    private DragonIdleFocus napFocus() {
        DragonIdleFocus focus = idleFocus();
        return focus != null && !focus.allowsNapping() && focus.desire() >= NAP_FOCUS_LIMIT ? focus : null;
    }

    private float adjustedSleepThreshold() {
        if (dragon.isDrivenByHunger()) return CRITICAL_SLEEP_PRESSURE;
        float threshold = READY_SLEEP_PRESSURE;
        if (dragon.getHunger() < 35) {
            threshold += 15.0F;
        }
        float healthRatio = dragon.getMaxHealth() <= 0.0F
                ? 1.0F
                : dragon.getHealth() / dragon.getMaxHealth();
        if (healthRatio < 0.35F) {
            threshold -= 10.0F;
        }
        return Math.max(45.0F, Math.min(CRITICAL_SLEEP_PRESSURE, threshold));
    }

    private void updateSleepPressure() {
        if (dragon.isSleeping() || dragon.isSleepingEntering()) {
            float recovery = REST_PRESSURE_PER_TICK * (isNapping() ? NAP_REST_PRESSURE_MULTIPLIER : 1.0F);
            sleepPressure = Math.max(0.0F, sleepPressure - recovery);
            return;
        }
        if (dragon.isSleepingExiting()) {
            return;
        }

        float rate = AWAKE_PRESSURE_PER_TICK;
        if (dragon.getSleepPreferences().canSleepDuringConditions(dragon.level())) {
            rate *= 2.0F;
        }
        float healthRatio = dragon.getMaxHealth() <= 0.0F
                ? 1.0F
                : dragon.getHealth() / dragon.getMaxHealth();
        if (healthRatio < 0.5F) {
            rate *= 1.0F + (0.5F - healthRatio);
        }
        if (dragon.getHunger() < 35) {
            rate *= 0.5F;
        }
        sleepPressure = Math.min(MAX_SLEEP_PRESSURE, sleepPressure + rate);
    }

    private boolean handleRememberedSound() {
        DragonSensoryObservation sound = dragon.getBrain()
                .getMemory(DragonMemories.HEARD_STIMULUS)
                .orElse(null);
        if (sound == null || sound == lastHandledSound) {
            return false;
        }
        lastHandledSound = sound;

        Entity source = resolveSoundSource(sound);
        if (shouldIgnoreSoundSource(source)) {
            return false;
        }

        if (!shouldWakeForSound(sound, source)) {
            return applySleepDisturbance(sound);
        }

        rememberAggressiveWakeTarget(source);
        suppressSleep(SOUND_ALERT_TICKS);

        if (dragon.isSleepingExiting()) {
            lastDecision = "alerted-during-wake";
            return false;
        }
        if (!dragon.isSleeping() && !dragon.isSleepingEntering()) {
            lastDecision = "alerted-by-" + sound.kind().name().toLowerCase(Locale.ROOT);
            return false;
        }

        sleepActionCooldown = 0;
        if (tryWakeUp()) {
            startledWake = true;
            dragon.onRestStartled();
            currentPhase = SleepPhase.EXITING;
            lastDecision = "waking-from-" + sound.kind().name().toLowerCase(Locale.ROOT);
            return true;
        }
        return false;
    }

    private boolean applySleepDisturbance(DragonSensoryObservation sound) {
        if (!dragon.isSleeping() && !dragon.isSleepingEntering()) {
            return false;
        }

        long gameTime = dragon.level().getGameTime();
        if (lastDisturbanceTick != Long.MIN_VALUE
                && gameTime - lastDisturbanceTick < DISTURBANCE_SAMPLE_INTERVAL_TICKS) {
            return false;
        }

        float amount = disturbanceFor(sound);
        if (amount <= 0.0F) {
            return false;
        }

        lastDisturbanceTick = gameTime;
        sleepDisturbance = Math.min(MAX_SLEEP_DISTURBANCE, sleepDisturbance + amount);
        String kind = sound.kind().name().toLowerCase(Locale.ROOT);
        lastDisturbanceCause = kind + "+" + String.format(Locale.ROOT, "%.1f", amount);
        if (sleepDisturbance < getSleepDisturbanceThreshold()) {
            lastDecision = "disturbed-by-" + kind;
            return true;
        }

        suppressSleep(SOUND_ALERT_TICKS);
        sleepActionCooldown = 0;
        if (tryWakeUp()) {
            startledWake = true;
            dragon.onRestStartled();
            currentPhase = SleepPhase.EXITING;
            lastDecision = "waking-disturbed-by-" + kind;
            return true;
        }
        return false;
    }

    public float disturbanceFor(DragonSensoryObservation sound) {
        float confidence = sound.confidence();
        float amount = switch (sound.kind()) {
            case IMPACT -> 7.0F + confidence * 18.0F;
            case STEP -> confidence >= 0.18F ? 0.75F + confidence * 2.5F : 0.0F;
            case SPLASH -> (dragon.isInWaterOrBubble() ? 4.0F : 2.0F)
                    + confidence * (dragon.isInWaterOrBubble() ? 14.0F : 7.0F);
            case BLOCK -> 3.0F + confidence * 9.0F;
            case TELEPORT -> 5.0F + confidence * 12.0F;
            case EXPLOSION, COMBAT, PROJECTILE, ROAR -> 4.0F + confidence * 10.0F;
            case SIGHT, SCENT, OTHER -> 0.0F;
        };
        return amount * DragonAwarenessMemory.get(dragon)
                .passiveDisturbanceMultiplier(sound, dragon.level().getGameTime());
    }

    private void updateSleepDisturbance() {
        if (sleepDisturbance <= 0.0F) {
            sleepDisturbance = 0.0F;
            lastDisturbanceCause = "none";
            return;
        }
        float decay = dragon.isSleeping() || dragon.isSleepingEntering()
                ? SLEEP_DISTURBANCE_DECAY_PER_TICK
                : AWAKE_DISTURBANCE_DECAY_PER_TICK;
        sleepDisturbance = Math.max(0.0F, sleepDisturbance - decay);
        if (sleepDisturbance == 0.0F) {
            lastDisturbanceCause = "none";
        }
    }

    private Entity resolveSoundSource(DragonSensoryObservation sound) {
        if (sound == null
                || sound.sourceUuid() == null
                || !(dragon.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(sound.sourceUuid());
    }

    private boolean shouldWakeForSound(DragonSensoryObservation sound, Entity source) {
        boolean dangerous = switch (sound.kind()) {
            case EXPLOSION, COMBAT, PROJECTILE, ROAR -> true;
            default -> false;
        };
        if (!(source instanceof Player player)) {
            return dangerous && sound.confidence() >= 0.12F;
        }
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (dragon.isTame()) {
            return dangerous && sound.confidence() >= 0.18F;
        }
        if (!dragon.isWildAggressionEnabled()) {
            return dangerous && sound.confidence() >= 0.18F;
        }

        float threshold = switch (sound.kind()) {
            case SPLASH -> dragon.isInWaterOrBubble() ? 0.09F : 0.16F;
            case STEP -> 0.16F;
            case BLOCK, TELEPORT -> 0.14F;
            default -> 0.10F;
        };
        return sound.confidence() >= threshold
                && dragon.position().distanceToSqr(sound.position()) <= 24.0D * 24.0D;
    }

    private boolean shouldIgnoreSoundSource(Entity source) {
        if (source != null && source == dragon.getOwner()) {
            return true;
        }
        return source instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private void rememberAggressiveWakeTarget(Entity source) {
        if (!(source instanceof Player player)
                || player.isCreative()
                || player.isSpectator()
                || dragon.isTame()
                || !dragon.isWildAggressionEnabled()
                || !dragon.isTargetValid(player)
                || !dragon.canTarget(player)) {
            return;
        }
        dragon.getBrain().setMemoryWithExpiry(
                DragonMemories.WAKE_TARGET,
                player,
                SOUND_ALERT_TICKS
        );
    }

    private String explainSleepBlock(boolean useSleepPressure) {
        if (!supportsRest()) return "unsupported";
        if (dragon.isSleeping()) return "sleeping";
        if (dragon.isSleepTransitioning()) return "transitioning";
        if (sleepActionCooldown > 0) return "cooldown";
        if (dragon.supportsNaps() && (!dragon.supportsSleep()
                || dragon.isTame() && !shouldFollowOwnerSleepNow())) {
            if (napCooldownTicks > 0) return "nap-cooldown";
            DragonIdleFocus napBusy = napFocus();
            if (napBusy != null) return "nap-busy:" + napBusy.source();
            if (!canBuildNapQuietTime()) return "nap-busy-or-unsafe";
            if (napQuietTicks < napQuietNeeded()) return "nap-building-quiet-time";
            if (sleepPressure < NAP_MIN_SLEEP_PRESSURE) return "nap-pressure-low";
            if (isTooHungryToNap()) return "nap-hungry";
            return "nap-waiting-to-settle";
        }
        if (!dragon.canSleepNow()) return "species-rule";
        if (!canSleepInCurrentEnvironment()) return "unsafe-or-unsettled";
        if (dragon.isTame() && !shouldFollowOwnerSleepNow()) return "owner-awake";
        if (useSleepPressure && sleepPressure < adjustedSleepThreshold()) return "pressure-low";
        if (!dragon.getSleepPreferences().canSleepDuringConditions(dragon.level())
                && (!useSleepPressure || sleepPressure < CRITICAL_SLEEP_PRESSURE)) {
            return "circadian-awake";
        }
        return useSleepPressure && !dragon.isTame() ? "ready:idle-pick" : "ready";
    }

    private void publishBrainState(boolean intent) {
        dragon.getBrain().setMemory(DragonMemories.SLEEP_PRESSURE, sleepPressure);
        dragon.getBrain().setMemory(DragonMemories.SLEEP_INTENT, intent);
    }

    private boolean canBuildNapQuietTime() {
        return canBuildNapQuietTime(true);
    }

    private boolean canBuildNapQuietTime(boolean requireFooting) {
        if (!dragon.supportsNaps()) return false;
        if (dragon.isRestingSeated() ? !dragon.canDozeWhileResting()
                : !dragon.isTame() && !dragon.napsWhileWild()) return false;
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) return false;
        if (napCooldownTicks > 0) return false;
        if (!canSleepInCurrentEnvironment(requireFooting)) return false;
        return dragon.canNapNow() && !hasNapInterruptingTask() && canNapNearOwner();
    }

    private boolean hasNapInterruptingTask() {
        return dragon.isPassenger() || dragon.isDancing() || dragon.isInLove() || dragon.isAggressive()
                || DragonBehaviourEligibility.hasCommittedAction(dragon)
                || dragon.getBrain().hasMemoryValue(DragonMemories.ATTACK_TARGET)
                || dragon.getBrain().hasMemoryValue(DragonMemories.INVESTIGATION_TARGET)
                || dragon.getBrain().hasMemoryValue(DragonMemories.RESCUE_TARGET)
                || dragon.getBrain().hasMemoryValue(DragonMemories.BREED_TARGET);
    }

    public int commandBeforeSleep() {
        return sleepLocked && sleepCommandSnapshot >= 0 ? sleepCommandSnapshot : dragon.getCommand();
    }

    private boolean isTooHungryToNap() {
        return dragon.getHunger() < 35 || dragon.isDrivenByHunger();
    }

    private boolean canNapNearOwner() {
        if (!dragon.isTame() || commandBeforeSleep() != 0) return true;
        LivingEntity owner = dragon.getOwner();
        return owner != null && owner.isAlive() && owner.level() == dragon.level()
                && dragon.distanceToSqr(owner) <= NAP_OWNER_DISTANCE_SQR
                && owner.getDeltaMovement().horizontalDistanceSqr() <= 0.0025D;
    }

    private boolean shouldWakeFromNap() {
        return napTicksRemaining <= 0 || !dragon.supportsNaps() || !dragon.canNapNow() || dragon.isDrivenByHunger()
                || !canSleepInCurrentEnvironment() || hasNapInterruptingTask() || !canNapNearOwner()
                || dragon.isAerial()
                || (dragon.supportsSleep() && dragon.isTame() && shouldFollowOwnerSleepNow());
    }

    private int napQuietNeeded() {
        return dragon.isRestingSeated() ? Math.min(NAP_QUIET_TICKS, dragon.getRestTuning().napQuietTicks()) : NAP_QUIET_TICKS;
    }

    private void tickNapQuietTime() {
        if (!canBuildNapQuietTime()) {
            if (napQuietTicks > 0 && napFootingGapTicks < NAP_FOOTING_GRACE_TICKS
                    && !dragon.isAerial() && dragon.fallDistance < 1.0F
                    && Math.abs(dragon.getDeltaMovement().y) <= 0.5D && canBuildNapQuietTime(false)) {
                napFootingGapTicks++;
                return;
            }
            napQuietTicks = 0;
            napFootingGapTicks = 0;
            return;
        }
        napFootingGapTicks = 0;
        if (napQuietTicks < napQuietNeeded()) napQuietTicks++;
    }

    private boolean canSleepInCurrentEnvironment() {
        return canSleepInCurrentEnvironment(true);
    }

    private boolean canSleepInCurrentEnvironment(boolean requireFooting) {
        if (dragon.isDying() || !dragon.isAlive() || dragon.isDeadOrDying()) return false;
        if (dragon.isHuntFoodPursuitActive()) return false;
        if (dragon.isVehicle()) return false;
        if (dragon.getTarget() != null) return false;
        int recentCombatTick = Math.max(dragon.getLastDamagerTimestamp(), dragon.getLastHurtByMobTimestamp());
        int ticksSinceCombat = dragon.tickCount - recentCombatTick;
        if (recentCombatTick > 0
                && ticksSinceCombat >= 0
                && ticksSinceCombat < RECENT_COMBAT_SLEEP_BLOCK_TICKS) return false;
        if ((dragon.isInWaterOrBubble() && !dragon.canSleepInWater()) || dragon.isInLava()) return false;
        boolean alreadySleepingOrTransitioning = dragon.isSleeping() || dragon.isSleepTransitioning();
        boolean ownerBedSleep = shouldFollowOwnerSleepNow();
        boolean ownerSitCommand = dragon.isTame() && (dragon.isOrderedToSit() || dragon.getCommand() == 1);
        boolean waterSleeperAtRest = dragon.canSleepInWater() && dragon.isInWaterOrBubble();
        if (!alreadySleepingOrTransitioning) {
            if (requireFooting && !dragon.onGround() && !dragon.isGroundedForAi()
                    && !waterSleeperAtRest && !(ownerBedSleep && ownerSitCommand)) return false;
            if (dragon.isAerial()) {
                return false;
            }
        }

        if (dragon.isSleepSuppressed() && !shouldFollowOwnerSleepNow()) return false;
        return true;
    }

    private boolean tryStartNapping() {
        if (dragon.level().isClientSide()) return false;
        if (sleepActionCooldown > 0) return false;
        if (napQuietTicks < napQuietNeeded()) return false;
        if (sleepPressure < NAP_MIN_SLEEP_PRESSURE || isTooHungryToNap() || wantsToSleep()) return false;
        if (!canBuildNapQuietTime() || napFocus() != null) return false;
        if (dragon.getDeltaMovement().horizontalDistanceSqr() > 0.0001D) return false;
        if (dragon.isPlayingSeatedVocal()) return false;

        int durationRange = NAP_MAX_DURATION_TICKS - NAP_MIN_DURATION_TICKS + 1;
        napTicksRemaining = NAP_MIN_DURATION_TICKS + dragon.getRandom().nextInt(durationRange);
        napQuietTicks = 0;

        startSleepEnter(SleepKind.NAP);
        delaySleep(20, 40);

        return true;
    }

    public boolean tryStartSleeping() {
        if (sleepActionCooldown > 0) return false;
        if (!dragon.supportsSleep()) return false;
        if (!dragon.canSleepNow()) return false;
        if (!canSleepInCurrentEnvironment()) return false;
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) return false;
        dragon.startSleepEnter();
        delaySleep(20, 40);
        return true;
    }

    public boolean tryWakeUp() {
        if (!supportsRest()) return false;
        if (dragon.isSleepingExiting()) return false;
        if (!dragon.isSleeping() && !dragon.isSleepingEntering()) return false;
        dragon.startSleepExit();
        delaySleep(20, 40);
        return true;
    }

    public void forceWakeUp() {
        sleepActionCooldown = 0;
        if (!supportsRest()) {
            return;
        }
        if (dragon.isSleeping() || dragon.isSleepTransitioning()) {
            dragon.wakeUpImmediately();
        }
        delaySleep(90, 120);
    }

    public void delaySleep(int min, int max) {
        this.sleepActionCooldown = min + dragon.getRandom().nextInt(max - min + 1);
    }

    public int getSleepCooldown() {
        return sleepActionCooldown;
    }

    private boolean isOwnerSleeping() {
        LivingEntity owner = dragon.getOwner();
        if (!(owner instanceof Player player)) return false;
        if (!player.isSleeping() || !player.isAlive()) return false;
        return player.level() == dragon.level();
    }

    public void startSleepEnter() {
        startSleepEnter(SleepKind.NORMAL);
    }

    private void startSleepEnter(SleepKind kind) {
        if (sleeping || sleepingEntering || sleepingExiting || sleepTransitioning) {
            return;
        }
        sleepKind = kind;
        dragon.getEntityData().set(dataNapping, kind == SleepKind.NAP);
        if (kind == SleepKind.NORMAL) napTicksRemaining = 0;
        napQuietTicks = 0;
        sleepTransitioning = true;
        sleepingEntering = true;
        sleepingExiting = false;
        sleeping = false;
        sleepFallAsleepTriggered = false;
        sleepSitUpTriggered = false;
        sleepLoopTriggered = false;
        sleepLocked = true;
        startledWake = false;
        exhaustionSleep = kind == SleepKind.NORMAL && dragon.usesBrainSleepBehaviour()
                && sleepPressure >= CRITICAL_SLEEP_PRESSURE
                && (dragon.isDrivenByHunger()
                || !dragon.getSleepPreferences().canSleepDuringConditions(dragon.level()));
        sleepCommandSnapshot = dragon.getCommand();

        dragon.getEntityData().set(dataSleepingEntering, true);
        dragon.getEntityData().set(dataSleepingExiting, false);
        dragon.getEntityData().set(dataSleeping, false);

        boolean settledInSeat = dragon.getSitProgress() >= dragon.maxSitTicks() && !dragon.isInSitTransition();
        boolean alreadySeated = settledInSeat || dragon.sleepIsAlreadySeatedForSleep();
        boolean forceSitDown = dragon.sleepShouldForceSitDownOnEnter();
        boolean holdSeat = forceSitDown && settledInSeat;
        if (holdSeat || dragon.isTame() && (dragon.isOrderedToSit() || dragon.getCommand() == 1) && alreadySeated) {
            forceSitDown = false;
        }
        lockSleepCommand();
        dragon.sleepOnFreezeTick();
        if (alreadySeated && !forceSitDown) {
            if (holdSeat) dragon.setOrderedToSit(true);
            sleepTransitionTicks = dragon.sleepGetFallAsleepDuration();
            sleepFallAsleepTriggered = true;
            dragon.sleepOnFallAsleepAnimation();
        } else {
            if (dragon.sleepUseSitDownTimer()) {
                sleepTransitionTicks = dragon.sleepGetSitDownDuration();
            } else {
                sleepTransitionTicks = dragon.sleepGetFallAsleepDuration();
            }
            dragon.sleepOnSitDownAnimation();
        }
    }

    public void startSleepExit() {
        if ((!sleeping && !sleepingEntering) || sleepingExiting) {
            return;
        }
        pendingSleepRestore = false;
        sleeping = false;
        sleepingEntering = false;
        sleepingExiting = true;
        sleepTransitioning = true;
        sleepSitUpTriggered = false;
        sleepLoopTriggered = false;
        sleepTransitionTicks = dragon.sleepGetWakeUpDuration();

        dragon.getEntityData().set(dataSleeping, false);
        dragon.getEntityData().set(dataSleepingEntering, false);
        dragon.getEntityData().set(dataSleepingExiting, true);

        dragon.sleepOnWakeUpAnimation();
        dragon.sleepOnExitStarted();
        suppressSleep(dragon.sleepGetExitSuppressionTicks());
    }

    public void wakeUpImmediately() {
        boolean wasNapping = isNapping();
        boolean wasLocked = sleepLocked;
        int command = sleepCommandSnapshot >= 0 ? sleepCommandSnapshot : dragon.getCommand();
        pendingSleepRestore = false;
        suppressSleep(dragon.sleepGetWakeUpSuppressionTicks());
        sleepTransitionTicks = 0;
        sleepTransitioning = false;
        sleepFallAsleepTriggered = false;
        sleepSitUpTriggered = false;
        sleepLoopTriggered = false;
        sleeping = false;
        sleepingEntering = false;
        sleepingExiting = false;
        if (!wasNapping) {
            sleepLocked = false;
            sleepCommandSnapshot = -1;
        }
        exhaustionSleep = false;
        bumpAmbientCooldown(10);

        dragon.getEntityData().set(dataSleeping, false);
        dragon.getEntityData().set(dataSleepingEntering, false);
        dragon.getEntityData().set(dataSleepingExiting, false);
        dragon.sleepOnWakeUpImmediate();
        releaseSleepLock();
        if (!wasLocked) return;
        if (dragon.getCommand() != command) dragon.setCommand(command);
        if (command == 1 && dragon.isTame()) dragon.setOrderedToSit(true);
    }

    public void suppressSleep(int ticks) {
        sleepReentryCooldownTicks = Math.max(sleepReentryCooldownTicks, ticks);
    }

    public boolean isSleepSuppressed() {
        return sleepReentryCooldownTicks > 0;
    }

    public void saveToNBT(CompoundTag tag) {
        tag.putFloat("SleepPressure", sleepPressure);
        // Save the destination of a transition. Never replay a one-shot clip on load.
        if (sleepLocked && !isNapping()) {
            tag.putBoolean("DragonSleeping", sleeping || sleepingEntering);
            if (exhaustionSleep && !sleepingExiting) tag.putBoolean("ExhaustionSleep", true);
        }
        if (dragon.supportsNaps() || isNapping()) {
            tag.putBoolean("Napping", isNapping());
            tag.putBoolean("NapResting", isNapping() && (sleeping || sleepingEntering));
            tag.putInt("NapTicksRemaining", napTicksRemaining);
            tag.putInt("NapCooldownTicks", napCooldownTicks);
            tag.putInt("NapQuietTicks", napQuietTicks);
        }
        if (sleepLocked && sleepCommandSnapshot >= 0) {
            tag.putInt("SleepCommandSnapshot", sleepCommandSnapshot);
        }
    }

    public void loadFromNBT(CompoundTag tag) {
        if (tag.contains("SleepPressure")) {
            sleepPressure = Math.max(0.0F, Math.min(MAX_SLEEP_PRESSURE, tag.getFloat("SleepPressure")));
        }
        boolean savedNap = tag.getBoolean("Napping");
        // A false DragonSleeping marks a wake in progress. Its temporary sit command
        // still needs releasing once the species has loaded its own command data.
        pendingSleepRestore = savedNap || tag.contains("DragonSleeping");
        sleepCommandSnapshot = pendingSleepRestore && tag.contains("SleepCommandSnapshot")
                ? tag.getInt("SleepCommandSnapshot") : -1;
        napTicksRemaining = Math.max(0, Math.min(NAP_MAX_DURATION_TICKS, tag.getInt("NapTicksRemaining")));
        napCooldownTicks = Math.max(0, Math.min(NAP_COOLDOWN_TICKS, tag.getInt("NapCooldownTicks")));
        napQuietTicks = Math.max(0, Math.min(NAP_QUIET_TICKS, tag.getInt("NapQuietTicks")));
        sleepKind = savedNap ? SleepKind.NAP : SleepKind.NORMAL;
        sleeping = savedNap
                ? tag.getBoolean("NapResting") && dragon.supportsNaps() && napTicksRemaining > 0
                : tag.getBoolean("DragonSleeping") && dragon.supportsSleep();
        currentPhase = sleeping ? SleepPhase.SLEEPING : SleepPhase.IDLE;

        sleepTransitionTicks = 0;
        sleepTransitioning = false;
        sleepFallAsleepTriggered = false;
        sleepSitUpTriggered = false;
        sleepLoopTriggered = false;
        sleepingEntering = false;
        sleepingExiting = false;
        sleepLocked = pendingSleepRestore;
        exhaustionSleep = sleeping && !savedNap && tag.getBoolean("ExhaustionSleep");
        sleepDisturbance = 0.0F;
        lastDisturbanceTick = Long.MIN_VALUE;
        lastHandledSound = null;
        lastDisturbanceCause = "none";

        dragon.getEntityData().set(dataNapping, savedNap);
        dragon.getEntityData().set(dataSleeping, sleeping);
        dragon.getEntityData().set(dataSleepingEntering, false);
        dragon.getEntityData().set(dataSleepingExiting, false);
    }

    private void tickSleepTransitions() {
        if (!(sleeping || sleepingEntering || sleepingExiting || sleepTransitioning)) {
            return;
        }

        dragon.sleepOnFreezeTick();

        if (sleepingEntering) {
            if (!sleepFallAsleepTriggered) {
                if (dragon.sleepUseSitDownTimer()) {
                    if (sleepTransitionTicks > 0) {
                        sleepTransitionTicks--;
                        if (sleepTransitionTicks > 0) {
                            return;
                        }
                    }
                    if (dragon.sleepRequireSeatedBeforeFallAsleep() && !dragon.sleepIsAlreadySeatedForSleep()) {
                        return;
                    }
                    sleepFallAsleepTriggered = true;
                    sleepTransitionTicks = dragon.sleepGetFallAsleepDuration();
                    dragon.sleepOnFallAsleepAnimation();
                    return;
                }

                if (!dragon.sleepIsAlreadySeatedForSleep()) {
                    sleepTransitionTicks = dragon.sleepGetFallAsleepDuration();
                    return;
                }

                sleepFallAsleepTriggered = true;
                sleepTransitionTicks = dragon.sleepGetFallAsleepDuration();
                dragon.sleepOnFallAsleepAnimation();
            }

            if (sleepTransitionTicks > 0) {
                sleepTransitionTicks--;
                int leadTicks = dragon.sleepGetLoopLeadTicks();
                if (leadTicks > 0 && !sleepLoopTriggered && sleepTransitionTicks == leadTicks) {
                    sleepLoopTriggered = true;
                    dragon.sleepOnLoopAnimation();
                }
                if (sleepTransitionTicks > 0) {
                    return;
                }
            }

            sleeping = true;
            sleepingEntering = false;
            sleepTransitioning = false;
            sleepFallAsleepTriggered = false;
            dragon.getEntityData().set(dataSleepingEntering, false);
            dragon.getEntityData().set(dataSleeping, true);
            if (!sleepLoopTriggered) {
                dragon.sleepOnLoopAnimation();
                sleepLoopTriggered = true;
            }
            dragon.sleepOnEntered();
            return;
        }

        if (sleepingExiting) {
            if (sleepTransitionTicks > 0) {
                sleepTransitionTicks--;
                if (sleepTransitionTicks > 0) {
                    return;
                }
            }

            if (dragon.sleepUseSitUpAfterWake()) {
                if (!sleepSitUpTriggered) {
                    boolean staySeated = dragon.sleepShouldStaySeatedAfterWake(sleepCommandSnapshot);
                    if (staySeated || dragon.lingerAfterWake(wasStartled(), true)) {
                        sleeping = false;
                        sleepSitUpTriggered = false;
                        sleepingExiting = false;
                        sleepTransitioning = false;
                        sleepTransitionTicks = 0;
                        bumpAmbientCooldown(10);
                        dragon.getEntityData().set(dataSleepingExiting, false);
                        dragon.getEntityData().set(dataSleeping, false);
                        if (staySeated) dragon.sleepOnExitSeated();
                        releaseSleepLock();
                        return;
                    }

                    sleepSitUpTriggered = true;
                    sleepTransitionTicks = dragon.sleepGetSitUpDuration() + AnimationHelper.SIT_UP_TRANSITION_TICKS;
                    dragon.sleepOnSitUpAnimation();
                    return;
                }
            }

            boolean wokeSeated = !sleepSitUpTriggered && dragon.getSitProgress() > 0.0F;
            sleeping = false;
            sleepingExiting = false;
            sleepTransitioning = false;
            sleepSitUpTriggered = false;
            exhaustionSleep = false;
            dragon.getEntityData().set(dataSleepingExiting, false);
            dragon.getEntityData().set(dataSleeping, false);
            bumpAmbientCooldown(10);
            if (wokeSeated) dragon.lingerAfterWake(wasStartled(), true);
            releaseSleepLock();
        }
    }

    private void tickSleepCooldowns() {
        if (sleepAmbientCooldownTicks > 0) sleepAmbientCooldownTicks--;
        if (sleepReentryCooldownTicks > 0) sleepReentryCooldownTicks--;
        if (napCooldownTicks > 0) napCooldownTicks--;
        if (sleepKind == SleepKind.NAP && sleeping && napTicksRemaining > 0) napTicksRemaining--;
    }

    private void releaseSleepLock() {
        if (sleepLocked) {
            int desired = sleepCommandSnapshot >= 0 ? sleepCommandSnapshot : dragon.getCommand();
            sleepCommandSnapshot = -1;
            sleepLocked = false;
            updatingSleepCommand = true;
            try {
                dragon.sleepOnUnlockCommand(desired);
            } finally {
                updatingSleepCommand = false;
            }
        }
        if (sleepKind == SleepKind.NAP) {
            napCooldownTicks = Math.max(napCooldownTicks, NAP_COOLDOWN_TICKS);
            napTicksRemaining = 0;
            napQuietTicks = 0;
            sleepKind = SleepKind.NORMAL;
        }
        dragon.getEntityData().set(dataNapping, false);
    }

    private void lockSleepCommand() {
        updatingSleepCommand = true;
        try {
            dragon.sleepOnLockCommand(sleepCommandSnapshot);
        } finally {
            updatingSleepCommand = false;
        }
    }

    public void onCommandChanged(int command) {
        if (dragon.level().isClientSide || !isNapping() && !sleepingExiting || !sleepLocked || updatingSleepCommand
                || command == dragon.getCommand()) return;
        sleepCommandSnapshot = command;
        startledWake = true;
        if (sleeping || sleepingEntering) startSleepExit();
    }

    private boolean wasStartled() {
        if (startledWake || dragon.getTarget() != null) return true;
        int hurtAt = Math.max(dragon.getLastDamagerTimestamp(), dragon.getLastHurtByMobTimestamp());
        int since = dragon.tickCount - hurtAt;
        return hurtAt > 0 && since >= 0 && since < STARTLE_TICKS;
    }

    private void restorePendingSleep() {
        if (!pendingSleepRestore) return;
        pendingSleepRestore = false;
        if (!sleeping) {
            int desired = sleepCommandSnapshot >= 0 ? sleepCommandSnapshot : dragon.getCommand();
            releaseSleepLock();
            if (desired != 1 && dragon.isOrderedToSit()) dragon.setOrderedToSit(false);
            dragon.forceSitProgress(dragon.isOrderedToSit() ? dragon.maxSitTicks() : 0.0F);
            return;
        }
        lockSleepCommand();
        dragon.sleepOnLoopAnimation();
        sleepLoopTriggered = true;
        dragon.sleepOnEntered();
        if (dragon.isOrderedToSit()) dragon.forceSitProgress(dragon.maxSitTicks());
    }

    private enum SleepKind {
        NORMAL,
        NAP
    }

    private enum SleepPhase {
        IDLE,
        ENTERING,
        SLEEPING,
        EXITING
    }
}
