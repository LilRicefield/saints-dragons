package com.leon.saintsdragons.server.entity.dragons.stegonaut.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.config.dragon.profile.StegonautStatProfile;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

public final class StegonautSoundProfile implements DragonSoundProfile {

    public static final StegonautSoundProfile INSTANCE = new StegonautSoundProfile();

    private static final Map<String, Boolean> BABY_ALLOWED_KEYS = Map.ofEntries(
            Map.entry("stegonaut_eat", true),
            Map.entry("stegonaut_hurt", true),
            Map.entry("stegonaut_die", true)
    );

    private static final Map<String, Integer> VOCAL_WINDOWS = Map.ofEntries(
            Map.entry("grumble1", 54),
            Map.entry("grumble2", 83),
            Map.entry("grumble3", 60),
            Map.entry("stegonaut_flex", 140),
            Map.entry("stegonaut_hurt", 30),
            Map.entry("stegonaut_die", 55)
    );

    private StegonautSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks, including the release after the pose settles.
        return switch (clip) {
            case "down" -> 58;
            case "fall_asleep" -> 50;
            case "wake_up" -> 47;
            case "up" -> 31;
            default -> transitionTicks;
        };
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        if ("step".equals(key) || "stegonaut_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.STEGONAUT_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        if (dragon.isBaby() && key.startsWith("stegonaut_") && !BABY_ALLOWED_KEYS.containsKey(key)) {
            return true;
        }
        return key.startsWith("stegonaut_");
    }

    @Override
    public int getVocalAnimationWindowTicks(String key) {
        return VOCAL_WINDOWS.getOrDefault(key, -1);
    }

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, ModSounds.STEGONAUT_EAT,
                        1.0F, 1.0F, 0.0F, true, false, true)
                : null;
    }

    @Override
    public DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon, String key, DragonEntity.VocalEntry entry) {
        if (entry == null || entry.soundSupplier() == null) {
            return null;
        }
        if ("eat".equals(key)) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), dragon.isBaby() ? 1.6F : entry.basePitch(), 23);
        }
        if (dragon.isBaby()) {
            return null;
        }
        int duration = switch (key) {
            case "grumble1", "stegonaut_grumble1" -> 54;
            case "grumble2", "stegonaut_grumble2" -> 83;
            case "grumble3", "stegonaut_grumble3" -> 60;
            case "stegonaut_flex" -> StegonautStatProfile.Entity.FLEX_SOUND_TICKS;
            default -> -1;
        };
        if (duration < 0) {
            return null;
        }
        float pitch = entry.basePitch();
        if (entry.pitchVariance() != 0f) {
            pitch += dragon.getRandom().nextFloat() * entry.pitchVariance();
        }
        if ("stegonaut_flex".equals(key)) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
        }
        return DragonSoundSpec.moving(entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
    }
}
