package com.leon.saintsdragons.server.entity.ability.abilities.raevyx;

import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;

import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.server.data.RaevyxStormSavedData;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxAnimationHandler;
import com.leon.saintsdragons.common.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.*;

public class RaevyxTempestAscendantAbility extends DragonAbility<Raevyx> {
    private static final int DEFAULT_SUPERCHARGE_TICKS = RaevyxStatProfile.TempestAscendantAbility.DEFAULT_SUPERCHARGE_TICKS;
    private static final int DEFAULT_COOLDOWN_TICKS = RaevyxStatProfile.TempestAscendantAbility.DEFAULT_COOLDOWN_TICKS;
    private static final int MIN_SUPERCHARGE_TICKS = RaevyxStatProfile.TempestAscendantAbility.MIN_SUPERCHARGE_TICKS;
    private static final int MIN_COOLDOWN_TICKS = RaevyxStatProfile.TempestAscendantAbility.MIN_COOLDOWN_TICKS;
    public record ShakeWindow(float startTick, float endTick, float intensity) {
        public boolean contains(float tick) {
            return tick >= startTick && tick < endTick;
        }
    }

    public record CastTiming(int castTicks, float introTicks, int burstTicks, int soundTicks,
                             ShakeWindow firstShake, ShakeWindow secondShake) {
        public float chargeTick() { return introTicks + burstTicks; }
        public float starFlashTick() { return introTicks - 7.0F; }
    }

    public static final CastTiming GROUND_TIMING = new CastTiming(104, 3.1667F * 20, 10, 144,
            new ShakeWindow(1.59F * 20, 2.67F * 20, 1.25F),
            new ShakeWindow(3.35F * 20, 4.60F * 20, 1.75F));
    public static final CastTiming AIR_TIMING = new CastTiming(110, 38.4F, 8, 150,
            new ShakeWindow(35, 110, 1.5F), null);

    public static CastTiming timingFor(boolean airCast) {
        return airCast ? AIR_TIMING : GROUND_TIMING;
    }

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionInfinite(AbilitySectionType.STARTUP),
            new AbilitySectionInstant(AbilitySectionType.ACTIVE),
            new AbilitySectionDuration(AbilitySectionType.RECOVERY, RaevyxStatProfile.TempestAscendantAbility.RECOVERY_TICKS)
    };

    private boolean isGroundCast;
    private ShakeWindow activeShake;
    private boolean superchargeStarted;
    private CastTiming timing = GROUND_TIMING;

    public RaevyxTempestAscendantAbility(DragonAbilityType<Raevyx, RaevyxTempestAscendantAbility> type, Raevyx user) {
        super(type, user, TRACK, RaevyxStatProfile.TempestAscendantAbility.COOLDOWN_TICKS);
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != AbilitySectionType.STARTUP) {
            return;
        }

        if (getLevel().isClientSide) return;
        float ticks = getUser().getStormCastAge(0);
        if (ticks >= timing.chargeTick()) commitSupercharge();
        updateScreenShake(ticks);
        if (ticks >= timing.castTicks()) {
            nextSection();
        }
    }

    private void updateScreenShake(float ticks) {
        if (!isGroundCast) {
            if (timing.firstShake().contains(ticks)) {
                getUser().triggerScreenShake(timing.firstShake().intensity());
            }
            return;
        }
        ShakeWindow window = null;
        if (timing.firstShake().contains(ticks)) {
            window = timing.firstShake();
        } else if (timing.secondShake() != null && timing.secondShake().contains(ticks)) {
            window = timing.secondShake();
        }
        if (window == activeShake) {
            return;
        }
        clearCastShake();
        activeShake = window;
        if (window != null) {
            int remainingTicks = Math.max(1, (int) Math.ceil(window.endTick() - ticks));
            getUser().triggerScreenShake(window.intensity(), remainingTicks);
        }
    }

    private void clearCastShake() {
        if (activeShake != null) {
            getUser().clearScreenShake();
            activeShake = null;
        }
    }

    private void commitSupercharge() {
        if (superchargeStarted) return;
        // Interruptions before this point grant nothing. Afterward the earned charge remains.
        getUser().startSupercharge(getConfiguredSuperchargeTicks());
        superchargeStarted = true;
    }

    @Override
    protected boolean canContinueUsing() {
        return getUser().isAlive();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) return;
        if (section.sectionType == AbilitySectionType.STARTUP) {
            superchargeStarted = false;
            isGroundCast = !getUser().isFlying();
            timing = timingFor(!isGroundCast);
            getUser().setStormVisuals(true, !isGroundCast);
            getUser().startTemporaryInvuln(timing.castTicks());
            int movementLockTicks = isGroundCast ? timing.castTicks()
                    : RaevyxStatProfile.TempestAscendantAbility.AIR_MOVEMENT_LOCK_TICKS;
            getUser().lockRiderControls(movementLockTicks);
            getUser().lockTakeoff(movementLockTicks);
            clearCastShake();

            if (isGroundCast) {
                getUser().triggerAnim(RaevyxAnimationHandler.ACTION_CONTROLLER, "summon_storm");
                if (!getUser().level().isClientSide) {
                    getUser().getSoundHandler().playMovingEntityClip(ModSounds.RAEVYX_SUMMON_STORM.get(), 1.6f, 1.0f, timing.soundTicks());
                }
            } else {
                getUser().setDeltaMovement(Vec3.ZERO);
                getUser().resetRiderFlightThrottle();
                getUser().triggerAnim(AnimationHelper.FLIGHT_CONTROLLER, "summon_storm_air");
                if (!getUser().level().isClientSide) {
                    getUser().getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_SUMMON_STORM_AIR.get(), 1.6f, 1.0f, timing.soundTicks());
                }
            }
        } else if (section.sectionType == AbilitySectionType.ACTIVE) {
            if (!getLevel().isClientSide) {
                int stormDurationTicks = getConfiguredStormDurationTicks();

                if (getLevel() instanceof ServerLevel server) {
                    var ld = server.getLevelData();
                    if (ld instanceof ServerLevelData data) {
                        RaevyxStormSavedData.beforeSummoning(server);
                        int rainTicks = data.isRaining() ? Math.max(data.getRainTime(), stormDurationTicks) : stormDurationTicks;
                        int thunderTicks = data.isThundering() ? Math.max(data.getThunderTime(), stormDurationTicks) : stormDurationTicks;
                        server.setWeatherParameters(0, stormDurationTicks, true, true);
                        data.setRainTime(rainTicks);
                        data.setThunderTime(thunderTicks);
                    }

                    server.playSound(null, getUser().blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                            SoundSource.WEATHER, 6.0f, 0.9f);
                }
            }
        }
    }

    @Override
    protected void endSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == AbilitySectionType.STARTUP) {
            if (isGroundCast) {
                releaseLocks();
            } else {
                getUser().setStormVisuals(false, false);
                clearCastShake();
            }
        }
    }

    @Override
    public void end() {
        releaseLocks();
        getUser().clearTemporaryInvuln();
        super.end();
    }

    private void releaseLocks() {
        getUser().setStormVisuals(false, false);
        getUser().clearTakeoffLock();
        getUser().clearRiderControlLock();
        clearCastShake();
    }

    @Override
    public int getMaxCooldown() {
        return getConfiguredCooldownTicks();
    }

    private int getConfiguredSuperchargeTicks() {
        int ticks = (int) Math.round(DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                .extraDouble("tempest_ascendant_supercharge_ticks", DEFAULT_SUPERCHARGE_TICKS));
        return Math.max(MIN_SUPERCHARGE_TICKS, ticks);
    }

    private int getConfiguredCooldownTicks() {
        int ticks = (int) Math.round(DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                .extraDouble("tempest_ascendant_cooldown_ticks", DEFAULT_COOLDOWN_TICKS));
        return Math.max(MIN_COOLDOWN_TICKS, ticks);
    }

    private int getConfiguredStormDurationTicks() {
        int ticks = (int) Math.round(DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                .extraDouble("tempest_ascendant_duration_ticks", DEFAULT_SUPERCHARGE_TICKS));
        return Math.max(MIN_SUPERCHARGE_TICKS, ticks);
    }
}
