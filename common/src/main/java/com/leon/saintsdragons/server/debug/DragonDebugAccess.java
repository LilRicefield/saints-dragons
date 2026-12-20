package com.leon.saintsdragons.server.debug;

import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.entity.variant.DragonCommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.UUID;

public final class DragonDebugAccess {
    private static final UUID OWNER = UUID.fromString("89469488-2559-4283-9806-6aa2b5e5bd4e");

    private DragonDebugAccess() {}

    public static boolean allowsAccount(UUID id) {
        return Services.PLATFORM.isDevelopmentEnvironment() || OWNER.equals(id);
    }

    private static boolean authorized(ServerPlayer player) {
        if (Services.PLATFORM.isDevelopmentEnvironment()) return true;
        return allowsAccount(player.getUUID()) && (player.server.usesAuthentication()
                || player.server.isSingleplayerOwner(player.getGameProfile()));
    }

    public static boolean allowsObservation(Player player, GameType gameMode) {
        return player.hasPermissions(2) && (gameMode == GameType.SURVIVAL || gameMode == GameType.CREATIVE);
    }

    public static boolean canUse(ServerPlayer player) {
        return allowsObservation(player, player.gameMode.getGameModeForPlayer()) && authorized(player)
                && player.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    // Check the original sender as well as the executor, including for /execute as.
    public static boolean canIssueCommands(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player && source.hasPermission(2)
                && source instanceof DragonCommandSource original && original.saintsdragons$getOriginalPlayer() == player
                && authorized(player);
    }
}
