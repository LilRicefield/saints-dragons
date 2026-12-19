package com.leon.saintsdragons.server.entity.dragons.volitans.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

public final class VolitansSoundProfile implements DragonSoundProfile {

    public static final VolitansSoundProfile INSTANCE = new VolitansSoundProfile();

    private static final Map<String, Boolean> BABY_ALLOWED_KEYS = Map.ofEntries(
            Map.entry("volitans_eat", true),
            Map.entry("volitans_hurt", true),
            Map.entry("volitans_die", true)
    );

    private VolitansSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks, including the release after the pose settles.
        return switch (clip) {
            case "down" -> 47;
            case "fall_asleep" -> 60;
            case "wake_up" -> 41;
            case "up" -> 28;
            default -> transitionTicks;
        };
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        if ("step".equals(key) || "volitans_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.VOLITANS_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        if (dragon.isBaby() && key.startsWith("volitans_") && !BABY_ALLOWED_KEYS.containsKey(key)) {
            return false;
        }
        if (key.startsWith("volitans_flap") || key.startsWith("flap")) {
            playWingFlap(handler, dragon);
            return true;
        }
        return key.startsWith("volitans_");
    }

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, ModSounds.VOLITANS_EAT,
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
                    entry.volume(), dragon.isBaby() ? 1.6F : entry.basePitch(), 29);
        }
        int duration = switch (key) {
            case "grumble1", "volitans_grumble1" -> 67;
            case "grumble2", "volitans_grumble2" -> 29;
            case "grumble3", "volitans_grumble3" -> 25;
            default -> -1;
        };
        if (duration < 0) {
            return null;
        }
        float pitch = entry.basePitch();
        if (entry.pitchVariance() != 0f) {
            pitch += dragon.getRandom().nextFloat() * entry.pitchVariance();
        }
        return DragonSoundSpec.moving(entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
    }

    private void playWingFlap(DragonSoundHandler handler, DragonEntity dragon) {
        float volume = dragon.isBaby() ? 0.7f : 1.0f;
        float pitch = 0.96f + (dragon.getRandom().nextFloat() - 0.5f) * 0.10f;
        handler.playClientSound(dragon, dragon.position(), ModSounds.VOLITANS_FLAP.get(), volume, pitch);
    }
}
