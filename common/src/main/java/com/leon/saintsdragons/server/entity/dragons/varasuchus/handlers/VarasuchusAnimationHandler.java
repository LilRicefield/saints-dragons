package com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;
import com.leon.saintsdragons.server.entity.component.DragonSeatedIdleComponent;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import com.leon.saintsdragons.util.animation.chimera.GroundPoseMatcher;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;

public record VarasuchusAnimationHandler(Varasuchus drake) {
    public static final String MOVEMENT_CONTROLLER = AnimationHelper.MOVEMENT_CONTROLLER;
    public static final String FAST_ACTION_CONTROLLER = "varasuchusFastAction";
    public static final String ACTION_CONTROLLER = "varasuchusAction";
    public static final String SELF_GROOM_TRIGGER = "sit_self_groom";
    public static final int REST_BLEND_TICKS = 6;

    private static final GroundPoseMatcher PHASE_ONE_POSES = new GroundPoseMatcher(List.of(
            "heightController", "bodypart", "body1",
            "leftfrontleg", "leftfrontthigh", "leftfrontfeet",
            "rightfrontleg", "rightfrontthigh", "rightfrontfeet",
            "leftbackleg", "leftbackthigh", "leftbackankle", "leftbackfeet",
            "rightbackleg", "rightbackthigh", "rightbackankle", "rightbackfeet"));
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.varasuchus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.varasuchus.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.varasuchus.run");
    private static final RawAnimation BUCKING = RawAnimation.begin().thenLoop("animation.varasuchus.bucking");
    private static final RawAnimation PHASE2_BUCKING = RawAnimation.begin().thenPlayAndHold("animation.varasuchus.phase2_bucking");
    private static final RawAnimation THRASHING_UNDERWATER = RawAnimation.begin().thenLoop("animation.varasuchus.thrashing_underwater");
    private static final RawAnimation IDLE2 = RawAnimation.begin().thenLoop("animation.varasuchus.idle2");
    private static final RawAnimation WALK2 = RawAnimation.begin().thenLoop("animation.varasuchus.walk2");
    private static final RawAnimation RUN2 = RawAnimation.begin().thenLoop("animation.varasuchus.run2");
    private static final RawAnimation SWIM_IDLE = RawAnimation.begin().thenLoop("animation.varasuchus.swim_idle");
    private static final RawAnimation SWIM_MOVE = RawAnimation.begin().thenLoop("animation.varasuchus.swim_move");
    private static final RawAnimation JUMP = RawAnimation.begin().thenPlay("animation.varasuchus.jump");
    private static final RawAnimation JUMP_LANDED = RawAnimation.begin().thenPlay("animation.varasuchus.jump_landed");
    private static final RawAnimation JUMP2 = RawAnimation.begin().thenPlay("animation.varasuchus.jump2");
    private static final RawAnimation JUMP_LANDED2 = RawAnimation.begin().thenPlay("animation.varasuchus.jump_landed2");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.varasuchus.sit");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.varasuchus.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.varasuchus.up");
    private static final RawAnimation SELF_GROOM = RawAnimation.begin().thenPlay("animation.varasuchus.sit_self_groom");
    private static final RawAnimation ENTER_BASKING = RawAnimation.begin().thenPlayAndHold("animation.varasuchus.enter_basking");
    private static final RawAnimation EXIT_BASKING = RawAnimation.begin().thenPlayAndHold("animation.varasuchus.exit_basking");
    private static final RawAnimation EXIT_BASKING_AND_BITE = RawAnimation.begin().thenPlayAndHold("animation.varasuchus.exit_basking_and_bite");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.varasuchus.fall_asleep");
    private static final RawAnimation SLEEP_LOOP = RawAnimation.begin().thenLoop("animation.varasuchus.sleep");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.varasuchus.wake_up");
    private static final RawAnimation FLEX = RawAnimation.begin().thenPlay("animation.varasuchus.flex");
    private static final RawAnimation FLEX2 = RawAnimation.begin().thenPlay("animation.varasuchus.flex2");
    private static final RawAnimation BITE2 = RawAnimation.begin().thenPlay("animation.varasuchus.bite2");
    private static final RawAnimation HORN_GORE = RawAnimation.begin().thenPlay("animation.varasuchus.horn_gore");
    private static final RawAnimation TAIL_ATTACK = RawAnimation.begin().thenPlay("animation.varasuchus.tail_attack");
    private static final RawAnimation DASH_TAIL_SWIPE = RawAnimation.begin().thenPlay("animation.varasuchus.dash_tail_swipe");
    private static final RawAnimation PHASE2_DASH_LEFT = RawAnimation.begin().thenPlay("animation.varasuchus.phase2_dash_left");
    private static final RawAnimation PHASE2_DASH_RIGHT = RawAnimation.begin().thenPlay("animation.varasuchus.phase2_dash_right");
    private static final RawAnimation PHASE1 = RawAnimation.begin().thenPlay("animation.varasuchus.phase1");
    private static final RawAnimation PHASE2 = RawAnimation.begin().thenPlay("animation.varasuchus.phase2");
    private static final RawAnimation PHASE1_UNDERWATER = RawAnimation.begin().thenPlay("animation.varasuchus.phase1_underwater");
    private static final RawAnimation PHASE2_UNDERWATER = RawAnimation.begin().thenPlay("animation.varasuchus.phase2_underwater");
    public enum TailguardMotion {
        GUARD("tailguard", "tail_guard_underwater"),
        CANCEL("tailguard_cancel", "tailguard_cancel_underwater"),
        PARRY("tailguard_parry", "tailguard_parry_underwater");

        private final String landKey;
        private final String waterKey;
        private final RawAnimation land;
        private final RawAnimation water;

        TailguardMotion(String landKey, String waterKey) {
            this.landKey = landKey;
            this.waterKey = waterKey;
            land = RawAnimation.begin().thenPlay("animation.varasuchus." + landKey);
            water = RawAnimation.begin().thenPlay("animation.varasuchus." + waterKey);
        }

        public String trigger(Varasuchus dragon) {
            return dragon.isInWaterOrBubble() ? waterKey : landKey;
        }

        private boolean matches(RawAnimation animation) {
            return land.equals(animation) || water.equals(animation);
        }

        private void register(AnimationController<Varasuchus> controller) {
            AnimationHelper.register(controller, landKey, land);
            AnimationHelper.register(controller, waterKey, water);
        }
    }

    private static final AnimationHelper.Animations GROUND_ANIMATIONS =
            new AnimationHelper.Animations(IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP_LOOP, WAKE_UP, SWIM_MOVE, null, JUMP);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 4, 4, 4, 4);
    private static final int FAST_MOVEMENT_TRANSITION_TICKS = 1;
    private static final int ACTION_TRANSITION_TICKS = 4;
    private static final int FAST_ACTION_TRANSITION_TICKS = 1;

    public void setupActionController(AnimationController<Varasuchus> controller) {
        controller.triggerableAnim("bite",
                RawAnimation.begin().thenPlay("animation.varasuchus.bite"));
        controller.triggerableAnim("bite2", BITE2);
        controller.triggerableAnim("horn_gore", HORN_GORE);
    }

    public PlayState movementPredicate(AnimationState<Varasuchus> state) {
        if (drake.isDying()) {
            return PlayState.STOP;
        }
        var controller = state.getController();
        RawAnimation basking = switch (drake.getBaskingPhase()) {
            case BASKING -> ENTER_BASKING;
            case EXIT_TO_SIT -> EXIT_BASKING;
            case SEATED -> SIT;
            case BITE -> EXIT_BASKING_AND_BITE;
            case NONE -> null;
        };
        if (basking != null) {
            controller.setAnimationSpeed(1.0D);
            controller.transitionLength(basking == EXIT_BASKING_AND_BITE ? 0 : VarasuchusStatProfile.Basking.BLEND_TICKS);
            return state.setAndContinue(basking);
        }
        RawAnimation triggeredAnimation = controller.getTriggeredAnimation();
        if (SELF_GROOM.equals(triggeredAnimation)) {
            controller.setAnimationSpeed(1.0D);
            controller.transitionLength(DragonSeatedIdleComponent.TRANSITION_TICKS);
            return drake.canPlaySeatedIdle() ? PlayState.CONTINUE : PlayState.STOP;
        }
        if (SIT_DOWN.equals(triggeredAnimation) || FALL_ASLEEP.equals(triggeredAnimation)) {
            controller.transitionLength(REST_BLEND_TICKS);
            return PlayState.CONTINUE;
        }
        boolean finishingTailguard = TailguardMotion.CANCEL.matches(triggeredAnimation)
                || TailguardMotion.PARRY.matches(triggeredAnimation);
        if (TailguardMotion.GUARD.matches(triggeredAnimation) || finishingTailguard) {
            controller.transitionLength(VarasuchusStatProfile.TailguardAbility.BLEND_TICKS);
            return finishingTailguard && controller.getAnimationState() == AnimationController.State.PAUSED
                    && !drake.areRiderControlsLocked() ? PlayState.STOP : PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(
                state, FAST_MOVEMENT_TRANSITION_TICKS, JUMP, JUMP_LANDED, JUMP2, JUMP_LANDED2,
                TAIL_ATTACK, DASH_TAIL_SWIPE, PHASE2_DASH_LEFT, PHASE2_DASH_RIGHT,
                FLEX, FLEX2, PHASE1, PHASE1_UNDERWATER, PHASE2_UNDERWATER)) {
            return PlayState.CONTINUE;
        }
        controller.setAnimationSpeed(1.0F);

        if (drake.isWildRideAnimationActive()) {
            controller.transitionLength(GROUND_TRANSITIONS.stunned());
            if (drake.isPhaseTwoActive()) {
                return state.setAndContinue(PHASE2_BUCKING);
            }
            state.setAndContinue(drake.isInWaterOrBubble() ? THRASHING_UNDERWATER : BUCKING);
            return PlayState.CONTINUE;
        }
        if (drake.areRiderControlsLocked()) {
            return PlayState.STOP;
        }

        boolean isSwimming = drake.isSwimming();
        boolean isInWater = drake.isInWaterOrBubble();
        boolean isNavigating = drake.getNavigation().isInProgress() && drake.getNavigation().getPath() != null;
        double totalSpeedSq = drake.getDeltaMovement().lengthSqr();

        if (isSwimming || isInWater) {
            controller.transitionLength(GROUND_TRANSITIONS.water());

            boolean isSwimmingMoving;

            if (drake.isVehicle() && drake.getControllingPassenger() != null) {
                float riderFwd = Math.abs(drake.getLastRiderForward());
                float riderStr = Math.abs(drake.getLastRiderStrafe());
                boolean riderMoving = riderFwd > 0.05F || riderStr > 0.05F;
                isSwimmingMoving = riderMoving || totalSpeedSq > 0.004D;
            } else {
                isSwimmingMoving = drake.isSwimmingMoving() || isNavigating ||
                        totalSpeedSq > 0.002D ||
                        Math.abs(drake.zza) > 0.01F ||
                        Math.abs(drake.yya) > 0.01F;
            }

            RawAnimation swimAnim = isSwimmingMoving ? SWIM_MOVE : SWIM_IDLE;
            if (controller instanceof ChimeraGroundController<?> chimera && !drake.isBaby()) {
                swimAnim = chimera.selectSwim(isSwimmingMoving, SWIM_IDLE, SWIM_MOVE);
            }
            AnimationHelper.setAndContinue(state, swimAnim);
        } else {
            PlayState restPose = AnimationHelper.tryHandleRestPose(
                    state, drake, drake.isPhaseTwoActive() ? IDLE2 : IDLE,
                    SLEEP_LOOP, SIT, GROUND_TRANSITIONS.sleep(), GROUND_TRANSITIONS.sit()
            );
            if (restPose != null) {
                return restPose;
            }

            PlayState dance = AnimationHelper.tryHandleDance(state, drake, GROUND_TRANSITIONS.idle());
            if (dance != null) {
                return dance;
            }

            boolean dashing = drake.isGroundDashInProgress();
            boolean isMovingLand = !dashing && state.isMoving();
            int groundState = dashing ? 0 : drake.getEffectiveGroundState();
            if (groundState > 0 && drake.isVehicle()) {
                groundState = drake.isAccelerating() ? 2 : 1;
            }
            boolean isAggressive = drake.shouldUseRunAnimation() && isMovingLand;
            boolean phaseTwo = drake.isPhaseTwoActive();
            RawAnimation idle = phaseTwo ? IDLE2 : IDLE;
            RawAnimation walk = phaseTwo ? WALK2 : WALK;
            RawAnimation run = phaseTwo ? RUN2 : RUN;
            RawAnimation selected = groundState == 2 || isAggressive ? run
                    : groundState == 1 || isMovingLand ? walk : idle;
            controller.transitionLength(selected == idle ? GROUND_TRANSITIONS.idle() : GROUND_TRANSITIONS.moving());
            if (controller instanceof ChimeraGroundController<?> chimera && !drake.isBaby()) {
                // Phase one changes footfall order at a gallop. Phase two shares one stride clock.
                selected = chimera.selectGait(selected, idle, walk, run, phaseTwo ? null : PHASE_ONE_POSES);
            }
            AnimationHelper.setAndContinue(state, selected);
        }
        return PlayState.CONTINUE;
    }

    public PlayState actionPredicate(AnimationState<Varasuchus> state) {
        state.getController().transitionLength(ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
    public PlayState fastActionPredicate(AnimationState<Varasuchus> state) {
        state.getController().transitionLength(FAST_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
    public void setupMovementController(AnimationController<Varasuchus> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, SELF_GROOM_TRIGGER, SELF_GROOM);
        AnimationHelper.register(controller, "jump", JUMP);
        AnimationHelper.register(controller, "jump_landed", JUMP_LANDED);
        AnimationHelper.register(controller, "jump2", JUMP2);
        AnimationHelper.register(controller, "jump_landed2", JUMP_LANDED2);
        AnimationHelper.register(controller, "tail_attack", TAIL_ATTACK);
        AnimationHelper.register(controller, "dash_tail_swipe", DASH_TAIL_SWIPE);
        AnimationHelper.register(controller, "phase2_dash_left", PHASE2_DASH_LEFT);
        AnimationHelper.register(controller, "phase2_dash_right", PHASE2_DASH_RIGHT);
        AnimationHelper.register(controller, "flex", FLEX);
        AnimationHelper.register(controller, "flex2", FLEX2);
        AnimationHelper.register(controller, "phase1", PHASE1);
        AnimationHelper.register(controller, "phase2", PHASE2);
        AnimationHelper.register(controller, "phase1_underwater", PHASE1_UNDERWATER);
        AnimationHelper.register(controller, "phase2_underwater", PHASE2_UNDERWATER);
        for (TailguardMotion motion : TailguardMotion.values()) motion.register(controller);
    }
    public void triggerSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(drake, AnimationHelper.SIT_DOWN);
    }
    public void triggerSitUpAnimation() {
        AnimationHelper.triggerRestAnimation(drake, AnimationHelper.SIT_UP);
    }
    public void triggerFallAsleepAnimation() {
        AnimationHelper.triggerRestAnimation(drake, AnimationHelper.FALL_ASLEEP);
    }
    public void triggerWakeUpAnimation() {
        AnimationHelper.triggerRestAnimation(drake, AnimationHelper.WAKE_UP);
    }
    public void triggerFlexAnimation() {
        drake.triggerHitboxAnimation(MOVEMENT_CONTROLLER, drake.isPhaseTwoActive() ? "flex2" : "flex");
    }
    public void triggerJumpAnimation() {
        drake.triggerHitboxAnimation(MOVEMENT_CONTROLLER, drake.isPhaseTwoActive() ? "jump2" : "jump");
    }
    public void triggerJumpLandedAnimation() {
        drake.triggerHitboxAnimation(MOVEMENT_CONTROLLER, drake.isPhaseTwoActive() ? "jump_landed2" : "jump_landed");
    }
    public void stopJumpAnimation() {
        drake.stopHitboxAnimation(MOVEMENT_CONTROLLER, "jump");
        drake.stopHitboxAnimation(MOVEMENT_CONTROLLER, "jump2");
    }
    public void setupFastActionController(AnimationController<Varasuchus> controller) {
        controller.triggerableAnim("claw_left",
                RawAnimation.begin().thenPlay("animation.varasuchus.claw_left"));
        controller.triggerableAnim("claw_right",
                RawAnimation.begin().thenPlay("animation.varasuchus.claw_right"));
        controller.triggerableAnim("run_and_claw_left",
                RawAnimation.begin().thenPlay("animation.varasuchus.run_and_claw_left"));
        controller.triggerableAnim("run_and_claw_right",
                RawAnimation.begin().thenPlay("animation.varasuchus.run_and_claw_right"));
        controller.triggerableAnim("slash_barrage",
                RawAnimation.begin().thenPlay("animation.varasuchus.slash_barrage"));
    }
    public void setupInteractionController(AnimationController<Varasuchus> controller) {
        controller.triggerableAnim(AnimationHelper.EAT,
                RawAnimation.begin().thenPlay("animation.varasuchus.eat"));
        controller.triggerableAnim("varasuchus_hurt",
                RawAnimation.begin().thenPlay("animation.varasuchus.hurt"));
        controller.triggerableAnim("varasuchus_die",
                RawAnimation.begin().thenPlay("animation.varasuchus.die"));
    }
}
