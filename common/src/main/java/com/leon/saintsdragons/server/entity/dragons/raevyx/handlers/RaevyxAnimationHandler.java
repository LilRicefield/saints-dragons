package com.leon.saintsdragons.server.entity.dragons.raevyx.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.DragonFlightAnimationController;
import com.leon.saintsdragons.server.entity.component.DragonSeatedIdleComponent;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

public record RaevyxAnimationHandler(Raevyx wyvern) {
    public static final String MOVEMENT_CONTROLLER = AnimationHelper.MOVEMENT_CONTROLLER;
    public static final String FAST_ACTION_CONTROLLER = "raevyxFastAction";
    public static final String ACTION_CONTROLLER = "raevyxAction";
    private static final String DODGE_AIR_LEFT = "dodge_air_left";
    private static final String DODGE_AIR_RIGHT = "dodge_air_right";
    public static final String SIT_IDLE_TRIGGER = "sit_idle";
    public static final String SIT_YAWN_TRIGGER = "sit_yawn";
    public static final String SELF_GROOM_TRIGGER = "sit_self_groom";

    private static final RawAnimation GROUND_IDLE = RawAnimation.begin().thenLoop("animation.raevyx.idle");
    private static final RawAnimation GROUND_WALK = RawAnimation.begin().thenLoop("animation.raevyx.walk");
    private static final RawAnimation GROUND_RUN = RawAnimation.begin().thenLoop("animation.raevyx.run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.raevyx.sit");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("animation.raevyx.takeoff");
    private static final RawAnimation RIDER_TAKEOFF = RawAnimation.begin().thenPlay("animation.raevyx.rider_takeoff");
    private static final RawAnimation FLY_GLIDE = RawAnimation.begin().thenLoop("animation.raevyx.fly_glide");
    private static final RawAnimation FALLING = RawAnimation.begin().thenLoop("animation.raevyx.falling");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("animation.raevyx.glide_down");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.raevyx.flap");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("animation.raevyx.fly_idle");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("animation.raevyx.sprint_flap");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlay("animation.raevyx.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("animation.raevyx.landed");
    private static final RawAnimation GROUND_REND = RawAnimation.begin().thenPlay("animation.raevyx.ground_rend");
    private static final RawAnimation FLEX = RawAnimation.begin().thenPlay("animation.raevyx.flex");
    private static final RawAnimation DASH_FORWARD_RIGHT = RawAnimation.begin().thenPlay("animation.raevyx.dash_forward_right");
    private static final RawAnimation DASH_FORWARD_LEFT = RawAnimation.begin().thenPlay("animation.raevyx.dash_forward_left");
    private static final RawAnimation DODGE_LEFT = RawAnimation.begin().thenPlay("animation.raevyx.dodge_left");
    private static final RawAnimation DODGE_RIGHT = RawAnimation.begin().thenPlay("animation.raevyx.dodge_right");
    private static final RawAnimation DASH_BACKWARD = RawAnimation.begin().thenPlay("animation.raevyx.dash_backward");
    private static final RawAnimation AIR_DODGE_LEFT = RawAnimation.begin().thenPlay("animation.raevyx.dodge_air_left");
    private static final RawAnimation AIR_DODGE_RIGHT = RawAnimation.begin().thenPlay("animation.raevyx.dodge_air_right");
    private static final RawAnimation SUMMON_STORM_AIR = RawAnimation.begin().thenPlay("animation.raevyx.summon_storm_air");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.raevyx.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.raevyx.up");
    private static final RawAnimation SIT_IDLE = RawAnimation.begin().thenPlay("animation.raevyx.sit_idle");
    private static final RawAnimation SIT_YAWN = RawAnimation.begin().thenPlay("animation.raevyx.sit_yawn");
    private static final RawAnimation SELF_GROOM = RawAnimation.begin().thenPlay("animation.raevyx.sit_self_groom");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.raevyx.fall_asleep");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.raevyx.wake_up");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.raevyx.swim");
    private static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("animation.raevyx.stunned");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.raevyx.sleep");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS =
            new AnimationHelper.Animations(
                    GROUND_IDLE,
                    GROUND_WALK,
                    GROUND_RUN,
                    SIT,
                    SIT_DOWN,
                    SIT_UP,
                    FALL_ASLEEP,
                    SLEEP,
                    WAKE_UP,
                    SWIM,
                    STUNNED,
                    FALLING
            );
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 4, 4, 4, 4);
    private static final AnimationHelper.FlightAnimations FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(TAKEOFF, RIDER_TAKEOFF, LANDING, FLY_GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightTransitions FLIGHT_TRANSITIONS =
            new AnimationHelper.FlightTransitions(1, 12, 6, 3, 6, 4, 3, 1);
    private static final int ACTION_TRANSITION_TICKS = 3;
    private static final int FAST_ACTION_TRANSITION_TICKS = 1;
    private static final int FAST_MOVEMENT_TRANSITION_TICKS = 1;
    private static final int GROUND_REND_TRANSITION_TICKS = 1;
    private static final int DASH_DODGE_TRANSITION_TICKS = 2;
    private static final int SUMMON_STORM_AIR_TRANSITION_TICKS = RaevyxStatProfile.TempestAscendantAbility.AIR_TRANSITION_TICKS;

    public void triggerSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(wyvern, AnimationHelper.SIT_DOWN);
    }

    public void triggerSitUpAnimation() {
        AnimationHelper.triggerRestAnimation(wyvern, AnimationHelper.SIT_UP);
    }

    public void triggerFallAsleepAnimation() {
        AnimationHelper.triggerRestAnimation(wyvern, AnimationHelper.FALL_ASLEEP);
    }

    public void triggerWakeUpAnimation() {
        AnimationHelper.triggerRestAnimation(wyvern, AnimationHelper.WAKE_UP);
    }

    public void triggerDodgeLeftAnimation() {
        wyvern.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "dodge_left");
        if (!wyvern.level().isClientSide) {
            wyvern.getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DODGE.get(), 1.6f, 1.0f, 39);
        }
    }

    public void triggerDodgeRightAnimation() {
        wyvern.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "dodge_right");
        if (!wyvern.level().isClientSide) {
            wyvern.getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DODGE.get(), 1.6f, 1.0f, 39);
        }
    }

    public void triggerDodgeBackwardAnimation() {
        wyvern.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "dash_backward");
        if (!wyvern.level().isClientSide) {
            wyvern.getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DODGE.get(), 1.6f, 1.0f, 39);
        }
    }

    public void triggerDodgeAirLeftAnimation() {
        wyvern.triggerHitboxAnimation(AnimationHelper.FLIGHT_CONTROLLER, DODGE_AIR_LEFT);
        if (!wyvern.level().isClientSide) {
            wyvern.getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DODGE_AIR.get(), 1.6f, 1.0f, 34);
        }
    }

    public void triggerDodgeAirRightAnimation() {
        wyvern.triggerHitboxAnimation(AnimationHelper.FLIGHT_CONTROLLER, DODGE_AIR_RIGHT);
        if (!wyvern.level().isClientSide) {
            wyvern.getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DODGE_AIR.get(), 1.6f, 1.0f, 34);
        }
    }

    public void setupFlightController(AnimationController<Raevyx> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, RIDER_TAKEOFF, null);
        AnimationHelper.registerFlight(controller, DODGE_AIR_LEFT, AIR_DODGE_LEFT);
        AnimationHelper.registerFlight(controller, DODGE_AIR_RIGHT, AIR_DODGE_RIGHT);
        AnimationHelper.registerFlight(controller, "summon_storm_air", SUMMON_STORM_AIR);
        if (controller instanceof DragonFlightAnimationController<?> flightController) {
            flightController.setReturnTransitionTicks(SUMMON_STORM_AIR, SUMMON_STORM_AIR_TRANSITION_TICKS);
        }
    }

    public void setupMovementController(AnimationController<Raevyx> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
        controller.triggerableAnim("dodge_left", DODGE_LEFT);
        controller.triggerableAnim("dodge_right", DODGE_RIGHT);
        controller.triggerableAnim("dash_backward", DASH_BACKWARD);
        controller.triggerableAnim("ground_rend", GROUND_REND);
        controller.triggerableAnim(SIT_IDLE_TRIGGER, SIT_IDLE);
        controller.triggerableAnim(SIT_YAWN_TRIGGER, SIT_YAWN);
        controller.triggerableAnim(SELF_GROOM_TRIGGER, SELF_GROOM);
        registerVocalTriggers(controller, MOVEMENT_CONTROLLER);
    }

    public void setupActionController(AnimationController<Raevyx> controller) {
        controller.triggerableAnim("summon_storm",
                RawAnimation.begin().thenPlay("animation.raevyx.summon_storm"));
    }

    public void setupFastActionController(AnimationController<Raevyx> controller) {
        registerVocalTriggers(controller, FAST_ACTION_CONTROLLER);
        controller.triggerableAnim("lightning_bite",
                RawAnimation.begin().thenPlay("animation.raevyx.lightning_bite"));
        controller.triggerableAnim("horn_gore",
                RawAnimation.begin().thenPlay("animation.raevyx.horn_gore"));
        controller.triggerableAnim("lightning_beam_start",
                RawAnimation.begin().thenPlay("animation.raevyx.lightning_beam_start"));
        controller.triggerableAnim("lightning_beaming",
                RawAnimation.begin().thenLoop("animation.raevyx.lightning_beaming"));
        controller.triggerableAnim("lightning_beam_stop",
                RawAnimation.begin().thenPlay("animation.raevyx.lightning_beam_stop"));
    }

    public void setupInteractionController(AnimationController<Raevyx> controller) {
        controller.triggerableAnim("raevyx_hurt",
                RawAnimation.begin().thenPlay("animation.raevyx.hurt"));
        controller.triggerableAnim("die",
                RawAnimation.begin().thenPlay("animation.raevyx.die"));
        controller.triggerableAnim(AnimationHelper.EAT,
                RawAnimation.begin().thenPlay("animation.raevyx.eat"));
    }

    public PlayState movementPredicate(AnimationState<Raevyx> state) {
        if (wyvern.isDying()) {
            return PlayState.STOP;
        }
        RawAnimation triggered = state.getController().getTriggeredAnimation();
        if (SIT_IDLE.equals(triggered) || SIT_YAWN.equals(triggered) || SELF_GROOM.equals(triggered)) {
            state.getController().transitionLength(DragonSeatedIdleComponent.TRANSITION_TICKS);
            return wyvern.canPlaySeatedIdle() ? PlayState.CONTINUE : PlayState.STOP;
        }
        if (GROUND_REND.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(GROUND_REND_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (LANDED.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(AnimationHelper.LANDED_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, FAST_MOVEMENT_TRANSITION_TICKS,
                DODGE_LEFT, DODGE_RIGHT, DASH_BACKWARD, FLEX)) {
            return PlayState.CONTINUE;
        }
        return AnimationHelper.handleGrounded(state, wyvern, GROUND_ANIMATIONS, GROUND_TRANSITIONS, RaevyxGroundStates.INSTANCE);
    }

    private enum RaevyxGroundStates implements AnimationHelper.SpecialStates<Raevyx> {
        INSTANCE;

        @Override
        public boolean tamingStunned(Raevyx dragon) {
            return dragon.isTamingStunned();
        }

        @Override
        public boolean falling(Raevyx dragon) {
            return dragon.isFallingForAnimation();
        }

        @Override
        public PlayState handle(AnimationState<Raevyx> state,
                                Raevyx dragon,
                                AnimationHelper.Animations animations,
                                AnimationHelper.Transitions transitions) {
            if (dragon.isBaby()) {
                return null;
            }
            if (dragon.isDodging()) {
                return PlayState.STOP;
            }
            if (dragon.isGroundRending()) {
                state.getController().transitionLength(transitions.idle());
                AnimationHelper.setAndContinue(state, animations.idle());
                return PlayState.CONTINUE;
            }
            if (dragon.isDashing()) {
                state.getController().transitionLength(DASH_DODGE_TRANSITION_TICKS);
                state.setAndContinue(dragon.wasLastDashRight() ? DASH_FORWARD_LEFT : DASH_FORWARD_RIGHT);
                return PlayState.CONTINUE;
            }
            return null;
        }
    }

    public PlayState flightPredicate(AnimationState<Raevyx> state) {
        if (SUMMON_STORM_AIR.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(SUMMON_STORM_AIR_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, DASH_DODGE_TRANSITION_TICKS,
                AIR_DODGE_LEFT, AIR_DODGE_RIGHT)) {
            return PlayState.CONTINUE;
        }
        return AnimationHelper.handleFlightLocomotion(state, FLIGHT_ANIMATIONS, FLIGHT_TRANSITIONS,
                wyvern.isTamingStunned(), wyvern.getControllingPassenger() != null,
                current -> {
                    boolean inverted = wyvern.isInvertedFlightGlide(current.getPartialTick());
                    var visualState = wyvern.getVisualFlightState(current.getPartialTick());
                    return inverted ? DragonFlightStateEvaluator.VisualState.GLIDE : visualState;
                });
    }

    public PlayState raevyxActionPredicate(AnimationState<Raevyx> state) {
        state.getController().transitionLength(ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }

    public PlayState raevyxFastActionPredicate(AnimationState<Raevyx> state) {
        state.getController().transitionLength(FAST_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }

    private void registerVocalTriggers(AnimationController<Raevyx> controller, String controllerName) {
        wyvern.getVocalEntries().forEach((key, entry) -> {
            if (!controllerName.equals(entry.controllerId())) {
                return;
            }
            if (entry.animationId() != null && !entry.animationId().isEmpty()) {
                controller.triggerableAnim(key, RawAnimation.begin().thenPlay(entry.animationId()));
            }
        });
    }
}
