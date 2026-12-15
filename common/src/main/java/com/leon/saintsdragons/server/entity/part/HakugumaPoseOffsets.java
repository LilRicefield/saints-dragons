package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.util.Mth;

public final class HakugumaPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "headController"};
    private static final float[] NECK_WEIGHTS = {0.20F, 0.30F, 0.50F};
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4", "tail5"};
    private static final float[] TAIL_WEIGHTS = {0.25F, 0.35F, 0.50F, 0.65F, 0.80F};
    private static final String[] BABY_NECK = {"neck1Controller", "headController"};
    private static final float[] BABY_NECK_WEIGHTS = {0.35F, 0.65F};
    private static final String[] BABY_TAIL = {"tail1", "tail2", "tail4"};
    private static final float[] BABY_TAIL_WEIGHTS = {0.25F, 0.50F, 0.80F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_WEIGHTS);
    private static final DragonNeckTurn.Joints BABY_SEATED_NECK = DragonNeckTurn.Joints.neckOf(BABY_NECK, BABY_NECK_WEIGHTS);

    private HakugumaPoseOffsets() {}

    public static void apply(Hakuguma dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()) return;
        boolean baby = dragon.isBaby();
        String[] neck = baby ? BABY_NECK : NECK;
        float[] neckWeights = baby ? BABY_NECK_WEIGHTS : NECK_WEIGHTS;
        String[] tail = baby ? BABY_TAIL : TAIL;
        float[] tailWeights = baby ? BABY_TAIL_WEIGHTS : TAIL_WEIGHTS;
        float neckLook = dragon.getNeckLookWeight(partialTick);
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble() && neckLook > 0.0F) {
            float pitch = headPitch * Mth.DEG_TO_RAD;
            float yaw = netHeadYaw * Mth.DEG_TO_RAD;
            float seated = dragon.getSeatedLookBlend(partialTick);
            float standing = neckLook * (1.0F - seated);
            if (standing > 0.0F) {
                for (int i = 0; i < neck.length; i++) {
                    editor.rotate(neck[i], 0, pitch * neckWeights[i] * standing, false);
                    editor.rotate(neck[i], 1, yaw * neckWeights[i] * standing, false);
                }
            }
            if (seated > 0.0F) {
                DragonNeckTurn.look(editor, baby ? BABY_SEATED_NECK : SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                        dragon.getSeatedLookPitch(partialTick), neckLook * seated);
            }
        }
        float turn = -Mth.clamp((float) dragon.getYawVelocity().get(partialTick), -25.0F, 25.0F) * Mth.DEG_TO_RAD;
        for (int i = 0; i < neck.length; i++) {
            editor.rotate(neck[i], 1, turn * neckWeights[i], false);
        }
        float drag = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            editor.rotate(tail[i], 1, drag * tailWeights[i], false);
        }
    }
}
