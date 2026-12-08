package com.leon.saintsdragons.util.animation;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.Map;

/** Keeps GeckoLib's playback state alive on client ticks without evaluating a hidden skeleton */
public class EntityAnimationController<T extends LivingEntity & TickingGeoEntity> extends AnimationController<T> {
    private int lastPlaybackTick = Integer.MIN_VALUE;
    private Object animationResource;
    private boolean needsRenderSnapshots;
    private PlayState lastPlayState = PlayState.STOP;
    private RawAnimation incapacitatedIdle;
    private String incapacitatedIdleName;
    private RotationAnimationHandoff rotationHandoff;
    private RawAnimation triggerToResume;
    private double triggerStartTick;

    public EntityAnimationController(T entity, String name, int transitionTicks,
                                     AnimationStateHandler<T> predicate) {
        super(entity, name, transitionTicks, predicate);
    }

    public void setRotationReturnTransition(RawAnimation animation, int ticks) {
        if (rotationHandoff == null) rotationHandoff = new RotationAnimationHandoff();
        rotationHandoff.register(animation, ticks);
    }

    /** Restore a single play-once clip when this client starts tracking an action already in progress. */
    public void resumeTriggerIfMissing(String name, double startTick) {
        RawAnimation clip = triggerableAnimations.get(name);
        if (clip == null || (triggeredAnimation == clip && currentRawAnimation == clip && currentAnimation != null)) return;
        if (tryTriggerAnimation(name)) {
            triggerToResume = clip;
            triggerStartTick = startTick;
        }
    }

    public void cancelPendingResume() {
        if (triggerToResume != null && triggerToResume == triggeredAnimation) stopTriggeredAnimation();
        triggerToResume = null;
    }

    public final void tickPlayback(CoreGeoModel<T> model, AnimationState<T> state, Object resource) {
        if (!animatable.level().isClientSide || lastPlaybackTick == animatable.tickCount) {
            return;
        }
        lastPlaybackTick = animatable.tickCount;
        if (animationResource != null && animationResource != resource) {
            forceAnimationReset();
            if (rotationHandoff != null) rotationHandoff.reset();
        }
        animationResource = resource;
        var previousAnimation = currentAnimation;
        isJustStarting = false;

        // In GeckoLib 4.8.4 an empty bone map skips track sampling and bone queue allocation,
        // while still advancing predicates, transitions, stages, loops and event keyframes.
        // Call the base implementation directly: flight blending only runs when posing a model.
        state.withController(this);
        resumePendingTrigger(model, state, state.animationTick);
        processWithHandoff(model, state, Map.of(), Map.of(), state.animationTick, false);
        if (currentAnimation != previousAnimation) {
            needsRenderSnapshots = true;
        }
        onPlaybackTick(model, state);
    }

    protected void onPlaybackTick(CoreGeoModel<T> model, AnimationState<T> state) {
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<T> state) {
        if (animatable instanceof DragonEntity dragon && dragon.isAlive() && !dragon.isDying()
                && dragon.isIncapacitated() && !dragon.isTamingStunned()) {
            if (rotationHandoff != null) rotationHandoff.reset();
            stopTriggeredAnimation();
            if (AnimationHelper.MOVEMENT_CONTROLLER.equals(getName())) {
                setAnimationSpeed(1.0D);
                transitionLength(AnimationHelper.GROUND_LOCOMOTION_TRANSITION_TICKS);
                AnimationHelper.setAndContinue(state, getIncapacitatedIdle(dragon));
                lastPlayState = PlayState.CONTINUE;
            } else {
                lastPlayState = PlayState.STOP;
            }
            return lastPlayState;
        }
        lastPlayState = super.handleAnimationState(state);
        if (rotationHandoff != null) {
            int ticks = rotationHandoff.update(currentRawAnimation,
                    currentAnimation == null ? null : currentAnimation.animation(),
                    lastPlayState == PlayState.CONTINUE, animatable.tickCount);
            if (ticks >= 0) transitionLength(ticks);
        }
        return lastPlayState;
    }

    private RawAnimation getIncapacitatedIdle(DragonEntity dragon) {
        String prefix = "animation." + BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()).getPath() + ".";
        String name = prefix + "idle";
        if (dragon.isInWaterOrBubble()) {
            if (lastModel.getAnimation(animatable, prefix + "swim_idle") != null) {
                name = prefix + "swim_idle";
            } else if (lastModel.getAnimation(animatable, prefix + "swim") != null) {
                name = prefix + "swim";
            }
        } else if (!dragon.onGround() && !dragon.verticalCollisionBelow) {
            if (lastModel.getAnimation(animatable, prefix + "fly_idle") != null) {
                name = prefix + "fly_idle";
            } else if (lastModel.getAnimation(animatable, prefix + "hover") != null) {
                name = prefix + "hover";
            }
        }
        if (!name.equals(incapacitatedIdleName)) {
            incapacitatedIdle = RawAnimation.begin().thenLoop(name);
            incapacitatedIdleName = name;
        }
        return incapacitatedIdle;
    }

    private void processWithHandoff(CoreGeoModel<T> model, AnimationState<T> state,
                                    Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                                    double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (lastPlayState == PlayState.CONTINUE && animationState == State.STOPPED
                && currentAnimation != null) {
            super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        }
    }

    private void resumePendingTrigger(CoreGeoModel<T> model, AnimationState<T> state, double now) {
        if (triggerToResume == null) return;
        RawAnimation clip = triggerToResume;
        triggerToResume = null;
        if (clip != triggeredAnimation || now - triggerStartTick < 2) return;
        var sound = soundKeyframeHandler;
        var particles = particleKeyframeHandler;
        var instructions = customKeyframeHandler;
        try {
            // Let GeckoLib consume past keyframes once without emitting them on the joining client.
            soundKeyframeHandler = event -> {};
            particleKeyframeHandler = event -> {};
            customKeyframeHandler = event -> {};
            isJustStarting = false;
            lastPollTime = Double.NaN; // A reconstructed start can precede this entity's local tick zero.
            super.process(model, state, Map.of(), Map.of(), triggerStartTick, false);
            if (triggeredAnimation != clip || currentRawAnimation != clip || currentAnimation == null) return;
            // GeckoLib starts the clip clock at the end of its entry transition.
            double clipStart = triggerStartTick + transitionLength;
            if (animationState == State.TRANSITIONING && clipStart <= now) {
                super.process(model, state, Map.of(), Map.of(), clipStart, false);
            }
            super.process(model, state, Map.of(), Map.of(), now, false);
            needsRenderSnapshots = true;
        } finally {
            soundKeyframeHandler = sound;
            particleKeyframeHandler = particles;
            customKeyframeHandler = instructions;
        }
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double seekTime, boolean crashWhenCantFindBone) {
        // The manager's first *render* is not necessarily the controller's first playback tick.
        // Letting GeckoLib treat it as such would poll an already-consumed animation queue again.
        if (lastPlaybackTick != Integer.MIN_VALUE) {
            isJustStarting = false;
        }
        resumePendingTrigger(model, state, seekTime);
        if (needsRenderSnapshots) {
            needsRenderSnapshots = false;
            if (animationState == State.TRANSITIONING && currentAnimation != null) {
                boneSnapshots.clear();
                for (var track : currentAnimation.animation().boneAnimations()) {
                    BoneSnapshot snapshot = snapshots.get(track.boneName());
                    if (snapshot != null) {
                        boneSnapshots.put(track.boneName(), BoneSnapshot.copy(snapshot));
                    }
                }
            }
        }
        processWithHandoff(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (rotationHandoff != null && lastPlayState == PlayState.STOP) {
            rotationHandoff.normalizeStoppedRotations(bones, snapshots, getBoneAnimationQueues());
        }
        if (rotationHandoff != null && currentAnimation != null && lastPlayState == PlayState.CONTINUE) {
            rotationHandoff.apply(bones, snapshots, getBoneAnimationQueues(),
                    animationState == State.TRANSITIONING, overrideEasingTypeFunction.apply(animatable), seekTime);
        }
    }
}
