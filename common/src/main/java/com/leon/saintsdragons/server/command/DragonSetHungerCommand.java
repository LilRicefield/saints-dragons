package com.leon.saintsdragons.server.command;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.component.DragonHungerComponent;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public final class DragonSetHungerCommand {
    private static final DynamicCommandExceptionType ERROR_NOT_DRAGON =
            new DynamicCommandExceptionType(name -> Component.translatable(
                    "saintsdragons.command.sethunger.not_dragon", name));
    private static final SimpleCommandExceptionType ERROR_HUNGER_DISABLED =
            new SimpleCommandExceptionType(Component.translatable("saintsdragons.command.sethunger.disabled"));

    private DragonSetHungerCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sethunger")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("dragon", EntityArgument.entity())
                        .then(Commands.argument("hunger", IntegerArgumentType.integer(0, DragonHungerComponent.HUNGER_MAX))
                                .executes(DragonSetHungerCommand::setHunger))));
    }

    private static int setHunger(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity entity = EntityArgument.getEntity(context, "dragon");
        if (!(entity instanceof DragonEntity dragon)) {
            throw ERROR_NOT_DRAGON.create(entity.getDisplayName());
        }
        if (!dragon.isHungerEnabled()) {
            throw ERROR_HUNGER_DISABLED.create();
        }
        int hunger = IntegerArgumentType.getInteger(context, "hunger");
        dragon.setHunger(hunger);
        context.getSource().sendSuccess(() -> Component.translatable(
                "saintsdragons.command.sethunger.success", dragon.getDisplayName(), dragon.getHunger(),
                dragon.getMaxHunger()), false);
        return 1;
    }
}
