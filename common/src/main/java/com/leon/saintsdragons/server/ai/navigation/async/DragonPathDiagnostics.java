package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.entity.Mob;

public final class DragonPathDiagnostics {
    private DragonPathDiagnostics() {
    }

    public static void record(Mob mob, String medium, DragonPathResult<?> result) {
        event(mob, "path-" + medium, result.historyReason());
    }

    public static void event(Mob mob, String subject, String reason) {
        if (mob instanceof DragonEntity dragon) {
            dragon.combatManager.recordAiDecision(subject, reason);
        }
    }
}
