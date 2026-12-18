package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.DragonEntity;

import java.util.Map;

public final class DragonFallAsleepBehaviour<T extends DragonEntity> extends DragonBehaviour<T> {
    private String outcome = "idle";

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return context.dragon().getSleepDesire();
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        return context.dragon().getPressureSleepRejection();
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return !hasCommittedAction(context.dragon()) && idleRejection(context) == null;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return context.dragon().isSleepLocked();
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        outcome = context.dragon().tryStartPressureSleep() ? "settling" : "refused";
        if (context.observingDecisions()) {
            context.dragon().combatManager.recordAiDecision("sleep", "idle-pick:" + outcome);
        }
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of("outcome", outcome);
    }
}
