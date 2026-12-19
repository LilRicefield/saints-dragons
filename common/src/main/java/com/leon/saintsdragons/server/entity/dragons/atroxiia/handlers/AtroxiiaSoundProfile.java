package com.leon.saintsdragons.server.entity.dragons.atroxiia.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

public final class AtroxiiaSoundProfile implements DragonSoundProfile {
    public static final AtroxiiaSoundProfile INSTANCE = new AtroxiiaSoundProfile();

    private static final Map<String, Integer> VOCAL_WINDOWS = Map.of(
            "grumble1", 40,
            "grumble2", 40,
            "grumble3", 60,
            "atroxiia_flex", 80
    );

    private AtroxiiaSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks.
        return switch (clip) {
            case "down" -> 41;
            case "fall_asleep" -> 25;
            case "wake_up" -> 46;
            case "up" -> 29;
            default -> transitionTicks;
        };
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon,
                                        String key, String locator) {
        if ("step".equals(key) || "atroxiia_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.ATROXIIA_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        return "atroxiia_flex".equals(key);
    }

    @Override
    public int getVocalAnimationWindowTicks(String key) {
        return VOCAL_WINDOWS.getOrDefault(key, -1);
    }

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, ModSounds.ATROXIIA_EAT,
                        1.0F, 1.0F, 0.0F, true, false, true)
                : null;
    }

    @Override
    public DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon,
                                        String key, DragonEntity.VocalEntry entry) {
        if (entry == null || entry.soundSupplier() == null) {
            return null;
        }
        if ("eat".equals(key)) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), 1.0F, 50);
        }
        int duration = VOCAL_WINDOWS.getOrDefault(key, -1);
        if (duration < 0) {
            return null;
        }
        float pitch = entry.basePitch();
        if (entry.pitchVariance() != 0.0F) {
            pitch += dragon.getRandom().nextFloat() * entry.pitchVariance();
        }
        if ("atroxiia_flex".equals(key)) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), pitch, AtroxiiaStatProfile.Entity.FLEX_SOUND_TICKS);
        }
        return DragonSoundSpec.moving(
                entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
    }
}
