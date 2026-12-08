package com.leon.saintsdragons.server.entity.controller;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.LookControl;

public class DragonLookControl<T extends DragonEntity> extends LookControl {

    public static final float SEATED_LOOK_START_MARGIN_DEGREES = 15.0F;
    public static final float SEATED_LOOK_RELEASE_MARGIN_DEGREES = 35.0F;

    protected final T dragon;
    protected float maxYRotSpeed = 10.0f;
    protected float maxXRotSpeed = 10.0f;
    private boolean seatedLookHeld;

    public DragonLookControl(T dragon) {
        super(dragon);
        this.dragon = dragon;
    }

    public DragonLookControl(T dragon, float maxYRotSpeed, float maxXRotSpeed) {
        super(dragon);
        this.dragon = dragon;
        this.maxYRotSpeed = maxYRotSpeed;
        this.maxXRotSpeed = maxXRotSpeed;
    }

    @Override
    public void tick() {
        if (dragon instanceof RideableDragonBase rideable && rideable.isRiderLookLocked()) {
            return;
        }
        boolean seatedHeadFree = dragon.isSeatedHeadFree();
        if (dragon.isLookLockedAtRest() && !seatedHeadFree) {
            lookAtCooldown = 0;
            seatedLookHeld = false;
            if (!dragon.isSleeping() && !dragon.isSleepTransitioning()) {
                dragon.setXRot(Mth.approach(dragon.getXRot(), 0.0F, maxXRotSpeed));
            }
            return;
        }
        if (seatedHeadFree) {
            keepSeatedLookInView();
        } else {
            seatedLookHeld = false;
        }
        if (dragon.isVehicle()) {
            super.tick();
            return;
        }
        if (dragon instanceof RideableFlyingDragon flying
                && flying.getCombatAim().isActive()) {
            flying.getCombatAim().applyFacing();
            return;
        }
        float oldYaw = dragon.yHeadRot;
        float oldPitch = dragon.getXRot();
        super.tick();
        float newYaw = dragon.yHeadRot;
        float newPitch = dragon.getXRot();
        float yawChange = Mth.wrapDegrees(newYaw - oldYaw);
        float pitchChange = newPitch - oldPitch;
        yawChange = Mth.clamp(yawChange, -maxYRotSpeed, maxYRotSpeed);
        pitchChange = Mth.clamp(pitchChange, -maxXRotSpeed, maxXRotSpeed);
        dragon.setYHeadRot(oldYaw + yawChange);
        dragon.setXRot(oldPitch + pitchChange);
    }

    private void keepSeatedLookInView() {
        if (lookAtCooldown <= 0) {
            seatedLookHeld = false;
            return;
        }
        float limit = dragon.getSeatedLookYawLimit()
                + (seatedLookHeld ? SEATED_LOOK_RELEASE_MARGIN_DEGREES : SEATED_LOOK_START_MARGIN_DEGREES);
        boolean held = seatedLookHeld;
        seatedLookHeld = getYRotD()
                .map(yaw -> Math.abs(Mth.wrapDegrees(yaw - dragon.yBodyRot)) <= limit)
                .orElse(held);
        if (!seatedLookHeld) {
            lookAtCooldown = 0;
        }
    }
}
