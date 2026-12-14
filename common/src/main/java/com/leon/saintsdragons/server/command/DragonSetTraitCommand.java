package com.leon.saintsdragons.server.command;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonPartEntity;
import com.leon.saintsdragons.server.entity.component.DragonTraitComponent;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.util.version.Ids;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class DragonSetTraitCommand {
    private static final double HIT_RANGE = 64.0D;
    private static final DynamicCommandExceptionType ERROR_NOT_FOUND = new DynamicCommandExceptionType(
            id -> Component.translatable("saintsdragons.command.settrait.not_found", id));

    private DragonSetTraitCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("settrait")
                .requires(source -> source.hasPermission(2))
                .then(slotArgument(false))
                .then(Commands.argument("dragon", UuidArgument.uuid())
                        .suggests((context, builder) -> {
                            DragonEntity dragon = findLookedAtDragon(context.getSource());
                            if (dragon != null) {
                                builder.suggest(dragon.getUUID().toString(), dragon.getDisplayName());
                            }
                            return builder.buildFuture();
                        })
                        .then(slotArgument(true))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> slotArgument(boolean explicitTarget) {
        return Commands.argument("slot", IntegerArgumentType.integer(1, DragonTraitRegistry.MAX_TRAITS))
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(List.of("1", "2", "3"), builder))
                .then(Commands.argument("trait", ResourceLocationArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                DragonTraitRegistry.rollableFamilies().stream().map(id ->
                                        id.getNamespace().equals(SaintsDragonsCommon.MOD_ID)
                                                ? id.getPath() : id.toString()), builder))
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        DragonTraitRegistry.rollableTiers(resolveFamily(context)).stream()
                                                .map(tier -> Integer.toString(tier)), builder))
                                .executes(context -> setTrait(context, explicitTarget))));
    }

    private static int setTrait(CommandContext<CommandSourceStack> context, boolean explicitTarget)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        DragonEntity dragon;
        if (explicitTarget) {
            UUID id = UuidArgument.getUuid(context, "dragon");
            Entity entity = source.getLevel().getEntity(id);
            if (!(entity instanceof DragonEntity target)) {
                throw ERROR_NOT_FOUND.create(id.toString());
            }
            dragon = target;
        } else {
            dragon = findLookedAtDragon(source);
            if (dragon == null) {
                throw error("no_target");
            }
        }

        int slot = IntegerArgumentType.getInteger(context, "slot");
        int tier = switch (StringArgumentType.getString(context, "tier").toLowerCase(Locale.ROOT)) {
            case "1", "i" -> 1;
            case "2", "ii" -> 2;
            case "3", "iii" -> 3;
            case "4", "iv" -> 4;
            case "5", "v" -> 5;
            default -> throw error("invalid_tier");
        };
        ResourceLocation family = resolveFamily(context);
        if (!DragonTraitRegistry.rollableFamilies().contains(family)) {
            throw error("invalid_trait");
        }
        ResourceLocation traitId = Ids.of(family.getNamespace(), family.getPath() + "_" + tier);
        DragonTraitDefinition trait = DragonTraitRegistry.get(traitId);
        if (trait == null || trait.roll() == null || !trait.roll().family().equals(family)) {
            throw error("unsupported_tier");
        }

        DragonTraitComponent.SetResult result = dragon.setTraitSlot(slot, traitId);
        if (result != DragonTraitComponent.SetResult.SUCCESS) {
            throw error(result.name().toLowerCase(Locale.ROOT));
        }
        source.sendSuccess(() -> Component.translatable("saintsdragons.command.settrait.success",
                dragon.getDisplayName(), slot, Component.translatable(trait.translationKey())), false);
        return 1;
    }

    private static ResourceLocation resolveFamily(CommandContext<CommandSourceStack> context) {
        ResourceLocation family = ResourceLocationArgument.getId(context, "trait");
        if (!DragonTraitRegistry.rollableFamilies().contains(family) && family.getNamespace().equals("minecraft")) {
            family = SaintsDragonsCommon.rl(family.getPath());
        }
        return DragonTraitRegistry.normalizeId(family);
    }

    private static CommandSyntaxException error(String key) {
        return new SimpleCommandExceptionType(Component.translatable("saintsdragons.command.settrait." + key)).create();
    }

    @Nullable
    private static DragonEntity findLookedAtDragon(CommandSourceStack source) {
        if (!(source.getEntity() instanceof LivingEntity living)) {
            return null;
        }
        Vec3 start = living.getEyePosition();
        Vec3 look = living.getViewVector(1.0F);
        Vec3 end = start.add(look.scale(HIT_RANGE));
        AABB area = living.getBoundingBox().expandTowards(look.scale(HIT_RANGE)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(living.level(), living, start, end, area,
                target -> target.isPickable() && dragonFromEntity(target) != null);
        return hit != null ? dragonFromEntity(hit.getEntity()) : null;
    }

    @Nullable
    private static DragonEntity dragonFromEntity(Entity entity) {
        if (entity instanceof DragonEntity dragon) {
            return dragon;
        }
        if (entity instanceof DragonPartEntity part && part.getDragonParent() instanceof DragonEntity dragon) {
            return dragon;
        }
        return null;
    }
}
