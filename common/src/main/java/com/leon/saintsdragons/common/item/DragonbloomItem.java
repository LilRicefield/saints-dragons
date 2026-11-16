package com.leon.saintsdragons.common.item;

import com.leon.saintsdragons.common.network.MessageDragonTraitRerollOpen;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.trait.DragonTraitReroll;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class DragonbloomItem extends Item {
    public DragonbloomItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> lines,
                                @NotNull TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.saintsdragons.dragonbloom"));
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player,
                                                          @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        if (!(target instanceof DragonEntity dragon)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DragonTraitReroll.Status status = DragonTraitReroll.validate(serverPlayer, dragon);
            if (status == DragonTraitReroll.Status.SUCCESS) {
                NetworkHandler.sendToPlayer(serverPlayer, new MessageDragonTraitRerollOpen(dragon.getUUID()));
            } else {
                serverPlayer.displayClientMessage(Component.translatable(
                        "saintsdragons.gui.trait_reroll.status." + status.name().toLowerCase(Locale.ROOT)), true);
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
