package com.leon.saintsdragons.server.flight;

import net.minecraft.util.Mth;

public record DragonTravelFlight(double cruiseSpeed, double landingSpeed, double minimumTrip, double glideRatio) {
    public static final double MINIMUM_TRIP = 24.0D;
    public static final double GLIDE_RATIO = 3.0D;
    private static final double MIN_CRUISE_HEIGHT = 4.0D;
    private static final double MIN_APPROACH = 6.0D;

    public double cruiseHeight(double trip, double bodyHeight) {
        return Mth.clamp(trip / (2.0D * glideRatio), MIN_CRUISE_HEIGHT, Math.max(8.0D, bodyHeight + 4.0D));
    }

    public double approachDistance(double heightAboveTouchdown, double bodyWidth) {
        return Math.max(Math.max(MIN_APPROACH, bodyWidth * 1.5D), heightAboveTouchdown * glideRatio);
    }
}
