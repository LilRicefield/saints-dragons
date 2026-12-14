package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;

enum DragonTraversalProfile {
    SURFACE(false, 0, 0.12D, 0.5D),
    AQUATIC(true, 0, 0.30D, 0.0D),
    FLYER(false, 3, 0.12D, 2.0D),
    AMPHIBIOUS_FLYER(true, 16, 0.28D, 0.0D);

    final boolean aquatic;
    private final int flightSpan;
    final double swimSpeed;
    final double waterCost;

    DragonTraversalProfile(boolean aquatic, int flightSpan, double swimSpeed, double waterCost) {
        this.aquatic = aquatic;
        this.flightSpan = flightSpan;
        this.swimSpeed = swimSpeed;
        this.waterCost = waterCost;
    }

    static DragonTraversalProfile of(RideableDragonBase dragon) {
        boolean swims = dragon instanceof SemiAquaticDragon && dragon.canSwim();
        if (dragon instanceof RideableFlyingDragon && !dragon.isBaby() && dragon.canFly()) {
            return swims ? AMPHIBIOUS_FLYER : FLYER;
        }
        return swims ? AQUATIC : SURFACE;
    }

    boolean prefersFlight(DragonTraversalPlanner.Terrain terrain, boolean destinationInWater) {
        return flightSpan > 0 && !(aquatic && destinationInWater)
                && (terrain.cliff() || terrain.waterSpan() >= flightSpan);
    }
}
