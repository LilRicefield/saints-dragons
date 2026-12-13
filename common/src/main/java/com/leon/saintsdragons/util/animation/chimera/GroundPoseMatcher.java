package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.util.animation.DragonAnimationSampler;
import org.joml.Quaternionf;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GroundPoseMatcher {
    private static final int SAMPLES = 64;
    private final List<String> bones;
    private final Map<String, Samples> clips = new HashMap<>();

    public GroundPoseMatcher(List<String> bones) {
        this.bones = List.copyOf(bones);
    }

    double match(Animation walk, Animation run, boolean toRun, double phase, int blendTicks) {
        Quaternionf[][] from = samples(toRun ? walk : run);
        Quaternionf[][] to = samples(toRun ? run : walk);
        int current = (int) Math.round((phase - Math.floor(phase)) * SAMPLES) % SAMPLES;
        // Compare the start and three quarters of the fade at each clip's natural tempo.
        // Similar poses can be travelling in opposite directions at the instant of the switch.
        double fromStep = 0.25 * blendTicks * SAMPLES / (toRun ? walk : run).length();
        double toStep = 0.25 * blendTicks * SAMPLES / (toRun ? run : walk).length();
        int best = current;
        float bestCost = Float.POSITIVE_INFINITY;
        for (int i = 0; i < SAMPLES; i++) {
            int candidate = (current + i) % SAMPLES;
            float cost = 0;
            for (int step = 0; step < 4 && cost < bestCost; step++) {
                int a = (current + (int) Math.round(step * fromStep)) % SAMPLES;
                int b = (candidate + (int) Math.round(step * toStep)) % SAMPLES;
                cost += distance(from[a], to[b]);
            }
            if (cost < bestCost) {
                bestCost = cost;
                best = candidate;
            }
        }
        return best == current ? phase : (double) best / SAMPLES;
    }

    private static float distance(Quaternionf[] a, Quaternionf[] b) {
        float sum = 0;
        for (int i = 0; i < a.length; i++) {
            if (a[i] == null || b[i] == null) continue;
            // The sine of the half-angle ignores Euler wraps and quaternion sign
            float dot = a[i].dot(b[i]);
            sum += (float) Math.sqrt(Math.max(0, 1 - dot * dot));
        }
        return sum;
    }

    private record Samples(Animation clip, Quaternionf[][] poses) {}

    private Quaternionf[][] samples(Animation clip) {
        // Share the run samples across walk/run and prowl/run. Replace a clip on resource reload.
        Samples cached = clips.get(clip.name());
        if (cached != null && cached.clip == clip) return cached.poses;
        Quaternionf[][] poses = new Quaternionf[SAMPLES][bones.size()];
        float[] pose = new float[9];
        for (int bone = 0; bone < bones.size(); bone++) {
            BoneAnimation track = rotation(clip, bones.get(bone));
            if (track == null) continue;
            for (int i = 0; i < SAMPLES; i++) {
                double tick = i * clip.length() / SAMPLES;
                DragonAnimationSampler.sample(track, tick, tick, pose);
                poses[i][bone] = new Quaternionf().rotationZYX(pose[2], pose[1], pose[0]);
            }
        }
        clips.put(clip.name(), new Samples(clip, poses));
        return poses;
    }

    private static BoneAnimation rotation(Animation clip, String name) {
        for (BoneAnimation track : clip.boneAnimations()) {
            if (name.equals(track.boneName()) && !track.rotationKeyFrames().xKeyframes().isEmpty()) return track;
        }
        return null;
    }
}
