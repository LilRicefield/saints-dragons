package com.leon.saintsdragons.server.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IvoryDragonSavedData extends SavedData {
    private final Map<UUID, Boolean> dragons = new HashMap<>();

    public static IvoryDragonSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                IvoryDragonSavedData::load, IvoryDragonSavedData::new, "saintsdragons_ivory_dragons");
    }

    public static void authorize(ServerLevel level, UUID dragonId) {
        if (!level.getServer().isSameThread()) {
            level.getServer().execute(() -> authorize(level, dragonId));
            return;
        }
        IvoryDragonSavedData data = get(level);
        if (data.dragons.putIfAbsent(dragonId, false) == null) {
            data.setDirty();
        }
    }

    public boolean contains(UUID dragonId) {
        return dragons.containsKey(dragonId);
    }

    public boolean isBound(UUID dragonId) {
        return Boolean.TRUE.equals(dragons.get(dragonId));
    }

    public void setBound(UUID dragonId, boolean bound) {
        if (!Boolean.valueOf(bound).equals(dragons.put(dragonId, bound))) {
            setDirty();
        }
    }

    private static IvoryDragonSavedData load(CompoundTag tag) {
        IvoryDragonSavedData data = new IvoryDragonSavedData();
        for (Tag value : tag.getList("Dragons", Tag.TAG_COMPOUND)) {
            CompoundTag dragon = (CompoundTag) value;
            if (dragon.hasUUID("UUID")) {
                data.dragons.put(dragon.getUUID("UUID"), dragon.getBoolean("Bound"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        dragons.forEach((id, bound) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("UUID", id);
            entry.putBoolean("Bound", bound);
            entries.add(entry);
        });
        tag.put("Dragons", entries);
        return tag;
    }
}
