package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.part.DragonCollisionState;
import com.leon.saintsdragons.server.entity.part.MultipartDragon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DragonStuckArrows {
    private static final int MAX_ARROWS = 24;
    private static final int REMOVAL_BASE = 30;
    private final DragonEntity dragon;
    private final EntityDataAccessor<CompoundTag> data;
    private final List<DragonCollisionState.Impact> arrows = new ArrayList<>();
    private int removalTicks;
    private CompoundTag parsed;
    private Map<String, List<DragonCollisionState.Impact>> byBone = Map.of();

    public DragonStuckArrows(DragonEntity dragon, EntityDataAccessor<CompoundTag> data) {
        this.dragon = dragon;
        this.data = data;
    }

    public void record(DamageSource source, int part) {
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow) || arrow instanceof ThrownTrident
                || arrow.getPierceLevel() > 0 || !dragon.canCarryStuckArrows()
                || !(dragon instanceof MultipartDragon multipart)) return;
        DragonCollisionState.Impact impact = multipart.getCollisionState()
                .impact(part, arrow.position(), arrow.getDeltaMovement());
        if (impact == null) return;
        if (arrows.size() >= MAX_ARROWS) arrows.remove(0);
        arrows.add(impact);
        publish();
    }

    public void tick() {
        if (arrows.isEmpty()) return;
        if (!dragon.canCarryStuckArrows()) {
            arrows.clear();
            publish();
            return;
        }
        if (removalTicks <= 0) removalTicks = 20 * Math.max(1, REMOVAL_BASE - arrows.size());
        if (--removalTicks <= 0) {
            arrows.remove(0);
            publish();
        }
    }

    public Map<String, List<DragonCollisionState.Impact>> byBone() {
        CompoundTag tag = dragon.getEntityData().get(data);
        if (tag != parsed) {
            parsed = tag;
            byBone = parse(tag);
        }
        return byBone;
    }

    private void publish() {
        ListTag list = new ListTag();
        for (DragonCollisionState.Impact impact : arrows) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Bone", impact.bone());
            write(entry, "P", impact.point());
            write(entry, "D", impact.direction());
            list.add(entry);
        }
        CompoundTag root = new CompoundTag();
        root.put("Arrows", list);
        dragon.getEntityData().set(data, root);
    }

    private static Map<String, List<DragonCollisionState.Impact>> parse(CompoundTag tag) {
        ListTag list = tag.getList("Arrows", Tag.TAG_COMPOUND);
        if (list.isEmpty()) return Map.of();
        Map<String, List<DragonCollisionState.Impact>> result = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            DragonCollisionState.Impact impact = new DragonCollisionState.Impact(entry.getString("Bone"),
                    read(entry, "P"), read(entry, "D"));
            result.computeIfAbsent(impact.bone(), bone -> new ArrayList<>()).add(impact);
        }
        return result;
    }

    private static void write(CompoundTag tag, String key, Vector3f value) {
        tag.putFloat(key + "X", value.x);
        tag.putFloat(key + "Y", value.y);
        tag.putFloat(key + "Z", value.z);
    }

    private static Vector3f read(CompoundTag tag, String key) {
        return new Vector3f(tag.getFloat(key + "X"), tag.getFloat(key + "Y"), tag.getFloat(key + "Z"));
    }
}
