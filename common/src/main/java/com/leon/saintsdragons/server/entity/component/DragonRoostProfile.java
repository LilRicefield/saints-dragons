package com.leon.saintsdragons.server.entity.component;

public record DragonRoostProfile(double territoryRadius, double sleepRadius) {
    public DragonRoostProfile {
        if (!Double.isFinite(territoryRadius) || territoryRadius <= 0.0D
                || !Double.isFinite(sleepRadius) || sleepRadius <= 0.0D
                || sleepRadius >= territoryRadius * 0.5D) {
            throw new IllegalArgumentException("Roost sleep radius must be positive and inside the return boundary");
        }
    }

    public double wanderRadius() {
        return territoryRadius * 0.75D;
    }

    public double returnRadius() {
        return territoryRadius * 0.5D;
    }
}
