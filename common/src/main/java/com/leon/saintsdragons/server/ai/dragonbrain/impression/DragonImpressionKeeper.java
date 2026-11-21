package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface DragonImpressionKeeper {
    DragonImpressions getImpressions();

    default boolean isSafeImpressionPresence(LivingEntity entity) {
        return false;
    }

    static DragonImpressions get(DragonEntity dragon) {
        return dragon.getImpressions();
    }

    static @Nullable LivingEntity watched(DragonEntity dragon) {
        return dragon.getImpressions().watched();
    }

    static @Nullable Vec3 watchedPosition(DragonEntity dragon) {
        return dragon.getImpressions().watchedPosition();
    }
}
