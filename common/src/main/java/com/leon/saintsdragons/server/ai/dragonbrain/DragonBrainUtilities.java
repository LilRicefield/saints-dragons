package com.leon.saintsdragons.server.ai.dragonbrain;

import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonFoodSense;

public final class DragonBrainUtilities {
    private final DragonNearbyEntities nearby = new DragonNearbyEntities();
    private final DragonDestinationMemory destinations = new DragonDestinationMemory();
    private final DragonBehaviourResources resources = new DragonBehaviourResources();
    private final DragonFoodSense food = new DragonFoodSense();

    public DragonFoodSense food() {
        return food;
    }

    public DragonNearbyEntities nearby() {
        return nearby;
    }

    public DragonDestinationMemory destinations() {
        return destinations;
    }

    public DragonBehaviourResources resources() {
        return resources;
    }

    public void clear() {
        food.clear();
        nearby.invalidate();
        destinations.clear();
        resources.clear();
    }
}
