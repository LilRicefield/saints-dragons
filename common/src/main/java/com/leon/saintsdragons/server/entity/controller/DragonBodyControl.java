package com.leon.saintsdragons.server.entity.controller;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;

public class DragonBodyControl extends BodyRotationControl {
    private static final double MOVING_EPSILON_SQ = 1.0E-4;
    private static final int HISTORY_SIZE = 10;
    private final Mob entity;
    private float targetYawHead;
    private final double[] histPosX = new double[HISTORY_SIZE];
    private final double[] histPosZ = new double[HISTORY_SIZE];
    private final float turnSpeed;
    private final float maxHeadBodyDiff;
    private final float headLagSpeed;
    private final float bodyLagStillSpeed;
    private final float bodyMaxDelta;
    private boolean trackingSuspended = true;
    private float previousRiddenYaw = Float.NaN;

    public DragonBodyControl(Mob entity, float turnSpeed) {
        this(entity, turnSpeed, 50.0f, 0.3f, 0.10f, 45.0f);
    }

    public DragonBodyControl(Mob entity, float turnSpeed, float maxHeadBodyDiff,
                             float headLagSpeed, float bodyLagStillSpeed, float bodyMaxDelta) {
        super(entity);
        this.entity = entity;
        this.turnSpeed = turnSpeed;
        this.maxHeadBodyDiff = maxHeadBodyDiff;
        this.headLagSpeed = headLagSpeed;
        this.bodyLagStillSpeed = bodyLagStillSpeed;
        this.bodyMaxDelta = bodyMaxDelta;
    }

    @Override
    public void clientTick() {
        if (this.entity instanceof RideableDragonBase dragon && dragon.isRiddenByRemotePlayer()) {
            float heading = dragon.getSyncedRiddenYaw();
            float previous = Float.isNaN(previousRiddenYaw) ? dragon.yBodyRot : previousRiddenYaw;
            // Average two samples on the shortest arc. A held heading settles on the next tick.
            dragon.yBodyRot = Mth.rotLerp(0.5F, previous, heading);
            dragon.setYRot(dragon.yBodyRot);
            previousRiddenYaw = heading;
            this.trackingSuspended = true;
            return;
        }
        previousRiddenYaw = Float.NaN;
        if (this.entity.isVehicle()) {
            this.trackingSuspended = true;
            return;
        }
        if (this.entity instanceof DragonEntity dragon && dragon.isLookLockedAtRest()) {
            float seatedYaw = this.entity.getYRot();
            this.entity.yBodyRot = approach(seatedYaw, this.entity.yBodyRot, this.bodyMaxDelta, this.turnSpeed);
            boolean seatedHeadFree = dragon.isSeatedHeadFree();
            if (!seatedHeadFree) {
                this.entity.yHeadRot = Mth.rotLerp(this.headLagSpeed, this.entity.yHeadRot, seatedYaw);
            }
            clampHeadBodyDifference(seatedHeadFree ? dragon.getSeatedLookYawLimit() : this.maxHeadBodyDiff);
            this.trackingSuspended = true;
            return;
        }
        if (this.entity instanceof RideableFlyingDragon flying
                && flying.getCombatAim().isActive()) {
            this.entity.yBodyRot = this.entity.getYRot();
            flying.getCombatAim().applyFacing();
            this.targetYawHead = this.entity.yHeadRot;
            this.trackingSuspended = true;
            return;
        }
        resumeTrackingIfNeeded();
        if (tickCombatFacingLock()) {
            return;
        }

        for (int i = this.histPosX.length - 1; i > 0; --i) {
            this.histPosX[i] = this.histPosX[i - 1];
            this.histPosZ[i] = this.histPosZ[i - 1];
        }
        this.histPosX[0] = this.entity.getX();
        this.histPosZ[0] = this.entity.getZ();
        double dx = this.delta(this.histPosX);
        double dz = this.delta(this.histPosZ);
        double distSq = dx * dx + dz * dz;

        if (distSq > MOVING_EPSILON_SQ) {
            double moveAngle = Math.toDegrees(Mth.atan2(dz, dx)) - 90.0;
            this.entity.yBodyRot = approach((float)moveAngle, this.entity.yBodyRot, this.bodyMaxDelta, this.turnSpeed);

            this.targetYawHead = this.entity.yHeadRot;
        }
        else {
            this.targetYawHead = Mth.rotLerp(this.headLagSpeed, this.targetYawHead, this.entity.yHeadRot);
            this.entity.yBodyRot = approach(this.targetYawHead, this.entity.yBodyRot, this.bodyMaxDelta, this.bodyLagStillSpeed);
        }

        clampHeadBodyDifference();
    }

    private void clampHeadBodyDifference() {
        clampHeadBodyDifference(this.maxHeadBodyDiff);
    }

    private void clampHeadBodyDifference(float limit) {
        float diff = Mth.wrapDegrees(this.entity.yHeadRot - this.entity.yBodyRot);
        float clamped = Mth.clamp(diff, -limit, limit);
        this.entity.yHeadRot = this.entity.yBodyRot + clamped;
    }

    private double delta(double[] arr) {
        return this.mean(arr, 0) - this.mean(arr, 5);
    }
    private double mean(double[] arr, int start) {
        double sum = 0.0;
        int count = arr.length / 2;
        for (int i = 0; i < count; ++i) {
            sum += arr[i + start];
        }
        return sum / (double) count;
    }

    private static float approach(float target, float current, float maxDelta, float speed) {
        float delta = Mth.wrapDegrees(target - current);
        delta = Mth.clamp(delta, -maxDelta, maxDelta);
        return current + delta * speed;
    }

    private boolean tickCombatFacingLock() {
        if (!(this.entity instanceof CombatBodyFacingLock lock) || !lock.isCombatBodyFacingLocked()) {
            return false;
        }

        float yaw = Mth.approachDegrees(
                this.entity.yBodyRot,
                lock.getCombatBodyFacingYaw(),
                lock.getCombatBodyFacingTurnSpeed());
        this.entity.yBodyRot = yaw;
        this.targetYawHead = this.entity.yHeadRot;
        clampHeadBodyDifference();
        return true;
    }

    private void resumeTrackingIfNeeded() {
        if (!this.trackingSuspended) {
            return;
        }

        for (int i = 0; i < HISTORY_SIZE; i++) {
            this.histPosX[i] = this.entity.getX();
            this.histPosZ[i] = this.entity.getZ();
        }
        this.targetYawHead = this.entity.yHeadRot;
        this.trackingSuspended = false;
    }
}
