package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.dragons.volitans.handlers.VolitansAnimationHandler;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator.VisualState;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class VolitansCollisionState extends DragonCollisionState<Volitans> {
    public VolitansCollisionState(Volitans dragon) {
        super(dragon, VolitansHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.VOCAL_CONTROLLER,
                VolitansAnimationHandler.ACTION_CONTROLLER, VolitansAnimationHandler.FAST_ACTION_CONTROLLER,
                AnimationHelper.FLIGHT_CONTROLLER, VolitansAnimationHandler.AIR_ACTION_CONTROLLER,
                AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return VolitansHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "volitans_hurt" -> "hurt";
            case "volitans_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected boolean expired(String clip, double age) {
        return switch (clip) {
            case "breathing" -> !dragon.isBreathing();
            case "slamming" -> !dragon.isUltimateSlamActive() || !dragon.isFlying();
            case "sit_idle", "sit_yawn", "sit_self_groom" -> !dragon.canPlaySeatedIdle();
            default -> false;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        boolean water = dragon.isInWaterOrBubble();
        if (dragon.isTamingStunned()) return water ? "underwater_stunned" : "stunned";
        boolean aerial = dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();
        if (dragon.isSleeping()) return water ? "sleep_underwater" : "sleep";
        if (dragon.isInSittingPose()) return "sit";
        boolean moving = Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        if (dragon.areRiderControlsLocked() && !aerial) {
            return dragon.isBurrowing() ? "burrow_idle" : water ? "swim_idle" : "idle";
        }
        if (dragon.isBurrowing() && !aerial) {
            return dragon.getEffectiveGroundState() > 0 || moving ? "burrow_move" : "burrow_idle";
        }
        if (aerial) return flight();
        if (dragon.isFallingForAnimation()) return "falling";
        if (water) return dragon.isSwimmingMoving() ? "swim" : "swim_idle";
        int movement = dragon.getEffectiveGroundState();
        if (dragon.isVehicle()) {
            if (movement == 2 || dragon.isRunning()) return "run";
            return movement == 1 || dragon.isWalking() || moving ? "walk" : "idle";
        }
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return "run";
        return movement == 1 || moving ? "walk" : "idle";
    }

    private String flight() {
        if (dragon.isTakeoff()) return "takeoff";
        VisualState pose = dragon.isFlightBlendActive() ? VisualState.GLIDE : dragon.isLanding() ? VisualState.GLIDE_DOWN
                : dragon.evaluateMotionFlightState(-dragon.getFlightPitchRadians(1.0F));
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
        VolitansPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
