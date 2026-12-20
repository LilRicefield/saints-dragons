package com.leon.saintsdragons.util.animation;

import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightBlend;
import com.leon.saintsdragons.util.animation.chimera.ChimeraPoseMixer;
import com.leon.saintsdragons.util.animation.chimera.FlightBlend;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.HashMap;
import java.util.Map;

import static com.leon.saintsdragons.util.animation.chimera.ChimeraPoseMixer.*;

/** Blends only the flight layer, before the model's procedural neck, tail and dive offsets */
public class DragonFlightAnimationController<T extends RideableFlyingDragon> extends EntityAnimationController<T> {
    private final ChimeraPoseMixer mixer = new ChimeraPoseMixer();
    private Animation glide;
    private Animation glideDown;
    private Animation flap;
    private Animation sprint;
    private Animation idle;
    private DragonFlightAnimationProfile profile;
    private final Map<String, BoneAnimation> glideTracks = new HashMap<>();
    private final Map<String, BoneAnimation> glideDownTracks = new HashMap<>();
    private final Map<String, BoneAnimation> flapTracks = new HashMap<>();
    private final Map<String, BoneAnimation> sprintTracks = new HashMap<>();
    private final Map<String, BoneAnimation> idleTracks = new HashMap<>();
    private final Map<String, Integer> flightChannels = new HashMap<>();
    private final Map<String, Integer> actionChannels = new HashMap<>();
    private final Map<String, Integer> entryChannels = new HashMap<>();
    private final Map<RawAnimation, Integer> returnTransitionTicks = new HashMap<>();
    private final Map<String, float[]> entryPose = new HashMap<>();
    private final float[] glidePose = new float[9];
    private final float[] glideDownPose = new float[9];
    private final float[] flapPose = new float[9];
    private final float[] sprintPose = new float[9];
    private final float[] idlePose = new float[9];
    private final float[] mixedPose = new float[9];
    private double entryTime = Double.NaN;
    private int actionReturnTicks = -1;
    private int entryBlendTicks;
    private boolean needsEntryPose;
    private Animation lastActionClip;
    private double lastSoundPhase = Double.NaN;
    private long lastSoundCycle = Long.MIN_VALUE;
    private double flapSoundPhase;
    private double sprintSoundPhase;
    private double idleSoundPhase;

    public DragonFlightAnimationController(T dragon, int transitionTicks,
                                          AnimationStateHandler<T> predicate) {
        super(dragon, AnimationHelper.FLIGHT_CONTROLLER, Math.max(0, transitionTicks), state -> {
            state.getController().transitionLength(Math.max(0, transitionTicks));
            return predicate.handle(state);
        });
    }

    public void setReturnTransitionTicks(RawAnimation animation, int ticks) {
        returnTransitionTicks.put(animation, Math.max(0, ticks));
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<T> state) {
        // Release takeoff before GeckoLib gives its trigger priority over the flight predicate.
        RawAnimation triggered = getTriggeredAnimation();
        if (triggered != null && (triggered == triggerableAnimations.get(AnimationHelper.TAKEOFF)
                || triggered == triggerableAnimations.get(AnimationHelper.RIDER_TAKEOFF)
                || triggered == triggerableAnimations.get(AnimationHelper.PHASE2_TAKEOFF))
                && animatable.isFlightBlendActive()) {
            stopTriggeredAnimation();
        }
        return super.handleAnimationState(state);
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (!prepareBlend(model, seekTime)) {
            return;
        }
        float progress = entryWeight(seekTime);
        float entryWeight = poseEntryWeight(progress);
        if (needsEntryPose) {
            if (entryWeight < 1.0F) captureEntryPose(bones, snapshots);
            needsEntryPose = false;
        }
        float partialTick = state.getPartialTick();
        FlightBlend weights = poseWeights(partialTick);
        float poweredWeight = weights.powered();
        float sprintShare = weights.sprintShare();
        float idleWeight = weights.idle();
        float diveWeight = glideDown == null ? 0.0F : weights.dive() * entryWeight;
        // Use the mixer's exact endpoints after smoothing. Hover can mask the entire
        // forward-flight blend even while the underlying stroke clock keeps running.
        boolean useGlide = idleWeight < 1.0F && poweredWeight < 1.0F;
        boolean usePowered = idleWeight < 1.0F && poweredWeight > 0.0F;
        double phase = animatable.getFlightBlend().phase(partialTick);
        double flapSourceTime = profile.clips().flap().sourceTick(phase, flap.length());
        double sprintSourceTime = profile.clips().sprint().sourceTick(phase, sprint.length());
        double idleSourceTime = profile.clips().idle().sourceTick(phase, idle.length());
        double glideTime = loopTick(seekTime, glide.length());
        double flapTime = loopTick(flapSourceTime, flap.length());
        double sprintTime = loopTick(sprintSourceTime, sprint.length());
        double idleTime = loopTick(idleSourceTime, idle.length());
        double flapExpressionTime = profile.clips().flap().continuousMolang() ? flapSourceTime : flapTime;
        double sprintExpressionTime = profile.clips().sprint().continuousMolang() ? sprintSourceTime : sprintTime;
        double idleExpressionTime = profile.clips().idle().continuousMolang() ? idleSourceTime : idleTime;
        double diveTime = diveWeight > 0.0F ? loopTick(seekTime, glideDown.length()) : 0.0D;

        // Replace this controller's channels without taking ownership of unauthored channels.
        for (var channel : entryChannels.entrySet()) {
            String name = channel.getKey();
            CoreGeoBone bone = bones.get(name);
            if (bone == null) continue;
            BoneAnimationQueue queue = getBoneAnimationQueues().computeIfAbsent(name, ignored -> new BoneAnimationQueue(bone));
            float[] from = entryWeight < 1.0F ? entryPose.get(name) : null;
            if (from != null && entryWeight == 0.0F) {
                writePose(queue, from, channel.getValue());
                continue;
            }

            BoneSnapshot initial = bone.getInitialSnapshot();
            if (useGlide) {
                DragonAnimationSampler.sample(glideTracks.get(name), glideTime, seekTime, glidePose);
            }
            if (usePowered) {
                if (sprintShare < 1.0F) {
                    DragonAnimationSampler.sample(flapTracks.get(name), flapTime, flapExpressionTime, flapPose);
                }
                if (sprintShare > 0.0F) {
                    DragonAnimationSampler.sample(sprintTracks.get(name), sprintTime, sprintExpressionTime, sprintPose);
                }
                mixer.mix(flapPose, sprintPose, sprintShare, mixedPose, initial);
            }
            if (useGlide) mixer.mix(glidePose, mixedPose, poweredWeight, mixedPose, initial);
            if (idleWeight > 0.0F) {
                DragonAnimationSampler.sample(idleTracks.get(name), idleTime, idleExpressionTime, idlePose);
                mixer.mix(mixedPose, idlePose, idleWeight, mixedPose, initial);
            }
            if (from != null) mixer.mix(from, mixedPose, entryWeight, mixedPose, initial);
            BoneAnimation diveTrack = diveWeight > 0.0F ? glideDownTracks.get(name) : null;
            if (diveTrack != null) {
                DragonAnimationSampler.sample(diveTrack, diveTime, seekTime, glideDownPose);
                float boneWeight = Math.min(diveWeight, profile.clips().diveBoneWeightLimits().getOrDefault(name, 1.0F));
                mixDivePose(mixedPose, glideDownPose, boneWeight, initial, channels(diveTrack));
            }
            writePose(queue, mixedPose, channel.getValue());
        }
        if (entryWeight >= 1.0F && !actionChannels.isEmpty()) {
            actionChannels.clear();
            actionReturnTicks = -1;
            entryChannels.clear();
            entryChannels.putAll(flightChannels);
        }
        playBlendedWingbeat(partialTick, progress);
    }

    @Override
    protected void onPlaybackTick(CoreGeoModel<T> model, AnimationState<T> state) {
        if (prepareBlend(model, state.animationTick)) {
            // Uses the existing tick-driven stroke phase, without sampling any wing bones.
            playBlendedWingbeat(state.getPartialTick(), entryWeight(state.animationTick));
        }
    }

    private float entryWeight(double tick) {
        return entryBlendTicks <= 0 ? 1.0F : Mth.clamp((float) ((tick - entryTime) / entryBlendTicks), 0.0F, 1.0F);
    }

    protected float poseEntryWeight(float progress) {
        return progress;
    }

    protected final double flightEntryTime() {
        return entryTime;
    }

    protected final int flightEntryTicks() {
        return entryBlendTicks;
    }

    private boolean prepareBlend(CoreGeoModel<T> model, double tick) {
        DragonFlightAnimationProfile nextProfile = animatable.getFlightAnimationProfile();
        if (nextProfile != profile) {
            profile = nextProfile;
            glide = null; // Rebuild clip timing too, even when the animation resources are unchanged.
            entryTime = Double.NaN;
            actionChannels.clear();
            actionReturnTicks = -1;
            lastActionClip = null;
        }
        boolean playingAction = isPlayingTriggeredAnimation();
        if (playingAction && currentAnimation != null) {
            actionReturnTicks = returnTransitionTicks.getOrDefault(getTriggeredAnimation(), -1);
            if (lastActionClip != currentAnimation.animation()) {
                lastActionClip = currentAnimation.animation();
                actionChannels.clear();
                for (BoneAnimation track : lastActionClip.boneAnimations()) {
                    actionChannels.put(track.boneName(), channels(track));
                }
            }
        }
        if (profile == null || !animatable.isFlightBlendActive() || playingAction
                || getAnimationState() == State.STOPPED || !loadClips(model)) {
            entryTime = lastSoundPhase = Double.NaN;
            lastSoundCycle = Long.MIN_VALUE;
            entryPose.clear();
            entryChannels.clear();
            if (!playingAction) {
                actionChannels.clear();
                actionReturnTicks = -1;
                lastActionClip = null;
            }
            return false;
        }
        if (Double.isNaN(entryTime)) {
            // Start on the first active client tick, even if the first visible pose is much later.
            entryTime = tick;
            entryBlendTicks = actionReturnTicks >= 0 ? actionReturnTicks : profile.entryTicks();
            entryPose.clear();
            entryChannels.clear();
            entryChannels.putAll(flightChannels);
            actionChannels.forEach((name, mask) -> entryChannels.merge(name, mask, (first, second) -> first | second));
            needsEntryPose = true;
            lastActionClip = null;
        }
        return true;
    }

    protected FlightBlend poseWeights(float partialTick) {
        return sampleWeights(partialTick);
    }

    protected final FlightBlend sampleWeights(float partialTick) {
        DragonFlightBlend blend = animatable.getFlightBlend();
        return new FlightBlend(blend.flap(partialTick), blend.sprint(partialTick), blend.idle(partialTick),
                getAuthoredDiveWeight(partialTick));
    }

    private void playBlendedWingbeat(float partialTick, float entryWeight) {
        // Keep sound markers on the synchronized stroke, independent of render history
        FlightBlend weights = sampleWeights(partialTick);
        float audibleWeight = weights.powered() * (1.0F - weights.idle()) + weights.idle();
        float idleSoundShare = audibleWeight > 0.0001F ? weights.idle() / audibleWeight : 0.0F;
        audibleWeight *= 1.0F - weights.dive() * entryWeight;
        playWingbeat(animatable.getFlightBlend().phase(partialTick), audibleWeight * entryWeight,
                weights.sprintShare(), idleSoundShare);
    }

    private float getAuthoredDiveWeight(float partialTick) {
        return glideDown == null || animatable.isInWaterOrBubble() || animatable.isInLava()
                ? 0.0F : Mth.clamp(animatable.getFlightAnimationDivePose(partialTick), 0.0F, 1.0F);
    }

    private boolean loadClips(CoreGeoModel<T> model) {
        Animation nextGlide = model.getAnimation(animatable, profile.clips().glide());
        Animation nextGlideDown = profile.clips().glideDown() == null ? null
                : model.getAnimation(animatable, profile.clips().glideDown());
        Animation nextFlap = model.getAnimation(animatable, profile.clips().flap().name());
        Animation nextSprint = model.getAnimation(animatable, profile.clips().sprint().name());
        Animation nextIdle = model.getAnimation(animatable, profile.clips().idle().name());
        if (nextGlide == null || nextFlap == null || nextSprint == null || nextIdle == null) return false;
        if (nextGlide != glide || nextGlideDown != glideDown || nextFlap != flap || nextSprint != sprint || nextIdle != idle) {
            glide = nextGlide;
            glideDown = nextGlideDown;
            flap = nextFlap;
            sprint = nextSprint;
            idle = nextIdle;
            flightChannels.clear();
            index(glide, glideTracks);
            glideDownTracks.clear();
            if (glideDown != null) index(glideDown, glideDownTracks);
            index(flap, flapTracks);
            index(sprint, sprintTracks);
            index(idle, idleTracks);
            flapSoundPhase = soundPhase(flap, profile.clips().flap(), profile.clips().wingbeatSound());
            sprintSoundPhase = soundPhase(sprint, profile.clips().sprint(), profile.clips().wingbeatSound());
            idleSoundPhase = soundPhase(idle, profile.clips().idle(), profile.clips().wingbeatSound());
            entryTime = Double.NaN;
            lastSoundPhase = Double.NaN;
            lastSoundCycle = Long.MIN_VALUE;
        }
        return true;
    }

    private void index(Animation animation, Map<String, BoneAnimation> tracks) {
        tracks.clear();
        for (BoneAnimation track : animation.boneAnimations()) {
            tracks.put(track.boneName(), track);
            flightChannels.merge(track.boneName(), channels(track), (first, second) -> first | second);
        }
    }

    private void captureEntryPose(Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots) {
        for (String name : entryChannels.keySet()) {
            CoreGeoBone bone = bones.get(name);
            if (bone == null) continue;
            BoneSnapshot initial = bone.getInitialSnapshot();
            BoneSnapshot pose = snapshots.getOrDefault(name, initial);
            entryPose.put(name, capture(pose, initial));
        }
    }

    private void mixDivePose(float[] pose, float[] divePose, float weight, BoneSnapshot initial, int channels) {
        if ((channels & ROTATION) == 0) System.arraycopy(pose, 0, divePose, 0, 3);
        if ((channels & POSITION) == 0) System.arraycopy(pose, 3, divePose, 3, 3);
        if ((channels & SCALE) == 0) System.arraycopy(pose, 6, divePose, 6, 3);
        mixer.mix(pose, divePose, weight, pose, initial);
    }

    private void playWingbeat(double phase, float weight, float sprintShare, float idleShare) {
        double eventPhase = Mth.lerp(idleShare,
                Mth.lerp(sprintShare, flapSoundPhase, sprintSoundPhase), idleSoundPhase);
        long cycle = (long) Math.floor(phase - eventPhase);
        if (!Double.isNaN(lastSoundPhase) && phase >= lastSoundPhase && phase - lastSoundPhase < 0.5D
                && cycle > lastSoundCycle) {
            if (weight >= profile.minimumAudibleWingbeatWeight()) {
                animatable.playAnimationKeyframeSound(profile.clips().wingbeatSound());
            }
        }
        // Changing sprint or idle weights moves the sound marker; never emit twice for the same stroke.
        lastSoundCycle = Math.max(lastSoundCycle, cycle);
        lastSoundPhase = phase;
    }

    private static double loopTick(double tick, double length) {
        return length > 0.0D ? tick % length : tick;
    }

    private static double soundPhase(Animation animation, DragonFlightAnimationProfile.Clip clip, String soundKey) {
        double firstPhase = Double.NaN;
        double x = 0.0D;
        double y = 0.0D;
        // Long procedural clips contain several hand-placed flap effects. Average their stroke phases
        // around the circle so small placement differences (including across phase zero) do not bias timing.
        for (var sound : animation.keyFrames().sounds()) {
            // Species sound profiles also accept numbered flap variants (for example raevyx_flap1).
            if (!sound.getSound().startsWith(soundKey)) continue;
            double phase = clip.soundPhase(sound.getStartTick(), animation.length());
            if (Double.isNaN(firstPhase)) firstPhase = phase;
            x += Math.cos(phase * Math.PI * 2.0D);
            y += Math.sin(phase * Math.PI * 2.0D);
        }
        if (Double.isNaN(firstPhase)) return 0.1D;
        if (x * x + y * y < 1.0E-8D) return firstPhase;
        double mean = Math.atan2(y, x) / (Math.PI * 2.0D);
        return mean - Math.floor(mean);
    }
}
