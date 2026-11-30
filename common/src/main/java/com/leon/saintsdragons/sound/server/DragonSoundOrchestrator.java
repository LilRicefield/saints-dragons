package com.leon.saintsdragons.sound.server;

import com.leon.saintsdragons.common.network.MessageDragonMovingSound;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.sound.api.DragonSoundMode;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public final class DragonSoundOrchestrator {
    private static final Logger LOGGER = LoggerFactory.getLogger(DragonSoundOrchestrator.class);

    private DragonSoundOrchestrator() {
    }

    public static void play(DragonEntity dragon, DragonSoundSpec spec) {
        if (dragon == null || spec == null || spec.sound() == null) {
            return;
        }
        SoundEvent sound = resolveSound(dragon, spec.sound());
        if (sound != spec.sound()) {
            spec = new DragonSoundSpec(spec.mode(), sound, spec.source(), spec.volume(), spec.pitch(), spec.durationTicks());
        }
        if (spec.mode() == DragonSoundMode.MOVING) {
            playMoving(dragon, spec);
            return;
        }
        playWorld(dragon, spec);
    }

    public static void stopMoving(DragonEntity dragon, SoundEvent sound) {
        if (sound == null || dragon.level().isClientSide) {
            return;
        }
        SoundEvent resolved = resolveSound(dragon, sound);
        var soundId = BuiltInRegistries.SOUND_EVENT.getKey(resolved);
        if (soundId != null) {
            sendMoving(dragon, resolved, MessageDragonMovingSound.stop(dragon.getId(), dragon.getUUID(), soundId.toString()));
        }
    }

    private static SoundEvent resolveSound(DragonEntity dragon, SoundEvent sound) {
        var profile = dragon.getSoundProfile();
        var resolved = profile != null ? profile.resolveSound(dragon, sound) : null;
        return resolved != null ? resolved : sound;
    }

    private static void playWorld(DragonEntity dragon, DragonSoundSpec spec) {
        if (dragon.level().isClientSide) {
            dragon.level().playLocalSound(
                    dragon.getX(), dragon.getY(), dragon.getZ(),
                    spec.sound(), spec.source(), spec.volume(), spec.pitch(), false
            );
            return;
        }
        dragon.level().playSound(
                null, dragon.getX(), dragon.getY(), dragon.getZ(),
                spec.sound(), spec.source(), spec.volume(), spec.pitch()
        );
    }

    private static void playMoving(DragonEntity dragon, DragonSoundSpec spec) {
        if (dragon.level().isClientSide) {
            return;
        }
        var soundId = BuiltInRegistries.SOUND_EVENT.getKey(spec.sound());
        if (soundId == null) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Sound event not registered for dragon {}: {}", dragon.getId(), spec.sound());
            }
            return;
        }
        MessageDragonMovingSound packet = new MessageDragonMovingSound(
                UUID.randomUUID(),
                dragon.getId(),
                dragon.getUUID(),
                soundId.toString(),
                spec.volume(),
                spec.pitch(),
                spec.durationTicks()
        );
        // A playback ID makes packet handling idempotent without suppressing a later use of the same sound.
        sendMoving(dragon, spec.sound(), packet);
    }

    private static void sendMoving(DragonEntity dragon, SoundEvent sound, MessageDragonMovingSound packet) {
        var profile = dragon.getSoundProfile();
        double broadcastRange = profile != null ? profile.getMovingSoundBroadcastRange(dragon, sound) : 0.0D;
        if (broadcastRange > 0.0D && dragon.level() instanceof ServerLevel level) {
            double rangeSqr = broadcastRange * broadcastRange;
            for (var player : level.players()) {
                if (player.distanceToSqr(dragon) <= rangeSqr) {
                    NetworkHandler.sendToPlayer(player, packet);
                }
            }
        } else {
            NetworkHandler.sendToTracking(dragon, packet);
        }
    }
}
