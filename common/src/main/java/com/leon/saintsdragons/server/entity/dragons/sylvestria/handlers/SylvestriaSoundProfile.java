package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import net.minecraft.sounds.SoundEvent;

public final class SylvestriaSoundProfile implements DragonSoundProfile {
    public static final SylvestriaSoundProfile INSTANCE = new SylvestriaSoundProfile();

    private SylvestriaSoundProfile() {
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
