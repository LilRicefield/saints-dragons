package com.leon.saintsdragons.util.animation.chimera;

import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class ChimeraPoseMixer {
    public static final int ROTATION = 1;
    public static final int POSITION = 2;
    public static final int SCALE = 4;

    private final Quaternionf rotation = new Quaternionf();
    private final Quaternionf otherRotation = new Quaternionf();
    private final Matrix3f basis = new Matrix3f();

    public static int channels(BoneAnimation track) {
        return (track.rotationKeyFrames().xKeyframes().isEmpty() ? 0 : ROTATION)
                | (track.positionKeyFrames().xKeyframes().isEmpty() ? 0 : POSITION)
                | (track.scaleKeyFrames().xKeyframes().isEmpty() ? 0 : SCALE);
    }

    public static float[] capture(BoneSnapshot pose, BoneSnapshot initial) {
        return new float[] {
                pose.getRotX() - initial.getRotX(), pose.getRotY() - initial.getRotY(), pose.getRotZ() - initial.getRotZ(),
                pose.getOffsetX(), pose.getOffsetY(), pose.getOffsetZ(), pose.getScaleX(), pose.getScaleY(), pose.getScaleZ()};
    }

    public void mix(float[] from, float[] to, float weight, float[] result, BoneSnapshot initial) {
        if (weight <= 0.0F || weight >= 1.0F) {
            System.arraycopy(weight <= 0.0F ? from : to, 0, result, 0, result.length);
            return;
        }
        // With only yaw changing, this is the same shortest arc. Keep the authored angles
        // through +/-90 degrees so a folded wing never hands a flipped X/Z pair to GeckoLib.
        if (from[0] == to[0] && from[2] == to[2] && Math.abs(to[1] - from[1]) <= Mth.PI) {
            for (int i = 0; i < result.length; i++) result[i] = Mth.lerp(weight, from[i], to[i]);
            return;
        }
        // Z/Y/X matches GeckoLib's bone transform order. Slerp avoids Euler wrap and twisting artifacts.
        rotation.rotationZYX(from[2] + initial.getRotZ(), from[1] + initial.getRotY(), from[0] + initial.getRotX());
        otherRotation.rotationZYX(to[2] + initial.getRotZ(), to[1] + initial.getRotY(), to[0] + initial.getRotX());
        readRotation(rotation.slerp(otherRotation, weight), result, initial);
        for (int i = 3; i < result.length; i++) result[i] = Mth.lerp(weight, from[i], to[i]);
    }

    void readRotation(Quaternionf orientation, float[] result, BoneSnapshot initial) {
        basis.rotation(orientation);
        // JOML 1.10.5's Quaternionf.getEulerAnglesZYX uses the wrong sign for y^2 in the X denominator.
        double cosY = Math.sqrt(basis.m00 * basis.m00 + basis.m01 * basis.m01);
        result[1] = (float) Math.atan2(-basis.m02, cosY) - initial.getRotY();
        if (cosY > 1.0e-5) {
            result[0] = (float) Math.atan2(basis.m12, basis.m22) - initial.getRotX();
            result[2] = (float) Math.atan2(basis.m01, basis.m00) - initial.getRotZ();
        } else {
            // At either +90 or -90 degrees X and Z are coupled. Put their combined rotation on Z
            result[0] = -initial.getRotX();
            result[2] = (float) Math.atan2(-basis.m10, basis.m11) - initial.getRotZ();
        }
    }

    static void writeRotation(BoneAnimationQueue queue, float[] pose) {
        queue.rotationXQueue().clear();
        queue.rotationYQueue().clear();
        queue.rotationZQueue().clear();
        queue.addRotationXPoint(null, 1, 1, pose[0], pose[0]);
        queue.addRotationYPoint(null, 1, 1, pose[1], pose[1]);
        queue.addRotationZPoint(null, 1, 1, pose[2], pose[2]);
    }

    public static void writePose(BoneAnimationQueue queue, float[] pose, int channels) {
        if ((channels & ROTATION) != 0) {
            writeRotation(queue, pose);
        } else {
            queue.rotationXQueue().clear();
            queue.rotationYQueue().clear();
            queue.rotationZQueue().clear();
        }
        queue.positionXQueue().clear();
        queue.positionYQueue().clear();
        queue.positionZQueue().clear();
        queue.scaleXQueue().clear();
        queue.scaleYQueue().clear();
        queue.scaleZQueue().clear();
        if ((channels & POSITION) != 0) {
            queue.addPosXPoint(null, 1, 1, pose[3], pose[3]);
            queue.addPosYPoint(null, 1, 1, pose[4], pose[4]);
            queue.addPosZPoint(null, 1, 1, pose[5], pose[5]);
        }
        if ((channels & SCALE) != 0) {
            queue.addScaleXPoint(null, 1, 1, pose[6], pose[6]);
            queue.addScaleYPoint(null, 1, 1, pose[7], pose[7]);
            queue.addScaleZPoint(null, 1, 1, pose[8], pose[8]);
        }
    }
}
