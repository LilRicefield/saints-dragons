package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.DragonAnimationSampler;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.HashMap;
import java.util.Map;

public final class ChimeraGroundController<T extends RideableDragonBase> extends EntityAnimationController<T> {
    private final GroundBlend blend = new GroundBlend();
    private final ChimeraPoseMixer mixer = new ChimeraPoseMixer();
    private final Map<String, Tracks> tracks = new HashMap<>();
    private final float[] idlePose = new float[9];
    private final float[] walkPose = new float[9];
    private final float[] runPose = new float[9];
    private final float[] pose = new float[9];
    private Animation idle, walk, run;
    private GroundBlend.Gait requested;
    private double entryTime = Double.NaN;
    private boolean captureEntry;

    public ChimeraGroundController(T dragon, int transitionTicks, AnimationStateHandler<T> predicate) {
        super(dragon, AnimationHelper.MOVEMENT_CONTROLLER, transitionTicks, predicate);
    }

    public boolean isMovingGait() {
        return requested == GroundBlend.Gait.WALK || requested == GroundBlend.Gait.RUN;
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<T> state) {
        // Only the ordinary locomotion branch opts in, even if a special state also uses idle
        requested = null;
        return super.handleAnimationState(state);
    }

    public RawAnimation selectGait(RawAnimation selected, RawAnimation idleClip, RawAnimation walkClip, RawAnimation runClip) {
        Animation nextIdle = clip(idleClip);
        Animation nextWalk = clip(walkClip);
        Animation nextRun = clip(runClip);
        if (nextIdle == null || nextWalk == null || nextRun == null) return selected;
        if (idle != nextIdle || walk != nextWalk || run != nextRun) {
            idle = nextIdle;
            walk = nextWalk;
            run = nextRun;
            tracks.clear();
            entryTime = Double.NaN;
        }
        requested = selected == runClip ? GroundBlend.Gait.RUN
                : selected == walkClip ? GroundBlend.Gait.WALK : GroundBlend.Gait.IDLE;
        // One stable base keeps GeckoLib from restarting the layer or firing both loops' sounds
        return idleClip;
    }

    private Animation clip(RawAnimation raw) {
        if (raw == null || raw.getStageCount() != 1) return null;
        Animation clip = lastModel.getAnimation(animatable, raw.getAnimationStages().get(0).animationName());
        return clip != null && clip.length() > 0 && Double.isFinite(clip.length()) ? clip : null;
    }

    private boolean active(double tick) {
        if (requested == null || isPlayingTriggeredAnimation() || getAnimationState() == State.STOPPED) {
            entryTime = Double.NaN;
            return false;
        }
        if (Double.isNaN(entryTime) || tick < entryTime) {
            blend.reset(requested);
            entryTime = tick;
            captureEntry = true;
        }
        return true;
    }

    @Override
    protected void onPlaybackTick(CoreGeoModel<T> model, AnimationState<T> state) {
        if (!active(state.animationTick)) return;
        blend.tick(requested, (int) transitionLength, walk.length(), run.length());
        // Use one canonical event track so a gait change near a marker cannot double a step
        for (var sound : walk.keyFrames().sounds()) {
            if (blend.crossed(sound.getStartTick() / walk.length())) {
                animatable.playAnimationKeyframeSound(sound.getSound());
            }
        }
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (!active(seekTime)) return;
        if (tracks.isEmpty()) {
            index(idle, GroundBlend.Gait.IDLE);
            index(walk, GroundBlend.Gait.WALK);
            index(run, GroundBlend.Gait.RUN);
        }
        float partial = state.getPartialTick();
        float moving = blend.moving(partial);
        float runShare = blend.runShare(partial);
        double phase = blend.phase(partial);
        double cycle = phase - Math.floor(phase);
        double idleTick = seekTime % idle.length();
        double walkTick = cycle * walk.length();
        double runTick = cycle * run.length();
        float entry = transitionLength <= 0 ? 1 : Mth.clamp((float) ((seekTime - entryTime) / transitionLength), 0, 1);
        for (var row : tracks.entrySet()) {
            String name = row.getKey();
            var queue = getBoneAnimationQueues().get(name);
            if (queue == null) continue;
            Tracks bone = row.getValue();
            BoneSnapshot initial = queue.bone().getInitialSnapshot();
            if (moving < 1) DragonAnimationSampler.sample(bone.idle, idleTick, idleTick, idlePose);
            if (moving > 0) {
                if (runShare < 1) DragonAnimationSampler.sample(bone.walk, walkTick, walkTick, walkPose);
                if (runShare > 0) DragonAnimationSampler.sample(bone.run, runTick, runTick, runPose);
                mixer.mix(walkPose, runPose, runShare, pose, initial);
            }
            mixer.mix(idlePose, pose, moving, pose, initial);
            if (entry < 1) {
                if (captureEntry || bone.entry == null) {
                    bone.entry = ChimeraPoseMixer.capture(snapshots.getOrDefault(name, initial), initial);
                }
                mixer.mix(bone.entry, pose, entry, pose, initial);
            }
            ChimeraPoseMixer.writePose(queue, pose, bone.channels);
        }
        captureEntry = false;
    }

    private void index(Animation animation, GroundBlend.Gait gait) {
        for (BoneAnimation track : animation.boneAnimations()) {
            Tracks bone = tracks.computeIfAbsent(track.boneName(), ignored -> new Tracks());
            bone.channels |= ChimeraPoseMixer.channels(track);
            switch (gait) {
                case IDLE -> bone.idle = track;
                case WALK -> bone.walk = track;
                case RUN -> bone.run = track;
            }
        }
    }

    private static final class Tracks {
        BoneAnimation idle, walk, run;
        int channels;
        float[] entry;
    }
}
