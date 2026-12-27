package com.leon.saintsdragons.server.ai.dragonbrain.tactical;

import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public record DragonWaterCombatProfile(boolean aquatic, boolean favorsRanged,
                                       double attackRadius, double attackHeight,
                                       double biteRange, double passLength,
                                       int biteIntervalTicks) {
    public static @Nullable DragonWaterCombatProfile get(DragonEntity dragon) {
        return dragon instanceof DragonAirCombatSettingsProvider settings
                ? settings.getWaterCombatProfile() : null;
    }

    public static boolean avoidsSwimming(DragonEntity dragon) {
        DragonWaterCombatProfile profile = get(dragon);
        return profile != null && !profile.aquatic() && dragon.canFly() && !dragon.isBaby()
                && !isFishing(dragon, dragon.getTarget());
    }

    public static boolean isSwimming(DragonEntity dragon) {
        DragonWaterCombatProfile profile = get(dragon);
        return profile != null && profile.aquatic() && dragon.canSwim() && dragon.isInWaterOrBubble();
    }

    public static boolean isFishing(DragonEntity dragon, @Nullable LivingEntity target) {
        return DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                && DragonTargetingHelper.isMovementAnchorInWater(target);
    }

    public static boolean needsAir(DragonEntity dragon) {
        return !dragon.canSwim() && dragon.isEyeInFluid(FluidTags.WATER)
                && dragon.getAirSupply() < dragon.getMaxAirSupply() / 4;
    }

    public static boolean prefersSwimming(DragonEntity dragon, LivingEntity target) {
        DragonWaterCombatProfile profile = get(dragon);
        return profile != null && profile.aquatic() && dragon.canSwim()
                && DragonTargetingHelper.isMovementAnchorInWater(target);
    }

    public static boolean prefersFlight(DragonEntity dragon, LivingEntity target) {
        DragonWaterCombatProfile profile = get(dragon);
        return profile != null && dragon.canFly() && !dragon.isBaby()
                && (dragon.isAerial() || !profile.aquatic() && !isFishing(dragon, target))
                && DragonTargetingHelper.isMovementAnchorInWater(target);
    }
}
