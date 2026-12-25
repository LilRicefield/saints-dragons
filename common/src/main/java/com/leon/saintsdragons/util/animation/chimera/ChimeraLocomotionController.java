package com.leon.saintsdragons.util.animation.chimera;

import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.DragonAnimationSampler;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.TickingGeoEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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

/** Blends idle, slow and fast loops on a shared cycle clock. */
public class ChimeraLocomotionController<T extends LivingEntity & TickingGeoEntity> extends EntityAnimationController<T> {
    private static final double ENDLESS_CYCLE_TICKS = 20.0;
    private final int fastCycles;
    private final GroundBlend blend = new GroundBlend();
    private final GroundPoseMatcher defaultMatcher;
    private GroundPoseMatcher matcher;
    protected final ChimeraPoseMixer mixer = new ChimeraPoseMixer();
    private final Map<String, Tracks> tracks = new HashMap<>();
    // Changing a live walk variant can rebuild the tracks during an action's return blend.
    private final Map<String, float[]> entryPose = new HashMap<>();
    private final float[] idlePose = new float[9];
    private final float[] walkPose = new float[9];
    private final float[] runPose = new float[9];
    private final float[] pose = new float[9];
    private Animation idle, walk, run, requested;
    private RawAnimation idleRaw;
    private double entryTime = Double.NaN;
    private double entryTicks;

    /** fastCycles counts repeated strokes in the authored fast clip. */
    public ChimeraLocomotionController(T entity, int transitionTicks, AnimationStateHandler<T> predicate, int fastCycles) {
        this(entity, transitionTicks, predicate, null, fastCycles);
    }

    protected ChimeraLocomotionController(T entity, int transitionTicks, AnimationStateHandler<T> predicate,
                                          GroundPoseMatcher matcher, int fastCycles) {
        super(entity, AnimationHelper.MOVEMENT_CONTROLLER, transitionTicks, predicate);
        if (fastCycles < 1) throw new IllegalArgumentException("A clip needs at least one cycle");
        this.fastCycles = fastCycles;
        this.defaultMatcher = matcher;
    }

    public boolean isMovingGait() {
        return requested != null && requested != idle;
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<T> state) {
        // Only the ordinary locomotion branch opts in, even if a special state also uses idle
        boolean live = blending() && !Double.isNaN(entryTime);
        requested = null;
        PlayState result = super.handleAnimationState(state);
        if (live && requested == null && result == PlayState.CONTINUE && idleRaw.equals(currentRawAnimation)) {
            requested = idle;
        }
        return result;
    }

    public RawAnimation selectGait(RawAnimation selected, RawAnimation idleClip, RawAnimation walkClip, RawAnimation runClip) {
        return selectGait(selected, idleClip, walkClip, runClip, defaultMatcher);
    }

    /** A new set of loops can have a different stride pattern on the same movement controller. */
    public RawAnimation selectGait(RawAnimation selected, RawAnimation idleClip, RawAnimation walkClip,
                                   RawAnimation runClip, GroundPoseMatcher nextMatcher) {
        Animation nextIdle = clip(idleClip);
        Animation nextWalk = clip(walkClip);
        Animation nextRun = clip(runClip);
        if (nextIdle == null || nextWalk == null || nextRun == null) return selected;
        // A matched gait can change its walk variant while the existing stride is still playing.
        // Keep the two live clips until the next playback tick so render passes cannot seek them.
        boolean keepPair = nextMatcher != null && !Double.isNaN(entryTime);
        if (idle != nextIdle || matcher != nextMatcher || (!keepPair && (walk != nextWalk || run != nextRun))) {
            idle = nextIdle;
            walk = nextWalk;
            run = nextRun;
            matcher = nextMatcher;
            tracks.clear();
            entryTime = Double.NaN;
        }
        idleRaw = idleClip;
        requested = selected == runClip ? nextRun : selected == walkClip ? nextWalk : nextIdle;
        // One stable base keeps GeckoLib from restarting the layer or firing both loops' sounds
        return idleClip;
    }

    public RawAnimation selectSwim(boolean moving, RawAnimation idleClip, RawAnimation swimClip) {
        return selectGait(moving ? swimClip : idleClip, idleClip, swimClip, swimClip, null);
    }

    private static boolean isEndless(Animation clip) {
        return clip.length() == Double.MAX_VALUE;
    }

    private static double cycleTicks(Animation clip) {
        return isEndless(clip) ? ENDLESS_CYCLE_TICKS : clip.length();
    }

    private static double seek(Animation clip, double phase, int cycles) {
        return (isEndless(clip) ? phase : phase % cycles) * cycleTicks(clip) / cycles;
    }

    private Animation clip(RawAnimation raw) {
        if (raw == null || raw.getStageCount() != 1) return null;
        Animation clip = lastModel.getAnimation(animatable, raw.getAnimationStages().get(0).animationName());
        return clip != null && clip.length() > 0 && Double.isFinite(clip.length()) ? clip : null;
    }

    public boolean replacesTracks(Animation clip) {
        return clip == idle && blending();
    }

    private boolean blending() {
        return requested != null && !isPlayingTriggeredAnimation() && getAnimationState() != State.STOPPED;
    }

    private boolean active(double tick) {
        if (!blending()) {
            entryTime = Double.NaN;
            return false;
        }
        if (Double.isNaN(entryTime) || tick < entryTime) {
            blend.reset(requestedGait(tick));
            beginEntry(tick);
        }
        return true;
    }

    private void beginEntry(double tick) {
        entryTime = tick;
        // A short action return must stay finished when the predicate restores the normal gait duration.
        entryTicks = transitionLength;
        entryPose.clear();
    }

    @Override
    protected void onPlaybackTick(CoreGeoModel<T> model, AnimationState<T> state) {
        if (!active(state.animationTick)) return;
        GroundBlend.Gait gait = requestedGait(state.animationTick);
        if (matcher == null) blend.tick(gait, (int) transitionLength, cycleTicks(walk), cycleTicks(run) / fastCycles);
        else blend.tickMatched(gait, (int) transitionLength, walk, run, matcher);
        onLoopEvents(blend.runSounds() ? run : walk);
    }

    protected void onLoopEvents(Animation events) {
    }

    protected final boolean crossed(double marker) {
        return blend.crossed(marker);
    }

    private GroundBlend.Gait requestedGait(double tick) {
        if (requested == idle) return GroundBlend.Gait.IDLE;
        if (requested == walk) return GroundBlend.Gait.WALK;
        if (requested == run) return GroundBlend.Gait.RUN;

        // Walk, prowl and run can use any pair of the two independently timed loops.
        // Keep the dominant loop advancing and match the incoming clip against it.
        float share = blend.runShare(1);
        boolean keepRun = share >= 0.5F;
        if (share > 0 && share < 1) {
            // A third gait interrupted the fade. Start from the last rendered mixture.
            blend.retainStride(keepRun);
            beginEntry(tick);
        }
        if (keepRun) walk = requested;
        else run = requested;
        tracks.clear();
        return keepRun ? GroundBlend.Gait.WALK : GroundBlend.Gait.RUN;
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
        double idleTick = seekTime % idle.length();
        double walkTick = seek(walk, blend.phase(partial), 1);
        // The fast clip may encode several strokes in one loop. Preserve their authored order.
        double runTick = seek(run, blend.runPhase(partial), fastCycles);
        float entry = entryTicks <= 0 ? 1 : Mth.clamp((float) ((seekTime - entryTime) / entryTicks), 0, 1);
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
                float[] start = entryPose.get(name);
                if (start == null) {
                    start = ChimeraPoseMixer.capture(snapshots.getOrDefault(name, initial), initial);
                    entryPose.put(name, start);
                }
                mixer.mix(start, pose, entry, pose, initial);
            }
            ChimeraPoseMixer.writePose(queue, pose, bone.channels);
        }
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
    }
}
