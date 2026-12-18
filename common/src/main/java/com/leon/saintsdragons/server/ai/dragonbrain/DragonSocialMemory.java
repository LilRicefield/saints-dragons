package com.leon.saintsdragons.server.ai.dragonbrain;

import java.util.Objects;
import java.util.Collections;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DragonSocialMemory extends SavedData {
    private final Membership families = new Membership();
    // An unloaded baby's own tag still names its late mother until the baby returns
    private final Map<UUID, UUID> orphaned = new HashMap<>();
    // Only loaded followers occupy slots. Their own PackLeaderUuid restores membership on load
    private final Membership packs = new Membership();

    public static DragonSocialMemory get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                DragonSocialMemory::load, DragonSocialMemory::new, "saintsdragons_families");
    }

    public @Nullable UUID joinFamily(UUID baby, @Nullable UUID assigned) {
        UUID lost = orphaned.remove(baby);
        if (lost != null) {
            setDirty();
            if (lost.equals(assigned)) assigned = null;
        }
        if (baby.equals(assigned)) assigned = null;
        if (families.assign(baby, assigned)) setDirty();
        return assigned;
    }

    public void removeFamilyMember(UUID id) {
        joinFamily(id, null);
        for (UUID child : Set.copyOf(families.members(id))) {
            families.assign(child, null);
            orphaned.put(child, id);
            setDirty();
        }
    }

    public boolean lostParent(UUID baby, UUID parent) {
        return parent.equals(orphaned.get(baby));
    }

    public <T extends DragonEntity> List<T> nearbyBabies(DragonEntity mother, Class<T> type, double range,
                                                         boolean firstOnly) {
        Set<UUID> ids = families.members(mother.getUUID());
        if (ids.isEmpty() || !(mother.level() instanceof ServerLevel level)) return List.of();
        AABB bounds = mother.getBoundingBox().inflate(range);
        List<T> result = null;
        for (UUID id : ids) {
            if (!(level.getEntity(id) instanceof DragonEntity baby) || !type.isInstance(baby)
                    || !baby.isBaby() || !baby.isAlive() || baby.isDying()
                    || !mother.getUUID().equals(baby.getAssignedParentUuid())
                    || !bounds.intersects(baby.getBoundingBox())) continue;
            if (firstOnly) return List.of(type.cast(baby));
            if (result == null) result = new ArrayList<>();
            result.add(type.cast(baby));
        }
        return result == null ? List.of() : result;
    }

    public void follow(UUID member, @Nullable UUID leader) {
        packs.assign(member, leader);
    }

    public Set<UUID> followers(UUID leader) {
        return Collections.unmodifiableSet(packs.members(leader));
    }

    // Each dragon belongs to at most one group. A leader never consumes a follower slot
    private static final class Membership {
        private final Map<UUID, UUID> owners = new HashMap<>();
        private final Map<UUID, Set<UUID>> groups = new HashMap<>();

        boolean assign(UUID member, @Nullable UUID owner) {
            if (member.equals(owner)) owner = null;
            UUID previous = owners.get(member);
            if (Objects.equals(previous, owner)) return false;
            if (previous != null) {
                Set<UUID> members = groups.get(previous);
                members.remove(member);
                if (members.isEmpty()) groups.remove(previous);
                owners.remove(member);
            }
            if (owner != null) {
                owners.put(member, owner);
                groups.computeIfAbsent(owner, ignored -> new LinkedHashSet<>()).add(member);
            }
            return true;
        }

        Set<UUID> members(UUID owner) {
            return groups.getOrDefault(owner, Set.of());
        }
    }

    static DragonSocialMemory load(CompoundTag tag) {
        DragonSocialMemory memory = new DragonSocialMemory();
        for (Tag value : tag.getList("Children", Tag.TAG_COMPOUND)) {
            CompoundTag link = (CompoundTag) value;
            if (!link.hasUUID("Child") || !link.hasUUID("Parent")) continue;
            UUID child = link.getUUID("Child");
            UUID parent = link.getUUID("Parent");
            if (link.getBoolean("Orphaned")) memory.orphaned.put(child, parent);
            else memory.families.assign(child, parent);
        }
        return memory;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag links = new ListTag();
        families.owners.forEach((child, parent) -> links.add(link(child, parent, false)));
        orphaned.forEach((child, parent) -> links.add(link(child, parent, true)));
        tag.put("Children", links);
        return tag;
    }

    private static CompoundTag link(UUID child, UUID parent, boolean orphaned) {
        CompoundTag link = new CompoundTag();
        link.putUUID("Child", child);
        link.putUUID("Parent", parent);
        if (orphaned) link.putBoolean("Orphaned", true);
        return link;
    }
}
