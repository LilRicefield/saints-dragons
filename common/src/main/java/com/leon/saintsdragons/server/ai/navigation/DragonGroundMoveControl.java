package com.leon.saintsdragons.server.ai.navigation;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.base.RideableGroundDragon;
import net.minecraft.world.entity.ai.control.MoveControl;

public final class DragonGroundMoveControl extends MoveControl {
    private final RideableDragonBase dragon;
    private double forwardScale = 1.0D;

    public DragonGroundMoveControl(RideableDragonBase dragon) {
        super(dragon);
        this.dragon = dragon;
    }

    public double forwardScale() {
        return forwardScale;
    }

    @Override
    public void tick() {
        forwardScale = 1.0D;
        super.tick();
    }

    @Override
    protected float rotlerp(float current, float target, float maxChange) {
        if (!dragon.isFollowingAiGroundPath() || !dragon.canWalk() || !dragon.onGround()
                || dragon.horizontalCollision || Math.abs(wantedY - dragon.getY()) > GroundPathGeometry.SUPPORT_EPSILON
                || dragon.isMovementInputRestricted() || dragon.isInSitTransition() || dragon.isExecutingCombatAction()
                || dragon instanceof RideableGroundDragon ground && ground.isAiGroundJumping()
                || dragon instanceof RideableFlyingDragon flying && flying.getCombatAim().isActive()
                || !(dragon.getNavigation() instanceof PathNavigateGround navigation) || navigation.isDone()) {
            return super.rotlerp(current, target, maxChange);
        }

        boolean running = dragon.isRunning();
        double distance = Math.hypot(wantedX - dragon.getX(), wantedZ - dragon.getZ());
        DragonGroundSteering turn = DragonGroundSteering.turnToward(current, target, dragon.getBbWidth(),
                running, distance, dragon.getGroundCruisingSpeed(running), navigation::canCurveToward);
        forwardScale = turn.forwardScale();
        return super.rotlerp(current, turn.yaw(), maxChange);
    }
}
