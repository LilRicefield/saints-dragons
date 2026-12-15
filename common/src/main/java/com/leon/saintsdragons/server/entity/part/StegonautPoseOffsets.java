package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import net.minecraft.util.Mth;

public final class StegonautPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "headController"};
    private static final float[] FOLLOW_WEIGHTS = {0.35F, 0.40F, 0.45F};
    private static final float[] TURN_WEIGHTS = {0.30F, 0.50F, 0.35F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, FOLLOW_WEIGHTS);
    private static final String[] TAIL = {"tail1", "tail2", "tail3"};
    private static final float[] TAIL_WEIGHTS = {0.5F, 1.0F, 1.5F};

    private StegonautPoseOffsets() {}

    public static void apply(Stegonaut dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()) return;
        float deviation = (float) dragon.getBodyRotDeviation().get(partialTick);
        float neckLook = dragon.getNeckLookWeight(partialTick);
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble() && neckLook > 0.0F) {
            float pitch = headPitch * Mth.DEG_TO_RAD;
            float yaw = (netHeadYaw + deviation * 2.0F) * Mth.DEG_TO_RAD;
            float seated = dragon.getSeatedLookBlend(partialTick);
            float standing = neckLook * (1.0F - seated);
            if (standing > 0.0F) {
                for (int i = 0; i < NECK.length; i++) {
                    editor.rotate(NECK[i], 0, pitch * FOLLOW_WEIGHTS[i] * standing, false);
                    editor.rotate(NECK[i], 1, yaw * FOLLOW_WEIGHTS[i] * standing, false);
                }
            }
            if (seated > 0.0F) {
                DragonNeckTurn.look(editor, SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                        dragon.getSeatedLookPitch(partialTick), neckLook * seated);
            }
        }
        editor.rotate("root", 1, -deviation * Mth.DEG_TO_RAD, true);
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < TAIL.length; i++) {
            editor.rotate(TAIL[i], 1, tail * TAIL_WEIGHTS[i], false);
        }
        float turn = -Mth.clamp((float) dragon.getYawVelocity().get(partialTick), -25.0F, 25.0F) * Mth.DEG_TO_RAD;
        for (int i = 0; i < NECK.length; i++) {
            editor.rotate(NECK[i], 1, turn * TURN_WEIGHTS[i], false);
        }
    }
}
