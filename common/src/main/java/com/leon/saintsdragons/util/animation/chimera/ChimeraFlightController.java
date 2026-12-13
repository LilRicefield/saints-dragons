package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.util.animation.DragonFlightAnimationController;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.List;
import java.util.Map;

/** Opt-in flight posing over the existing effort, stroke synchronization and action playback. */
public final class ChimeraFlightController<T extends RideableFlyingDragon> extends DragonFlightAnimationController<T> {
    private final AnimationHandoff handoff;
    private int weightTick = Integer.MIN_VALUE;
    private double weightEntry = Double.NaN;
    private FlightBlend older, start, end;

    public ChimeraFlightController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate,
                                   List<String> momentumBones) {
        super(dragon, transitionTicks, predicate);
        handoff = new AnimationHandoff(momentumBones);
    }

    @Override
    protected FlightBlend poseWeights(float partialTick) {
        if (animatable.isInWaterOrBubble() || animatable.isInLava()) {
            weightEntry = Double.NaN;
            return sampleWeights(partialTick);
        }
        int tick = animatable.tickCount;
        if (tick != weightTick || weightEntry != flightEntryTime()) {
            // Only borrow the previous tick from the same stretch of visible flight
            boolean continuous = tick == weightTick + 1 && weightEntry == flightEntryTime();
            older = start;
            start = sampleWeights(0);
            end = sampleWeights(1);
            if (!continuous) older = start;
            weightTick = tick;
            weightEntry = flightEntryTime();
        }
        return FlightBlend.smooth(older, start, end, partialTick);
    }

    @Override
    protected float poseEntryWeight(float progress) {
        return AnimationHandoff.ease(progress);
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (currentAnimation == null || getAnimationState() == State.STOPPED || animatable.isBaby()) {
            handoff.reset();
            return;
        }
        // A takeoff release can reset GeckoLib's animation while switching to the live flight mix.
        // Preserve the outgoing poses across that reset and use the mix's own entry clock.
        boolean blended = !Double.isNaN(flightEntryTime());
        double startTick = blended ? flightEntryTime() : tickOffset;
        double duration = blended ? flightEntryTicks()
                : getAnimationState() == State.TRANSITIONING ? transitionLength : 0;
        handoff.apply(getBoneAnimationQueues(), seekTime, startTick, duration, currentAnimation.animation(),
                blended, overrideEasingTypeFunction.apply(animatable));
    }
}
