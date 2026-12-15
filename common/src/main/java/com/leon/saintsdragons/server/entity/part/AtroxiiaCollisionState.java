package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.handlers.AtroxiiaAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class AtroxiiaCollisionState extends DragonCollisionState<Atroxiia> {
    public AtroxiiaCollisionState(Atroxiia dragon) {
        super(dragon, AtroxiiaHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.VOCAL_CONTROLLER,
                AtroxiiaAnimationHandler.FAST_ACTION_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return AtroxiiaHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "atroxiia_flex" -> "flex";
            case "atroxiia_hurt" -> "hurt";
            case "atroxiia_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isTamingStunned()) return "stunned";
        if (dragon.isInWaterOrBubble()) {
            boolean moving = dragon.getDeltaMovement().lengthSqr() > 0.0025D
                    || Math.abs(dragon.getLastRiderForward()) > 0.02F || Math.abs(dragon.getLastRiderStrafe()) > 0.02F;
            return moving ? "swim" : "swim_idle";
        }
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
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
        AtroxiiaPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
