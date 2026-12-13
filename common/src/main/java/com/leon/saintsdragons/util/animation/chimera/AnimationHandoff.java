package com.leon.saintsdragons.util.animation.chimera;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.List;
import java.util.Map;

/** Carries local angular velocity across a change of clip without advancing either clip's clock. */
final class AnimationHandoff {
    private static final double MAX_SAMPLE_GAP = 2.0;
    private static final float MAX_RADIANS_PER_TICK = (float) Math.toRadians(20);

    private final List<String> bones;
    private final History[] history;
    private final ChimeraPoseMixer mixer = new ChimeraPoseMixer();
    private final Quaternionf pose = new Quaternionf();
    private final Quaternionf target = new Quaternionf();
    private final float[] angles = new float[3];
    private double lastStart = Double.NaN;
    private Animation lastClip;

    AnimationHandoff(List<String> bones) {
        this.bones = List.copyOf(bones);
        history = new History[bones.size()];
    }

    void reset() {
        if (Double.isNaN(lastStart)) return;
        lastStart = Double.NaN;
        lastClip = null;
        for (History h : history) if (h != null) h.reset();
    }

    static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    void apply(Map<String, BoneAnimationQueue> queues, double tick, double start, double duration,
               Animation clip, boolean blended, EasingType easing) {
        // A new baked instance of the same clip means the animation resources changed
        if (lastClip != null && clip != lastClip && lastClip.name().equals(clip.name())) reset();
        boolean entering = start != lastStart || clip != lastClip;
        lastStart = start;
        lastClip = clip;
        boolean transitioning = duration > 0 && tick >= start && tick < start + duration;
        boolean clipEntry = transitioning && !blended;
        float t = transitioning ? (float) ((tick - start) / duration) : 1;
        // Cubic Hermite tangent. Starts at the outgoing speed and reaches zero offset
        // and zero extra speed exactly when the destination takes over.
        float carryTicks = (float) (tick - start) * (1 - t) * (1 - t);
        for (int i = 0; i < history.length; i++) {
            BoneAnimationQueue queue = queues.get(bones.get(i));
            History h = history[i];
            if (queue == null || queue.rotationXQueue().isEmpty()
                    || queue.rotationYQueue().isEmpty() || queue.rotationZQueue().isEmpty()) {
                if (h != null) h.reset();
                continue;
            }
            if (h == null) history[i] = h = new History();
            if (tick < h.time || tick - h.time > MAX_SAMPLE_GAP) h.reset();
            if (entering && transitioning) h.captureVelocity(pose);

            BoneSnapshot initial = queue.bone().getInitialSnapshot();
            var x = queue.rotationXQueue().element();
            var y = queue.rotationYQueue().element();
            var z = queue.rotationZQueue().element();
            if (clipEntry) {
                // GeckoLib queues an Euler crossfade for one-shots and landing. Follow
                // the same clip timing along the short arc, including wrapped takeoff keys.
                pose.rotationZYX((float) z.animationStartValue() + initial.getRotZ(),
                        (float) y.animationStartValue() + initial.getRotY(),
                        (float) x.animationStartValue() + initial.getRotX());
                target.rotationZYX((float) z.animationEndValue() + initial.getRotZ(),
                        (float) y.animationEndValue() + initial.getRotY(),
                        (float) x.animationEndValue() + initial.getRotX());
                pose.slerp(target, ease(t));
            } else if (blended) {
                // Chimera's mixed rotation points are already evaluated
                pose.rotationZYX((float) z.animationEndValue() + initial.getRotZ(),
                        (float) y.animationEndValue() + initial.getRotY(),
                        (float) x.animationEndValue() + initial.getRotX());
            } else {
                pose.rotationZYX((float) EasingType.lerpWithOverride(z, easing) + initial.getRotZ(),
                        (float) EasingType.lerpWithOverride(y, easing) + initial.getRotY(),
                        (float) EasingType.lerpWithOverride(x, easing) + initial.getRotX());
            }
            boolean carrying = carryTicks > 0 && h.speed != 0;
            if (carrying) pose.rotateAxis(h.speed * carryTicks, h.axis);
            if (carrying || clipEntry) {
                mixer.readRotation(pose, angles, initial);
                ChimeraPoseMixer.writeRotation(queue, angles);
            }
            h.record(tick, pose);
        }
    }

    private static final class History {
        private final Quaternionf previous = new Quaternionf();
        private final Quaternionf current = new Quaternionf();
        private final Vector3f axis = new Vector3f();
        private double previousTime = Double.NaN;
        private double time = Double.NaN;
        private float speed;

        void reset() {
            previousTime = time = Double.NaN;
            speed = 0;
        }

        void record(double tick, Quaternionf pose) {
            // Multiple passes at one render time represent one sample.
            if (tick != time) {
                previous.set(current);
                previousTime = time;
                time = tick;
            }
            current.set(pose);
        }

        void captureVelocity(Quaternionf delta) {
            speed = 0;
            double dt = time - previousTime;
            if (!(dt > 0.0001 && dt <= MAX_SAMPLE_GAP)) return;
            previous.difference(current, delta);
            axis.set(delta.x, delta.y, delta.z);
            float length = axis.length();
            if (length < 1.0e-6F) return;
            // q and -q encode the same rotation. Always measure the smaller displacement.
            axis.mul((delta.w < 0 ? -1 : 1) / length);
            speed = Math.min(MAX_RADIANS_PER_TICK, (float) (2 * Math.atan2(length, Math.abs(delta.w)) / dt));
        }
    }
}
