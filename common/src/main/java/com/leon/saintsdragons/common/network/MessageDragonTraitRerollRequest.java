package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.server.entity.trait.DragonTraitReroll;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public record MessageDragonTraitRerollRequest(UUID requestId, UUID dragonId, int slot, boolean roll,
                                            @Nullable ResourceLocation expectedTrait) {
    public static void encode(MessageDragonTraitRerollRequest message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.requestId());
        buffer.writeUUID(message.dragonId());
        buffer.writeVarInt(message.slot());
        buffer.writeBoolean(message.roll());
        buffer.writeNullable(message.expectedTrait(), FriendlyByteBuf::writeResourceLocation);
    }

    public static MessageDragonTraitRerollRequest decode(FriendlyByteBuf buffer) {
        return new MessageDragonTraitRerollRequest(buffer.readUUID(), buffer.readUUID(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readNullable(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(MessageDragonTraitRerollRequest message, ServerPlayer player) {
        if (player == null) {
            return;
        }
        DragonTraitReroll.Status status = DragonTraitReroll.Status.INVALID_DRAGON;
        ResourceLocation current = null;
        List<MessageDragonTraitRerollState.Choice> choices = List.of();
        if (player.serverLevel().getEntity(message.dragonId()) instanceof DragonEntity dragon) {
            status = DragonTraitReroll.validate(player, dragon);
            if (status == DragonTraitReroll.Status.SUCCESS || status == DragonTraitReroll.Status.MISSING_DRAGONBLOOM) {
                if (message.roll()) {
                    if (message.expectedTrait() == null) {
                        status = DragonTraitReroll.Status.INVALID_TRAIT;
                    } else {
                        DragonTraitReroll.Result result = DragonTraitReroll.attempt(player, dragon, message.slot(), message.expectedTrait());
                        status = result.status();
                        current = result.replacementTrait();
                        if (status == DragonTraitReroll.Status.SUCCESS) {
                            NetworkHandler.sendToPlayer(player, MessageDraconicCodexList.fromEntries(
                                    DragonCodexSavedData.get(player.serverLevel()).getEntriesFor(player)));
                        }
                    }
                } else {
                    DragonTraitReroll.Options options = dragon.getTraitRerollOptions(message.slot());
                    current = options.currentTrait();
                    if (options.status() != DragonTraitReroll.Status.SUCCESS) {
                        status = options.status();
                    }
                    choices = options.families().stream().map(family -> {
                        List<Integer> tiers = DragonTraitRegistry.rollableTiers(family, dragon.getElementalDamageProfile());
                        return new MessageDragonTraitRerollState.Choice(family, tiers, tiers.stream()
                                .map(tier -> DragonTraitRegistry.get(Ids.of(family.getNamespace(),
                                        family.getPath() + "_" + tier))).toList());
                    }).toList();
                }
            }
        }
        NetworkHandler.sendToPlayer(player, new MessageDragonTraitRerollState(message.requestId(), message.dragonId(),
                message.slot(), message.roll(), status, current, current == null ? 0 : DragonTraitRegistry.tier(current),
                current == null ? null : DragonTraitRegistry.get(current), choices));
    }
}
