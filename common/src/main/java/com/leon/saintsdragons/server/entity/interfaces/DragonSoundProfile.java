package com.leon.saintsdragons.server.entity.interfaces;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;

public interface DragonSoundProfile {
    DragonSoundProfile EMPTY = new DragonSoundProfile() {};
    default boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        return false;
    }
    default DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return null;
    }
    default int getVocalAnimationWindowTicks(String key) {
        return -1;
    }
    default boolean handleVocal(DragonSoundHandler handler, DragonEntity dragon, String key) {
        return false;
    }
    default DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon, String key, DragonEntity.VocalEntry entry) {
        return null;
    }
}
