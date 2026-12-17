package com.leon.saintsdragons.server.ai.navigation;

import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.phys.Vec3;

public final class FishSwimMoveControl extends MoveControl {
    private final GenericSwimSteeringController steering;
    private final double cruiseFactor;
    private final float turnDegrees;

    public FishSwimMoveControl(AbstractFish fish, double cruiseFactor, float turnDegrees) {
        super(fish);
        this.steering = new GenericSwimSteeringController(fish);
        this.cruiseFactor = cruiseFactor;
        this.turnDegrees = turnDegrees;
    }

    @Override
    public void tick() {
        if (!mob.isInWater() || operation != Operation.MOVE_TO || mob.getNavigation().isDone()) {
            steering.clear();
            mob.setSpeed(0.0F);
            if (mob.isEyeInFluid(FluidTags.WATER)) {
                mob.setDeltaMovement(mob.getDeltaMovement().add(0.0D, 0.005D, 0.0D));
            }
            return;
        }

        Vec3 target = new Vec3(wantedX, wantedY + 0.5D, wantedZ);
        double speed = mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * cruiseFactor * speedModifier;
        float turn = turnDegrees * (float) Mth.clamp(speedModifier, 1.0D, 1.6D);
        mob.setSpeed((float) speed);
        mob.setZza(0.0F); // Steering supplies the velocity directly.
        steering.moveToward(target, speed, turn, mob.getNavigation().getMaxDistanceToWaypoint());
    }
}
