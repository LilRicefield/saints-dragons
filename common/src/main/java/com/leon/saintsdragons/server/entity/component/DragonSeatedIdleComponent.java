package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonRestNeeds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class DragonSeatedIdleComponent {
    public static final int TRANSITION_TICKS = 5;
    public static final int ORDERED_SIT_INTERVAL_TICKS = 1200;
    public static final int AMBIENT_GAP_TICKS = 90;
    public static final float ORDERED_SIT_YAWN_CHANCE = 0.5F;

    public record Clip(String trigger, int ticks, Supplier<SoundEvent> sound, float volume, int soundTicks,
                       int shedTick) {
        public int busyTicks() {
            return sound != null ? Math.max(ticks, soundTicks) : ticks;
        }

        public static Clip vocal(String trigger, int ticks, Supplier<SoundEvent> sound, float volume, int soundTicks) {
            return new Clip(trigger, ticks, sound, volume, soundTicks, -1);
        }

        public static Clip groom(String trigger, int ticks, Supplier<SoundEvent> sound, float volume, int soundTicks,
                                 int shedTick) {
            return new Clip(trigger, ticks, sound, volume, soundTicks, shedTick);
        }
    }

    public record Spec(String controller, @Nullable Clip idle, @Nullable Clip yawn, @Nullable Clip groom) {
        public boolean plays(@Nullable String trigger) {
            return trigger != null && (is(idle, trigger) || is(yawn, trigger) || is(groom, trigger));
        }

        private static boolean is(@Nullable Clip clip, String trigger) {
            return clip != null && clip.trigger().equals(trigger);
        }
    }

    private final DragonEntity dragon;
    private final Spec spec;
    private int waitedTicks;
    private int dueTicks;
    @Nullable
    private Clip active;
    private int clipTicks;
    private boolean shed;
    private boolean headReleased;

    public DragonSeatedIdleComponent(DragonEntity dragon, Spec spec) {
        this.dragon = dragon;
        this.spec = spec;
    }

    public Spec spec() {
        return spec;
    }

    public void tick() {
        if (!dragon.canPlaySeatedIdle()) {
            interrupt();
            return;
        }
        if (active != null) {
            tickActive();
            return;
        }
        if (dueTicks <= 0) {
            dueTicks = nextDue(true);
        }
        if (++waitedTicks < dueTicks) {
            return;
        }
        Clip next = choose();
        waitedTicks = 0;
        dueTicks = nextDue(false);
        if (next != null) {
            start(next);
        }
    }

    public void interrupt() {
        waitedTicks = 0;
        dueTicks = 0;
        releaseHead(false);
        if (active == null) {
            return;
        }
        Clip clip = active;
        active = null;
        dragon.stopSeatedIdleAnimation(spec.controller(), clip.trigger());
        if (clip.sound() != null) {
            dragon.getSoundHandler().stopMovingEntitySound(clip.sound().get());
        }
    }

    public boolean isPlaying() {
        return active != null;
    }

    public boolean isGrooming() {
        return active != null && active == spec.groom();
    }

    public boolean holdsAmbient() {
        return active != null || dueTicks > 0 && waitedTicks >= dueTicks - AMBIENT_GAP_TICKS;
    }

    private void tickActive() {
        Clip clip = active;
        clipTicks++;
        if (clip == spec.groom() && !shed && clip.shedTick() >= 0 && clipTicks >= clip.shedTick()) {
            shed = true;
            dragon.shedFromSelfGrooming();
        }
        if (clipTicks >= clip.ticks()) {
            releaseHead(false);
        }
        if (clipTicks >= clip.busyTicks()) {
            active = null;
        }
    }

    private void releaseHead(boolean released) {
        if (headReleased != released) {
            headReleased = released;
            dragon.setSelfGrooming(released);
        }
    }

    private void start(Clip clip) {
        active = clip;
        clipTicks = 0;
        shed = false;
        releaseHead(clip == spec.groom());
        dragon.triggerSeatedIdleAnimation(spec.controller(), clip.trigger());
        if (clip.sound() != null) {
            dragon.getSoundHandler().playMovingEntityClip(clip.sound().get(), clip.volume(), 1.0F, clip.soundTicks());
        }
    }

    @Nullable
    private Clip choose() {
        boolean resting = dragon.isRestingSeated();
        boolean lingering = resting && dragon.isRestLingering();
        if (spec.groom() != null && !lingering && dragon.canSelfGroom()) {
            return spec.groom();
        }
        float yawnChance = resting
                ? DragonRestNeeds.yawnChance(lingering, dragon.canDozeWhileResting(), dragon.getSleepPressure())
                : ORDERED_SIT_YAWN_CHANCE;
        Clip preferred = dragon.getRandom().nextFloat() < yawnChance ? spec.yawn() : spec.idle();
        if (preferred != null) {
            return preferred;
        }
        return spec.yawn() != null ? spec.yawn() : spec.idle();
    }

    private int nextDue(boolean first) {
        if (!dragon.isRestingSeated()) {
            return ORDERED_SIT_INTERVAL_TICKS;
        }
        return DragonRestNeeds.vocalDelay(dragon.isRestLingering(), first, dragon.getRandom().nextFloat());
    }
}
