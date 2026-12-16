package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaClawComboAbility.Stage;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import com.leon.saintsdragons.util.animation.chimera.GroundPoseMatcher;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class HakugumaAnimationHandler {
    public static final String ICE_BREATH = "ice_breath";
    private static final String JUMP = "jump";
    private static final String JUMP_LANDED = "jump_landed";
    private static final int GROUND_BLEND_TICKS = AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS;
    private static final int POSE_BLEND_TICKS = HakugumaStatProfile.Animation.POSE_BLEND_TICKS;
    private static final GroundPoseMatcher GROUND_POSES = new GroundPoseMatcher(List.of(
            "heightController", "lowerBody",
            "leftfrontleg", "leftfrontknee", "leftfrontfoot",
            "rightfrontleg", "rightfrontknee", "rightfrontfoot",
            "leftbackleg", "leftbackknee", "leftbackankle", "leftbackfoot",
            "rightbackleg", "rightbackknee", "rightbackankle", "rightbackfoot"));
    private static final RawAnimation JUMP_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.hakuguma.jump");
    private static final RawAnimation JUMP_LANDED_ANIMATION = RawAnimation.begin().thenPlay("animation.hakuguma.jump_landed");
    private static final RawAnimation ICE_BREATH_ANIMATION = RawAnimation.begin().thenPlay("animation.hakuguma.ice_breath");
    private static final RawAnimation HURT_ANIMATION = RawAnimation.begin().thenPlay("animation.hakuguma.hurt");
    private static final RawAnimation DIE_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.hakuguma.die");
    private static final RawAnimation EAT_ANIMATION = RawAnimation.begin().thenPlay("animation.hakuguma.eat");
    private static final Map<Stage, RawAnimation> CLAW_ANIMATIONS = clawAnimations();
    private static final AnimationHelper.Animations GROUND_ANIMATIONS = new AnimationHelper.Animations(
            AnimationHelper.loop("hakuguma", "idle"),
            AnimationHelper.loop("hakuguma", "walk"),
            AnimationHelper.loop("hakuguma", "run"),
            AnimationHelper.loop("hakuguma", "sit"),
            RawAnimation.begin().thenPlay("animation.hakuguma.down"),
            RawAnimation.begin().thenPlay("animation.hakuguma.up"),
            RawAnimation.begin().thenPlay("animation.hakuguma.fall_asleep"),
            AnimationHelper.loop("hakuguma", "sleep"),
            RawAnimation.begin().thenPlay("animation.hakuguma.wake_up"),
            AnimationHelper.loop("hakuguma", "swim"),
            AnimationHelper.loop("hakuguma", "stunned"),
            null);
    private static final AnimationHelper.Transitions GROUND_TRANSITIONS = new AnimationHelper.Transitions(
            GROUND_BLEND_TICKS, GROUND_BLEND_TICKS, POSE_BLEND_TICKS, POSE_BLEND_TICKS,
            POSE_BLEND_TICKS, POSE_BLEND_TICKS, POSE_BLEND_TICKS, POSE_BLEND_TICKS);
    private static final AnimationHelper.SpecialStates<Hakuguma> MOVEMENT_STATES = new AnimationHelper.SpecialStates<>() {
        @Override
        public boolean tamingStunned(Hakuguma dragon) {
            return dragon.isTamingStunned();
        }
    };

    private final Hakuguma dragon;

    public HakugumaAnimationHandler(Hakuguma dragon) {
        this.dragon = dragon;
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var movement = new ChimeraGroundController<>(dragon, GROUND_BLEND_TICKS,
                this::handleMovementAnimation, GROUND_POSES);
        movement.receiveTriggeredAnimations();
        AnimationHelper.registerRestAnimations(movement, GROUND_ANIMATIONS);
        movement.triggerableAnim(JUMP, JUMP_ANIMATION);
        movement.triggerableAnim(JUMP_LANDED, JUMP_LANDED_ANIMATION);
        movement.triggerableAnim(ICE_BREATH, ICE_BREATH_ANIMATION);
        CLAW_ANIMATIONS.forEach((stage, animation) -> movement.triggerableAnim(stage.clip(), animation));
        var interaction = new EntityAnimationController<>(dragon, AnimationHelper.INTERACTION_CONTROLLER, 1,
                AnimationHelper::interactionIdle);
        AnimationHelper.register(interaction, "hakuguma_hurt", HURT_ANIMATION);
        AnimationHelper.register(interaction, AnimationHelper.DIE, DIE_ANIMATION);
        AnimationHelper.register(interaction, AnimationHelper.EAT, EAT_ANIMATION);
        var vocal = new EntityAnimationController<>(dragon, AnimationHelper.VOCAL_CONTROLLER, 2,
                AnimationHelper::vocalIdle);
        AnimationHelper.registerGrumbles(vocal, dragon);
        AnimationHelper.registerSoundKeyframes(dragon, movement, vocal, interaction);
        controllers.add(movement, vocal, interaction);
    }

    private PlayState handleMovementAnimation(AnimationState<Hakuguma> state) {
        RawAnimation triggered = state.getController().getTriggeredAnimation();
        if (ICE_BREATH_ANIMATION.equals(triggered)) {
            state.getController().setAnimationSpeed(1.0D);
            state.getController().transitionLength(0);
            return PlayState.CONTINUE;
        }
        if (triggered != null && CLAW_ANIMATIONS.containsValue(triggered)) {
            state.getController().setAnimationSpeed(1.0D);
            state.getController().transitionLength(HakugumaStatProfile.ClawCombo.TRANSITION_TICKS);
            return PlayState.CONTINUE;
        }
        if (AnimationHelper.holdTriggeredAnimation(state, POSE_BLEND_TICKS,
                GROUND_ANIMATIONS.sitDown(), GROUND_ANIMATIONS.sitUp(), GROUND_ANIMATIONS.fallAsleep(),
                GROUND_ANIMATIONS.wakeUp(), JUMP_ANIMATION, JUMP_LANDED_ANIMATION)) {
            return PlayState.CONTINUE;
        }
        return AnimationHelper.handleGrounded(state, dragon, GROUND_ANIMATIONS, GROUND_TRANSITIONS, MOVEMENT_STATES);
    }

    private static Map<Stage, RawAnimation> clawAnimations() {
        Map<Stage, RawAnimation> clips = new EnumMap<>(Stage.class);
        for (Stage stage : Stage.values()) {
            String name = "animation.hakuguma." + stage.clip();
            RawAnimation clip = RawAnimation.begin();
            clips.put(stage, stage.isSwipe() ? clip.thenPlayAndHold(name) : clip.thenPlay(name));
        }
        return Map.copyOf(clips);
    }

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

    public void triggerJumpAnimation() {
        dragon.triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, JUMP);
    }

    public void triggerJumpLandedAnimation() {
        dragon.triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, JUMP_LANDED);
    }
}
