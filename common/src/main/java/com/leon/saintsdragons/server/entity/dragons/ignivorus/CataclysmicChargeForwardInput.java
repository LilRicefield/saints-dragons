package com.leon.saintsdragons.server.entity.dragons.ignivorus;

import com.leon.saintsdragons.common.network.DragonRiderAction;

final class CataclysmicChargeForwardInput {
    private int pressTick = -1;

    boolean isPendingTap(boolean inStance, float forward, int tick) {
        if (!inStance || forward <= 0.02F) {
            reset();
            return false;
        }
        if (pressTick < 0) {
            pressTick = tick;
        }
        return tick - pressTick < DragonRiderAction.DOUBLE_TAP_WINDOW_TICKS;
    }

    void reset() {
        pressTick = -1;
    }
}
