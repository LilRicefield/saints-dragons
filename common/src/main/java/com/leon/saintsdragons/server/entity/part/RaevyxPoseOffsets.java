package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import net.minecraft.util.Mth;

public final class RaevyxPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "neck3Controller", "headController"};
    private static final float[] NECK_FOLLOW = {0.20F, 0.25F, 0.30F, 0.35F};
    private static final float[] NECK_TURN = {0.35F, 0.45F, 0.55F, 0.60F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_TURN);
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4", "tail5"};
    private static final String[] TAIL_DRAG = {"hip", "tail1", "tail2", "tail3", "tail4", "tail5"};
    private static final float[] TAIL_DRAG_WEIGHTS = {0.30F, 0.5F, 0.75F, 1.0F, 1.25F, 1.75F};
    private static final float HIP_COUNTER_BANK_DEGREES = 60.0F;

    private RaevyxPoseOffsets() {}

    public static void apply(Raevyx dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()) return;
        float deviation = (float) dragon.getBodyRotDeviation().get(partialTick);
        float lookWeight = 1.0F - dragon.getBreathPose().weight(partialTick);
        float neckLook = dragon.getNeckLookWeight(partialTick);
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble() && neckLook > 0.0F) {
            float pitch = headPitch * Mth.DEG_TO_RAD * (dragon.isFlying() ? 0.5F : 1.0F) * lookWeight;
            float yaw = (netHeadYaw + deviation * 2.0F) * Mth.DEG_TO_RAD * lookWeight;
            float seated = dragon.getSeatedLookBlend(partialTick);
            float standing = neckLook * (1.0F - seated);
            if (standing > 0.0F) {
                for (int i = 0; i < NECK.length; i++) {
                    editor.rotate(NECK[i], 0, pitch * NECK_TURN[i] * standing, false);
                    editor.rotate(NECK[i], 1, yaw * NECK_TURN[i] * standing, false);
                }
            }
            if (seated > 0.0F) {
                DragonNeckTurn.look(editor, SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                        dragon.getSeatedLookPitch(partialTick), neckLook * seated);
            }
        }
        editor.rotate("root", 1, -deviation * Mth.DEG_TO_RAD, true);
        float bank = dragon.getBankAngleDegrees(partialTick);
        editor.rotate("body", 2, Mth.clamp(-bank * Mth.DEG_TO_RAD, -Mth.HALF_PI, Mth.HALF_PI)
                + dragon.getSmoothedRoll(partialTick), true);
        editor.rotate("hip", 2, Mth.clamp(bank / 90.0F, -1.0F, 1.0F) * HIP_COUNTER_BANK_DEGREES * Mth.DEG_TO_RAD, false);
        for (int i = 0; i < TAIL.length; i++) {
            editor.rotate(TAIL[i], 2, dragon.getTailCounterBankRadians(i, partialTick), false);
        }
        editor.rotate("root", 0, Mth.clamp(dragon.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI), true);
        float lean = dragon.isVehicle() && dragon.isFlying() ? -(bank / 45.0F) * 35.0F * Mth.DEG_TO_RAD : 0.0F;
        float velocity = (float) dragon.getYawVelocity().get(partialTick);
        float turn = !dragon.isFlying() ? -Mth.clamp(velocity, -25.0F, 25.0F) * Mth.DEG_TO_RAD : 0.0F;
        for (int i = 0; i < NECK.length; i++) {
            editor.rotate(NECK[i], 1, (lean + turn) * NECK_FOLLOW[i] * lookWeight, false);
        }
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < TAIL_DRAG.length; i++) {
            editor.rotate(TAIL_DRAG[i], 1, tail * TAIL_DRAG_WEIGHTS[i], false);
        }
        dragon.getBreathPose().apply(dragon, partialTick, editor);
    }
}
