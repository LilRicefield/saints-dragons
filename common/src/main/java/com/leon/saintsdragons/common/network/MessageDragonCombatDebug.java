package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.debug.DragonDebugClient;
import com.leon.saintsdragons.client.debug.DragonCombatDebugOverlay;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record MessageDragonCombatDebug(int entityId, String target, String intent, String ability, String result,
                                      @Nullable Vec3 preferred, @Nullable Vec3 accepted) {
    public static MessageDragonCombatDebug clear() {
        return new MessageDragonCombatDebug(-1, "", "", "", "", null, null);
    }

    public static void encode(MessageDragonCombatDebug msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.target);
        buf.writeUtf(msg.intent);
        buf.writeUtf(msg.ability);
        buf.writeUtf(msg.result);
        writePoint(buf, msg.preferred);
        writePoint(buf, msg.accepted);
    }

    public static MessageDragonCombatDebug decode(FriendlyByteBuf buf) {
        return new MessageDragonCombatDebug(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readUtf(), readPoint(buf), readPoint(buf));
    }

    private static void writePoint(FriendlyByteBuf buf, @Nullable Vec3 point) {
        buf.writeBoolean(point != null);
        if (point != null) buf.writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
    }

    private static @Nullable Vec3 readPoint(FriendlyByteBuf buf) {
        return buf.readBoolean() ? new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
    }

    public static void handle(MessageDragonCombatDebug msg) {
        Services.PLATFORM.runOnClient(() -> {
            if (DragonDebugClient.allowed()) DragonCombatDebugOverlay.apply(msg);
        });
    }
}
