package com.leon.saintsdragons.util.animation.chimera;

import software.bernie.geckolib.core.animation.Animation;

final class GroundBlend {
    enum Gait { IDLE, WALK, RUN }

    private Gait target;
    private final Fade moving = new Fade();
    private final Fade run = new Fade();
    private double previousPhase, phase;
    private double previousRunPhase, runPhase;
    private boolean runSounds;

    void reset(Gait gait) {
        // The controller blends back from the outgoing action, so enter the requested loop directly
        target = gait;
        moving.set(gait == Gait.IDLE ? 0 : 1);
        run.set(gait == Gait.RUN ? 1 : 0);
        phase = previousPhase = runPhase = previousRunPhase = 0;
        runSounds = false;
    }

    void tick(Gait gait, int blendTicks, double walkTicks, double runTicks) {
        advanceWeights(gait, blendTicks, false);
        previousPhase = previousRunPhase = phase;
        if (moving(1) > 0 || moving(0) > 0) {
            double share = runShare(0.5F);
            phase += (1 - share) / walkTicks + share / runTicks;
        }
        runPhase = phase;
    }

    void retainStride(boolean keepRun) {
        target = keepRun ? Gait.RUN : Gait.WALK;
        run.set(keepRun ? 1 : 0);
    }

    void tickMatched(Gait gait, int blendTicks, Animation walk, Animation running, GroundPoseMatcher matcher) {
        // Only seek an invisible loop. Reversing a partial blend keeps both live poses intact.
        if (gait != target && moving(1) > 0) {
            if (gait == Gait.RUN && runShare(1) == 0) {
                runPhase = matcher.match(walk, running, true, phase, blendTicks);
            } else if (gait == Gait.WALK && runShare(1) == 1) {
                phase = matcher.match(walk, running, false, runPhase, blendTicks);
            }
        }
        advanceWeights(gait, blendTicks, true);
        previousPhase = phase;
        previousRunPhase = runPhase;
        if (moving(1) > 0 || moving(0) > 0) {
            phase += 1 / walk.length();
            runPhase += 1 / running.length();
        }
        runSounds = runShare(0.5F) >= 0.5F;
    }

    private void advanceWeights(Gait gait, int blendTicks, boolean matched) {
        if (gait != target) {
            if (moving(1) == 0) {
                run.set(gait == Gait.RUN ? 1 : 0);
                phase = runPhase = 0;
            }
            moving.fadeTo(gait == Gait.IDLE ? 0 : 1, blendTicks, matched);
            // On release ease the current mixture straight into idle
            if (gait == Gait.IDLE) run.fadeTo(runShare(1), blendTicks, matched);
            else run.fadeTo(gait == Gait.RUN ? 1 : 0, blendTicks, matched);
            target = gait;
        }
        moving.tick();
        run.tick();
    }

    float moving(float partialTick) {
        return moving.value(partialTick);
    }

    float runShare(float partialTick) {
        return run.value(partialTick);
    }

    double phase(float partialTick) {
        return previousPhase + partialTick * (phase - previousPhase);
    }

    double runPhase(float partialTick) {
        return previousRunPhase + partialTick * (runPhase - previousRunPhase);
    }

    boolean runSounds() {
        return runSounds;
    }

    boolean crossed(double marker) {
        if (target == Gait.IDLE) return false;
        double before = runSounds ? previousRunPhase : previousPhase;
        double after = runSounds ? runPhase : phase;
        if (before == 0 && marker == 0) return true;
        // Repeated phase increments can land a few ulps short of an exact keyframe
        return Math.floor(before - marker + 1.0e-10) < Math.floor(after - marker + 1.0e-10);
    }

    private static final class Fade {
        private float from, to, tangent;
        private int elapsed, duration;
        private boolean continuous;

        void set(float value) {
            from = to = value;
            tangent = 0;
            elapsed = duration = 0;
        }

        void fadeTo(float target, int ticks, boolean matched) {
            float current = value(1);
            float velocity = 0;
            if (matched && elapsed < duration) {
                float t = (float) elapsed / duration;
                velocity = (1 - t) * (6 * t * (to - from) + (1 - 3 * t) * tangent) / duration;
            }
            from = current;
            to = target;
            tangent = velocity * ticks;
            elapsed = 0;
            duration = ticks;
            continuous = matched;
        }

        void tick() {
            if (elapsed <= duration) elapsed++;
        }

        float value(float partialTick) {
            if (duration <= 0 || elapsed > duration) return to;
            if (continuous) return at((elapsed - 1 + partialTick) / duration);
            float previous = at((float) (elapsed - 1) / duration);
            return previous + partialTick * (at((float) elapsed / duration) - previous);
        }

        private float at(float t) {
            // Both clips already advance at full speed. Carry only the changing mix's
            // velocity on interruption, otherwise the limbs would receive their motion twice.
            float value = from + (to - from) * AnimationHandoff.ease(t) + tangent * t * (1 - t) * (1 - t);
            return Math.max(0, Math.min(1, value));
        }
    }
}
