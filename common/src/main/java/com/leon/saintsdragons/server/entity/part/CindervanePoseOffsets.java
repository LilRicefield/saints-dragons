package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import net.minecraft.util.Mth;

public final class CindervanePoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "neck3Controller", "neck4Controller", "headController"};
    private static final float[] NECK_WEIGHTS = {0.15F, 0.30F, 0.45F, 0.60F, 0.75F};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK, NECK_WEIGHTS);
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4"};
    private static final String[] TAIL_DRAG = {"bone", "tail1", "tail2", "tail3", "tail4"};
    private static final float[] TAIL_DRAG_WEIGHTS = {0.25F, 0.50F, 0.75F, 0.80F, 0.95F};
    private static final float TAIL_BASE_COUNTER_BANK_DEGREES = 60.0F;

    private CindervanePoseOffsets() {}

    public static void apply(Cindervane dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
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
        float bank = dragon.getBankAngleDegrees(partialTick);
        editor.rotate("body", 2, Mth.clamp(-bank * Mth.DEG_TO_RAD, -Mth.HALF_PI, Mth.HALF_PI)
                + dragon.getSmoothedRoll(partialTick), true);
        editor.rotate("bone", 2, Mth.clamp(bank / 90.0F, -1.0F, 1.0F) * TAIL_BASE_COUNTER_BANK_DEGREES * Mth.DEG_TO_RAD, false);
        for (int i = 0; i < TAIL.length; i++) {
            editor.rotate(TAIL[i], 2, dragon.getTailCounterBankRadians(i, partialTick), false);
        }
        editor.rotate("root", 0, Mth.clamp(dragon.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI), true);
        float lean = dragon.isVehicle() && dragon.isFlying() ? -(bank / 45.0F) * 30.0F * Mth.DEG_TO_RAD : 0.0F;
        float velocity = (float) dragon.getYawVelocity().get(partialTick);
        float turn = !dragon.isFlying() ? -Mth.clamp(velocity, -25.0F, 25.0F) * Mth.DEG_TO_RAD : 0.0F;
        for (int i = 0; i < NECK.length; i++) {
            editor.rotate(NECK[i], 1, (lean + turn) * NECK_WEIGHTS[i], false);
        }
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        for (int i = 0; i < TAIL_DRAG.length; i++) {
            editor.rotate(TAIL_DRAG[i], 1, tail * TAIL_DRAG_WEIGHTS[i], false);
        }
    }
}
