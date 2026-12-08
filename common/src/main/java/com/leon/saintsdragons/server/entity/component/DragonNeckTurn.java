package com.leon.saintsdragons.server.entity.component;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DragonNeckTurn {
    private DragonNeckTurn() {
    }

    public record Joints(String[] bones, float[] shares) {
        public Joints {
            if (bones.length == 0 || bones.length != shares.length) {
                throw new IllegalArgumentException("Neck turn joints need one share per bone");
            }
        }

        public static Joints neckOf(String[] bones, float[] weights) {
            List<Integer> neck = new ArrayList<>();
            for (int i = 0; i < bones.length; i++) {
                if (!isHead(bones[i]) && weights[i] > 0.0F) neck.add(i);
            }
            if (neck.isEmpty()) {
                for (int i = 0; i < bones.length; i++) neck.add(i);
            }
            float total = 0.0F;
            for (int index : neck) total += Math.max(0.0F, weights[index]);
            String[] picked = new String[neck.size()];
            float[] shares = new float[neck.size()];
            for (int i = 0; i < picked.length; i++) {
                int index = neck.get(i);
                picked[i] = bones[index];
                shares[i] = total > 0.0F ? Math.max(0.0F, weights[index]) / total : 1.0F / picked.length;
            }
            return new Joints(picked, shares);
        }

        private static boolean isHead(String bone) {
            return bone.equals("headController") || bone.equals("head");
        }

        private float share(String bone) {
            for (int i = 0; i < bones.length; i++) if (bones[i].equals(bone)) return shares[i];
            return 0.0F;
        }
    }

    public static void look(DragonBreathPose.Editor editor, Joints joints, float lookYawDegrees,
                            float lookPitchDegrees, float weight) {
        float scale = -weight * Mth.DEG_TO_RAD;
        apply(editor, joints, lookYawDegrees * scale, lookPitchDegrees * scale);
    }

    public static void apply(DragonBreathPose.Editor editor, Joints joints, float yawRad, float pitchRad) {
        if (yawRad == 0.0F && pitchRad == 0.0F) return;
        List<String> chain = new ArrayList<>();
        for (String name = joints.bones()[joints.bones().length - 1]; name != null && !name.isEmpty(); name = editor.parent(name)) {
            chain.add(name);
        }
        Collections.reverse(chain);
        Quaternionf parent = new Quaternionf();
        float turned = 0.0F;
        for (String name : chain) {
            Quaternionf world = new Quaternionf(parent).mul(DragonBreathPose.rotation(editor, name));
            float share = joints.share(name);
            if (share != 0.0F) {
                turned += yawRad * share;
                Vector3f side = new Quaternionf().rotationY(turned).transform(new Vector3f(1.0F, 0.0F, 0.0F));
                Quaternionf step = new Quaternionf().rotationAxis(pitchRad * share, side)
                        .mul(new Quaternionf().rotationY(yawRad * share));
                world = step.mul(world);
                DragonBreathPose.writeRotation(editor, name, new Quaternionf(parent).invert().mul(world).normalize());
            }
            parent = world;
        }
    }
}
