package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.component.DragonNeckTurn;
import net.minecraft.util.Mth;

public final class IgnivorusPoseOffsets {
    private static final String[] NECK = {"neck1Controller", "neck2Controller", "neck3Controller", "neck4Controller", "headController"};
    private static final DragonNeckTurn.Joints SEATED_NECK = DragonNeckTurn.Joints.neckOf(NECK,
            new float[] {0.30F, 0.31F, 0.32F, 0.33F, 0.34F});
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4"};
    private static final float[] TAIL_WEIGHTS = {0.5F, 0.75F, 1.0F, 1.25F};
    private static final float MIDDLEBODY_COUNTER_BANK_DEGREES = 45.0F;
    private static final float HIP_COUNTER_BANK_DEGREES = 60.0F;
    private static final float MIDDLEBODY_DRAG_WEIGHT = 0.15F;
    private static final float HIP_DRAG_WEIGHT = 1.5F;
    private static final String[] WING = {"wing", "wingjoint", "innerphalanges", "phalanges", "middlephalanges", "outerphalanges"};
    private static final float[][] DIVE = {{0,-30,8.5F}, {0,77.5F,-7.5F}, {-1.833F,-60.015F,-2.5F}, {0,0,0}, {0,-12.5F,0}, {2.5F,-12.5F,0}};

    private IgnivorusPoseOffsets() {}

    public static void apply(Ignivorus dragon, float partialTick, float headPitch, float netHeadYaw, DragonBreathPose.Editor editor) {
        if (!dragon.isAlive() || dragon.isDeadOrDying()
                || dragon.getSkyfallElapsedTicks(partialTick) >= 0.0F) return;
        float deviation = (float) dragon.getBodyRotDeviation().get(partialTick);
        float lookWeight = 1.0F - dragon.getBreathPose().weight(partialTick);
        boolean looking = !dragon.isVehicle() && !dragon.isInWaterOrBubble();
        float neckLook = looking ? lookWeight * dragon.getNeckLookWeight(partialTick) : 0.0F;
        float seated = dragon.getSeatedLookBlend(partialTick);
        float standing = neckLook * (1.0F - seated);
        if (standing > 0.0F) {
            float pitch = headPitch * Mth.DEG_TO_RAD * (dragon.isFlying() ? 0.5F : 1);
            float yaw = (Mth.wrapDegrees(netHeadYaw) + deviation * 2) * Mth.DEG_TO_RAD;
            for (int i = 0; i < NECK.length; i++) {
                editor.rotate(NECK[i], 0, pitch * (0.30F + i * 0.01F) * standing, false);
                editor.rotate(NECK[i], 1, yaw * (0.30F + i * 0.01F) * standing, false);
            }
        }
        editor.rotate("root", 1, -deviation * Mth.DEG_TO_RAD, true);
        float bank = dragon.getBankAngleDegrees(partialTick);
        editor.rotate("body", 2, Mth.clamp(-bank * Mth.DEG_TO_RAD, -Mth.HALF_PI, Mth.HALF_PI)
                + dragon.getSmoothedRoll(partialTick), true);
        boolean flightBodyOffsets = dragon.isAerial() && !dragon.onGround();
        if (flightBodyOffsets) {
            float counterBank = Mth.clamp(bank / 90.0F, -1.0F, 1.0F) * Mth.DEG_TO_RAD;
            editor.rotate("middlebody", 2, counterBank * MIDDLEBODY_COUNTER_BANK_DEGREES, false);
            editor.rotate("hip", 2, counterBank * HIP_COUNTER_BANK_DEGREES, false);
        }
        editor.rotate("root", 0, Mth.clamp(dragon.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI), true);
        if (!dragon.isInWaterOrBubble()) {
            float dive = Mth.clamp(dragon.getFlightAnimationDivePose(partialTick), 0, 1);
            if (dive > 0.001F) for (int side = 0; side < 2; side++) {
                for (int i = 0; i < WING.length; i++) for (int axis = 0; axis < 3; axis++) {
                    float sign = axis < 2 ? -1 : 1;
                    if (side == 1 && axis != 0) sign *= -1;
                    editor.rotate((side == 0 ? "left" : "right") + WING[i], axis, DIVE[i][axis] * Mth.DEG_TO_RAD * dive * sign, false);
                }
            }
        }
        float lean = dragon.isVehicle() && dragon.isFlying() ? -(bank / 45.0F) * 32.0F * Mth.DEG_TO_RAD : 0;
        float velocity = (float) dragon.getYawVelocity().get(partialTick);
        float turn = !dragon.isFlying() ? -Mth.clamp(velocity, -25, 25) * Mth.DEG_TO_RAD : 0;
        for (int i = 0; i < NECK.length; i++) editor.rotate(NECK[i], 1, (lean + turn) * (0.40F + i * 0.01F) * lookWeight, false);
        float seatedLook = neckLook * seated;
        if (seatedLook > 0.0F) {
            DragonNeckTurn.look(editor, SEATED_NECK, dragon.getSeatedLookYaw(partialTick),
                    dragon.getSeatedLookPitch(partialTick), seatedLook);
        }
        dragon.getBreathPose().apply(dragon, partialTick, editor);
        float tail = dragon.getTickedTailDragVelocity(partialTick) * Mth.DEG_TO_RAD;
        if (flightBodyOffsets) {
            editor.rotate("middlebody", 1, tail * MIDDLEBODY_DRAG_WEIGHT, false);
            editor.rotate("hip", 1, tail * HIP_DRAG_WEIGHT, false);
        }
        for (int i = 0; i < TAIL.length; i++) editor.rotate(TAIL[i], 1, tail * TAIL_WEIGHTS[i], false);
    }
}
