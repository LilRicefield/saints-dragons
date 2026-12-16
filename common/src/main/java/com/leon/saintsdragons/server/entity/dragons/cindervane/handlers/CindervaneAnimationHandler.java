package com.leon.saintsdragons.server.entity.dragons.cindervane.handlers;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import com.leon.saintsdragons.util.animation.chimera.GroundPoseMatcher;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;


public class CindervaneAnimationHandler {
    public static final String MOVEMENT_CONTROLLER = AnimationHelper.MOVEMENT_CONTROLLER;
    public static final String FAST_ACTION_CONTROLLER = "cindervaneFastAction";
    public static final String ACTION_CONTROLLER = "cindervaneAction";
    public static final GroundPoseMatcher GROUND_POSES = new GroundPoseMatcher(List.of(
            "heightController", "tail1",
            "leftwing", "leftforearm", "lefthand",
            "rightwing", "rightforearm", "righthand"));

    private final Cindervane amphithere;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.cindervane.idle");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("animation.cindervane.fly_glide");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("animation.cindervane.glide_down");
    private static final RawAnimation FALLING = RawAnimation.begin().thenLoop("animation.cindervane.falling");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.cindervane.flap");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("animation.cindervane.sprint_flap");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("animation.cindervane.fly_idle");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("animation.cindervane.takeoff");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlay("animation.cindervane.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("animation.cindervane.landed");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.cindervane.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.cindervane.run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.cindervane.sit");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.cindervane.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.cindervane.up");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.cindervane.fall_asleep");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.cindervane.sleep");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.cindervane.wake_up");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.cindervane.swim");
    private static final RawAnimation FLEX = RawAnimation.begin().thenPlay("animation.cindervane.flex");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS =
            new AnimationHelper.Animations(IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP, WAKE_UP, SWIM, null, FALLING);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 4, 4, 4, 4);
    private static final AnimationHelper.FlightAnimations FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(TAKEOFF, null, LANDING, GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightTransitions FLIGHT_TRANSITIONS =
            new AnimationHelper.FlightTransitions(1, 8, 6, 3, 6, 6, 3, 1);
    private static final int ACTION_TRANSITION_TICKS = 4;
    private static final int FAST_ACTION_TRANSITION_TICKS = 1;

    public CindervaneAnimationHandler(Cindervane dragon) {
        this.amphithere = dragon;
    }

    public void setupActionController(AnimationController<Cindervane> controller) {
        controller.triggerableAnim("bite",
                RawAnimation.begin().thenPlay("animation.cindervane.bite"));
        controller.triggerableAnim("bite_air",
                RawAnimation.begin().thenPlay("animation.cindervane.bite_air"));
        controller.triggerableAnim("double_bite",
                RawAnimation.begin().thenPlay("animation.cindervane.double_bite"));
        controller.triggerableAnim("double_bite_air",
                RawAnimation.begin().thenPlay("animation.cindervane.double_bite_air"));
        controller.triggerableAnim("magma_volley",
                RawAnimation.begin().thenPlay("animation.cindervane.magma_volley"));
        amphithere.getVocalEntries().forEach((key, entry) -> {
            if (!ACTION_CONTROLLER.equals(entry.controllerId())) {
                return;
            }
            if (entry.animationId() != null && !entry.animationId().isEmpty()) {
                controller.triggerableAnim(key, RawAnimation.begin().thenPlay(entry.animationId()));
            }
        });
    }

    public void setupMovementController(AnimationController<Cindervane> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
        AnimationHelper.register(controller, "cindervane_flex", FLEX);
        controller.triggerableAnim("slash_left",
                RawAnimation.begin().thenPlay("animation.cindervane.cindervane_slash_left"));
    }

    public void setupFastActionController(AnimationController<Cindervane> controller) {
    }

    public void setupFlightController(AnimationController<Cindervane> controller) {
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, null, null);
    }

    public void setupInteractionController(AnimationController<Cindervane> controller) {
        controller.triggerableAnim(AnimationHelper.EAT,
                RawAnimation.begin().thenPlay("animation.cindervane.eat"));
        controller.triggerableAnim("cindervane_hurt",
                RawAnimation.begin().thenPlay("animation.cindervane.hurt"));
        controller.triggerableAnim(AnimationHelper.DIE,
                RawAnimation.begin().thenPlay("animation.cindervane.die"));
    }

    public void triggerSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(amphithere, AnimationHelper.SIT_DOWN);
    }

    public void triggerSitUpAnimation() {
        AnimationHelper.triggerRestAnimation(amphithere, AnimationHelper.SIT_UP);
    }

    public void triggerFallAsleepAnimation() {
        AnimationHelper.triggerRestAnimation(amphithere, AnimationHelper.FALL_ASLEEP);
    }

    public void triggerWakeUpAnimation() {
        AnimationHelper.triggerRestAnimation(amphithere, AnimationHelper.WAKE_UP);
    }

    public PlayState movementPredicate(AnimationState<Cindervane> state) {
        boolean aerialState = amphithere.isFlying() || amphithere.isTakeoff() || amphithere.isLanding() || amphithere.isHovering();

        if (amphithere.isDying()) {
            return PlayState.STOP;
        }
        if (FLEX.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(1);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, AnimationHelper.LANDED_TRANSITION_TICKS, LANDED)) {
            return PlayState.CONTINUE;
        }

        PlayState sleepPose = AnimationHelper.tryHandleRestPose(
                state, amphithere, IDLE, SLEEP, SIT, GROUND_TRANSITIONS.sleep(), GROUND_TRANSITIONS.sit(), false
        );
        if (sleepPose != null) {
            return sleepPose;
        }

        boolean inWater = amphithere.isInWater() || amphithere.isInWaterOrBubble();

        if (!aerialState && inWater) {
            state.getController().transitionLength(GROUND_TRANSITIONS.water());
            state.setAndContinue(SWIM);
            state.getController().setAnimationSpeed(1.0f);
            return PlayState.CONTINUE;
        }

        if (!aerialState && amphithere.isFallingForAnimation()) {
            state.getController().transitionLength(GROUND_TRANSITIONS.falling());
            state.setAndContinue(FALLING);
            state.getController().setAnimationSpeed(1.0f);
            return PlayState.CONTINUE;
        }

        if (aerialState) {
            return PlayState.STOP;
        }

        PlayState dance = AnimationHelper.tryHandleDance(state, amphithere, GROUND_TRANSITIONS.idle());
        if (dance != null) {
            state.getController().setAnimationSpeed(1.0f);
            return dance;
        }

        if (amphithere.isVehicle()) {
            int groundState = amphithere.getEffectiveGroundState();
            RawAnimation selected = groundState == 2 ? RUN : groundState == 1 ? WALK : IDLE;
            state.getController().transitionLength(selected == IDLE ? GROUND_TRANSITIONS.idle() : GROUND_TRANSITIONS.moving());
            if (state.getController() instanceof ChimeraGroundController<?> chimera && !amphithere.isBaby()) {
                selected = chimera.selectGait(selected, IDLE, WALK, RUN);
            }
            state.setAndContinue(selected);
            state.getController().setAnimationSpeed(1.0f);
            return PlayState.CONTINUE;
        }
        PlayState sitPose = AnimationHelper.tryHandleRestPose(
                state, amphithere, IDLE, null, SIT, 0, GROUND_TRANSITIONS.sit()
        );
        if (sitPose != null) {
            return sitPose;
        }

        state.getController().setAnimationSpeed(1.0f);

        return AnimationHelper.handleGroundMovement(
                state, amphithere, IDLE, WALK, RUN,
                GROUND_TRANSITIONS.moving(), GROUND_TRANSITIONS.idle()
        );
    }

    public PlayState flightPredicate(AnimationState<Cindervane> state) {
        return AnimationHelper.handleFlightLocomotion(state, FLIGHT_ANIMATIONS, FLIGHT_TRANSITIONS,
                false, false, current -> amphithere.getVisualFlightState(current.getPartialTick()));
    }
    public PlayState actionPredicate(AnimationState<Cindervane> state) {
        state.getController().transitionLength(ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
    public PlayState fastActionPredicate(AnimationState<Cindervane> state) {
        state.getController().transitionLength(FAST_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
}
