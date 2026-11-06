package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public interface DragonHuntingStrategy<T extends RideableDragonBase> {
    default int startHunger() {
        return DragonHuntAndEatBehaviour.HUNT_START_HUNGER;
    }

    default float baseDesire() {
        return 0.45F;
    }

    default float hungerDesire() {
        return 0.5F;
    }

    @Nullable String rejection(DragonBrainContext<T> context);

    default boolean active(DragonBrainContext<T> context) {
        return true;
    }

    default boolean finishingMovement(DragonBrainContext<T> context) {
        return false;
    }

    default boolean ownsFoodPursuit() {
        return false;
    }

    default boolean canYield(DragonBrainContext<T> context) {
        return true;
    }

    default boolean canInterrupt(DragonBrainContext<T> context, DragonBehaviourInterruption interruption) {
        return true;
    }

    void start(DragonBrainContext<T> context);

    void tick(DragonBrainContext<T> context);

    void stop(DragonBrainContext<T> context);

    Map<String, String> debugDetails();
}
