package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.util.Mth;

public record DragonFoodSenseProfile(double horizontalRange, double verticalRange, double scentRange,
                                     int scanIntervalTicks, int scanBudget, int memoryTicks,
                                     int retryTicks, int pursuitTicks, int stallTicks) {
    public static DragonFoodSenseProfile forDragon(DragonEntity dragon) {
        double horizontal = Mth.clamp(dragon.getVisionProfile().range() * 0.5D, 24.0D, 32.0D);
        double vertical = Mth.clamp(6.0D + dragon.getBbHeight(), 8.0D, 16.0D);
        return new DragonFoodSenseProfile(horizontal, vertical, 6.0D, 5, 12, 60, 200, 400, 100);
    }
}
