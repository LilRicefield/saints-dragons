package com.leon.saintsdragons.util.animation.chimera;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

import java.util.Map;

final class ChimeraRestController {
    private final float[] from = new float[9];
    private final float[] to = new float[9];
    private Animation lastClip;
    private boolean resting;
    private boolean returning;

    boolean handles(@Nullable Animation clip) {
        if (lastClip == clip) return resting || returning;
        lastClip = clip;
        String name = clip == null ? "" : clip.name();
        String pose = name.substring(name.lastIndexOf('.') + 1);
        // Volitans wakes straight into swimming. Only own that first return, leaving ordinary swimming and unrelated triggered actions alone.
        returning = resting && switch (pose) {
            case "idle", "walk", "run", "swim_idle", "swim" -> true;
            default -> false;
        };
        resting = switch (pose) {
            case "down", "sit", "fall_asleep", "sleep", "wake_up", "up",
                    "fall_asleep_underwater", "sleep_underwater", "wake_up_underwater",
                    "enter_basking", "exit_basking" -> true;
            default -> false;
        };
        return resting || returning;
    }

    void blend(Animation clip, Map<String, BoneAnimationQueue> queues, ChimeraPoseMixer mixer) {
        for (var track : clip.boneAnimations()) {
            var queue = queues.get(track.boneName());
            if (queue == null) continue;
            blendBone(queue, mixer);
        }
    }

    // The queued starts are snapshots of the actual pose, including partially blended interruptions. The ends are the evaluated first keys of the incoming clip.
    void blendBone(BoneAnimationQueue queue, ChimeraPoseMixer mixer) {
        AnimationPoint rotation = queue.rotationXQueue().peek();
        AnimationPoint position = queue.positionXQueue().peek();
        AnimationPoint scale = queue.scaleXQueue().peek();
        AnimationPoint clock = rotation != null ? rotation : position != null ? position : scale;
        if (clock == null || clock.transitionLength() <= 0) return;

        int channels = 0;
        if (rotation != null) {
            read(0, rotation, queue.rotationYQueue().element(), queue.rotationZQueue().element());
            channels |= ChimeraPoseMixer.ROTATION;
        } else {
            // Keep the mixer on its linear path for translation-only tracks.
            from[0] = from[1] = from[2] = to[0] = to[1] = to[2] = 0;
        }
        if (position != null) {
            read(3, position, queue.positionYQueue().element(), queue.positionZQueue().element());
            channels |= ChimeraPoseMixer.POSITION;
        }
        if (scale != null) {
            read(6, scale, queue.scaleYQueue().element(), queue.scaleZQueue().element());
            channels |= ChimeraPoseMixer.SCALE;
        }
        float t = Mth.clamp((float) (clock.currentTick() / clock.transitionLength()), 0, 1);
        float weight = t * t * (3 - 2 * t);
        mixer.mix(from, to, weight, from, queue.bone().getInitialSnapshot());
        ChimeraPoseMixer.writePose(queue, from, channels);
    }

    private void read(int index, AnimationPoint x, AnimationPoint y, AnimationPoint z) {
        read(index, x);
        read(index + 1, y);
        read(index + 2, z);
    }

    private void read(int index, AnimationPoint point) {
        from[index] = (float) point.animationStartValue();
        to[index] = (float) point.animationEndValue();
    }
}
