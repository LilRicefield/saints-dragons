package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public record MessageDragonTraitRerollOpen(UUID dragonId) {
    public static void encode(MessageDragonTraitRerollOpen message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.dragonId());
    }

    public static MessageDragonTraitRerollOpen decode(FriendlyByteBuf buffer) {
        return new MessageDragonTraitRerollOpen(buffer.readUUID());
    }

    public static void handle(MessageDragonTraitRerollOpen message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleTraitRerollOpen(message));
    }
}
