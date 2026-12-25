package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.component.DragonSwimLook;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.util.Mth;

public final class VolitansPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "headController"};
    private static final float[] NECK_WEIGHTS = {0.25F, 0.50F, 1.0F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_WEIGHTS);
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4"};
    private static final float[] TAIL_WEIGHTS = {0.5F, 0.75F, 1.0F, 1.25F};
    private static final String[] DIVE_BONES = {
            "leftwing", "leftarm", "leftinnerphalanges", "leftmostinnerphalanges", "leftouterphalanges", "leftmostouterphalanges",
            "rightwing", "rightarm", "rightinnerphalanges", "rightmostinnerphalanges", "rightouterphalanges", "rightmostouterphalanges"};
    private static final float[][] DIVE_DEGREES = {
            {0.0F, -27.5F, 0.0F}, {10.4F, 76.1F, 3.9F}, {0.0F, -67.5F, -10.0F}, {0.0F, -12.5F, 0.0F}, {0.0F, -7.5F, 0.0F}, {0.0F, -8.5F, 0.0F},
            {0.0F, 27.5F, 0.0F}, {10.4F, -76.1F, -3.9F}, {0.0F, 67.5F, 10.0F}, {0.0F, 12.5F, 0.0F}, {0.0F, 7.5F, 0.0F}, {0.0F, 8.5F, 0.0F}};

    private VolitansPoseOffsets() {}

    public static void apply(Volitans dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()) return;
        float deviation = (float) dragon.getBodyRotDeviation().get(partialTick);
        float lookWeight = 1.0F - dragon.getBreathPose().weight(partialTick);
        float neckLook = dragon.getNeckLookWeight(partialTick);
        boolean water = dragon.isInWaterOrBubble();
        if (!dragon.isVehicle() && neckLook > 0.0F) {
            DragonSwimLook swimLook = dragon.getSwimLook();
            float swimming = swimLook.weight(partialTick);
            float dry = neckLook * (1.0F - swimming);
            float pitch = headPitch * Mth.DEG_TO_RAD * (dragon.isFlying() ? 0.5F : 1.0F) * lookWeight;
            float yaw = (netHeadYaw + deviation * 2.0F) * Mth.DEG_TO_RAD * lookWeight;
            float seated = dragon.getSeatedLookBlend(partialTick);
            float standing = dry * (1.0F - seated);
            if (standing > 0.0F) {
                for (int i = 0; i < NECK.length; i++) {
                    editor.rotate(NECK[i], 0, pitch * NECK_WEIGHTS[i] * standing, false);
                    editor.rotate(NECK[i], 1, yaw * NECK_WEIGHTS[i] * standing, false);
                }
            }
            if (seated > 0.0F) {
                DragonNeckTurn.look(editor, SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                        dragon.getSeatedLookPitch(partialTick), dry * seated);
            }
            if (swimming > 0.0F) {
                DragonNeckTurn.look(editor, SEATED_NECK, swimLook.yaw(partialTick) - deviation,
                        swimLook.pitch(partialTick), neckLook * swimming * lookWeight);
            }
        }
        editor.rotate("root", 1, -deviation * Mth.DEG_TO_RAD, true);
        float bank = dragon.getBankAngleDegrees(partialTick);
        editor.rotate("body", 2, Mth.clamp(-bank * Mth.DEG_TO_RAD, -Mth.HALF_PI, Mth.HALF_PI)
                + dragon.getSmoothedRoll(partialTick), true);
        float pitch = Mth.clamp(dragon.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI);
        editor.rotate("root", 0, -pitch, true);
        float dive = water ? 0.0F : Mth.clamp(dragon.getFlightAnimationDivePose(partialTick), 0.0F, 1.0F);
        if (dive > 0.001F) {
            for (int i = 0; i < DIVE_BONES.length; i++) {
                editor.rotate(DIVE_BONES[i], 0, -DIVE_DEGREES[i][0] * Mth.DEG_TO_RAD * dive, false);
                editor.rotate(DIVE_BONES[i], 1, -DIVE_DEGREES[i][1] * Mth.DEG_TO_RAD * dive, false);
                editor.rotate(DIVE_BONES[i], 2, DIVE_DEGREES[i][2] * Mth.DEG_TO_RAD * dive, false);
            }
        }
        float lean = dragon.isVehicle() && dragon.isFlying() ? -(bank / 45.0F) * 30.0F * Mth.DEG_TO_RAD : 0.0F;
        float velocity = (float) dragon.getYawVelocity().get(partialTick);
        float turn = !dragon.isFlying() ? -Mth.clamp(velocity, -25.0F, 25.0F) * Mth.DEG_TO_RAD : 0.0F;
        for (int i = 0; i < NECK.length; i++) {
            editor.rotate(NECK[i], 1, (lean + turn) * NECK_WEIGHTS[i] * lookWeight, false);
        }
        if (water && dragon.isFlying()) {
            editor.rotate("heightController", 0, -pitch * 0.75F, false);
            editor.rotate("heightController", 2, Mth.clamp(velocity, -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.35F, false);
        }
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < TAIL.length; i++) {
            editor.rotate(TAIL[i], 1, tail * TAIL_WEIGHTS[i], false);
        }
        dragon.getBreathPose().apply(dragon, partialTick, editor);
    }
}
