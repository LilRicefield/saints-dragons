package com.leon.saintsdragons.common.network;

import com.leon.saintsdragons.client.network.ClientPacketHandlers;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record MessageDraconicCodexList(List<Entry> entries) {
    public MessageDraconicCodexList {
        entries = List.copyOf(entries);
    }

    public static MessageDraconicCodexList fromDragons(List<DragonEntity> dragons) {
        List<Entry> entries = new ArrayList<>(dragons.size());
        for (DragonEntity dragon : dragons) {
            String dragonType = getDragonTypeName(dragon);
            entries.add(new Entry(
                    dragon.getUUID(),
                    dragon.getName().getString(),
                    dragon.getHealth(),
                    dragon.getMaxHealth(),
                    dragon.getAttributeValue(Attributes.ARMOR),
                    dragon.getHunger(),
                    dragon.getHappiness(),
                    dragon.getCodexTextureVariant(),
                    dragon.getCodexTextureVariantId().toString(),
                    dragon.getGender().getId(),
                    dragon.hasGender(),
                    dragonType,
                    dragon.isBaby(),
                    dragon.isBrushingAvailable(),
                    dragon.getBrushingProgressPercent(),
                    dragon.getHornRegrowthPercent(),
                    dragon.getMossRegrowthPercent(),
                    dragon.getX(),
                    dragon.getY(),
                    dragon.getZ(),
                    dragon.level().getBiome(dragon.blockPosition())
                            .unwrapKey()
                            .map(key -> key.location().toString())
                            .orElse("minecraft:unknown"),
                    dragon.getTraits()
            ));
        }
        return new MessageDraconicCodexList(entries);
    }

    private static String getDragonTypeName(DragonEntity dragon) {
        return DragonCodexRegistry.speciesKey(dragon);
    }

    public static MessageDraconicCodexList fromEntries(List<DragonCodexSavedData.DragonCodexEntry> codexEntries) {
        List<Entry> entries = new ArrayList<>(codexEntries.size());
        for (DragonCodexSavedData.DragonCodexEntry entry : codexEntries) {
            entries.add(new Entry(
                    entry.dragonId(),
                    entry.displayName(),
                    entry.currentHealth(),
                    entry.maxHealth(),
                    entry.armor(),
                    entry.hunger(),
                    entry.happiness(),
                    entry.variantId(),
                    entry.variantResourceId(),
                    entry.genderId(),
                    entry.genderKnown(),
                    entry.dragonType(),
                    entry.isBaby(),
                    entry.brushingAvailable(),
                    entry.brushingProgressPercent(),
                    entry.hornRegrowthPercent(),
                    entry.mossRegrowthPercent(),
                    entry.posX(),
                    entry.posY(),
                    entry.posZ(),
                    entry.biomeId(),
                    traitsForEntry(entry)
            ));
        }
        return new MessageDraconicCodexList(entries);
    }

    public static List<DragonTraitDefinition> traitsForEntry(DragonCodexSavedData.DragonCodexEntry entry) {
        ResourceLocation variant = ResourceLocation.tryParse(entry.variantResourceId());
        return variant == null ? List.of() : DragonTraitRegistry.resolve(
                DragonCodexRegistry.speciesId(entry.dragonType()), variant, entry.rolledTraits());
    }

    public static void encode(MessageDraconicCodexList message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entries().size());
        for (Entry entry : message.entries()) {
            buffer.writeUUID(entry.entityId());
            buffer.writeUtf(entry.displayName(), 64);
            buffer.writeDouble(entry.currentHealth());
            buffer.writeDouble(entry.maxHealth());
            buffer.writeDouble(entry.armor());
            buffer.writeDouble(entry.hunger());
            buffer.writeDouble(entry.happiness());
            buffer.writeInt(entry.variantId());
            buffer.writeUtf(entry.variantResourceId(), 128);
            buffer.writeByte(entry.genderId());
            buffer.writeBoolean(entry.genderKnown());
            buffer.writeUtf(entry.dragonType(), 32767);
            buffer.writeBoolean(entry.isBaby());
            buffer.writeBoolean(entry.brushingAvailable());
            buffer.writeVarInt(entry.brushingProgressPercent());
            buffer.writeVarInt(entry.hornRegrowthPercent());
            buffer.writeVarInt(entry.mossRegrowthPercent());
            buffer.writeDouble(entry.posX());
            buffer.writeDouble(entry.posY());
            buffer.writeDouble(entry.posZ());
            buffer.writeUtf(entry.biomeId(), 128);
            buffer.writeVarInt(entry.traits().size());
            for (DragonTraitDefinition trait : entry.traits()) {
                buffer.writeResourceLocation(trait.id());
                DragonStatModifiers modifiers = trait.modifiers();
                buffer.writeDouble(modifiers.maxHealth());
                buffer.writeDouble(modifiers.attackDamage());
                buffer.writeBoolean(modifiers.armor() != null);
                if (modifiers.armor() != null) {
                    buffer.writeDouble(modifiers.armor());
                }
                buffer.writeDouble(modifiers.armorBonus());
                buffer.writeDouble(modifiers.regenerationPerSecond());
                buffer.writeDouble(modifiers.criticalDamageReduction());
                buffer.writeDouble(modifiers.armorToughnessBonus());
                buffer.writeVarInt(modifiers.abilityDamage().size());
                for (Map.Entry<String, Double> damage : modifiers.abilityDamage().entrySet()) {
                    buffer.writeUtf(damage.getKey(), 128);
                    buffer.writeDouble(damage.getValue());
                }
            }
        }
    }

    public static MessageDraconicCodexList decode(FriendlyByteBuf buffer) {
        int size = buffer.readInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            UUID id = buffer.readUUID();
            String name = buffer.readUtf(64);
            double currentHealth = buffer.readDouble();
            double maxHealth = buffer.readDouble();
            double armor = buffer.readDouble();
            double hunger = buffer.readDouble();
            double happiness = buffer.readDouble();
            int variantId = buffer.readInt();
            String variantResourceId = buffer.readUtf(128);
            byte genderId = buffer.readByte();
            boolean genderKnown = buffer.readBoolean();
            String dragonType = buffer.readUtf(32767);
            boolean isBaby = buffer.readBoolean();
            boolean brushingAvailable = buffer.readBoolean();
            int brushingProgressPercent = buffer.readVarInt();
            int hornRegrowthPercent = buffer.readVarInt();
            int mossRegrowthPercent = buffer.readVarInt();
            double posX = buffer.readDouble();
            double posY = buffer.readDouble();
            double posZ = buffer.readDouble();
            String biomeId = buffer.readUtf(128);
            int traitCount = buffer.readVarInt();
            if (traitCount < 0 || traitCount > DragonTraitRegistry.MAX_TRAITS) {
                throw new IllegalArgumentException("Invalid dragon trait count");
            }
            List<DragonTraitDefinition> traits = new ArrayList<>(traitCount);
            for (int slot = 0; slot < traitCount; slot++) {
                ResourceLocation traitId = buffer.readResourceLocation();
                double traitHealth = buffer.readDouble();
                double traitDamage = buffer.readDouble();
                Double traitArmor = buffer.readBoolean() ? buffer.readDouble() : null;
                double traitArmorBonus = buffer.readDouble();
                double traitRegeneration = buffer.readDouble();
                double traitCriticalReduction = buffer.readDouble();
                double traitArmorToughness = buffer.readDouble();
                int abilityCount = buffer.readVarInt();
                if (abilityCount < 0 || abilityCount > 256) {
                    throw new IllegalArgumentException("Invalid dragon trait ability count");
                }
                Map<String, Double> abilities = new LinkedHashMap<>();
                for (int ability = 0; ability < abilityCount; ability++) {
                    abilities.put(buffer.readUtf(128), buffer.readDouble());
                }
                traits.add(new DragonTraitDefinition(traitId,
                        new DragonStatModifiers(traitHealth, traitDamage, abilities, traitArmor, traitArmorBonus, traitRegeneration, traitCriticalReduction, traitArmorToughness)));
            }
            entries.add(new Entry(id, name, currentHealth, maxHealth, armor, hunger, happiness,
                    variantId, variantResourceId, genderId, genderKnown, dragonType, isBaby,
                    brushingAvailable, brushingProgressPercent, hornRegrowthPercent, mossRegrowthPercent, posX, posY, posZ, biomeId, traits));
        }
        return new MessageDraconicCodexList(entries);
    }

    public static void handle(MessageDraconicCodexList message) {
        Services.PLATFORM.runOnClient(() -> ClientPacketHandlers.handleDraconicCodexList(message));
    }

    public record Entry(UUID entityId, String displayName, double currentHealth, double maxHealth,
                        double armor, double hunger, double happiness, int variantId, String variantResourceId, byte genderId,
                        boolean genderKnown, String dragonType, boolean isBaby,
                        boolean brushingAvailable, int brushingProgressPercent,
                        int hornRegrowthPercent, int mossRegrowthPercent,
                        double posX, double posY, double posZ, String biomeId, List<DragonTraitDefinition> traits) {
        public Entry {
            traits = List.copyOf(traits);
            if (traits.size() > DragonTraitRegistry.MAX_TRAITS) {
                throw new IllegalArgumentException("Too many dragon traits");
            }
        }
    }
}
