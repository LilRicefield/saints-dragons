package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record MessageFeatherFlareStun(UUID entityUuid, ResourceLocation dimension, long endTick) {
    public static void encode(MessageFeatherFlareStun message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.entityUuid());
        buffer.writeResourceLocation(message.dimension());
        buffer.writeLong(message.endTick());
    }

    public static MessageFeatherFlareStun decode(FriendlyByteBuf buffer) {
        return new MessageFeatherFlareStun(buffer.readUUID(), buffer.readResourceLocation(), buffer.readLong());
    }

    public static void handle(MessageFeatherFlareStun message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleFeatherFlareStun(message));
    }
}
