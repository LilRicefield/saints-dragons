package com.leon.saintsdragons.util.animation.chimera;

import net.minecraft.util.Mth;

/** Visual weights only. The entity's synchronized clock supplies the stroke phase. */
public record FlightBlend(float flap, float sprint, float idle, float dive) {
    public float powered() {
        return Mth.clamp(flap + sprint, 0, 1);
    }

    public float sprintShare() {
        return powered() > 0.0001F ? sprint / powered() : 0;
    }

    // A quadratic B-spline keeps both the weights and their slopes continuous at tick boundaries.
    // The three coefficients are nonnegative and sum to one, even on an immediate reversal.
    static FlightBlend smooth(FlightBlend older, FlightBlend start, FlightBlend end, float partialTick) {
        float t = Mth.clamp(partialTick, 0, 1);
        float a = 0.5F * (1 - t) * (1 - t);
        float c = 0.5F * t * t;
        float b = 1 - a - c;
        return new FlightBlend(
                a * older.flap + b * start.flap + c * end.flap,
                a * older.sprint + b * start.sprint + c * end.sprint,
                a * older.idle + b * start.idle + c * end.idle,
                a * older.dive + b * start.dive + c * end.dive);
    }
}
