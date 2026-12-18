package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.entity.Mob;

public final class DragonPathDiagnostics {
    private DragonPathDiagnostics() {
    }

    public static String record(Mob mob, String medium, DragonPathResult<?> result) {
        if (!(mob instanceof DragonEntity dragon) || !DragonPathDebugTracker.observingDecisions(dragon)) {
            return "none";
        }
        dragon.combatManager.recordAiDecision("path-" + medium, result.historyReason());
        return DragonPathDebugTracker.observingBrain(dragon) ? result.describe() : "none";
    }

    public static void event(Mob mob, String subject, String reason) {
        if (mob instanceof DragonEntity dragon) {
            dragon.combatManager.recordAiDecision(subject, reason);
        }
    }
}
