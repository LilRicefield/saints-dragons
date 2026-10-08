package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class SylvestriaAnimationHandler {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("sylvestria.animation.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("sylvestria.animation.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("sylvestria.animation.run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sylvestria.animation.sit");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("sylvestria.animation.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("sylvestria.animation.up");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("sylvestria.animation.takeoff");
    private static final RawAnimation LANDING = RawAnimation.begin().thenLoop("sylvestria.animation.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("sylvestria.animation.landed");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("sylvestria.animation.fly_glide");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("sylvestria.animation.glide_down");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("sylvestria.animation.fly_idle");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("sylvestria.animation.flap");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("sylvestria.animation.sprint_flap");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS = new AnimationHelper.Animations(
            IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, null, null, null, IDLE, null, null);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(4, 4, 4, 4, 4, 4, 4, 4);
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
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
    }

    public void setupFlightController(AnimationController<Sylvestria> controller) {
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, null, null);
    }

    public PlayState movementPredicate(AnimationState<Sylvestria> state) {
        state.getController().setAnimationSpeed(1.0D);
        return AnimationHelper.handleGrounded(state, dragon, GROUND_ANIMATIONS, GROUND_TRANSITIONS, SPECIAL_STATES);
    }

    public PlayState flightPredicate(AnimationState<Sylvestria> state) {
        return AnimationHelper.handleFlightLocomotion(state, FLIGHT_ANIMATIONS, FLIGHT_TRANSITIONS);
    }
}
