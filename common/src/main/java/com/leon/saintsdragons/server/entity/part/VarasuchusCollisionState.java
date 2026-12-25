package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

public final class VarasuchusCollisionState extends DragonCollisionState<Varasuchus> {
    public VarasuchusCollisionState(Varasuchus dragon) {
        super(dragon, VarasuchusHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.VOCAL_CONTROLLER,
                VarasuchusAnimationHandler.ACTION_CONTROLLER, VarasuchusAnimationHandler.FAST_ACTION_CONTROLLER,
                AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return VarasuchusHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "varasuchus_hurt" -> "hurt";
            case "varasuchus_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected boolean expired(String clip, double age) {
        return VarasuchusAnimationHandler.SELF_GROOM_TRIGGER.equals(clip) && !dragon.canPlaySeatedIdle();
    }

    @Override
    protected int blendTicks(String base) {
        return switch (base) {
            case "enter_basking", "exit_basking" -> VarasuchusStatProfile.Basking.BLEND_TICKS;
            default -> 0;
        };
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        switch (dragon.getBaskingPhase()) {
            case BASKING -> { return "enter_basking"; }
            case EXIT_TO_SIT -> { return "exit_basking"; }
            case SEATED -> { return "sit"; }
            case BITE -> { return "exit_basking_and_bite"; }
            default -> { }
        }
        boolean water = dragon.isInWaterOrBubble();
        boolean phaseTwo = dragon.isPhaseTwoActive();
        if (dragon.isWildRideAnimationActive()) return phaseTwo ? "phase2_bucking" : water ? "thrashing_underwater" : "bucking";
        String idle = phaseTwo ? "idle2" : "idle";
        if (dragon.areRiderControlsLocked()) return idle;
        if (dragon.isSwimming() || water) return swimmingMoving() ? "swim_move" : "swim_idle";
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
        boolean dashing = dragon.isGroundDashInProgress();
        boolean moving = !dashing && Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        int movement = dashing ? 0 : dragon.getEffectiveGroundState();
        if (movement > 0 && dragon.isVehicle()) movement = dragon.isAccelerating() ? 2 : 1;
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return phaseTwo ? "run2" : "run";
        return movement == 1 || moving ? phaseTwo ? "walk2" : "walk" : idle;
    }

    private boolean swimmingMoving() {
        double speed = dragon.getDeltaMovement().lengthSqr();
        if (dragon.isVehicle() && dragon.getControllingPassenger() != null) {
            return Math.abs(dragon.getLastRiderForward()) > 0.05F || Math.abs(dragon.getLastRiderStrafe()) > 0.05F
                    || speed > 0.004D;
        }
        return dragon.isSwimmingMoving() || dragon.getNavigation().isInProgress() && dragon.getNavigation().getPath() != null
                || speed > 0.002D || Math.abs(dragon.zza) > 0.01F || Math.abs(dragon.yya) > 0.01F;
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        VarasuchusPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
