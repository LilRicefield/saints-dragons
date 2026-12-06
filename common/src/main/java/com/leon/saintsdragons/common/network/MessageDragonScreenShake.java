package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.common.config.dragon.profile.ScreenShakeProfile;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public record MessageDragonScreenShake(long id, int remainingTicks, @Nullable AABB bounds,
                                       @Nullable ScreenShakeProfile profile) {
    public static MessageDragonScreenShake stop(long id) {
        return new MessageDragonScreenShake(id, 0, null, null);
    }

    public static void encode(MessageDragonScreenShake message, FriendlyByteBuf buffer) {
        buffer.writeVarLong(message.id());
        buffer.writeVarInt(message.remainingTicks());
        if (message.remainingTicks() <= 0) return;

        AABB bounds = message.bounds();
        ScreenShakeProfile profile = message.profile();
        buffer.writeDouble(bounds.minX);
        buffer.writeDouble(bounds.minY);
        buffer.writeDouble(bounds.minZ);
        buffer.writeDouble(bounds.maxX);
        buffer.writeDouble(bounds.maxY);
        buffer.writeDouble(bounds.maxZ);
        buffer.writeFloat(profile.radius());
        buffer.writeFloat(profile.strength());
        buffer.writeVarInt(profile.durationTicks());
        buffer.writeVarInt(profile.fadeOutTicks());
    }

    public static MessageDragonScreenShake decode(FriendlyByteBuf buffer) {
        long id = buffer.readVarLong();
        int remaining = buffer.readVarInt();
        if (remaining <= 0) return stop(id);

        AABB bounds = new AABB(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        ScreenShakeProfile profile = new ScreenShakeProfile(buffer.readFloat(), buffer.readFloat(),
                buffer.readVarInt(), buffer.readVarInt());
        return new MessageDragonScreenShake(id, remaining, bounds, profile);
    }

    public static void handle(MessageDragonScreenShake message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleDragonScreenShake(message));
    }
}
