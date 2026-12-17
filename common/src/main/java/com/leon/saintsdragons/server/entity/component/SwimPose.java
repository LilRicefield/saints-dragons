package com.leon.saintsdragons.server.entity.component;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

public final class SwimPose {
    private float previousPitch;
    private float pitch;
    private float previousTurn;
    private float turn;
    private float speed;

    public void tick(Mob swimmer) {
        if (!swimmer.isInWaterOrBubble() || !swimmer.isAlive() || swimmer.tickCount <= 1) {
            previousPitch = pitch = previousTurn = turn = speed = 0.0F;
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
    }

    public float pitchDegrees(float partialTick) {
        return Mth.lerp(partialTick, previousPitch, pitch);
    }

    public float turn(float partialTick) {
        return Mth.lerp(partialTick, previousTurn, turn);
    }

    public float speed() {
        return speed;
    }
}
