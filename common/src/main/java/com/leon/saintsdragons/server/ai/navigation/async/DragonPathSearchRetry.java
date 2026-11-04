package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DragonPathSearchRetry {
    private static final int MAX_DEFERRED_SEARCHES = 2;
    private @Nullable Vec3 target;
    private int deferred;

    public boolean defer(DragonPathOutcome outcome, Vec3 requestedTarget) {
        if (target == null || target.distanceToSqr(requestedTarget) > 4.0D) {
            reset();
            target = requestedTarget;
        }
        if (outcome == DragonPathOutcome.REJECTED) return true;
        if (!outcome.searchLimited() && outcome != DragonPathOutcome.ERROR) {
            reset();
            return false;
        }
        deferred = Math.min(MAX_DEFERRED_SEARCHES + 1, deferred + 1);
        return deferred <= MAX_DEFERRED_SEARCHES;
    }

    public void reset() {
        target = null;
        deferred = 0;
    }
}
