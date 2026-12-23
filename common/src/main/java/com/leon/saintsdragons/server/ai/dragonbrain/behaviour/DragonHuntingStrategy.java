package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public interface DragonHuntingStrategy<T extends RideableDragonBase> {
    @Nullable String rejection(DragonBrainContext<T> context);

    void start(DragonBrainContext<T> context);

    void tick(DragonBrainContext<T> context);

    void stop(DragonBrainContext<T> context);

    Map<String, String> debugDetails();
}
