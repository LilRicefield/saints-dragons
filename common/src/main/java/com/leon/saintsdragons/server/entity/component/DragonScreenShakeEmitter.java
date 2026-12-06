package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.config.dragon.profile.ScreenShakeProfile;
import com.leon.saintsdragons.common.network.MessageDragonScreenShake;
import com.leon.saintsdragons.common.network.NetworkHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public final class DragonScreenShakeEmitter {
    private static final AtomicLong NEXT_ID = new AtomicLong();
    private static final int AUDIENCE_REFRESH_TICKS = 5;

    private final Entity entity;
    private final List<ActiveShake> active = new ArrayList<>();

    public DragonScreenShakeEmitter(Entity entity) {
        this.entity = entity;
    }

    public long play(ScreenShakeProfile profile) {
        return play(profile, profile.durationTicks());
    }

    public long play(ScreenShakeProfile profile, int remainingTicks) {
        return play(profile, remainingTicks, entity.getBoundingBox());
    }

    public long play(ScreenShakeProfile profile, Vec3 origin) {
        return play(profile, profile.durationTicks(), new AABB(origin, origin));
    }

    public long playFollowing(ScreenShakeProfile profile, int remainingTicks) {
        return play(profile, remainingTicks, entity::getBoundingBox);
    }

    private long play(ScreenShakeProfile profile, int remainingTicks, AABB bounds) {
        return play(profile, remainingTicks, () -> bounds);
    }

    private long play(ScreenShakeProfile profile, int remainingTicks, Supplier<AABB> bounds) {
        if (!(entity.level() instanceof ServerLevel level) || !SaintsDragonsConfig.SCREEN_SHAKE_ENABLED.get()
                || profile.strength() == 0.0F || profile.radius() == 0.0F || remainingTicks <= 0) {
            return 0L;
        }

        long now = level.getGameTime();
        long id = NEXT_ID.incrementAndGet();
        ActiveShake shake = new ActiveShake(id, bounds, profile, now + remainingTicks);
        active.add(shake);
        shake.refreshAudience(level, now);
        return id;
    }

    public void tick() {
        if (active.isEmpty() || !(entity.level() instanceof ServerLevel level)) return;
        if (!SaintsDragonsConfig.SCREEN_SHAKE_ENABLED.get()) {
            clear();
            return;
        }

        long now = level.getGameTime();
        var iterator = active.iterator();
        while (iterator.hasNext()) {
            ActiveShake shake = iterator.next();
            if (now >= shake.endsAt) {
                shake.stop();
                iterator.remove();
            } else if (now >= shake.refreshAt) {
                shake.refreshAudience(level, now);
            }
        }
    }

    public void cancel(long id) {
        var iterator = active.iterator();
        while (iterator.hasNext()) {
            ActiveShake shake = iterator.next();
            if (shake.id == id) {
                shake.stop();
                iterator.remove();
                return;
            }
        }
    }

    public void clear() {
        active.forEach(ActiveShake::stop);
        active.clear();
    }

    private static final class ActiveShake {
        private final long id;
        private final Supplier<AABB> bounds;
        private final ScreenShakeProfile profile;
        private final long endsAt;
        private AABB lastBroadcastBounds;
        private long refreshAt;
        private Set<ServerPlayer> listeners = Set.of();

        private ActiveShake(long id, Supplier<AABB> bounds, ScreenShakeProfile profile, long endsAt) {
            this.id = id;
            this.bounds = bounds;
            this.profile = profile;
            this.endsAt = endsAt;
        }

        private void refreshAudience(ServerLevel level, long now) {
            refreshAt = now + AUDIENCE_REFRESH_TICKS;
            var audience = new HashSet<ServerPlayer>();
            double radiusSquared = (double) profile.radius() * profile.radius();
            AABB currentBounds = bounds.get();
            boolean moved = !currentBounds.equals(lastBroadcastBounds);
            var start = new MessageDragonScreenShake(id, (int) (endsAt - now), currentBounds, profile);
            for (ServerPlayer player : level.players()) {
                if (currentBounds.distanceToSqr(player.getCamera().position()) >= radiusSquared) continue;
                audience.add(player);
                if (moved || !listeners.contains(player)) NetworkHandler.sendToPlayer(player, start);
            }
            var stop = MessageDragonScreenShake.stop(id);
            for (ServerPlayer oldListener : listeners) {
                if (!audience.contains(oldListener) && oldListener.level() == level) {
                    NetworkHandler.sendToPlayer(oldListener, stop);
                }
            }
            listeners = audience;
            lastBroadcastBounds = currentBounds;
        }

        private void stop() {
            var message = MessageDragonScreenShake.stop(id);
            for (ServerPlayer listener : listeners) NetworkHandler.sendToPlayer(listener, message);
        }
    }
}
