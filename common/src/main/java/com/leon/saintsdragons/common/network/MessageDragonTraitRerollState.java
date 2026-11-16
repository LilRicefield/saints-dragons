package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.entity.trait.DragonTraitReroll;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record MessageDragonTraitRerollState(UUID requestId, UUID dragonId, int slot, boolean rolled,
                                          DragonTraitReroll.Status status, @Nullable ResourceLocation currentTrait,
                                          int tier, @Nullable DragonTraitDefinition currentDefinition, List<Choice> choices) {
    public record Choice(ResourceLocation family, List<Integer> tiers, List<DragonTraitDefinition> definitions) {
        public Choice {
            tiers = List.copyOf(tiers);
            definitions = List.copyOf(definitions);
            if (tiers.size() != definitions.size()) {
                throw new IllegalArgumentException("Trait reroll tiers and definitions must match");
            }
        }
    }

    public MessageDragonTraitRerollState {
        choices = List.copyOf(choices);
    }

    public static void encode(MessageDragonTraitRerollState message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.requestId());
        buffer.writeUUID(message.dragonId());
        buffer.writeVarInt(message.slot());
        buffer.writeBoolean(message.rolled());
        buffer.writeEnum(message.status());
        buffer.writeNullable(message.currentTrait(), FriendlyByteBuf::writeResourceLocation);
        buffer.writeVarInt(message.tier());
        buffer.writeNullable(message.currentDefinition(), DragonTraitNetworkCodec::write);
        buffer.writeCollection(message.choices(), (buf, choice) -> {
            buf.writeResourceLocation(choice.family());
            buf.writeCollection(choice.tiers(), FriendlyByteBuf::writeVarInt);
            buf.writeCollection(choice.definitions(), DragonTraitNetworkCodec::write);
        });
    }

    public static MessageDragonTraitRerollState decode(FriendlyByteBuf buffer) {
        UUID request = buffer.readUUID();
        UUID dragon = buffer.readUUID();
        int slot = buffer.readVarInt();
        boolean rolled = buffer.readBoolean();
        DragonTraitReroll.Status status = buffer.readEnum(DragonTraitReroll.Status.class);
        ResourceLocation current = buffer.readNullable(FriendlyByteBuf::readResourceLocation);
        int tier = buffer.readVarInt();
        DragonTraitDefinition definition = buffer.readNullable(DragonTraitNetworkCodec::read);
        List<Choice> choices = buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, 256), buf ->
                new Choice(buf.readResourceLocation(), buf.readCollection(
                        FriendlyByteBuf.limitValue(ArrayList::new, 5), FriendlyByteBuf::readVarInt), buf.readCollection(
                        FriendlyByteBuf.limitValue(ArrayList::new, 5), DragonTraitNetworkCodec::read)));
        return new MessageDragonTraitRerollState(request, dragon, slot, rolled, status, current, tier, definition, choices);
    }

    public static void handle(MessageDragonTraitRerollState message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleTraitRerollState(message));
    }
}
