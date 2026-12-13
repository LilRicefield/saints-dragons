package com.leon.saintsdragons.util.animation.chimera;

final class GroundBlend {
    enum Gait { IDLE, WALK, RUN }

    private Gait target;
    private int elapsed;
    private float startMoving, previousMoving, moving;
    private float startRun, previousRun, run;
    private double previousPhase, phase;

    void reset(Gait gait) {
        // The controller blends back from the outgoing action, so enter the requested loop directly
        target = gait;
        elapsed = 0;
        startMoving = previousMoving = moving = gait == Gait.IDLE ? 0 : 1;
        startRun = previousRun = run = gait == Gait.RUN ? 1 : 0;
        phase = previousPhase = 0;
    }

    void tick(Gait gait, int blendTicks, double walkTicks, double runTicks) {
        if (gait != target) {
            // Interrupt a fade from its current mixture, including a reversal partway through a stop
            startMoving = moving;
            if (moving == 0) {
                run = gait == Gait.RUN ? 1 : 0;
                phase = 0;
            }
            startRun = run;
            target = gait;
            elapsed = 0;
        }

        previousMoving = moving;
        previousRun = run;
        previousPhase = phase;
        if (elapsed < blendTicks) elapsed++;
        float t = elapsed < blendTicks ? (float) elapsed / blendTicks : 1;
        float ease = t * t * (3 - 2 * t);
        moving = lerp(ease, startMoving, gait == Gait.IDLE ? 0 : 1);
        // On release, fade the outgoing gait directly into idle, even when sprinting
        if (gait != Gait.IDLE) run = lerp(ease, startRun, gait == Gait.RUN ? 1 : 0);
        if (moving > 0 || previousMoving > 0) {
            double runShare = (previousRun + run) * 0.5;
            phase += (1 - runShare) / walkTicks + runShare / runTicks;
        }
    }

    float moving(float partialTick) {
        return lerp(partialTick, previousMoving, moving);
    }

    float runShare(float partialTick) {
        return lerp(partialTick, previousRun, run);
    }

    double phase(float partialTick) {
        return previousPhase + partialTick * (phase - previousPhase);
    }

    boolean crossed(double marker) {
        if (target == Gait.IDLE) return false;
        if (previousPhase == 0 && marker == 0) return true;
        return Math.floor(previousPhase - marker) < Math.floor(phase - marker);
    }

    private static float lerp(float weight, float from, float to) {
        return from + weight * (to - from);
    }
}
