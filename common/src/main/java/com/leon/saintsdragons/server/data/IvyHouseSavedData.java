package com.leon.saintsdragons.server.data;

import com.leon.saintsdragons.common.item.IvyOctopusPlushieItem;
import com.leon.saintsdragons.util.version.ItemData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IvyHouseSavedData extends SavedData {
    private final Map<UUID, Progress> players = new HashMap<>();
    private @Nullable BlockPos legacyWorldHouse;
    private int legacyWorldMapId = -1;

    public static IvyHouseSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                IvyHouseSavedData::load, IvyHouseSavedData::new, "saintsdragons_ivy_house");
    }

    public @Nullable BlockPos house(UUID player) {
        Progress progress = players.get(player);
        return progress == null ? null : progress.house;
    }

    public int mapId(UUID player) {
        Progress progress = players.get(player);
        return progress == null ? -1 : progress.mapId;
    }

    public boolean hasRecruited(UUID player) {
        Progress progress = players.get(player);
        return progress != null && progress.companion != null;
    }

    public boolean canGenerate(UUID player) {
        return house(player) == null && !hasRecruited(player);
    }

    public boolean needsMapDelivery(UUID player) {
        Progress progress = players.get(player);
        return progress != null && progress.house != null && !progress.mapDelivered;
    }

    public void setHouse(UUID player, BlockPos position) {
        Progress progress = players.computeIfAbsent(player, ignored -> new Progress());
        if (progress.house != null) return;
        progress.house = position.immutable();
        setDirty();
    }

    public void setMapId(UUID player, int id) {
        players.computeIfAbsent(player, ignored -> new Progress()).mapId = id;
        setDirty();
    }

    public void markMapDelivered(UUID player) {
        players.computeIfAbsent(player, ignored -> new Progress()).mapDelivered = true;
        setDirty();
    }

    public void markRecruited(UUID player, UUID companion) {
        Progress progress = players.computeIfAbsent(player, ignored -> new Progress());
        if (progress.companion != null) return;
        progress.companion = companion;
        setDirty();
    }

    public void rememberRecruitment(ServerPlayer player) {
        if (hasRecruited(player.getUUID())) return;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof IvyOctopusPlushieItem)) continue;
            CompoundTag tag = ItemData.read(stack);
            if (tag != null && tag.hasUUID("BoundOwnerUUID") && tag.hasUUID("BoundIvyUUID")
                    && player.getUUID().equals(tag.getUUID("BoundOwnerUUID"))) {
                markRecruited(player.getUUID(), tag.getUUID("BoundIvyUUID"));
                return;
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        players.forEach((id, progress) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", id);
            if (progress.house != null) entry.putLong("House", progress.house.asLong());
            if (progress.mapId >= 0) entry.putInt("MapId", progress.mapId);
            if (progress.companion != null) entry.putUUID("Companion", progress.companion);
            entry.putBoolean("MapDelivered", progress.mapDelivered);
            entries.add(entry);
        });
        tag.put("Players", entries);
        if (legacyWorldHouse != null) tag.putLong("House", legacyWorldHouse.asLong());
        if (legacyWorldMapId >= 0) tag.putInt("MapId", legacyWorldMapId);
        return tag;
    }

    public static IvyHouseSavedData load(CompoundTag tag) {
        IvyHouseSavedData data = new IvyHouseSavedData();
        if (tag.contains("House", Tag.TAG_LONG)) data.legacyWorldHouse = BlockPos.of(tag.getLong("House"));
        if (tag.contains("MapId", Tag.TAG_INT)) data.legacyWorldMapId = tag.getInt("MapId");
        ListTag entries = tag.getList("Players", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (!entry.hasUUID("Player")) continue;
            Progress progress = new Progress();
            if (entry.contains("House", Tag.TAG_LONG)) progress.house = BlockPos.of(entry.getLong("House"));
            if (entry.contains("MapId", Tag.TAG_INT)) progress.mapId = entry.getInt("MapId");
            if (entry.hasUUID("Companion")) progress.companion = entry.getUUID("Companion");
            progress.mapDelivered = entry.getBoolean("MapDelivered");
            data.players.put(entry.getUUID("Player"), progress);
        }
        return data;
    }

    private static final class Progress {
        private @Nullable BlockPos house;
        private int mapId = -1;
        private @Nullable UUID companion;
        private boolean mapDelivered;
    }
}
