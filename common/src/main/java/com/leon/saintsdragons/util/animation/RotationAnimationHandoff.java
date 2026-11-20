package com.leon.saintsdragons.util.animation;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

final class RotationAnimationHandoff {
    private static final int STOP_GRACE_TICKS = 20;
    private final Map<RawAnimation, Integer> transitions = new HashMap<>();
    private final Map<String, BoneSnapshot> poses = new HashMap<>();
    private final Quaternionf rotation = new Quaternionf();
    private final Quaternionf targetRotation = new Quaternionf();
    private final Vector3f angles = new Vector3f();
    private final float[] targetPose = new float[3];
    private RawAnimation source;
    private Animation sourceAnimation;
    private RawAnimation target;
    private int ticks;
    private double startTime = Double.NaN;
    private int stoppedAt = Integer.MIN_VALUE;

    void register(RawAnimation animation, int ticks) {
        transitions.put(animation, Math.max(1, ticks));
    }

    int update(RawAnimation animation, Animation clip, boolean playing, int entityTick) {
        if (!playing) {
            if (sourceAnimation != null) {
                if (stoppedAt == Integer.MIN_VALUE) stoppedAt = entityTick;
                if (entityTick - stoppedAt <= STOP_GRACE_TICKS) return -1;
            }
            reset();
            return -1;
        }
        stoppedAt = Integer.MIN_VALUE;
        Integer duration = transitions.get(animation);
        if (duration != null) {
            if (!Objects.equals(source, animation)) reset();
            source = animation;
            if (clip != null) sourceAnimation = clip;
            ticks = duration;
            return -1;
        }
        if (sourceAnimation == null || animation == null) return -1;
        if (target == null) {
            target = animation;
        } else if (!target.equals(animation)) {
            target = animation;
            startTime = Double.NaN;
            poses.clear();
        }
        return ticks;
    }

    void apply(Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
               Map<String, BoneAnimationQueue> queues, boolean transitioning,
               EasingType easingType, double seekTime) {
        if (target == null) return;
        if (Double.isNaN(startTime)) {
            startTime = seekTime;
            for (BoneAnimation track : sourceAnimation.boneAnimations()) {
                CoreGeoBone bone = bones.get(track.boneName());
                if (bone == null || track.rotationKeyFrames().xKeyframes().isEmpty()) continue;
                BoneSnapshot pose = snapshots.getOrDefault(track.boneName(), bone.getInitialSnapshot());
                readTarget(queues.get(track.boneName()), bone.getInitialSnapshot(), transitioning, easingType);
                if (Math.abs(pose.getRotX() - targetPose[0]) > Mth.PI
                        || Math.abs(pose.getRotY() - targetPose[1]) > Mth.PI
                        || Math.abs(pose.getRotZ() - targetPose[2]) > Mth.PI) {
                    poses.put(track.boneName(), BoneSnapshot.copy(pose));
                }
            }
        }
        float weight = Mth.clamp((float) ((seekTime - startTime) / ticks), 0.0F, 1.0F);
        for (var entry : poses.entrySet()) {
            CoreGeoBone bone = bones.get(entry.getKey());
            if (bone == null) continue;
            BoneSnapshot initial = bone.getInitialSnapshot();
            BoneSnapshot from = entry.getValue();
            BoneAnimationQueue queue = queues.computeIfAbsent(entry.getKey(), ignored -> new BoneAnimationQueue(bone));
            readTarget(queue, initial, transitioning, easingType);
            rotation.rotationZYX(from.getRotZ(), from.getRotY(), from.getRotX());
            targetRotation.rotationZYX(targetPose[2], targetPose[1], targetPose[0]);
            rotation.slerp(targetRotation, weight).getEulerAnglesZYX(angles);
            queue.rotationXQueue().clear();
            queue.rotationYQueue().clear();
            queue.rotationZQueue().clear();
            queue.addRotationXPoint(null, 1, 1, angles.x - initial.getRotX(), angles.x - initial.getRotX());
            queue.addRotationYPoint(null, 1, 1, angles.y - initial.getRotY(), angles.y - initial.getRotY());
            queue.addRotationZPoint(null, 1, 1, angles.z - initial.getRotZ(), angles.z - initial.getRotZ());
        }
        if (weight >= 1.0F && !transitioning) reset();
    }

    void normalizeStoppedRotations(Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                                   Map<String, BoneAnimationQueue> queues) {
        if (sourceAnimation == null || stoppedAt == Integer.MIN_VALUE) return;
        for (BoneAnimation track : sourceAnimation.boneAnimations()) {
            CoreGeoBone bone = bones.get(track.boneName());
            BoneSnapshot pose = snapshots.get(track.boneName());
            if (bone == null || pose == null || (track.rotationKeyFrames().xKeyframes().isEmpty()
                    && track.rotationKeyFrames().yKeyframes().isEmpty()
                    && track.rotationKeyFrames().zKeyframes().isEmpty())) continue;
            BoneAnimationQueue queue = queues.get(track.boneName());
            if (queue != null) {
                queue.rotationXQueue().clear();
                queue.rotationYQueue().clear();
                queue.rotationZQueue().clear();
            }
            if (bone.hasRotationChanged()) continue;
            BoneSnapshot initial = bone.getInitialSnapshot();
            if (Math.abs(pose.getRotX() - initial.getRotX()) <= Mth.PI
                    && Math.abs(pose.getRotY() - initial.getRotY()) <= Mth.PI
                    && Math.abs(pose.getRotZ() - initial.getRotZ()) <= Mth.PI) continue;
            float x = normalizeRotation(pose.getRotX(), initial.getRotX());
            float y = normalizeRotation(pose.getRotY(), initial.getRotY());
            float z = normalizeRotation(pose.getRotZ(), initial.getRotZ());
            pose.updateRotation(x, y, z);
            bone.updateRotation(x, y, z);
        }
    }

    private static float normalizeRotation(float angle, float initial) {
        return initial + (float) Math.IEEEremainder(angle - initial, Math.PI * 2.0D);
    }

    private void readTarget(BoneAnimationQueue queue, BoneSnapshot initial,
                            boolean transitioning, EasingType easingType) {
        targetPose[0] = initial.getRotX() + targetValue(queue == null ? null : queue.rotationXQueue().peek(), transitioning, easingType);
        targetPose[1] = initial.getRotY() + targetValue(queue == null ? null : queue.rotationYQueue().peek(), transitioning, easingType);
        targetPose[2] = initial.getRotZ() + targetValue(queue == null ? null : queue.rotationZQueue().peek(), transitioning, easingType);
    }

    private static float targetValue(AnimationPoint point, boolean transitioning, EasingType easingType) {
        if (point == null) return 0.0F;
        return (float) (transitioning ? point.animationEndValue() : EasingType.lerpWithOverride(point, easingType));
    }

    void reset() {
        source = target = null;
        sourceAnimation = null;
        startTime = Double.NaN;
        stoppedAt = Integer.MIN_VALUE;
        poses.clear();
    }
}
