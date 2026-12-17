package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import software.bernie.geckolib.core.animation.Animation;

public final class ChimeraGroundController<T extends RideableDragonBase> extends ChimeraLocomotionController<T> {
    public ChimeraGroundController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate) {
        this(dragon, transitionTicks, predicate, null);
    }

    public ChimeraGroundController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate,
                                   GroundPoseMatcher matcher) {
        super(dragon, transitionTicks, predicate, matcher, 1);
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
