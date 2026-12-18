package com.leon.saintsdragons.server.entity.ability.debug;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.common.network.MessageDragonAbilityDebugBox;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.debug.DragonDebugAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DragonAbilityDebug {
    private static final double DEFAULT_SEND_RADIUS = 96.0D;

    private static final Map<UUID, UUID> WATCHERS = new HashMap<>();

    private DragonAbilityDebug() {}

    public static boolean toggle(ServerPlayer player) {
        if (!DragonDebugAccess.canUse(player)) return false;
        UUID dragon = DragonPathDebugTracker.selectedDragon(player);
        if (dragon == null) {
            player.displayClientMessage(Component.literal("Select a dragon with the debug stick first."), true);
            return false;
        }
        boolean enabled = !WATCHERS.containsKey(player.getUUID());
        if (enabled) WATCHERS.put(player.getUUID(), dragon);
        else unsubscribe(player);
        player.displayClientMessage(Component.literal("Dragon ability hitboxes: " + (enabled ? "ON" : "OFF")), true);
        return true;
    }

    public static void unsubscribe(ServerPlayer player) {
        if (WATCHERS.remove(player.getUUID()) != null && !player.hasDisconnected()) {
            NetworkHandler.sendToPlayer(player, new MessageDragonAbilityDebugBox(0, 0, 0, 0, 0, 0, 0, 0));
        }
    }

    public static void clear() { WATCHERS.clear(); }

    public static boolean watching(Entity source) {
        return !WATCHERS.isEmpty() && source.level() instanceof ServerLevel && WATCHERS.containsValue(source.getUUID());
    }

    public static void sendBox(Entity source, AABB box, int colorRgb, int lifetimeTicks) {
        if (!watching(source) || !(source.level() instanceof ServerLevel level)) return;
        for (var iterator = WATCHERS.entrySet().iterator(); iterator.hasNext();) {
            var watch = iterator.next();
            if (!source.getUUID().equals(watch.getValue())) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(watch.getKey());
            if (player == null || !DragonDebugAccess.canUse(player)
                    || !source.getUUID().equals(DragonPathDebugTracker.selectedDragon(player))) {
                iterator.remove();
            } else if (player.level() == level && player.distanceToSqr(source) <= DEFAULT_SEND_RADIUS * DEFAULT_SEND_RADIUS) {
                NetworkHandler.sendToPlayer(player, new MessageDragonAbilityDebugBox(box, colorRgb, lifetimeTicks));
            }
        }
    }
}
