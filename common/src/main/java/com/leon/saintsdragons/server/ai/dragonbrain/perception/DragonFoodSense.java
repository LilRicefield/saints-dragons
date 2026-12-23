package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class DragonFoodSense {
    private static final int MAX_MEMORIES = 32;
    private static final double BODY_EDGE_MARGIN = 0.1D;
    private final Map<UUID, Observation> memories = new HashMap<>();
    private final Map<UUID, Long> rejected = new HashMap<>();
    private long nextScanAt;
    private int scanCursor;
    private int nearbyCount;
    private int checkedCount;
    private @Nullable UUID focused;

    public void focus(@Nullable ItemEntity item) {
        focused = item == null ? null : item.getUUID();
    }

    public @Nullable Observation nearest(DragonEntity dragon) {
        return nearest(dragon, item -> true);
    }

    public @Nullable Observation nearest(DragonEntity dragon, Predicate<ItemEntity> allowed) {
        scan(dragon);
        return memories.values().stream()
                .filter(observation -> usable(dragon, observation.item()) && allowed.test(observation.item()))
                .min(Comparator.comparingDouble(observation -> dragon.position().distanceToSqr(observation.position())))
                .orElse(null);
    }

    public @Nullable Observation observation(DragonEntity dragon, ItemEntity item) {
        scan(dragon);
        Observation observation = memories.get(item.getUUID());
        return usable(dragon, item) ? observation : null;
    }

    private void scan(DragonEntity dragon) {
        if (!(dragon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        DragonFoodSenseProfile profile = dragon.getFoodSenseProfile();
        rejected.values().removeIf(until -> now >= until);
        memories.values().removeIf(observation -> !usable(dragon, observation.item())
                || now - observation.observedAt() > profile.memoryTicks()
                || !withinRange(dragon, observation.position(), profile));
        if (now < nextScanAt) return;
        nextScanAt = now + Math.max(1, profile.scanIntervalTicks());
        List<ItemEntity> nearby = level.getEntitiesOfClass(ItemEntity.class,
                dragon.getBoundingBox().inflate(profile.horizontalRange(), profile.verticalRange(), profile.horizontalRange()),
                item -> usable(dragon, item) && withinRange(dragon, item.position(), profile));
        nearby.sort(Comparator.comparingDouble(dragon::distanceToSqr));
        nearbyCount = nearby.size();
        checkedCount = Math.min(nearbyCount, Math.max(1, profile.scanBudget()));
        if (nearby.isEmpty()) return;
        List<ItemEntity> samples = new ArrayList<>(checkedCount);
        if (focused != null) {
            nearby.stream().filter(item -> focused.equals(item.getUUID())).findFirst().ifPresent(samples::add);
        }
        int visited = 0;
        while (samples.size() < checkedCount && visited < nearbyCount) {
            ItemEntity item = nearby.get((scanCursor + visited++) % nearbyCount);
            if (!samples.contains(item)) samples.add(item);
        }
        scanCursor = (scanCursor + visited) % nearbyCount;
        for (ItemEntity item : samples) {
            Vec3 position = item.position();
            double distance = dragon.position().distanceToSqr(position);
            boolean scented = distance <= profile.scentRange() * profile.scentRange()
                    && Math.abs(position.y - dragon.getY()) <= 3.0D;
            if (!scented && !clearSight(dragon, item)) continue;
            memories.put(item.getUUID(), new Observation(item, position, now, scented ? "scent" : "sight"));
        }
        while (memories.size() > MAX_MEMORIES) {
            UUID oldest = memories.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(focused))
                    .min(Comparator.comparingLong(entry -> entry.getValue().observedAt())).orElseThrow().getKey();
            memories.remove(oldest);
        }
    }

    private boolean usable(DragonEntity dragon, ItemEntity item) {
        return item.isAlive() && !item.isRemoved() && item.level() == dragon.level()
                && !item.getItem().isEmpty() && dragon.isFood(item.getItem())
                && !rejected.containsKey(item.getUUID());
    }

    private static boolean withinRange(DragonEntity dragon, Vec3 position, DragonFoodSenseProfile profile) {
        Vec3 offset = position.subtract(dragon.position());
        return offset.horizontalDistanceSqr() <= profile.horizontalRange() * profile.horizontalRange()
                && Math.abs(offset.y) <= profile.verticalRange();
    }

    private static boolean clearSight(DragonEntity dragon, ItemEntity item) {
        Vec3 target = item.getBoundingBox().getCenter();
        return clearRay(dragon, dragon.getEyePosition(), target)
                || clearRay(dragon, dragon.position().add(0.0D, Math.min(0.75D, dragon.getBbHeight() * 0.5D), 0.0D), target);
    }

    public static boolean canEat(DragonEntity dragon, ItemEntity item) {
        double reach = dragon.isInWaterOrBubble() ? Math.max(1.5D, dragon.getBbHeight()) : 1.5D;
        if (Math.abs(item.getY() - dragon.getY()) > reach) return false;
        Vec3 target = item.getBoundingBox().getCenter();
        Vec3 chest = dragon.position().add(0.0D, Math.min(0.5D, dragon.getBbHeight() * 0.5D), 0.0D);
        return clearRay(dragon, chest, target) || clearRay(dragon, bodyAbove(dragon, chest, target), target);
    }

    private static Vec3 bodyAbove(DragonEntity dragon, Vec3 chest, Vec3 target) {
        double reach = Math.max(0.0D, dragon.getBbWidth() * 0.5D - BODY_EDGE_MARGIN);
        return new Vec3(Mth.clamp(target.x, chest.x - reach, chest.x + reach), chest.y,
                Mth.clamp(target.z, chest.z - reach, chest.z + reach));
    }

    private static boolean clearRay(DragonEntity dragon, Vec3 from, Vec3 to) {
        return dragon.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, dragon)).getType() == HitResult.Type.MISS;
    }

    public void reject(DragonEntity dragon, ItemEntity item) {
        memories.remove(item.getUUID());
        if (item.getUUID().equals(focused)) focused = null;
        rejected.put(item.getUUID(), dragon.level().getGameTime() + dragon.getFoodSenseProfile().retryTicks());
        if (rejected.size() > MAX_MEMORIES) {
            UUID oldest = rejected.entrySet().stream().min(Map.Entry.comparingByValue()).orElseThrow().getKey();
            rejected.remove(oldest);
        }
    }

    public String debugSummary() {
        return "nearby=" + nearbyCount + ",checked=" + checkedCount + ",remembered=" + memories.size()
                + ",rejected=" + rejected.size();
    }

    public void clear() {
        memories.clear();
        rejected.clear();
        nextScanAt = 0;
        focused = null;
        scanCursor = nearbyCount = checkedCount = 0;
    }

    public record Observation(ItemEntity item, Vec3 position, long observedAt, String sense) {}
}
