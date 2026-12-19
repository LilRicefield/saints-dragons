package com.leon.saintsdragons.server.entity.interfaces;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

public interface DragonSoundProfile {
    DragonSoundProfile EMPTY = new DragonSoundProfile() {};

    /** Rest events are optional. Register each clip as e.g. raevyx_fall_asleep when it is available. */
    default @Nullable SoundEvent getRestSound(DragonEntity dragon, String clip) {
        var species = BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType());
        return BuiltInRegistries.SOUND_EVENT.getOptional(species.withPath(species.getPath() + "_" + clip)).orElse(null);
    }

    default int getRestClipTicks(String clip, int transitionTicks) {
        return transitionTicks;
    }

    default SoundEvent resolveSound(DragonEntity dragon, SoundEvent sound) {
        return sound;
    }

    default double getMovingSoundBroadcastRange(DragonEntity dragon, SoundEvent sound) {
        return 0.0D;
    }

    default boolean canPlayMovingSound(DragonEntity dragon, SoundEvent sound) {
        return true;
    }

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
