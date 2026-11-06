package com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

public final class IgnivorusSoundProfile implements DragonSoundProfile {

    public static final IgnivorusSoundProfile INSTANCE = new IgnivorusSoundProfile();

    private static final Map<String, Boolean> BABY_ALLOWED_KEYS = Map.ofEntries(
            Map.entry("ignivorus_eat", true),
            Map.entry("ignivorus_hurt", true),
            Map.entry("ignivorus_die", true),
            Map.entry("ignivorus_flap", true)
    );

    private IgnivorusSoundProfile() {
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        if ("step".equals(key) || "ignivorus_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.IGNIVORUS_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        if (dragon.isBaby() && key.startsWith("ignivorus_") && !BABY_ALLOWED_KEYS.containsKey(key)) {
            return true;
        }
        if (key.startsWith("ignivorus_flap") || key.startsWith("flap")) {
            playWingFlap(handler, dragon);
            return true;
        }
        return key.startsWith("ignivorus_");
    }

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, ModSounds.IGNIVORUS_EAT,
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
                    entry.volume(), dragon.isBaby() ? 1.6F : entry.basePitch(), 75);
        }
        if (dragon.isBaby()) {
            return null;
        }
        float pitch = entry.basePitch();
        if (entry.pitchVariance() != 0f) {
            pitch += dragon.getRandom().nextFloat() * entry.pitchVariance();
        }
        if ("ignivorus_flex".equals(key) || "flex".equals(key)
                || "ignivorus_flex2".equals(key) || "flex2".equals(key)) {
            int ticks = "ignivorus_flex2".equals(key) || "flex2".equals(key)
                    ? IgnivorusStatProfile.Entity.FLEX2_SOUND_TICKS : IgnivorusStatProfile.Entity.FLEX_SOUND_TICKS;
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), pitch, ticks);
        }
        int duration = switch (key) {
            case "ignivorus_grumble1", "grumble1" -> 56;
            case "ignivorus_grumble2", "grumble2" -> 61;
            case "ignivorus_grumble3", "grumble3" -> 55;
            default -> -1;
        };
        if (duration < 0) {
            return null;
        }
        return DragonSoundSpec.moving(entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
    }

    private void playWingFlap(DragonSoundHandler handler, DragonEntity dragon) {
        float volume = dragon.isBaby() ? 0.7f : 1.2f;
        float pitch = 0.95f + (dragon.getRandom().nextFloat() - 0.5f) * 0.1f;
        handler.playClientSound(dragon, dragon.position(), ModSounds.IGNIVORUS_FLAP.get(), volume, pitch);
    }
}
