package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.util.Mth;

public final class SylvestriaPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "headController"};
    private static final float[] NECK_WEIGHTS = {0.65F, 0.65F};
    private static final String[] BABY_NECK = {"headController"};
    private static final float[] BABY_NECK_WEIGHTS = {1.0F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_WEIGHTS);
    private static final DragonNeckTurn.Joints BABY_SEATED_NECK = DragonNeckTurn.Joints.neckOf(BABY_NECK, BABY_NECK_WEIGHTS);
    private static final String[] TAIL = {"tail1", "tail2", "tail3"};
    private static final float[] TAIL_WEIGHTS = {0.35F, 0.65F, 0.95F};
    private static final float LOOK_YAW_LIMIT_DEGREES = 60.0F;
    private static final float LOOK_PITCH_LIMIT_DEGREES = 40.0F;
    private static final float NECK_TURN_LIMIT_DEGREES = 25.0F;

    private SylvestriaPoseOffsets() {}

    public static void apply(Sylvestria dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (dragon.isDeadOrDying() || dragon.isDying()) return;
        boolean baby = dragon.isBaby();
        boolean aerial = dragon.isAerial();
        String[] neck = baby ? BABY_NECK : NECK;
        float[] neckWeights = baby ? BABY_NECK_WEIGHTS : NECK_WEIGHTS;
        float neckLook = dragon.getNeckLookWeight(partialTick);
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble() && neckLook > 0.0F) {
            float yaw = Mth.clamp(netHeadYaw, -LOOK_YAW_LIMIT_DEGREES, LOOK_YAW_LIMIT_DEGREES) * Mth.DEG_TO_RAD;
            float pitch = Mth.clamp(headPitch, -LOOK_PITCH_LIMIT_DEGREES, LOOK_PITCH_LIMIT_DEGREES) * Mth.DEG_TO_RAD
                    * (aerial ? 0.5F : 1.0F);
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
        if (!dragon.isStayOrSitMuted()) {
            float turn = 0.0F;
            if (!aerial) {
                turn = -Mth.clamp((float) dragon.getYawVelocity().get(partialTick), -NECK_TURN_LIMIT_DEGREES,
                        NECK_TURN_LIMIT_DEGREES) * Mth.DEG_TO_RAD;
            } else if (dragon.isVehicle()) {
                turn = Mth.clamp(-dragon.getBankAngleDegrees(partialTick) / 45.0F, -1.0F, 1.0F)
                        * NECK_TURN_LIMIT_DEGREES * Mth.DEG_TO_RAD;
            }
            for (int i = 0; i < neck.length; i++) {
                editor.rotate(neck[i], 1, turn * neckWeights[i], false);
            }
        }
        if (!baby) {
            float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
            for (int i = 0; i < TAIL.length; i++) {
                editor.rotate(TAIL[i], 1, tail * TAIL_WEIGHTS[i], false);
            }
        }
        if (baby || !aerial) return;
        editor.rotate("root", 0, Mth.clamp(dragon.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI), false);
        editor.rotate("body", 2, -dragon.getBankAngleDegrees(partialTick) * Mth.DEG_TO_RAD
                + dragon.getSmoothedRoll(partialTick), false);
    }
}
