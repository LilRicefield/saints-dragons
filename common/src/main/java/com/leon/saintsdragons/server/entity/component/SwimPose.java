package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.util.math.SmoothValue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

public final class SwimPose {
    private float previousPitch;
    private float pitch;
    private float previousTurn;
    private float turn;
    private float speed;
    private final SmoothValue bodyYawVelocity = SmoothValue.value(0.0D);
    private float previousTailDrag;
    private float tailDrag;

    public void tick(Mob swimmer) {
        if (!swimmer.isInWaterOrBubble() || !swimmer.isAlive() || swimmer.tickCount <= 1) {
            previousPitch = pitch = previousTurn = turn = speed = previousTailDrag = tailDrag = 0.0F;
            bodyYawVelocity.setValue(0.0D);
            return;
        }

        double dx = swimmer.getX() - swimmer.xo;
        double dy = swimmer.getY() - swimmer.yo;
        double dz = swimmer.getZ() - swimmer.zo;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float distance = (float) Math.sqrt(horizontal * horizontal + dy * dy);
        previousPitch = pitch;
        previousTurn = turn;
        speed = Mth.lerp(0.4F, speed, distance);
        float effort = Mth.clampedMap(distance, 0.01F, 0.055F, 0.0F, 1.0F);
        float slope = (float) Math.toDegrees(Math.atan2(dy, horizontal));
        float yawChange = Mth.wrapDegrees(swimmer.getYRot() - swimmer.yRotO);
        pitch = Mth.lerp(0.32F, pitch, effort * Mth.clamp(slope, -65.0F, 65.0F));
        turn = Mth.lerp(0.35F, turn, effort * Mth.clamp(yawChange / 12.0F, -1.0F, 1.0F));

        bodyYawVelocity.setTo(Mth.wrapDegrees(swimmer.yBodyRot - swimmer.yBodyRotO) * 2.0D);
        bodyYawVelocity.update(0.25F);
        previousTailDrag = tailDrag;
        tailDrag = Mth.lerp(0.15F, tailDrag, Mth.clamp((float) bodyYawVelocity.get(1.0F), -30.0F, 30.0F));
    }

    public float pitchDegrees(float partialTick) {
        return Mth.lerp(partialTick, previousPitch, pitch);
    }

    public float turn(float partialTick) {
        return Mth.lerp(partialTick, previousTurn, turn);
    }

    public float tailDragDegrees(float partialTick) {
        return Mth.lerp(partialTick, previousTailDrag, tailDrag);
    }

    public float speed() {
        return speed;
    }
}
