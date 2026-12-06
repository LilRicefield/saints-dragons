package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.network.FriendlyByteBuf;

public record MessageIgnivorusSkyfallFlash(float distance) {
    public static void encode(MessageIgnivorusSkyfallFlash message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.distance());
    }

    public static MessageIgnivorusSkyfallFlash decode(FriendlyByteBuf buffer) {
        return new MessageIgnivorusSkyfallFlash(buffer.readFloat());
    }

    public static void handle(MessageIgnivorusSkyfallFlash message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleIgnivorusSkyfallFlash(message));
    }
}
