package com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers;

import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.DragonFlightAnimationController;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;


public record IgnivorusAnimationHandler(Ignivorus dragon) {
    public static final String MOVEMENT_CONTROLLER = AnimationHelper.MOVEMENT_CONTROLLER;
    public static final String FAST_ACTION_CONTROLLER = "ignivorusFastAction";
    public static final String ACTION_CONTROLLER = "ignivorusAction";
    public static final String SIT_CALLING = "sit_calling";
    public static final String SIT_YAWNING = "sit_yawning";


    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.ignivorus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.ignivorus.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.ignivorus.run");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("animation.ignivorus.take_off");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlay("animation.ignivorus.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("animation.ignivorus.landed");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("animation.ignivorus.glide");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("animation.ignivorus.glide_down");
    private static final RawAnimation FALLING = RawAnimation.begin().thenLoop("animation.ignivorus.falling");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.ignivorus.flap");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("animation.ignivorus.sprint_flap");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("animation.ignivorus.fly_idle");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.ignivorus.sit");
    private static final RawAnimation SIT_CALLING_ANIMATION = RawAnimation.begin().thenPlay("animation.ignivorus.sit_calling");
    private static final RawAnimation SIT_YAWNING_ANIMATION = RawAnimation.begin().thenPlay("animation.ignivorus.sit_yawning");
    private static final RawAnimation FLEX = RawAnimation.begin().thenPlay("animation.ignivorus.flex");
    private static final RawAnimation FLEX2 = RawAnimation.begin().thenPlay("animation.ignivorus.flex2");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.ignivorus.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.ignivorus.up");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.ignivorus.fall_asleep");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.ignivorus.wake_up");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.ignivorus.swim");
    private static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("animation.ignivorus.stunned");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.ignivorus.sleep");
    private static final RawAnimation BULLDOZER_ENTER = RawAnimation.begin().thenPlayAndHold("animation.ignivorus.bulldozer_enter");
    private static final RawAnimation BULLDOZER_EXIT = RawAnimation.begin().thenPlayAndHold("animation.ignivorus.bulldozer_exit");
    private static final int BULLDOZE_TRANSITION_TICKS = IgnivorusStatProfile.CataclysmicChargeAbility.ANIMATION_TRANSITION_TICKS;
    private static final RawAnimation BULLDOZER_IDLE = RawAnimation.begin().thenLoop("animation.ignivorus.bulldozer_idle");
    private static final RawAnimation BULLDOZING = RawAnimation.begin().thenLoop("animation.ignivorus.bulldozing");
    private static final RawAnimation PHASE2_IDLE = RawAnimation.begin().thenLoop("animation.ignivorus.phase2_idle");
    private static final RawAnimation PHASE2_WALK = RawAnimation.begin().thenLoop("animation.ignivorus.phase2_walk");
    private static final RawAnimation PHASE2_RUN = RawAnimation.begin().thenLoop("animation.ignivorus.phase2_run");
    private static final RawAnimation PHASE2_TAKEOFF = RawAnimation.begin().thenPlay("animation.ignivorus.phase2_takeoff");
    private static final RawAnimation PHASE2_LANDED = RawAnimation.begin().thenPlay("animation.ignivorus.phase2_landed");
    private static final RawAnimation PHASE2_ULTIMATE = RawAnimation.begin().thenPlay("animation.ignivorus.phase2_ultimate");
    private static final RawAnimation LEAP_TAKEOFF = RawAnimation.begin().thenPlay("animation.ignivorus.ignivorus_leap");
    private static final RawAnimation WING_SWIPE_LEFT = RawAnimation.begin().thenPlay("animation.ignivorus.wing_swipe_left");
    private static final RawAnimation WING_SWIPE_RIGHT = RawAnimation.begin().thenPlay("animation.ignivorus.wing_swipe_right");
    private static final RawAnimation SKYFALL = RawAnimation.begin().thenPlay("animation.ignivorus.skyfall");
    private static final RawAnimation SKYFALL_PHASE2 = RawAnimation.begin().thenPlay("animation.ignivorus.skyfall_phase2");
    private static final RawAnimation SKYFALL_AIR = RawAnimation.begin().thenPlay("animation.ignivorus.skyfall_air");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS =
            new AnimationHelper.Animations(IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP, WAKE_UP, SWIM, STUNNED, FALLING);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 2, 4, 4, 4);
    private static final AnimationHelper.FlightAnimations FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(TAKEOFF, null, LANDING, GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightAnimations PHASE2_FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(PHASE2_TAKEOFF, null, LANDING, GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightTransitions FLIGHT_TRANSITIONS =
            new AnimationHelper.FlightTransitions(IgnivorusStatProfile.FlightAnimation.TAKEOFF_TRANSITION_TICKS,
                    12, 6, 3, 6, 4, 3, 2);
    private static final int ACTION_TRANSITION_TICKS = 4;
    private static final int FAST_ACTION_TRANSITION_TICKS = 1;
    private static final int FAST_MOVEMENT_TRANSITION_TICKS = 1;
    private static final int SKYFALL_RETURN_TRANSITION_TICKS = 3;

    public void triggerSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.SIT_DOWN);
    }

    public void triggerSitUpAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.SIT_UP);
    }

    public void triggerFallAsleepAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.FALL_ASLEEP);
    }

    public void triggerWakeUpAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.WAKE_UP);
    }

    public void triggerBulldozeEnterAnimation() {
        dragon.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "bulldozer_enter");
    }

    public void triggerBulldozeExitAnimation() {
        dragon.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "bulldozer_exit");
    }

    public void triggerPhase2EnterAnimation() {
        dragon.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "phase2_enter");
    }

    public void triggerPhase2ExitAnimation() {
        dragon.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "phase2_exit");
    }

    public void triggerLeapImpactAnimation() {
        dragon.triggerHitboxAnimation(MOVEMENT_CONTROLLER, "leap_impact");
    }

    public void setupActionController(AnimationController<Ignivorus> controller) {
        controller.triggerableAnim("bite",
            RawAnimation.begin().thenPlay("animation.ignivorus.bite"));
        controller.triggerableAnim("roar",
            RawAnimation.begin().thenPlay("animation.ignivorus.roar"));
        controller.triggerableAnim("fire_breath_start",
                RawAnimation.begin().thenPlay("animation.ignivorus.fire_breath_start"));
        controller.triggerableAnim("fire_breathing",
                RawAnimation.begin().thenLoop("animation.ignivorus.fire_breathing"));
        controller.triggerableAnim("fire_breath_stop",
                RawAnimation.begin().thenPlay("animation.ignivorus.fire_breath_end"));
    }

    public static String skyfallTrigger(boolean airborne, boolean phase2) {
        if (airborne) return "skyfall_air";
        return phase2 ? "skyfall_phase2" : "skyfall";
    }

    public void setupMovementController(AnimationController<Ignivorus> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        AnimationHelper.register(controller, SIT_CALLING, SIT_CALLING_ANIMATION);
        AnimationHelper.register(controller, SIT_YAWNING, SIT_YAWNING_ANIMATION);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
        AnimationHelper.register(controller, AnimationHelper.PHASE2_LANDED, PHASE2_LANDED);
        controller.triggerableAnim("phase2_enter",
                RawAnimation.begin().thenPlay("animation.ignivorus.phase2_enter"));
        controller.triggerableAnim("phase2_exit",
                RawAnimation.begin().thenPlay("animation.ignivorus.phase2_exit"));
        controller.triggerableAnim("body_slam",
                RawAnimation.begin().thenPlay("animation.ignivorus.body_slam"));
        controller.triggerableAnim("wing_swipe_left", WING_SWIPE_LEFT);
        controller.triggerableAnim("wing_swipe_right", WING_SWIPE_RIGHT);
        controller.triggerableAnim("bulldozer_enter", BULLDOZER_ENTER);
        controller.triggerableAnim("bulldozer_exit", BULLDOZER_EXIT);
        controller.triggerableAnim("stomp_left",
                RawAnimation.begin().thenPlay("animation.ignivorus.ignivorus_stomp_left"));
        controller.triggerableAnim("stomp_right",
                RawAnimation.begin().thenPlay("animation.ignivorus.ignivorus_stomp_right"));
        controller.triggerableAnim("leap_impact",
                RawAnimation.begin().thenPlay("animation.ignivorus.ignivorus_impact"));
        controller.triggerableAnim("ultimate_start",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_start"));
        controller.triggerableAnim("skyfall", SKYFALL);
        controller.triggerableAnim("skyfall_phase2", SKYFALL_PHASE2);
        if (controller instanceof EntityAnimationController<?> entityController) {
            entityController.setRotationReturnTransition(BULLDOZER_ENTER, BULLDOZE_TRANSITION_TICKS);
            entityController.setRotationReturnTransition(BULLDOZER_EXIT, BULLDOZE_TRANSITION_TICKS);
            entityController.setRotationReturnTransition(SKYFALL, SKYFALL_RETURN_TRANSITION_TICKS);
            entityController.setRotationReturnTransition(SKYFALL_PHASE2, SKYFALL_RETURN_TRANSITION_TICKS);
        }
        controller.triggerableAnim("ultimate",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate"));
        controller.triggerableAnim("ultimate_end",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_end"));
        controller.triggerableAnim("ultimate_end_to_phase_2",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_end_to_phase_2"));
        controller.triggerableAnim("phase2_ultimate", PHASE2_ULTIMATE);
        controller.triggerableAnim("ignivorus_flex", FLEX);
        controller.triggerableAnim("ignivorus_flex2", FLEX2);
    }

    public void setupInteractionController(AnimationController<Ignivorus> controller) {
        controller.triggerableAnim("ignivorus_hurt",
                RawAnimation.begin().thenPlay("animation.ignivorus.hurt"));
        controller.triggerableAnim(AnimationHelper.DIE,
                RawAnimation.begin().thenPlay("animation.ignivorus.die"));
        controller.triggerableAnim(AnimationHelper.EAT,
                RawAnimation.begin().thenPlay("animation.ignivorus.eat"));
    }

    public void setupFlightController(AnimationController<Ignivorus> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerFlight(controller, "skyfall_air", SKYFALL_AIR);
        if (controller instanceof DragonFlightAnimationController<?> flightController) {
            flightController.setReturnTransitionTicks(SKYFALL_AIR, SKYFALL_RETURN_TRANSITION_TICKS);
        }
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, null, null);
        AnimationHelper.registerFlight(controller, AnimationHelper.PHASE2_TAKEOFF, PHASE2_TAKEOFF);
        AnimationHelper.registerFlight(controller, "ultimate_start_air",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_start_air"));
        AnimationHelper.registerFlight(controller, "ultimate_air",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_air"));
        AnimationHelper.registerFlight(controller, "ultimate_end_air",
                RawAnimation.begin().thenPlay("animation.ignivorus.ultimate_end_air"));
    }

    public void setupFastActionController(AnimationController<Ignivorus> controller) {
        controller.triggerableAnim("fireball_level1_charge_ground",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level1_charge_ground"));
        controller.triggerableAnim("fireball_level1_shoot_ground",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level1_shoots_ground"));
        controller.triggerableAnim("fireball_level2_charge_ground",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level2_charge_ground"));
        controller.triggerableAnim("fireball_level2_shoot_ground",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level2_shoots_ground"));
        controller.triggerableAnim("fireball_level3_charge_ground",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level3_charge_ground"));
        controller.triggerableAnim("fireball_level3_shoot_ground",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level3_shoots_ground"));
        controller.triggerableAnim("fireball_level1_charge",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level1_charge"));
        controller.triggerableAnim("fireball_level2_charge",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level2_charge"));
        controller.triggerableAnim("fireball_level3_charge",
                RawAnimation.begin().thenPlayAndHold("animation.ignivorus.fireball_level3_charge"));
        controller.triggerableAnim("fireball_level1_shoot",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level1_shoots"));
        controller.triggerableAnim("fireball_level2_shoot",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level2_shoots"));
        controller.triggerableAnim("fireball_level3_shoot",
                RawAnimation.begin().thenPlay("animation.ignivorus.fireball_level3_shoots"));
    }

    public PlayState movementPredicate(AnimationState<Ignivorus> state) {
        RawAnimation triggered = state.getController().getTriggeredAnimation();
        if (!dragon.isDying() && (SKYFALL.equals(triggered) || SKYFALL_PHASE2.equals(triggered))) {
            state.getController().transitionLength(GROUND_TRANSITIONS.idle());
            return PlayState.CONTINUE;
        }
        if (SIT_CALLING_ANIMATION.equals(triggered) || SIT_YAWNING_ANIMATION.equals(triggered)) {
            state.getController().transitionLength(0);
            return dragon.canPlaySitIdleVocal() ? PlayState.CONTINUE : PlayState.STOP;
        }
        if (!dragon.isDying() && (BULLDOZER_ENTER.equals(triggered) || BULLDOZER_EXIT.equals(triggered))) {
            return playBulldozerTransition(state.getController(), dragon.areRiderControlsLocked());
        }
        if (!dragon.isDying() && (WING_SWIPE_LEFT.equals(triggered) || WING_SWIPE_RIGHT.equals(triggered)
                || FLEX.equals(triggered) || FLEX2.equals(triggered))) {
            state.getController().transitionLength(FAST_MOVEMENT_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        return selectMovementAnimation(state);
    }

    static PlayState playBulldozerTransition(AnimationController<?> controller, boolean controlsLocked) {
        controller.transitionLength(BULLDOZE_TRANSITION_TICKS);
        // PAUSED is GeckoLib's held last frame. STOP here releases the trigger and
        // evaluates locomotion again in the same update, with the outgoing pose intact.
        return controller.getAnimationState() == AnimationController.State.PAUSED && !controlsLocked
                ? PlayState.STOP : PlayState.CONTINUE;
    }

    private PlayState selectMovementAnimation(AnimationState<Ignivorus> state) {
        var controller = state.getController();
        boolean aerialState = dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();

        if (dragon.isDying()) {
            return PlayState.STOP;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, AnimationHelper.LANDED_TRANSITION_TICKS,
                LANDED, PHASE2_LANDED)) {
            return PlayState.CONTINUE;
        }

        if (dragon.isTamingStunned()) {
            controller.transitionLength(GROUND_TRANSITIONS.idle());
            AnimationHelper.setAndContinue(state, STUNNED);
            return PlayState.CONTINUE;
        }

        if (dragon.isSkyfallIdlePause()) {
            controller.transitionLength(SKYFALL_RETURN_TRANSITION_TICKS);
            return state.setAndContinue(IDLE);
        }

        if (dragon.areRiderControlsLocked()) {
            if (!aerialState && dragon.isBulldozing()) {
                controller.transitionLength(BULLDOZE_TRANSITION_TICKS);
                return state.setAndContinue(BULLDOZER_IDLE);
            }
            return PlayState.STOP;
        }

        if (dragon.isTakeoff()) {
            return PlayState.STOP;
        }

        PlayState restPose = AnimationHelper.tryHandleRestPose(
                state, dragon, dragon.isPhase2Active() ? PHASE2_IDLE : IDLE,
                SLEEP, SIT, GROUND_TRANSITIONS.sleep(), GROUND_TRANSITIONS.sit(), !aerialState
        );
        if (restPose != null) {
            return restPose;
        }

        if (dragon.isLeaping() || dragon.getLeapAnimState() != 0) {
            controller.transitionLength(GROUND_TRANSITIONS.bodyTransition());
            AnimationHelper.setAndContinue(state, LEAP_TAKEOFF);
            return PlayState.CONTINUE;
        }

        if (!aerialState && dragon.getEntityData().get(Ignivorus.DATA_BULLDOZING)) {
            float riderForward = dragon.getEntityData().get(Ignivorus.DATA_RIDER_FORWARD);
            float riderStrafe = dragon.getEntityData().get(Ignivorus.DATA_RIDER_STRAFE);
            boolean isMoving = dragon.isVehicle() ? Math.abs(riderForward) > 0.01f || Math.abs(riderStrafe) > 0.01f
                    : dragon.getGroundMoveState() != 0;
            controller.transitionLength(BULLDOZE_TRANSITION_TICKS);
            AnimationHelper.setAndContinue(state, isMoving ? BULLDOZING : BULLDOZER_IDLE);
            return PlayState.CONTINUE;
        }

        if (!aerialState && dragon.isInWaterOrBubble()) {
            controller.transitionLength(GROUND_TRANSITIONS.water());
            AnimationHelper.setAndContinue(state, SWIM);
            return PlayState.CONTINUE;
        }

        if (!aerialState && dragon.getEntityData().get(Ignivorus.DATA_PHASE2)) {
            if (dragon.isVehicle()) {
                float riderForward = dragon.getEntityData().get(Ignivorus.DATA_RIDER_FORWARD);
                float riderStrafe = dragon.getEntityData().get(Ignivorus.DATA_RIDER_STRAFE);
                boolean isMoving = Math.abs(riderForward) > 0.01f || Math.abs(riderStrafe) > 0.01f;

                if (isMoving) {
                    boolean isRunning = dragon.getEntityData().get(Ignivorus.DATA_ACCELERATING);
                    controller.transitionLength(GROUND_TRANSITIONS.moving());
                    AnimationHelper.setAndContinue(state, isRunning ? PHASE2_RUN : PHASE2_WALK);
                } else {
                    controller.transitionLength(GROUND_TRANSITIONS.idle());
                    AnimationHelper.setAndContinue(state, PHASE2_IDLE);
                }
            } else {
                int groundState = dragon.getEntityData().get(Ignivorus.DATA_GROUND_MOVE_STATE);
                switch (groundState) {
                    case 2 -> {
                        controller.transitionLength(GROUND_TRANSITIONS.moving());
                        AnimationHelper.setAndContinue(state, PHASE2_RUN);
                    }
                    case 1 -> {
                        controller.transitionLength(GROUND_TRANSITIONS.moving());
                        AnimationHelper.setAndContinue(state, PHASE2_WALK);
                    }
                    default -> {
                        controller.transitionLength(GROUND_TRANSITIONS.idle());
                        AnimationHelper.setAndContinue(state, PHASE2_IDLE);
                    }
                }
            }
            return PlayState.CONTINUE;
        }

        if (!aerialState && dragon.isVehicle()) {
            float riderForward = dragon.getEntityData().get(Ignivorus.DATA_RIDER_FORWARD);
            float riderStrafe = dragon.getEntityData().get(Ignivorus.DATA_RIDER_STRAFE);
            boolean isMoving = Math.abs(riderForward) > 0.01f || Math.abs(riderStrafe) > 0.01f;
            if (isMoving) {
                boolean isRunning = dragon.getEntityData().get(Ignivorus.DATA_ACCELERATING);
                controller.transitionLength(GROUND_TRANSITIONS.moving());
                AnimationHelper.setAndContinue(state, isRunning ? RUN : WALK);
            } else {
                controller.transitionLength(GROUND_TRANSITIONS.idle());
                AnimationHelper.setAndContinue(state, IDLE);
            }
            return PlayState.CONTINUE;
        }

        if (!aerialState && dragon.isFallingForAnimation()) {
            controller.transitionLength(GROUND_TRANSITIONS.falling());
            AnimationHelper.setAndContinue(state, FALLING);
            return PlayState.CONTINUE;
        }

        if (aerialState) {
            return PlayState.STOP;
        }

        PlayState dance = AnimationHelper.tryHandleDance(state, dragon, GROUND_TRANSITIONS.idle());
        if (dance != null) {
            return dance;
        }

        int groundState = dragon.getEntityData().get(Ignivorus.DATA_GROUND_MOVE_STATE);
        switch (groundState) {
            case 2 -> {
                controller.transitionLength(GROUND_TRANSITIONS.moving());
                AnimationHelper.setAndContinue(state, RUN);
            }
            case 1 -> {
                controller.transitionLength(GROUND_TRANSITIONS.moving());
                AnimationHelper.setAndContinue(state, WALK);
            }
            default -> {
                controller.transitionLength(GROUND_TRANSITIONS.idle());
                AnimationHelper.setAndContinue(state, IDLE);
            }
        }
        return PlayState.CONTINUE;
    }
    public PlayState flightPredicate(AnimationState<Ignivorus> state) {
        int transitionTicks = state.getController().getTriggeredAnimation() == SKYFALL_AIR
                ? 1 : FLIGHT_TRANSITIONS.takeoff();
        if (AnimationHelper.holdTriggeredAnimation(state, transitionTicks, TAKEOFF, PHASE2_TAKEOFF, SKYFALL_AIR)) {
            return PlayState.CONTINUE;
        }
        return selectFlightAnimation(state);
    }

    private PlayState selectFlightAnimation(AnimationState<Ignivorus> state) {
        return AnimationHelper.handleFlightLocomotion(state,
                dragon.isTakeoff() && dragon.isPhase2Active() ? PHASE2_FLIGHT_ANIMATIONS : FLIGHT_ANIMATIONS,
                FLIGHT_TRANSITIONS, dragon.isTamingStunned(), false,
                current -> dragon.getVisualFlightState(current.getPartialTick()));
    }

    public PlayState actionPredicate(AnimationState<Ignivorus> state) {
        state.getController().transitionLength(ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }

    public PlayState fastActionPredicate(AnimationState<Ignivorus> state) {
        state.getController().transitionLength(FAST_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
}
