package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.cindervane.handlers.CindervaneAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class CindervaneCollisionState extends DragonCollisionState<Cindervane> {
    public CindervaneCollisionState(Cindervane dragon) {
        super(dragon, CindervaneHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.FLIGHT_CONTROLLER,
                AnimationHelper.VOCAL_CONTROLLER, CindervaneAnimationHandler.ACTION_CONTROLLER,
                CindervaneAnimationHandler.FAST_ACTION_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return CindervaneHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "slash_left" -> "cindervane_slash_left";
            case "cindervane_flex" -> "flex";
            case "cindervane_hurt" -> "hurt";
            case "cindervane_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isSleeping()) return "sleep";
        boolean aerial = dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();
        if (!aerial && (dragon.isInWater() || dragon.isInWaterOrBubble())) return "swim";
        if (!aerial && dragon.isFallingForAnimation()) return "falling";
        if (dragon.isTakeoff()) return "takeoff";
        if (aerial) {
            return switch (dragon.getVisualFlightState(1.0F)) {
                case SPRINT_FLAP -> "sprint_flap";
                case FLAP -> "flap";
                case FLY_IDLE -> "fly_idle";
                case GLIDE_DOWN -> "glide_down";
                case LANDING -> "landing";
                default -> "fly_glide";
            };
        }
        int movement = dragon.getEffectiveGroundState();
        if (dragon.isVehicle()) return movement == 2 ? "run" : movement == 1 ? "walk" : "idle";
        if (dragon.isInSittingPose()) return "sit";
        boolean moving = Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return "run";
        return movement == 1 || moving ? "walk" : "idle";
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        CindervanePoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
