package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class DragonPreySearchMemory {
    private final Map<UUID, Long> searched = new HashMap<>();
    private final Map<UUID, Long> rejected = new HashMap<>();

    public void expire(long now, int memoryTicks) {
        searched.values().removeIf(seenAt -> now - seenAt > memoryTicks);
        rejected.values().removeIf(until -> now >= until);
    }

    public void searched(UUID prey, long now) {
        searched.put(prey, now);
    }

    public void reject(UUID prey, long until) {
        rejected.put(prey, until);
    }

    public boolean isRejected(UUID prey) {
        return rejected.containsKey(prey);
    }

    public int rejectedCount() {
        return rejected.size();
    }

    public @Nullable DragonVision.Observation nearest(DragonEntity dragon, List<DragonVision.Observation> observations,
                                                      TagKey<EntityType<?>> preyTag, long now, int memoryTicks,
                                                      Predicate<DragonVision.Observation> allowed) {
        return observations.stream()
                .filter(observation -> observation.type().is(preyTag)
                        && now - observation.seenAt() <= memoryTicks
                        && observation.seenAt() > searched.getOrDefault(observation.uuid(), Long.MIN_VALUE)
                        && !isRejected(observation.uuid()) && allowed.test(observation))
                .min(Comparator.comparingDouble(observation -> dragon.position().distanceToSqr(observation.position())))
                .orElse(null);
    }

    public static boolean isPrey(DragonEntity dragon, LivingEntity prey, TagKey<EntityType<?>> preyTag) {
        return prey.isAlive() && prey.getType().is(preyTag) && dragon.canTarget(prey)
                && DragonTargetingHelper.isPassivePreyType(prey)
                && !(dragon.huntsOnLandOnly() && DragonTargetingHelper.isMovementAnchorInWater(prey))
                && !(prey instanceof Animal animal && animal.isBaby())
                && !(prey instanceof TamableAnimal tameable && tameable.isTame());
    }
}
