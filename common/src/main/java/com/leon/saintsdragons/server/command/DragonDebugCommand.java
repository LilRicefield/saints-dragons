package com.leon.saintsdragons.server.command;

import com.leon.saintsdragons.common.network.MessageDragonVisionDebug;
import com.leon.saintsdragons.server.debug.DragonDebugAccess;
import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public final class DragonDebugCommand {
    private DragonDebugCommand() {}

    private static ServerPlayer observer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!DragonDebugAccess.canIssueCommands(source) || !DragonDebugAccess.canUse(player)) {
            throw new SimpleCommandExceptionType(Component.literal("Dragon debug requires an authorized operator in Survival or Creative mode.")).create();
        }
        return player;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var debug = Commands.literal("dragondebug").requires(DragonDebugAccess::canIssueCommands);
        var mode = Commands.literal("mode");
        for (var value : DragonPathDebugTracker.Mode.values()) {
            mode.then(Commands.literal(value.name().toLowerCase(Locale.ROOT)).executes(context ->
                    DragonPathDebugTracker.setMode(observer(context.getSource()), value) ? 1 : 0));
        }
        debug.then(mode);
        debug.then(Commands.literal("hitboxes").executes(context -> {
            DragonAbilityDebug.toggle(observer(context.getSource()));
            return 1;
        }));
        var root = Commands.literal("dragonvision").requires(DragonDebugAccess::canIssueCommands);
        var select = Commands.literal("select").then(Commands.argument("dragon", EntityArgument.entity())
                .executes(context -> {
                    var player = observer(context.getSource());
                    var entity = EntityArgument.getEntity(context, "dragon");
                    if (!(entity instanceof DragonEntity dragon)) {
                        context.getSource().sendFailure(Component.literal("Select a dragon."));
                        return 0;
                    }
                    DragonPathDebugTracker.toggle(player, dragon);
                    return 1;
                }));
        var off = Commands.literal("off").executes(context -> {
            var player = observer(context.getSource());
            DragonPathDebugTracker.stop(player);
            return 1;
        });
        dispatcher.register(debug.then(select).then(off));
        root.then(select).then(off);
        String[] layers = {"shape", "rays", "awareness", "projectiles", "all"};
        for (int i = 0; i < layers.length; i++) {
            String name = layers[i];
            int layer = i == 4 ? MessageDragonVisionDebug.ALL : 1 << i;
            root.then(Commands.literal(name).then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(context -> {
                        boolean enabled = BoolArgumentType.getBool(context, "enabled");
                        if (!DragonPathDebugTracker.setVisionLayer(observer(context.getSource()), layer, enabled)) {
                            context.getSource().sendFailure(Component.literal("Select a dragon in general debug mode first."));
                            return 0;
                        }
                        context.getSource().sendSuccess(() -> Component.literal("Dragon vision " + name + ": " + enabled), false);
                        return 1;
                    })));
        }
        dispatcher.register(root);
    }
}
