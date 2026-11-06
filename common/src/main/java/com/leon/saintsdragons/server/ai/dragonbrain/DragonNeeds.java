package com.leon.saintsdragons.server.ai.dragonbrain;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class DragonNeeds {
    private DragonNeeds() {
    }

    public static float hunger(DragonEntity dragon) {
        return dragon.isHungerEnabled()
                ? Mth.clamp(1.0F - dragon.getHunger() / (float) Math.max(1, dragon.getMaxHunger()), 0.0F, 1.0F)
                : 0.0F;
    }

    public static float foodDesire(DragonEntity dragon, float base, float urgency) {
        return dragon.isHungerEnabled() && dragon.isHungry() ? base + urgency * hunger(dragon) : 0.0F;
    }

    public static @Nullable String foodRejection(DragonEntity dragon, boolean seekingFood, int startHunger) {
        if (!dragon.isHungerEnabled()) return "hunger-disabled";
        if (!dragon.isHungry()) return "sated";
        return !seekingFood && dragon.getHunger() > startHunger ? "not-hungry" : null;
    }
}
