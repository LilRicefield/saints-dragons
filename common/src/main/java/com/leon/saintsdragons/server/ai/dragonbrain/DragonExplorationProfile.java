package com.leon.saintsdragons.server.ai.dragonbrain;

/** Times are in game ticks. Distances are horizontal blocks measured from the last stop or trip origin. */
public record DragonExplorationProfile(int curiosityTicks, int minStep, int maxStep,
                                       int radius, int stops, int pauseTicks) {
    public DragonExplorationProfile {
        if (curiosityTicks <= 0 || minStep <= 0 || maxStep < minStep
                || radius < maxStep || stops < 2 || pauseTicks <= 0) {
            throw new IllegalArgumentException("Invalid exploration timing or range");
        }
    }

    public int rangeFromOrigin(boolean tame) {
        return tame ? maxStep : radius;
    }

    public int timeToExplore(float hunger, float restNeed) {
        return Math.round(curiosityTicks * (1.0F + hunger + restNeed));
    }
}
