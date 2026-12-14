package com.leon.saintsdragons.common.item;

import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.data.IvyHouseSavedData;
import com.leon.saintsdragons.server.world.IvyHouseGenerator;
import com.leon.saintsdragons.util.version.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class IvyHouseMapItem extends Item {
    public IvyHouseMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (level.dimension() != Level.OVERWORLD) {
            player.displayClientMessage(Component.translatable("message.saintsdragons.ivy_map.overworld"), true);
            return InteractionResultHolder.fail(stack);
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ServerLevel serverLevel = serverPlayer.serverLevel();
        IvyHouseSavedData data = IvyHouseSavedData.get(serverLevel);
        data.rememberRecruitment(serverPlayer);
        if (!data.canGenerate(player.getUUID())) {
            player.displayClientMessage(Component.translatable(data.hasRecruited(player.getUUID())
                    ? "message.saintsdragons.ivy_map.already_recruited"
                    : "message.saintsdragons.ivy_map.already_used"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown(this, 20);
        IvyHouseGenerator.request(serverPlayer, hand);
        return InteractionResultHolder.consume(stack);
    }

    public static void deliverGeneratedMap(ServerPlayer player) {
        deliverGeneratedMap(player, InteractionHand.MAIN_HAND);
    }

    public static void deliverGeneratedMap(ServerPlayer player, InteractionHand hand) {
        IvyHouseSavedData data = IvyHouseSavedData.get(player.serverLevel());
        if (!data.needsMapDelivery(player.getUUID())) return;
        ItemStack map = revealedMap(player.serverLevel(), player.getUUID());
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModItems.IVY_HOUSE_MAP.get())) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, map));
        } else {
            if (!player.getAbilities().instabuild) {
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack candidate = player.getInventory().getItem(slot);
                    if (!candidate.is(ModItems.IVY_HOUSE_MAP.get())) continue;
                    candidate.shrink(1);
                    break;
                }
            }
            if (!player.getInventory().add(map)) player.drop(map, false);
        }
        data.markMapDelivered(player.getUUID());
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.saintsdragons.ivy_map.ready"), false);
    }

    private static ItemStack revealedMap(ServerLevel currentLevel, UUID player) {
        ServerLevel level = currentLevel.getServer().overworld();
        IvyHouseSavedData data = IvyHouseSavedData.get(level);
        BlockPos house = Objects.requireNonNull(data.house(player));
        ItemStack stack = new ItemStack(Items.FILLED_MAP);
        ItemData.setMapId(stack, data.mapId(player));
        if (data.mapId(player) < 0 || MapItem.getSavedData(stack, level) == null) {
            stack = MapItem.create(level, house.getX(), house.getZ(), (byte) 2, true, true);
            Integer id = ItemData.mapId(stack);
            if (id != null) data.setMapId(player, id);
        }
        MapItemSavedData.addTargetDecoration(stack, house, "ivy_house", MapDecoration.Type.MANSION);
        ItemData.setCustomName(stack, Component.translatable("item.saintsdragons.ivy_house_map"));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.saintsdragons.ivy_house_map").withStyle(ChatFormatting.GRAY));
    }
}
