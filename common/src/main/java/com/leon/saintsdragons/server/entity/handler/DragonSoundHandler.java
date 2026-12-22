package com.leon.saintsdragons.server.entity.handler;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonEntity.VocalEntry;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import com.leon.saintsdragons.sound.server.DragonSoundOrchestrator;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class DragonSoundHandler {
    private final DragonEntity dragon;
    private final DragonSoundProfile profile;
    private static final int MIN_OVERLAP_GUARD_TICKS = 5;
    private static final Map<String, Integer> GENERIC_VOCAL_WINDOWS = Map.of(
            "hurt", 20,
            "die", 62
    );
    private final Map<String, Integer> vocalCooldowns = new HashMap<>();
    private static final int COOLDOWN_PRUNE_INTERVAL_TICKS = 200;
    private int pruneCooldownCounter = 0;
    private SoundEvent restSound;
    private String restTrigger;
    private int restTransitionEndTick;
    // Recordings can outlast their pose and overlap the next rest clip.
    private Map<SoundEvent, Integer> restClipEnds;

    public DragonSoundHandler(DragonEntity dragon) {
        this.dragon = dragon;
        DragonSoundProfile providedProfile = dragon.getSoundProfile();
        this.profile = providedProfile != null ? providedProfile : DragonSoundProfile.EMPTY;
    }

    public void tick() {
        if (++pruneCooldownCounter >= COOLDOWN_PRUNE_INTERVAL_TICKS) {
            pruneCooldownCounter = 0;
            vocalCooldowns.entrySet().removeIf(entry -> entry.getValue() <= dragon.tickCount);
        }
    }

    private boolean isInCooldown(String key) {
        Integer cooldown = vocalCooldowns.get(key);
        return cooldown != null && cooldown > dragon.tickCount;
    }

    private void startCooldown(String key) {
        int window = GENERIC_VOCAL_WINDOWS.getOrDefault(key, 20);
        vocalCooldowns.put(key, dragon.tickCount + Math.max(window, MIN_OVERLAP_GUARD_TICKS));
    }

    public void playVocal(String vocalKey) {
        if (dragon.isRemoved() || dragon.isDeadOrDying()) {
            return;
        }
        if (dragon.isBaby() && isGrumbleVocal(vocalKey)) {
            return;
        }
        if (isInCooldown(vocalKey)) {
            return;
        }
        startCooldown(vocalKey);
        DragonSoundProfile profile = dragon.getSoundProfile();
        if (profile != null && profile.handleVocal(this, dragon, vocalKey)) {
            return;
        }

        DragonEntity.VocalEntry entry = resolveVocalEntry(profile, vocalKey);
        if (entry == null || entry.soundSupplier() == null) {
            return;
        }
        if (!entry.allowDuringSleep() && (dragon.isSleeping() || dragon.isSleepTransitioning())) {
            return;
        }
        if (!entry.allowWhenSitting() && dragon.isStayOrSitMuted()) {
            return;
        }

        if (entry.animationId() != null && !entry.animationId().isEmpty()) {
            String controllerId = entry.controllerId() != null && !entry.controllerId().isEmpty() 
                ? entry.controllerId() 
                : "action";
            dragon.triggerHitboxAnimation(controllerId, vocalKey);
        }

        DragonSoundSpec vocalSpec = profile != null ? profile.getVocalSpec(this, dragon, vocalKey, entry) : null;
        if (vocalSpec != null) {
            if ("eat".equals(vocalKey)) {
                vocalCooldowns.put(vocalKey, dragon.tickCount
                        + Math.max(MIN_OVERLAP_GUARD_TICKS, vocalSpec.durationTicks()));
            }
            DragonSoundOrchestrator.play(dragon, vocalSpec);
        }
    }

    private static boolean isGrumbleVocal(String key) {
        return key != null && key.contains("grumble");
    }

    /** Movement triggers replace one another, including when an ability interrupts a rest transition. */
    public void onMovementAnimation(String trigger) {
        // Sleep and sit controllers can report the same pose change on adjacent ticks.
        if (restTrigger != null && restTrigger.equals(trigger) && dragon.tickCount < restTransitionEndTick) {
            return;
        }
        // Sleep timers can count their first tick immediately. Trust the normal handoff even a tick early.
        boolean continuing = AnimationHelper.SIT_DOWN.equals(restTrigger) && AnimationHelper.FALL_ASLEEP.equals(trigger)
                || AnimationHelper.WAKE_UP.equals(restTrigger) && AnimationHelper.SIT_UP.equals(trigger);
        finishRestSound(continuing);
        if (trigger == null) return;
        switch (trigger) {
            case AnimationHelper.SIT_DOWN -> {
                int ticks = dragon.sleepGetSitDownDuration();
                playRestSound(trigger, "down", ticks > 0 ? ticks : Math.round(dragon.maxSitTicks()));
            }
            case AnimationHelper.SIT_UP -> playRestSound(trigger, "up", dragon.sleepGetSitUpDuration());
            case AnimationHelper.FALL_ASLEEP, "fall_asleep_underwater" ->
                    playRestSound(trigger, trigger, dragon.sleepGetFallAsleepDuration());
            case AnimationHelper.WAKE_UP, "wake_up_underwater" ->
                    playRestSound(trigger, trigger, dragon.sleepGetWakeUpDuration());
        }
    }

    private void playRestSound(String trigger, String clip, int ticks) {
        if (ticks <= 0 || dragon.isBaby() || dragon.isSilent() || dragon.isRemoved() || dragon.isDeadOrDying()) return;
        SoundEvent sound = profile.getRestSound(dragon, clip);
        if (sound == null) return;
        restTrigger = trigger;
        restSound = sound;
        // An interrupted pose cancels its sound. A completed pose lets the recording trail off.
        restTransitionEndTick = dragon.tickCount + ticks;
        int clipTicks = profile.getRestClipTicks(clip, ticks);
        if (restClipEnds == null) restClipEnds = new HashMap<>();
        restClipEnds.values().removeIf(end -> end <= dragon.tickCount);
        restClipEnds.put(sound, dragon.tickCount + clipTicks);
        playMovingEntityClip(sound, 1.0F, 1.0F, clipTicks);
    }

    public void stopRestClipsForMounting() {
        if (restClipEnds != null) {
            restClipEnds.forEach((sound, end) -> {
                if (dragon.tickCount < end) stopMovingEntitySound(sound);
            });
            restClipEnds = null;
        }
        restSound = null;
        restTrigger = null;
        restTransitionEndTick = 0;
    }

    public void stopRestSound(String trigger) {
        if (trigger == null || trigger.equals(restTrigger)) finishRestSound(false);
    }

    private void finishRestSound(boolean continuing) {
        if (restSound == null) return;
        if (!continuing && dragon.tickCount < restTransitionEndTick) {
            stopMovingEntitySound(restSound);
            restClipEnds.remove(restSound);
        }
        restSound = null;
        restTrigger = null;
    }

    public void playMovingEntitySound(SoundEvent sound, float volume, float pitch, int durationTicks) {
        if (sound == null) {
            return;
        }
        DragonSoundOrchestrator.play(
                dragon,
                DragonSoundSpec.moving(sound, SoundSource.NEUTRAL, volume, pitch, durationTicks)
        );
    }

    public void playMovingEntityClip(SoundEvent sound, float volume, float pitch, int clipTicks) {
        DragonSoundOrchestrator.play(dragon,
                DragonSoundSpec.movingClip(sound, SoundSource.NEUTRAL, volume, pitch, clipTicks));
    }

    public void stopMovingEntitySound(SoundEvent sound) {
        DragonSoundOrchestrator.stopMoving(dragon, sound);
    }

    public void playWorldSound(SoundEvent sound, float volume, float pitch) {
        if (sound == null) {
            return;
        }
        DragonSoundOrchestrator.play(
                dragon,
                DragonSoundSpec.world(sound, SoundSource.NEUTRAL, volume, pitch)
        );
    }


    public void playClientSound(DragonEntity dragon, Vec3 position, SoundEvent sound, float volume, float pitch) {
        double x = position != null ? position.x : dragon.getX();
        double y = position != null ? position.y : dragon.getY();
        double z = position != null ? position.z : dragon.getZ();
        Level level = dragon.level();
        if (level.isClientSide) {
            level.playLocalSound(x, y, z, sound, SoundSource.NEUTRAL, volume, pitch, false);
        } else {
            level.playSound(null, x, y, z, sound, SoundSource.NEUTRAL, volume, pitch);
        }
    }

    private DragonEntity.VocalEntry resolveVocalEntry(DragonSoundProfile profile, String key) {
        DragonEntity.VocalEntry entry = dragon.getVocalEntries().get(key);
        if (entry != null) {
            return entry;
        }
        if (profile != null) {
            entry = profile.getFallbackVocalEntry(key);
            if (entry != null) {
                return entry;
            }
        }
        int underscore = key.indexOf('_');
        while (underscore > 0) {
            String suffix = key.substring(underscore + 1);
            entry = dragon.getVocalEntries().get(suffix);
            if (entry != null) {
                return entry;
            }
            if (profile != null) {
                entry = profile.getFallbackVocalEntry(suffix);
                if (entry != null) {
                    return entry;
                }
            }
            underscore = key.indexOf('_', underscore + 1);
        }
        return null;
    }

    public DragonSoundProfile getProfile() {
        return profile;
    }

    public DragonEntity getDragon() {
        return dragon;
    }

}
