package com.leon.saintsdragons.server.entity.ability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Delayed effects save only an ID, so unloading one cannot restore spent healing. */
final class DragonAttackSavedData extends SavedData {
    // Far longer than the in-flight lifetime of any linked effect.
    private static final long RETENTION_TICKS = 24_000;
    private final Map<UUID, Entry> entries = new HashMap<>();
    private long nextPrune;

    static DragonAttackSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                DragonAttackSavedData::load, DragonAttackSavedData::new, "saintsdragons_delayed_attacks");
    }

    void retain(ServerLevel level, UUID id, UUID owner, DragonAttack attack) {
        long time = level.getServer().overworld().getGameTime();
        prune(time);
        attack.onBudgetChanged(this::setDirty);
        entries.put(id, new Entry(owner, time + RETENTION_TICKS, attack));
        setDirty();
    }

    DragonAttack resolve(ServerLevel level, UUID id, UUID owner) {
        long time = level.getServer().overworld().getGameTime();
        prune(time);
        Entry entry = entries.get(id);
        if (entry == null || entry.expires <= time || !entry.owner.equals(owner)) return DragonAttack.NONE;
        return entry.attack;
    }

    private void prune(long time) {
        if (time < nextPrune) return;
        nextPrune = time + 1200;
        if (entries.values().removeIf(entry -> entry.expires <= time)) setDirty();
    }

    private static DragonAttackSavedData load(CompoundTag tag) {
        DragonAttackSavedData data = new DragonAttackSavedData();
        for (Tag value : tag.getList("Attacks", Tag.TAG_COMPOUND)) {
            CompoundTag attack = (CompoundTag) value;
            if (attack.hasUUID("Id") && attack.hasUUID("Owner")) {
                DragonAttack state = DragonAttack.load(attack);
                state.onBudgetChanged(data::setDirty);
                data.entries.put(attack.getUUID("Id"), new Entry(attack.getUUID("Owner"), attack.getLong("Expires"),
                        state));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag attacks = new ListTag();
        entries.forEach((id, entry) -> {
            CompoundTag attack = entry.attack.save();
            attack.putUUID("Id", id);
            attack.putUUID("Owner", entry.owner);
            attack.putLong("Expires", entry.expires);
            attacks.add(attack);
        });
        tag.put("Attacks", attacks);
        return tag;
    }

    private record Entry(UUID owner, long expires, DragonAttack attack) {}
}
