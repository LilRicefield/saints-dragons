package com.leon.saintsdragons.server.entity.dragons.volitans.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;
import com.leon.saintsdragons.server.entity.component.DragonSeatedIdleComponent;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import com.leon.saintsdragons.util.animation.chimera.GroundPoseMatcher;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;

public final class VolitansAnimationHandler {
    public static final String MOVEMENT_CONTROLLER = AnimationHelper.MOVEMENT_CONTROLLER;
    public static final String FAST_ACTION_CONTROLLER = "volitansFastAction";
    public static final String ACTION_CONTROLLER = "volitansAction";
    public static final String AIR_ACTION_CONTROLLER = "volitansAirAction";
    public static final int MOVEMENT_TRIGGER_TRANSITION_TICKS = 2;
    public static final GroundPoseMatcher GROUND_POSES = new GroundPoseMatcher(List.of(
            "heightController", "secondbody", "thirdbody",
            "leftouterleg", "leftfrontknee", "leftfrontfeet",
            "rightouterleg", "rightfrontknee", "rightfrontfeet",
            "leftbackleg", "leftknee", "leftankle", "leftfoot",
            "rightbackleg", "rightknee", "rightankle", "rightfoot"));
    public static final String SIT_IDLE_TRIGGER = "sit_idle";
    public static final String SIT_YAWN_TRIGGER = "sit_yawn";
    public static final String SELF_GROOM_TRIGGER = "sit_self_groom";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.volitans.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.volitans.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.volitans.run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.volitans.sit");
    private static final RawAnimation SIT_IDLE = RawAnimation.begin().thenPlay("animation.volitans.sit_idle");
    private static final RawAnimation SIT_YAWN = RawAnimation.begin().thenPlay("animation.volitans.sit_yawn");
    private static final RawAnimation SELF_GROOM = RawAnimation.begin().thenPlay("animation.volitans.sit_self_groom");
    private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlay("animation.volitans.down");
    private static final RawAnimation SIT_UP = RawAnimation.begin().thenPlay("animation.volitans.up");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.volitans.flap");
    private static final RawAnimation SPRINT_FLAP = RawAnimation.begin().thenLoop("animation.volitans.sprint_flap");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlay("animation.volitans.takeoff");
    private static final RawAnimation FLY_IDLE = RawAnimation.begin().thenLoop("animation.volitans.fly_idle");
    private static final RawAnimation FLY_GLIDE = RawAnimation.begin().thenLoop("animation.volitans.fly_glide");
    private static final RawAnimation GLIDE_DOWN = RawAnimation.begin().thenLoop("animation.volitans.glide_down");
    private static final RawAnimation FALLING = RawAnimation.begin().thenLoop("animation.volitans.falling");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlay("animation.volitans.landing");
    private static final RawAnimation LANDED = RawAnimation.begin().thenPlay("animation.volitans.landed");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.volitans.swim");
    private static final RawAnimation SWIM_IDLE = RawAnimation.begin().thenLoop("animation.volitans.swim_idle");
    private static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("animation.volitans.stunned");
    private static final RawAnimation UNDERWATER_STUNNED = RawAnimation.begin().thenLoop("animation.volitans.underwater_stunned");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.volitans.sleep");
    private static final RawAnimation SLEEP_UNDERWATER = RawAnimation.begin().thenLoop("animation.volitans.sleep_underwater");
    private static final RawAnimation FALL_ASLEEP = RawAnimation.begin().thenPlay("animation.volitans.fall_asleep");
    private static final RawAnimation FALL_ASLEEP_UNDERWATER = RawAnimation.begin().thenPlay("animation.volitans.fall_asleep_underwater");
    private static final RawAnimation WAKE_UP = RawAnimation.begin().thenPlay("animation.volitans.wake_up");
    private static final RawAnimation WAKE_UP_UNDERWATER = RawAnimation.begin().thenPlay("animation.volitans.wake_up_underwater");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.volitans.hurt");
    private static final RawAnimation DIE = RawAnimation.begin().thenPlay("animation.volitans.die");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.volitans.bite");
    private static final RawAnimation HORN_GORE = RawAnimation.begin().thenPlay("animation.volitans.horn_gore");
    private static final RawAnimation SWIPE_LEFT = RawAnimation.begin().thenPlay("animation.volitans.swipe_left");
    private static final RawAnimation SWIPE_RIGHT = RawAnimation.begin().thenPlay("animation.volitans.swipe_right");
    private static final RawAnimation EAT = RawAnimation.begin().thenPlay("animation.volitans.eat");
    private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("animation.volitans.roar");
    private static final RawAnimation ROAR_AIR_WATER = RawAnimation.begin().thenPlay("animation.volitans.roar_air_water");
    private static final RawAnimation BREATH_START = RawAnimation.begin().thenPlay("animation.volitans.breath_start");
    private static final RawAnimation BREATHING = RawAnimation.begin().thenLoop("animation.volitans.breathing");
    private static final RawAnimation BREATH_END = RawAnimation.begin().thenPlay("animation.volitans.breath_end");
    private static final RawAnimation POISON_BALL_READY = RawAnimation.begin().thenPlay("animation.volitans.poison_ball_ready");
    private static final RawAnimation POISON_BALL_HOLD = RawAnimation.begin().thenLoop("animation.volitans.poison_ball_hold");
    private static final RawAnimation POISON_BALL_SHOOT = RawAnimation.begin().thenPlay("animation.volitans.poison_ball_shoot");
    private static final RawAnimation DASH_BACKWARDS = RawAnimation.begin().thenPlay("animation.volitans.dash_backwards");
    private static final RawAnimation DASH_FORWARD = RawAnimation.begin().thenPlay("animation.volitans.dash_forward");
    private static final RawAnimation DODGE_LEFT = RawAnimation.begin().thenPlay("animation.volitans.dodge_left");
    private static final RawAnimation DODGE_RIGHT = RawAnimation.begin().thenPlay("animation.volitans.dodge_right");
    private static final RawAnimation ENTER_BURROW = RawAnimation.begin().thenPlay("animation.volitans.enter_burrow");
    private static final RawAnimation BURROW_IDLE = RawAnimation.begin().thenLoop("animation.volitans.burrow_idle");
    private static final RawAnimation BURROW_MOVE = RawAnimation.begin().thenLoop("animation.volitans.burrow_move");
    private static final RawAnimation BURROW_EXIT = RawAnimation.begin().thenPlay("animation.volitans.burrow_exit");
    private static final RawAnimation SLAMMING = RawAnimation.begin().thenPlay("animation.volitans.slamming");
    private static final RawAnimation SLAMMED = RawAnimation.begin().thenPlay("animation.volitans.slammed");
    private static final AnimationHelper.Animations GROUND_ANIMATIONS =
            new AnimationHelper.Animations(IDLE, WALK, RUN, SIT, SIT_DOWN, SIT_UP, FALL_ASLEEP, SLEEP, WAKE_UP, SWIM, STUNNED, FALLING);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS =
            new AnimationHelper.Transitions(
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS,
                    AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS, 4, 4, 4, 4, 4, 4);
    private static final AnimationHelper.FlightAnimations FLIGHT_ANIMATIONS =
            new AnimationHelper.FlightAnimations(TAKEOFF, null, LANDING, FLY_GLIDE, GLIDE_DOWN, FLY_IDLE, FLAP, SPRINT_FLAP);
    private static final AnimationHelper.FlightTransitions FLIGHT_TRANSITIONS =
            new AnimationHelper.FlightTransitions(2, 6, 6, 3, 6, 6, 6, 2);
    private static final int ACTION_TRANSITION_TICKS = VolitansStatProfile.Entity.ACTION_TRANSITION_TICKS;
    private static final int FAST_ACTION_TRANSITION_TICKS = 1;
    private static final int AIR_ACTION_TRANSITION_TICKS = 1;
    private static final int FAST_MOVEMENT_TRANSITION_TICKS = 1;
    private static final int BURROW_TRANSITION_TICKS = VolitansStatProfile.EarthbreachAbility.ANIMATION_TRANSITION_TICKS;
    private static final int SLAM_TRANSITION_TICKS = VolitansStatProfile.VenomfallAbility.ANIMATION_TRANSITION_TICKS;

    private final Volitans dragon;

    public VolitansAnimationHandler(Volitans dragon) {
        this.dragon = dragon;
    }

    public void triggerSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.SIT_DOWN);
    }

    public void triggerSitUpAnimation() {
        AnimationHelper.triggerRestAnimation(dragon, AnimationHelper.SIT_UP);
    }

    public void setupFlightController(AnimationController<Volitans> controller) {
        AnimationHelper.registerFlightStandard(controller, TAKEOFF, null, null);
        controller.receiveTriggeredAnimations();
        controller.triggerableAnim("slamming", SLAMMING);
    }

    public void setupMovementController(AnimationController<Volitans> controller) {
        controller.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(controller, GROUND_ANIMATIONS);
        controller.triggerableAnim(SIT_IDLE_TRIGGER, SIT_IDLE);
        controller.triggerableAnim(SIT_YAWN_TRIGGER, SIT_YAWN);
        controller.triggerableAnim(SELF_GROOM_TRIGGER, SELF_GROOM);
        AnimationHelper.register(controller, AnimationHelper.LANDED, LANDED);
        AnimationHelper.register(controller, "sleep_underwater", SLEEP_UNDERWATER);
        AnimationHelper.register(controller, "fall_asleep_underwater", FALL_ASLEEP_UNDERWATER);
        AnimationHelper.register(controller, "wake_up_underwater", WAKE_UP_UNDERWATER);
        AnimationHelper.register(controller, "dash_backwards", DASH_BACKWARDS);
        AnimationHelper.register(controller, "dash_forward", DASH_FORWARD);
        AnimationHelper.register(controller, "dodge_left", DODGE_LEFT);
        AnimationHelper.register(controller, "dodge_right", DODGE_RIGHT);
        AnimationHelper.register(controller, "roar", ROAR);
        AnimationHelper.register(controller, "slammed", SLAMMED);
        AnimationHelper.register(controller, "enter_burrow", ENTER_BURROW);
        AnimationHelper.register(controller, "burrow_idle", BURROW_IDLE);
        AnimationHelper.register(controller, "burrow_move", BURROW_MOVE);
        AnimationHelper.register(controller, "burrow_exit", BURROW_EXIT);
        if (controller instanceof EntityAnimationController<?> entityController) {
            entityController.setRotationReturnTransition(ENTER_BURROW, BURROW_TRANSITION_TICKS);
            entityController.setRotationReturnTransition(BURROW_EXIT, BURROW_TRANSITION_TICKS);
            entityController.setRotationReturnTransition(SLAMMED, SLAM_TRANSITION_TICKS);
        }
    }

    public void setupActionController(AnimationController<Volitans> controller) {
        controller.triggerableAnim("horn_gore", HORN_GORE);
        controller.triggerableAnim("swipe_left", SWIPE_LEFT);
        controller.triggerableAnim("swipe_right", SWIPE_RIGHT);
        controller.triggerableAnim("breathing", BREATHING);
        controller.triggerableAnim("breath_start", BREATH_START);
        controller.triggerableAnim("breath_end", BREATH_END);
        controller.triggerableAnim("poison_ball_ready", POISON_BALL_READY);
        controller.triggerableAnim("poison_ball_hold", POISON_BALL_HOLD);
        controller.triggerableAnim("poison_ball_shoot", POISON_BALL_SHOOT);
    }

    public void setupFastActionController(AnimationController<Volitans> controller) {
        controller.triggerableAnim("bite", BITE);
        controller.triggerableAnim("roar_air_water", ROAR_AIR_WATER);
    }

    public void setupAirActionController(AnimationController<Volitans> controller) {
        controller.triggerableAnim("swipe_left", SWIPE_LEFT);
        controller.triggerableAnim("swipe_right", SWIPE_RIGHT);
    }

    public void setupInteractionController(AnimationController<Volitans> controller) {
        controller.triggerableAnim(AnimationHelper.EAT, EAT);
        controller.triggerableAnim("volitans_hurt", HURT);
        controller.triggerableAnim("volitans_die", DIE);
    }

    public PlayState movementPredicate(AnimationState<Volitans> state) {
        if (dragon.isDying()) {
            return PlayState.STOP;
        }
        RawAnimation triggered = state.getController().getTriggeredAnimation();
        if (SIT_IDLE.equals(triggered) || SIT_YAWN.equals(triggered) || SELF_GROOM.equals(triggered)) {
            state.getController().transitionLength(DragonSeatedIdleComponent.TRANSITION_TICKS);
            return dragon.canPlaySeatedIdle() ? PlayState.CONTINUE : PlayState.STOP;
        }
        if (SLAMMED.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(SLAM_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (LANDED.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(AnimationHelper.LANDED_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (ENTER_BURROW.equals(state.getController().getTriggeredAnimation())
                || BURROW_EXIT.equals(state.getController().getTriggeredAnimation())
                || BURROW_IDLE.equals(state.getController().getTriggeredAnimation())
                || BURROW_MOVE.equals(state.getController().getTriggeredAnimation())) {
            state.getController().transitionLength(BURROW_TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, FAST_MOVEMENT_TRANSITION_TICKS,
                DASH_BACKWARDS, DASH_FORWARD, DODGE_LEFT, DODGE_RIGHT, ROAR)) {
            return PlayState.CONTINUE;
        }

        var controller = state.getController();
        if (dragon.isTamingStunned()) {
            controller.transitionLength(GROUND_TRANSITIONS.idle());
            state.setAndContinue(dragon.isInWaterOrBubble() ? UNDERWATER_STUNNED : STUNNED);
            return PlayState.CONTINUE;
        }
        boolean aerialState = dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();

        RawAnimation sleepPose = dragon.isInWaterOrBubble() ? SLEEP_UNDERWATER : SLEEP;
        PlayState restPose = AnimationHelper.tryHandleRestPose(
                state, dragon, dragon.isInWaterOrBubble() ? SWIM_IDLE : IDLE,
                sleepPose, SIT, GROUND_TRANSITIONS.sleep(), GROUND_TRANSITIONS.sit()
        );
        if (restPose != null) {
            return restPose;
        }

        if (dragon.areRiderControlsLocked()) {
            if (!aerialState) {
                controller.transitionLength(dragon.isBurrowing() ? BURROW_TRANSITION_TICKS : GROUND_TRANSITIONS.idle());
                return state.setAndContinue(dragon.isBurrowing() ? BURROW_IDLE
                        : dragon.isInWaterOrBubble() ? SWIM_IDLE : IDLE);
            }
            return PlayState.STOP;
        }

        if (dragon.isBurrowing() && !aerialState) {
            int groundState = dragon.getEffectiveGroundState();
            if (groundState > 0 || state.isMoving()) {
                controller.transitionLength(BURROW_TRANSITION_TICKS);
                state.setAndContinue(BURROW_MOVE);
            } else {
                controller.transitionLength(BURROW_TRANSITION_TICKS);
                state.setAndContinue(BURROW_IDLE);
            }
            return PlayState.CONTINUE;
        }

        if (aerialState) {
            return PlayState.STOP;
        }

        PlayState dance = AnimationHelper.tryHandleDance(state, dragon, GROUND_TRANSITIONS.idle());
        if (dance != null) {
            return dance;
        }

        if (dragon.isFallingForAnimation()) {
            controller.transitionLength(GROUND_TRANSITIONS.falling());
            state.setAndContinue(FALLING);
            return PlayState.CONTINUE;
        }

        if (dragon.isInWaterOrBubble() && !aerialState) {
            controller.transitionLength(GROUND_TRANSITIONS.water());
            boolean moving = dragon.isSwimmingMoving();
            RawAnimation swimPose = moving ? SWIM : SWIM_IDLE;
            if (controller instanceof ChimeraGroundController<?> chimera && !dragon.isBaby()) {
                swimPose = chimera.selectSwim(moving, SWIM_IDLE, SWIM);
            }
            return state.setAndContinue(swimPose);
        }

        return AnimationHelper.handleGroundMovement(
                state, dragon, IDLE, WALK, RUN,
                GROUND_TRANSITIONS.moving(), GROUND_TRANSITIONS.idle(), true
        );
    }

    public PlayState flightPredicate(AnimationState<Volitans> state) {
        if (SLAMMING.equals(state.getController().getTriggeredAnimation())) {
            if (dragon.isUltimateSlamActive() && dragon.isFlying() && !dragon.isDying()) {
                state.getController().transitionLength(SLAM_TRANSITION_TICKS);
                return PlayState.CONTINUE;
            }
            state.getController().stop();
        }
        return AnimationHelper.handleFlightLocomotion(state, FLIGHT_ANIMATIONS, FLIGHT_TRANSITIONS,
                dragon.isTamingStunned(), false,
                current -> dragon.getVisualFlightState(current.getPartialTick()));
    }
    public PlayState actionPredicate(AnimationState<Volitans> state) {
        state.getController().transitionLength(ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }

    public boolean shouldDetachRiderCamera(AnimationController<Volitans> controller) {
        if (dragon.isDying() || dragon.isIncapacitated()) return false;
        RawAnimation animation = controller.getTriggeredAnimation();
        if (animation == null && controller.getAnimationState() != AnimationController.State.STOPPED) {
            animation = controller.getCurrentRawAnimation();
        }
        return ENTER_BURROW.equals(animation) || BURROW_EXIT.equals(animation);
    }

    public PlayState fastActionPredicate(AnimationState<Volitans> state) {
        state.getController().transitionLength(FAST_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }

    public PlayState airActionPredicate(AnimationState<Volitans> state) {
        state.getController().transitionLength(AIR_ACTION_TRANSITION_TICKS);
        return PlayState.STOP;
    }
}
