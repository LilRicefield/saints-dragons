package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaAnimationHandler;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator.VisualState;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class SylvestriaCollisionState extends DragonCollisionState<Sylvestria> {
    public SylvestriaCollisionState(Sylvestria dragon) {
        super(dragon, SylvestriaHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.FLIGHT_CONTROLLER,
                AnimationHelper.VOCAL_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return SylvestriaHitboxes.rig();
    }

    @Override
    protected float modelScale() {
        return dragon.getModelScale();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "sylvestria_hurt" -> "hurt";
            case "sylvestria_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected boolean holds(String clip) {
        return SylvestriaAnimationHandler.WARNING_TRIGGER.equals(clip);
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering()) return flight();
        if (dragon.isGroundFeatherFlareLocked() || dragon.areRiderControlsLocked()) return "idle";
        if (dragon.isInWater() || dragon.isInWaterOrBubble()) return "swim";
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
        String walk = !dragon.isBaby() && dragon.isProwling() ? "prowl" : "walk";
        int movement = dragon.getEffectiveGroundState();
        boolean moving = Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        if (dragon.isVehicle()) {
            if (movement == 2 || dragon.isRunning()) return "run";
            return movement == 1 || dragon.isWalking() ? walk : "idle";
        }
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return "run";
        return movement == 1 || moving ? walk : "idle";
    }

    private String flight() {
        if (dragon.isTakeoff()) return "takeoff";
        VisualState pose = dragon.isFlightBlendActive() ? VisualState.GLIDE
                : dragon.getVisualFlightState(1.0F);
        if (pose == VisualState.GLIDE_DOWN && dragon.getFlightAnimationProfile() != null) pose = VisualState.GLIDE;
        return switch (pose) {
            case LANDING -> "landing";
            case GLIDE_DOWN -> "glide_down";
            case FLY_IDLE -> "fly_idle";
            case SPRINT_FLAP -> "sprint_flap";
            case FLAP -> "flap";
            default -> "fly_glide";
        };
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        SylvestriaPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
