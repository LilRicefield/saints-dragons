package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.Map;

public final class ChimeraGroundController<T extends RideableDragonBase> extends ChimeraLocomotionController<T> {
    private final ChimeraRestController rest = new ChimeraRestController();

    public ChimeraGroundController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate) {
        this(dragon, transitionTicks, predicate, null);
    }

    public ChimeraGroundController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate,
                                   GroundPoseMatcher matcher) {
        super(dragon, transitionTicks, predicate, matcher, 1);
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        // A return to a live gait already blends from the last rendered pose in the parent.
        Animation clip = currentAnimation == null || animationState == State.STOPPED ? null : currentAnimation.animation();
        if (rest.handles(clip) && animationState == State.TRANSITIONING && !replacesTracks(clip)) {
            rest.blend(clip, getBoneAnimationQueues(), mixer);
        }
    }

    @Override
    protected void onLoopEvents(Animation events) {
        // Only the dominant gait owns footsteps. A phase match never replays earlier sounds.
        for (var sound : events.keyFrames().sounds()) {
            if (crossed(sound.getStartTick() / events.length())) {
                animatable.playAnimationKeyframeSound(sound.getSound());
            }
        }
    }
}
