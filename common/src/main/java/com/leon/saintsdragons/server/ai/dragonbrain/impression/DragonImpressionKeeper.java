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

    static @Nullable DragonImpressions get(DragonEntity dragon) {
        return dragon instanceof DragonImpressionKeeper keeper ? keeper.getImpressions() : null;
    }

    static @Nullable LivingEntity watched(DragonEntity dragon) {
        DragonImpressions impressions = get(dragon);
        return impressions == null ? null : impressions.watched();
    }

    static @Nullable Vec3 watchedPosition(DragonEntity dragon) {
        DragonImpressions impressions = get(dragon);
        return impressions == null ? null : impressions.watchedPosition();
    }
}
