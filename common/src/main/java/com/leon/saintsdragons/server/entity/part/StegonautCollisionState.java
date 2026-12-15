package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.handlers.StegonautAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class StegonautCollisionState extends DragonCollisionState<Stegonaut> {
    public static final String SEED_CHEW_CONTROLLER = "stegonautSeedChew";

    public StegonautCollisionState(Stegonaut dragon) {
        super(dragon, StegonautHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.VOCAL_CONTROLLER,
                StegonautAnimationHandler.ACTION_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER, SEED_CHEW_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return StegonautHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "stegonaut_flex" -> "flex";
            case "stegonaut_hurt" -> "hurt";
            case "stegonaut_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isInWaterOrBubble()) return "swim";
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
        StegonautPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
