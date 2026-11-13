package com.leon.saintsdragons.sound.server;

import com.leon.saintsdragons.common.network.MessageDragonMovingSound;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.sound.api.DragonSoundMode;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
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
        var profile = dragon.getSoundProfile();
        if (profile != null) {
            var sound = profile.resolveSound(dragon, spec.sound());
            if (sound != null && sound != spec.sound()) {
                spec = new DragonSoundSpec(spec.mode(), sound, spec.source(), spec.volume(), spec.pitch(), spec.durationTicks());
            }
        }
        if (spec.mode() == DragonSoundMode.MOVING) {
            double broadcastRange = profile != null ? profile.getMovingSoundBroadcastRange(dragon, spec.sound()) : 0.0D;
            playMoving(dragon, spec, broadcastRange);
            return;
        }
        playWorld(dragon, spec);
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

    private static void playMoving(DragonEntity dragon, DragonSoundSpec spec, double broadcastRange) {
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
