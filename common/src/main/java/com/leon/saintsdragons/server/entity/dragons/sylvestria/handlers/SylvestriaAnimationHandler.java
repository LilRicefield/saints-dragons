package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.chimera.GroundPoseMatcher;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;

public final class SylvestriaAnimationHandler {
    public static final String CLAW_TRIGGER = "clawing";
    public static final String AIR_CLAW_TRIGGER = "clawing_air";
    public static final String FLARE_TRIGGER = "feather_flare";
    public static final String AIR_FLARE_TRIGGER = "feather_flare_air";
    public static final String WARNING_TRIGGER = "warning";
    public static final String TONGUE_FLICK_TRIGGER = "tongue_flick";
    public static final GroundPoseMatcher GROUND_POSES = new GroundPoseMatcher(List.of(
            "heightController",
            "leftleg", "leftfemur", "leftknee", "leftfoot",
            "rightleg", "rightfemur", "rightknee", "rightfoot",
            "leftwing", "leftwingarm", "leftwingtip", "leftwingclaw",
            "rightwing", "rightwingarm", "rightwingtip", "rightwingclaw"));
    private static final RawAnimation WARNING = RawAnimation.begin().thenPlayAndHold("animation.sylvestria.warning");
    private static final RawAnimation FLARE = RawAnimation.begin().thenPlay("animation.sylvestria.feather_flare");
    private static final RawAnimation AIR_FLARE = RawAnimation.begin().thenPlay("animation.sylvestria.feather_flare_air");
    private static final RawAnimation CLAW = RawAnimation.begin().thenPlay("animation.sylvestria.clawing");
    private static final RawAnimation AIR_CLAW = RawAnimation.begin().thenPlay("animation.sylvestria.clawing_air");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.sylvestria.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.sylvestria.walk");
    private static final RawAnimation PROWL = RawAnimation.begin().thenLoop("animation.sylvestria.prowl");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.sylvestria.run");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.sylvestria.swim");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.sylvestria.sit");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.sylvestria.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.sylvestria.up");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.sylvestria.fall_asleep");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.sylvestria.sleep");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.sylvestria.wake_up");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("animation.sylvestria.takeoff");
    private static final RawAnimation LANDING = RawAnimation.begin().thenLoop("animation.sylvestria.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("animation.sylvestria.landed");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("animation.sylvestria.fly_glide");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("animation.sylvestria.glide_down");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("animation.sylvestria.fly_idle");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.sylvestria.flap");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("animation.sylvestria.sprint_flap");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS = new AnimationHelper.Animations(
            IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP, WAKE_UP, SWIM, null, null);
    private static final AnimationHelper.Animations PROWL_ANIMATIONS = new AnimationHelper.Animations(
            IDLE, PROWL, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP, WAKE_UP, SWIM, null, null);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 4, 4, 4, 4);
    private static final AnimationHelper.SpecialStates<Sylvestria> SPECIAL_STATES =
            new AnimationHelper.SpecialStates<>() {};
    private static final AnimationHelper.FlightAnimations FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(TAKEOFF, null, LANDING, GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightTransitions FLIGHT_TRANSITIONS =
            new AnimationHelper.FlightTransitions(1, 8, 6, 4, 6, 6, 3, 4);

    private final Sylvestria dragon;

    public SylvestriaAnimationHandler(Sylvestria dragon) {
        this.dragon = dragon;
    }

    public void setupMovementController(AnimationController<Sylvestria> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.register(controller, CLAW_TRIGGER, CLAW);
        AnimationHelper.register(controller, FLARE_TRIGGER, FLARE);
        AnimationHelper.register(controller, WARNING_TRIGGER, WARNING);
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
    }

    public void setupFlightController(AnimationController<Sylvestria> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.register(controller, AIR_CLAW_TRIGGER, AIR_CLAW);
        AnimationHelper.register(controller, AIR_FLARE_TRIGGER, AIR_FLARE);
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, null, null);
    }

    public void setupInteractionController(AnimationController<Sylvestria> controller) {
        controller.triggerableAnim(AnimationHelper.EAT,
                RawAnimation.begin().thenPlay("animation.sylvestria.eat"));
        controller.triggerableAnim("sylvestria_hurt",
                RawAnimation.begin().thenPlay("animation.sylvestria.hurt"));
        controller.triggerableAnim(AnimationHelper.DIE,
                RawAnimation.begin().thenPlayAndHold("animation.sylvestria.die"));
    }

    public void setupVocalController(AnimationController<Sylvestria> controller) {
        controller.triggerableAnim(TONGUE_FLICK_TRIGGER,
                RawAnimation.begin().thenPlay("animation.sylvestria.tongue_flick"));
    }

    public PlayState movementPredicate(AnimationState<Sylvestria> state) {
        if (dragon.isDying()) return PlayState.STOP;
        state.getController().setAnimationSpeed(1.0D);
        if (LANDED.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(AnimationHelper.LANDED_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (WARNING.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(SylvestriaStatProfile.Wild.WARN_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (FLARE.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(SylvestriaStatProfile.FeatherFlareAbility.TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, SylvestriaStatProfile.ClawAbility.TRANSITION_TICKS, CLAW)) {
            return PlayState.CONTINUE;
        }
        if (dragon.isGroundFeatherFlareLocked()) {
            state.getController().transitionLength(GROUND_TRANSITIONS.idle());
            AnimationHelper.setAndContinue(state, IDLE);
            return PlayState.CONTINUE;
        }
        return AnimationHelper.handleGrounded(state, dragon,
                !dragon.isBaby() && dragon.isProwling() ? PROWL_ANIMATIONS : GROUND_ANIMATIONS,
                GROUND_TRANSITIONS, SPECIAL_STATES);
    }

    public PlayState flightPredicate(AnimationState<Sylvestria> state) {
        if (dragon.isBaby() || dragon.isDying()) return PlayState.STOP;
        state.getController().setAnimationSpeed(1.0D);
        if (AIR_FLARE.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(SylvestriaStatProfile.FeatherFlareAbility.TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, SylvestriaStatProfile.ClawAbility.TRANSITION_TICKS, AIR_CLAW)) {
            return PlayState.CONTINUE;
        }
        return AnimationHelper.handleFlightLocomotion(state, FLIGHT_ANIMATIONS, FLIGHT_TRANSITIONS);
    }
}
