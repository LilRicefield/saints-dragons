package com.leon.saintsdragons.server.entity.variant;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.data.IvoryDragonSavedData;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public final class DragonVariantAccess {
    private static final ResourceLocation IGNIVORUS = SaintsDragonsCommon.rl("ignivorus");
    private static final ResourceLocation IVORY = SaintsDragonsCommon.rl("ivory");
    private static final Set<UUID> DEVELOPERS = Set.of(
            UUID.fromString("8223eaca-1fee-4727-ac4d-cc7f175db732"),
            UUID.fromString("89469488-2559-4283-9806-6aa2b5e5bd4e")
    );
    private static final Map<DragonEntity, UUID> AUTHORIZED_INSTANCES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> LOADING_SAVED_ENTITIES = ThreadLocal.withInitial(() -> false);
    private static final List<String> VARIANT_KEYS = List.of("TextureVariantId", "TextureVariant",
            "PendingAdultTextureVariantId", "PendingAdultTextureVariant");
    private static final SimpleCommandExceptionType IVORY_PROTECTED = new SimpleCommandExceptionType(
            Component.translatable("saintsdragons.command.variant.ivory_protected"));

    private DragonVariantAccess() {
    }

    @Nullable
    public static ServerPlayer commandActor(CommandSourceStack source) {
        if (source instanceof DragonCommandSource original) {
            ServerPlayer player = original.saintsdragons$getOriginalPlayer();
            if (player != null && source.getServer().getPlayerList().getPlayer(player.getUUID()) == player) {
                return player;
            }
        }
        return null;
    }

    public static boolean isIvory(DragonEntity dragon, @Nullable ResourceLocation variant) {
        return IGNIVORUS.equals(dragon.getDragonSpeciesId()) && IVORY.equals(variant);
    }

    public static void authorize(DragonEntity dragon) {
        if (dragon.level() instanceof ServerLevel level) {
            AUTHORIZED_INSTANCES.put(dragon, dragon.getUUID());
            IvoryDragonSavedData.authorize(level, dragon.getUUID());
        }
    }

    public static ResourceLocation protectAssignment(DragonEntity dragon, ResourceLocation variant) {
        if (dragon.level().isClientSide || !isIvory(dragon, variant)) {
            return variant;
        }
        if (dragon.getUUID().equals(AUTHORIZED_INSTANCES.get(dragon))) {
            return variant;
        }
        if (LOADING_SAVED_ENTITIES.get()) {
            authorize(dragon);
            return variant;
        }
        SaintsDragonsCommon.LOGGER.warn("Rejected unauthorized Ivory assignment for dragon {}", dragon.getUUID());
        return SaintsDragonVariantRegistry.defaultVariantId(IGNIVORUS);
    }

    public static void copyAuthorization(DragonEntity destination, Entity source) {
        if (source instanceof DragonEntity dragon
                && dragon.getUUID().equals(AUTHORIZED_INSTANCES.get(dragon))) {
            AUTHORIZED_INSTANCES.put(destination, dragon.getUUID());
        }
    }

    public static Stream<Entity> loadSavedEntities(List<? extends Tag> tags, Level level) {
        Stream<Entity> stream = EntityType.loadEntitiesRecursive(tags, level);
        Spliterator<Entity> entities = stream.spliterator();
        return StreamSupport.stream(new Spliterators.AbstractSpliterator<Entity>(
                entities.estimateSize(), entities.characteristics()) {
            @Override
            public boolean tryAdvance(Consumer<? super Entity> action) {
                boolean previous = LOADING_SAVED_ENTITIES.get();
                LOADING_SAVED_ENTITIES.set(true);
                try {
                    return entities.tryAdvance(action);
                } finally {
                    if (previous) LOADING_SAVED_ENTITIES.set(true);
                    else LOADING_SAVED_ENTITIES.remove();
                }
            }
        }, false).onClose(stream::close);
    }

    public static boolean requestsIvory(CompoundTag tag) {
        return IVORY.toString().equals(tag.getString("TextureVariantId"))
                || IVORY.toString().equals(tag.getString("PendingAdultTextureVariantId"))
                || tag.contains("TextureVariant", Tag.TAG_ANY_NUMERIC) && tag.getInt("TextureVariant") == 3
                || tag.contains("PendingAdultTextureVariant", Tag.TAG_ANY_NUMERIC) && tag.getInt("PendingAdultTextureVariant") == 3;
    }

    private static boolean containsIvoryEntity(@Nullable Tag value) {
        if (value instanceof CompoundTag tag) {
            if (IGNIVORUS.toString().equals(tag.getString("id")) && requestsIvory(tag)) {
                return true;
            }
            for (String key : tag.getAllKeys()) {
                if (containsIvoryEntity(tag.get(key))) return true;
            }
        } else if (value instanceof ListTag list) {
            for (Tag entry : list) {
                if (containsIvoryEntity(entry)) return true;
            }
        }
        return false;
    }

    public static void validateSummon(ResourceLocation entityType, CompoundTag tag) throws CommandSyntaxException {
        if (IGNIVORUS.equals(entityType) && requestsIvory(tag) || containsIvoryEntity(tag)) {
            throw IVORY_PROTECTED.create();
        }
    }

    public static void validateEntityData(Entity entity, CompoundTag tag) throws CommandSyntaxException {
        CompoundTag previous = entity.saveWithoutId(new CompoundTag());
        if (entity instanceof DragonEntity dragon && IGNIVORUS.equals(dragon.getDragonSpeciesId())) {
            boolean ivory = isIvory(dragon, dragon.getTextureVariantId())
                    || isIvory(dragon, dragon.getPendingAdultTextureVariantId());
            if (ivory || requestsIvory(tag)) {
                if (!ivory || !dragon.getUUID().equals(AUTHORIZED_INSTANCES.get(dragon))
                        || tag.hasUUID("UUID") && !dragon.getUUID().equals(tag.getUUID("UUID"))) {
                    throw IVORY_PROTECTED.create();
                }
                for (String key : VARIANT_KEYS) {
                    if (!Objects.equals(previous.get(key), tag.get(key))) throw IVORY_PROTECTED.create();
                }
            }
        }
        if (!Objects.equals(previous.get("Passengers"), tag.get("Passengers"))
                && containsIvoryEntity(tag.get("Passengers"))) {
            throw IVORY_PROTECTED.create();
        }
    }

    public static void markBound(DragonEntity dragon) {
        if (dragon.level() instanceof ServerLevel level
                && (isIvory(dragon, dragon.getTextureVariantId()) || isIvory(dragon, dragon.getPendingAdultTextureVariantId()))
                && dragon.getUUID().equals(AUTHORIZED_INSTANCES.get(dragon))) {
            IvoryDragonSavedData.get(level).setBound(dragon.getUUID(), true);
        }
    }

    public static boolean prepareBinderRestore(DragonEntity dragon, CompoundTag tag, UUID dragonId, Player player) {
        if (!IGNIVORUS.equals(dragon.getDragonSpeciesId()) || !requestsIvory(tag)) return true;
        if (!(dragon.level() instanceof ServerLevel level) || !tag.hasUUID("UUID")
                || !dragonId.equals(tag.getUUID("UUID"))) return false;
        IvoryDragonSavedData data = IvoryDragonSavedData.get(level);
        if (!data.contains(dragonId) && player instanceof ServerPlayer owner) {
            boolean recorded = DragonCodexSavedData.get(level).getEntriesFor(owner).stream().anyMatch(entry ->
                    entry.dragonId().equals(dragonId) && entry.boundInBinder()
                            && (entry.dragonType().equals("ignivorus") || entry.dragonType().equals(IGNIVORUS.toString()))
                            && (entry.variantResourceId().equals(IVORY.toString()) || entry.variantId() == 3));
            if (recorded) data.setBound(dragonId, true);
        }
        if (!data.isBound(dragonId)) return false;
        AUTHORIZED_INSTANCES.put(dragon, dragonId);
        return true;
    }

    public static void markReleased(DragonEntity dragon) {
        if (dragon.level() instanceof ServerLevel level && IGNIVORUS.equals(dragon.getDragonSpeciesId())) {
            IvoryDragonSavedData data = IvoryDragonSavedData.get(level);
            if (data.contains(dragon.getUUID())) data.setBound(dragon.getUUID(), false);
        }
    }

    public static boolean canSelect(DragonEntity dragon, ResourceLocation variant, @Nullable Entity actor) {
        return !IGNIVORUS.equals(dragon.getDragonSpeciesId())
                || !IVORY.equals(variant)
                || actor instanceof Player player && DEVELOPERS.contains(player.getUUID())
                || Services.PLATFORM.isDevelopmentEnvironment();
    }

    public static Map<String, ResourceLocation> selectableVariants(DragonEntity dragon, @Nullable Entity actor) {
        Map<String, ResourceLocation> variants = dragon.getTextureVariantIdNameMap();
        variants.entrySet().removeIf(entry -> !canSelect(dragon, entry.getValue(), actor));
        return variants;
    }
}
