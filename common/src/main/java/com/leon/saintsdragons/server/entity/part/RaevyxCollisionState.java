package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class RaevyxCollisionState extends DragonCollisionState<Raevyx> {
    public RaevyxCollisionState(Raevyx dragon) {
        super(dragon, RaevyxHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.VOCAL_CONTROLLER,
                RaevyxAnimationHandler.ACTION_CONTROLLER, RaevyxAnimationHandler.FAST_ACTION_CONTROLLER,
                AnimationHelper.FLIGHT_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return RaevyxHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "raevyx_hurt" -> "hurt";
            case "raevyx_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected boolean expired(String clip, double age) {
        return switch (clip) {
            case "lightning_beaming" -> !dragon.isBeaming();
            case "sit_idle", "sit_yawn", "sit_self_groom" -> !dragon.canPlaySeatedIdle();
            default -> false;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isTamingStunned()) return "stunned";
        if (dragon.isTakeoff()) return dragon.getControllingPassenger() != null ? "rider_takeoff" : "takeoff";
        if (dragon.isFlying() || dragon.isLanding() || dragon.isHovering()) {
            if (dragon.isInvertedFlightGlide(1.0F)) return "fly_glide";
            return switch (dragon.getVisualFlightState(1.0F)) {
                case SPRINT_FLAP -> "sprint_flap";
                case FLAP -> "flap";
                case FLY_IDLE -> "fly_idle";
                case GLIDE_DOWN -> "glide_down";
                case LANDING -> "landing";
                default -> "fly_glide";
            };
        }
        if (dragon.isInWaterOrBubble()) return "swim";
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
        if (dragon.isDodging() || dragon.isGroundRending()) return "idle";
        if (dragon.isDashing()) return dragon.wasLastDashRight() ? "dash_forward_left" : "dash_forward_right";
        if (dragon.isFallingForAnimation()) return "falling";
        int movement = dragon.getEffectiveGroundState();
        boolean moving = Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        if (dragon.isVehicle()) {
            if (movement == 2 || dragon.isRunning()) return "run";
            return movement == 1 || dragon.isWalking() ? "walk" : "idle";
        }
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return "run";
        return movement == 1 || moving ? "walk" : "idle";
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        RaevyxPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
