package com.leon.saintsdragons.server.command;

import com.leon.saintsdragons.common.registry.Dragons;
import com.leon.saintsdragons.server.debug.DragonDebugAccess;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DragonSummonCommand {
    private static final String SUMMONED_TAG = "saintsdragons_summoned";
    private static final int MAX_AMOUNT = 200;
    private static final int FIRST_ROW = 2;
    private static final float ROW_ANGLE = 90.0F;
    private static final int MAX_CLIMB = 32;

    private DragonSummonCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("summondragon").requires(DragonDebugAccess::canIssueCommands);
        for (Dragons dragon : Dragons.values()) {
            root.then(Commands.literal(dragon.getName())
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX_AMOUNT))
                            .executes(context -> summon(context, dragon, false))
                            .then(Commands.literal("still").executes(context -> summon(context, dragon, true)))));
        }
        dispatcher.register(root.then(Commands.literal("clear").executes(DragonSummonCommand::clear)));
    }

    private static int summon(CommandContext<CommandSourceStack> context, Dragons dragon, boolean still) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        EntityType<? extends DragonEntity> type = dragon.getEntityTypeValue();
        int amount = IntegerArgumentType.getInteger(context, "amount");
        double spacing = type.getWidth() * 1.5D + 4.0D;
        double reach = level.getServer().getPlayerList().getViewDistance() * 16.0D;
        int summoned = 0;
        for (int row = FIRST_ROW; summoned < amount && row * spacing <= reach; row++) {
            float step = Mth.RAD_TO_DEG / row;
            int places = Math.min(amount - summoned, (int) (ROW_ANGLE / step) + 1);
            for (int place = 0; place < places; place++) {
                float direction = source.getRotation().y + (place - (places - 1) / 2.0F) * step;
                Vec3 spot = source.getPosition().add(Vec3.directionFromRotation(0.0F, direction).scale(row * spacing));
                Vec3 ground = findGround(level, type, spot);
                if (ground != null && spawn(level, type, ground, direction + 180.0F, still)) {
                    summoned++;
                }
            }
        }
        if (summoned == 0) {
            source.sendFailure(Component.literal("There's no room for a dragon in front of you."));
            return 0;
        }
        boolean complete = summoned == amount;
        var message = Component.literal("Summoned " + (complete ? "" : summoned + " of ") + amount + " ")
                .append(type.getDescription())
                .append(complete ? "." : ". The rest didn't fit inside your render distance.");
        source.sendSuccess(() -> message, false);
        return summoned;
    }

    @Nullable
    private static Vec3 findGround(ServerLevel level, EntityType<?> type, Vec3 spot) {
        AABB body = type.getAABB(spot.x, Math.floor(spot.y), spot.z);
        if (!level.hasChunksAt(Mth.floor(body.minX), Mth.floor(body.minZ), Mth.floor(body.maxX), Mth.floor(body.maxZ))) {
            return null;
        }
        for (int climbed = 0; !level.noCollision(body); climbed++) {
            if (climbed == MAX_CLIMB) {
                return null;
            }
            body = body.move(0.0D, 1.0D, 0.0D);
        }
        AABB below = body.move(0.0D, -1.0D, 0.0D);
        while (level.noCollision(below) && !level.containsAnyLiquid(below)) {
            if (below.minY < level.getMinBuildHeight()) {
                return null;
            }
            below = below.move(0.0D, -1.0D, 0.0D);
        }
        return new Vec3(spot.x, below.minY + 1.0D, spot.z);
    }

    private static boolean spawn(ServerLevel level, EntityType<? extends DragonEntity> type, Vec3 pos, float yaw, boolean still) {
        DragonEntity dragon = type.create(level);
        if (dragon == null) {
            return false;
        }
        dragon.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        dragon.setYHeadRot(yaw);
        dragon.setYBodyRot(yaw);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), MobSpawnType.COMMAND, null, null);
        dragon.setNoAi(still);
        dragon.addTag(SUMMONED_TAG);
        return level.addFreshEntity(dragon);
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        var summoned = context.getSource().getLevel().getEntities(EntityTypeTest.forClass(DragonEntity.class),
                dragon -> dragon.getTags().contains(SUMMONED_TAG) && !dragon.isTame());
        summoned.forEach(Entity::discard);
        context.getSource().sendSuccess(() -> Component.literal("Removed " + summoned.size() + " summoned dragons."), false);
        return summoned.size();
    }
}
