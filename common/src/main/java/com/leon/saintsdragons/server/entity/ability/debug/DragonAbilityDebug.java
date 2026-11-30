package com.leon.saintsdragons.server.entity.ability.debug;

import com.leon.saintsdragons.common.network.MessageDragonAbilityDebugBox;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.debug.DragonDebugAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class DragonAbilityDebug {
    private static final double DEFAULT_SEND_RADIUS = 96.0D;

    private static final Set<UUID> WATCHERS = new HashSet<>();

    public static void toggle(ServerPlayer player) {
        if (!DragonDebugAccess.canUse(player)) return;
        boolean enabled = WATCHERS.add(player.getUUID());
        if (!enabled) {
            unsubscribe(player);
            NetworkHandler.sendToPlayer(player, new MessageDragonAbilityDebugBox(0, 0, 0, 0, 0, 0, 0, 0));
        }
        player.displayClientMessage(Component.literal("Dragon ability hitboxes: " + (enabled ? "ON" : "OFF")), true);
    }

    public static void unsubscribe(ServerPlayer player) { WATCHERS.remove(player.getUUID()); }

    public static void clear() { WATCHERS.clear(); }

    private DragonAbilityDebug() {
    }

    public static void sendBox(Entity source, AABB box, int colorRgb, int lifetimeTicks) {
        if (!(source.level() instanceof ServerLevel serverLevel) || WATCHERS.isEmpty()) {
            return;
        }

        MessageDragonAbilityDebugBox message = new MessageDragonAbilityDebugBox(box, colorRgb, lifetimeTicks);
        double maxDistSqr = DEFAULT_SEND_RADIUS * DEFAULT_SEND_RADIUS;

        for (var iterator = WATCHERS.iterator(); iterator.hasNext();) {
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(iterator.next());
            if (player == null || !DragonDebugAccess.canUse(player)) {
                iterator.remove();
            } else if (player.level() == serverLevel && player.distanceToSqr(source) <= maxDistSqr) {
                NetworkHandler.sendToPlayer(player, message);
            }
        }
    }
}
