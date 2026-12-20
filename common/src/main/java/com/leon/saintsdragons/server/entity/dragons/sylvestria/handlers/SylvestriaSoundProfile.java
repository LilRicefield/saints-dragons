package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;

public final class SylvestriaSoundProfile implements DragonSoundProfile {
    public static final SylvestriaSoundProfile INSTANCE = new SylvestriaSoundProfile();

    private SylvestriaSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks.
        return switch (clip) {
            case "down" -> 42;
            case "fall_asleep" -> 56;
            case "wake_up" -> 53;
            case "up" -> 41;
            default -> transitionTicks;
        };
    }

    @Override
    public DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon, String key,
                                        DragonEntity.VocalEntry entry) {
        int duration = switch (key) {
            case "grumble1" -> SylvestriaStatProfile.Sounds.GRUMBLE_TICKS;
            case "eat" -> SylvestriaStatProfile.Sounds.EAT_TICKS;
            default -> 0;
        };
        return duration == 0 ? null : DragonSoundSpec.moving(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                entry.volume(), entry.basePitch(), duration + SylvestriaStatProfile.Sounds.TAIL_TICKS);
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        SoundEvent sound = switch (key) {
            case "sylvestria_step1" -> ModSounds.SYLVESTRIA_STEP1.get();
            case "sylvestria_step2" -> ModSounds.SYLVESTRIA_STEP2.get();
            case "sylvestria_run" -> ModSounds.SYLVESTRIA_RUN.get();
            case "sylvestria_flap" -> ModSounds.SYLVESTRIA_FLAP.get();
            default -> null;
        };
        if (sound == null) return false;
        if (dragon.level().isClientSide && !dragon.isSilent()) {
            handler.playClientSound(dragon, dragon.position(), sound, 1.0F, 1.0F);
        }
        return true;
    }
}
