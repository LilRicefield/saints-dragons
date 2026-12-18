package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.entity.base.DragonEntity;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class DragonSleepBehaviour<T extends DragonEntity> extends DragonBehaviour<T> {
    private String decision = "unsupported";
    private String disturbanceCause = "none";
    private float pressure;
    private float disturbance;
    private float wakeDisturbance;
    private boolean napsEnabled;
    private int napTicksRemaining;
    private int napQuietTicks;
    private int napCooldownTicks;
    private String rest = "none";

    public DragonSleepBehaviour() {
        super(false);
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return true;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return true;
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        update(context);
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        update(context);
    }

    private void update(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        boolean rescuing = context.memories().has(DragonMemories.RESCUE_TARGET);
        if (rescuing) dragon.wakeUpImmediately();
        else dragon.tickBrainSleepBehaviour();

        if (!context.observingBrain()) return;
        decision = rescuing ? "rescuing-owner" : dragon.getSleepDecision();
        disturbanceCause = rescuing ? "owner-falling" : dragon.getSleepDisturbanceCause();
        pressure = dragon.getSleepPressure();
        disturbance = dragon.getSleepDisturbance();
        wakeDisturbance = dragon.getSleepDisturbanceThreshold();
        napsEnabled = dragon.supportsNaps();
        napTicksRemaining = dragon.getNapTicksRemaining();
        napQuietTicks = dragon.getNapQuietTicks();
        napCooldownTicks = dragon.getNapCooldownTicks();
        if (dragon.supportsResting() && context.gameTime() % 20L == 0L) {
            rest = dragon.getRestComponent().describe(context.gameTime());
        }
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("sleepPressure", String.format(Locale.ROOT, "%.1f", pressure));
        details.put("sleepDisturbance", String.format(
                Locale.ROOT,
                "%.1f/%.1f",
                disturbance,
                wakeDisturbance
        ));
        details.put("sleepDisturbanceCause", disturbanceCause);
        details.put("sleepDecision", decision);
        if (napsEnabled) {
            details.put("napTicksRemaining", Integer.toString(napTicksRemaining));
            details.put("napQuietTicks", Integer.toString(napQuietTicks));
            details.put("napCooldownTicks", Integer.toString(napCooldownTicks));
        }
        details.put("rest", rest);
        return details;
    }
}
