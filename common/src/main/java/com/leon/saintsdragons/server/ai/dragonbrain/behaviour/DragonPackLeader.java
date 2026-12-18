package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonSocialMemory;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.PackMember;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;

final class DragonPackLeader<T extends RideableDragonBase & PackMember<T>> {
    private final Class<T> type;
    private final BiPredicate<T, T> eligible;
    private long nextRefresh = Long.MIN_VALUE;
    private UUID lastChoice;

    DragonPackLeader(Class<T> type, BiPredicate<T, T> eligible) {
        this.type = type;
        this.eligible = eligible;
    }

    @Nullable
    T resolve(DragonBrainContext<T> context, @Nullable T current) {
        T member = context.dragon();
        UUID stored = member.getPackLeaderUuid();
        boolean fresh = context.gameTime() < nextRefresh && Objects.equals(stored, lastChoice);
        if (stored != null && !stored.equals(member.getUUID())) {
            var entity = current != null && stored.equals(current.getUUID()) && current.level() == context.level()
                    ? current : context.level().getEntity(stored);
            if (type.isInstance(entity)) {
                T leader = type.cast(entity);
                if (eligible.test(member, leader)) {
                    if (fresh) return leader;
                    if (hasCapacity(context.level(), member, leader)) {
                        schedule(context, leader);
                        return leader;
                    }
                }
            }
        } else if (fresh) {
            return null;
        }

        double radius = Math.max(8.0D, member.getPackSearchRadius());
        var candidates = member.getBrainUtilities().nearby().find(context.level(), type,
                member.getBoundingBox().inflate(radius), candidate -> candidate != member && eligible.test(member, candidate));
        T best = member.canLeadPack() ? member : null;
        for (T candidate : candidates) {
            if ((best == null || betterLeader(candidate, best)) && hasCapacity(context.level(), member, candidate)) {
                best = candidate;
            }
        }
        if (best == member) best = null;
        member.setPackLeaderUuid(best == null ? member.getUUID() : best.getUUID());
        schedule(context, best);
        return best;
    }

    private void schedule(DragonBrainContext<T> context, @Nullable T leader) {
        T member = context.dragon();
        lastChoice = member.getPackLeaderUuid();
        int interval = leader == null ? 20 : Math.max(20, member.getPackLeaderRefreshIntervalTicks());
        nextRefresh = context.gameTime() + interval + member.getRandom().nextInt(11);
    }

    private boolean hasCapacity(ServerLevel level, T member, T candidate) {
        int slots = candidate.getMaxPackSize() - 1;
        if (slots <= 0) return false;
        UUID id = candidate.getUUID();
        var followers = DragonSocialMemory.get(level).followers(id);
        if (followers.size() < slots) return true;
        boolean existing = id.equals(member.getPackLeaderUuid());
        AABB bounds = candidate.getBoundingBox().inflate(Math.max(8.0D, candidate.getPackSearchRadius()));
        //  After a reload or reunion, keep the same deterministic winners in an overfull pack
        for (UUID uuid : followers) {
            if (existing && compareUuid(uuid, member.getUUID()) >= 0) continue;
            var entity = level.getEntity(uuid);
            if (!type.isInstance(entity) || !bounds.intersects(entity.getBoundingBox())) continue;
            T other = type.cast(entity);
            if (!other.canParticipateInPack() || member.isTame() != other.isTame()
                    || member.isTame() && (member.getOwner() == null || !other.isOwnedBy(member.getOwner()))) continue;
            if (--slots == 0) return false;
        }
        return true;
    }

    private boolean betterLeader(T candidate, T current) {
        int priority = Integer.compare(candidate.getPackLeadershipPriority(), current.getPackLeadershipPriority());
        if (priority != 0) return priority > 0;
        double health = candidate.getHealth() / Math.max(1.0F, candidate.getMaxHealth());
        double currentHealth = current.getHealth() / Math.max(1.0F, current.getMaxHealth());
        if (Math.abs(health - currentHealth) > 0.0001D) return health > currentHealth;
        return compareUuid(candidate.getUUID(), current.getUUID()) < 0;
    }

    private int compareUuid(UUID first, UUID second) {
        int most = Long.compareUnsigned(first.getMostSignificantBits(), second.getMostSignificantBits());
        return most != 0 ? most : Long.compareUnsigned(first.getLeastSignificantBits(), second.getLeastSignificantBits());
    }
}
