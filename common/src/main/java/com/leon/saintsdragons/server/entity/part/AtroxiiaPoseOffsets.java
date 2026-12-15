package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import net.minecraft.util.Mth;

public final class AtroxiiaPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "headController"};
    private static final float[] NECK_WEIGHTS = {0.15F, 0.30F, 0.45F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_WEIGHTS);
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4", "tail5", "tail6"};
    private static final float[] TAIL_WEIGHTS = {0.30F, 0.35F, 0.40F, 0.75F, 0.80F, 1.0F};

    private AtroxiiaPoseOffsets() {}

    public static void apply(Atroxiia dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()) return;
        float deviation = (float) dragon.getBodyRotDeviation().get(partialTick);
        float neckLook = dragon.getNeckLookWeight(partialTick);
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble() && neckLook > 0.0F) {
            float pitch = headPitch * Mth.DEG_TO_RAD * (dragon.isFlying() ? 0.5F : 1.0F);
            float yaw = (netHeadYaw + deviation * 2.0F) * Mth.DEG_TO_RAD;
            float seated = dragon.getSeatedLookBlend(partialTick);
            float standing = neckLook * (1.0F - seated);
            if (standing > 0.0F) {
                for (int i = 0; i < NECK.length; i++) {
                    editor.rotate(NECK[i], 0, pitch * NECK_WEIGHTS[i] * standing, false);
                    editor.rotate(NECK[i], 1, yaw * NECK_WEIGHTS[i] * standing, false);
                }
            }
            if (seated > 0.0F) {
                DragonNeckTurn.look(editor, SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                        dragon.getSeatedLookPitch(partialTick), neckLook * seated);
            }
        }
        editor.rotate("root", 1, -deviation * Mth.DEG_TO_RAD, true);
        if (!dragon.isFlying()) {
            float turn = -Mth.clamp((float) dragon.getYawVelocity().get(partialTick), -25.0F, 25.0F) * Mth.DEG_TO_RAD;
            for (int i = 0; i < NECK.length; i++) {
                editor.rotate(NECK[i], 1, turn * NECK_WEIGHTS[i], false);
            }
        }
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < TAIL.length; i++) {
            editor.rotate(TAIL[i], 1, tail * TAIL_WEIGHTS[i], false);
        }
        if (dragon.isInWaterOrBubble()) {
            editor.rotate("heightController", 0, dragon.getSwimPitchRadians(partialTick), false);
        }
    }
}
