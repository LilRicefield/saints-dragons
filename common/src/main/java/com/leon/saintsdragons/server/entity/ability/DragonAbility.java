package com.leon.saintsdragons.server.entity.ability;

import com.leon.saintsdragons.server.debug.DragonCombatDebug;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearner;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.*;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.Random;


public abstract class DragonAbility<T extends LivingEntity> {
    private final DragonAbilitySection[] sectionTrack;
    protected int cooldownMax;
    private final DragonAbilityType<T, ? extends DragonAbility<T>> abilityType;
    private final T user;
    private int ticksInUse;
    private int ticksInSection;
    private int currentSectionIndex;
    private boolean isUsing;
    private DragonAttack attack;
    private final DragonAttackLink delayedAttack = new DragonAttackLink();
    private int cooldownTimer;
    protected Random rand;
    protected RawAnimation activeAnimation;
    private long learningTrial;
    private LivingEntity learningTarget;
    private int learningTargetStruckAt;
    private boolean learningReleased;
    private DragonCombatLearning.Outcome learningOutcome = DragonCombatLearning.Outcome.CANCELLED;

    public DragonAbility(DragonAbilityType<T, ? extends DragonAbility<T>> abilityType, T user,
                         DragonAbilitySection[] sectionTrack, int cooldownMax) {
        this.abilityType = abilityType;
        this.user = user;
        this.sectionTrack = sectionTrack;
        this.cooldownMax = cooldownMax;
        this.rand = new Random();
    }

    public DragonAbility(DragonAbilityType<T, ? extends DragonAbility<T>> abilityType, T user,
                         DragonAbilitySection[] sectionTrack) {
        this(abilityType, user, sectionTrack, 0);
    }



    public void start() {
        attack = null;
        delayedAttack.clear();
        if (user instanceof DragonAbilityEntity) {
            ((DragonAbilityEntity) user).setActiveAbility(this);
        }
        ticksInUse = 0;
        ticksInSection = 0;
        currentSectionIndex = 0;
        isUsing = true;
        if (user instanceof DragonEntity dragon) {
            var trace = DragonCombatDebug.get(dragon);
            if (trace != null) trace.started(dragon, this);
        }
        beginLearningTrial();
        beginSection(getSectionTrack()[0]);
        releaseLearningTrial(getSectionTrack()[0]);
    }

    public void tick() {
        if (isUsing()) {
            if (getUser().isEffectiveAi() && !canContinueUsing()) {
                interrupt();
                return;
            }

            tickUsing();
            trackLearningHit();

            ticksInUse++;
            ticksInSection++;
            DragonAbilitySection section = getCurrentSection();
            if (section instanceof AbilitySectionInstant) {
                nextSection();
            } else if (section instanceof AbilitySectionDuration sectionDuration) {
                if (ticksInSection >= sectionDuration.duration) nextSection();
            }
        } else {
            tickNotUsing();
            if (getCooldownTimer() > 0) cooldownTimer--;
        }
    }

    public void end() {
        finishLearningTrial();
        if (user instanceof DragonEntity dragon) {
            var trace = DragonCombatDebug.get(dragon);
            if (trace != null) trace.ended(dragon, this);
        }
        ticksInUse = 0;
        ticksInSection = 0;
        isUsing = false;
        cooldownTimer = getMaxCooldown();
        currentSectionIndex = 0;
        if (user instanceof DragonAbilityEntity) {
            ((DragonAbilityEntity) user).setActiveAbility(null);
        }
    }

    public void interrupt() {
        end();
    }

    public void complete() {
        learningOutcome = DragonCombatLearning.Outcome.COMPLETED;
        end();
    }

    protected DragonCombatLearning.Attack learningAttack() {
        return null;
    }

    private void beginLearningTrial() {
        learningTrial = 0L;
        learningTarget = null;
        learningReleased = false;
        learningOutcome = DragonCombatLearning.Outcome.CANCELLED;
        DragonCombatLearning.Attack attack = learningAttack();
        DragonCombatLearning learning = attack == null ? null : learning();
        LivingEntity target = learning == null ? null : ((DragonEntity) user).getTarget();
        if (target == null) return;
        learningTrial = learning.beginAttack(attack, target, learningWindupTicks());
        if (learningTrial == 0L) return;
        learningTarget = target;
        learningTargetStruckAt = target.getLastHurtByMobTimestamp();
    }

    private int learningWindupTicks() {
        int ticks = 0;
        for (DragonAbilitySection section : getSectionTrack()) {
            if (section.sectionType == AbilitySectionType.ACTIVE) break;
            if (section instanceof AbilitySectionDuration duration) ticks += duration.duration;
        }
        return Math.max(1, ticks);
    }

    private void releaseLearningTrial(DragonAbilitySection section) {
        if (learningTrial == 0L || learningReleased || section == null
                || section.sectionType != AbilitySectionType.ACTIVE) return;
        learningReleased = true;
        DragonCombatLearning learning = learning();
        if (learning != null) learning.releaseAttack(learningTrial);
    }

    private void trackLearningHit() {
        if (learningTrial == 0L || learningTarget == null || learningTarget.getLastHurtByMob() != user
                || learningTarget.getLastHurtByMobTimestamp() == learningTargetStruckAt) return;
        learningTargetStruckAt = learningTarget.getLastHurtByMobTimestamp();
        DragonCombatLearning learning = learning();
        if (learning != null) learning.recordHit(learningTrial, learningTarget);
    }

    private void finishLearningTrial() {
        if (learningTrial == 0L) return;
        trackLearningHit();
        long token = learningTrial;
        learningTrial = 0L;
        learningTarget = null;
        DragonCombatLearning learning = learning();
        if (learning != null) learning.finishAttack(token, learningOutcome);
    }

    private DragonCombatLearning learning() {
        return user instanceof DragonEntity dragon && !dragon.level().isClientSide
                ? DragonCombatLearner.get(dragon) : null;
    }

    @SuppressWarnings("unused")
    public void playAnimation(RawAnimation animation) {
        activeAnimation = animation;
        if (user instanceof DragonAbilityEntity) {
            ((DragonAbilityEntity) user).playDragonAnimation(animation);
        }
    }

    @SuppressWarnings("unused")
    public <E extends GeoEntity> PlayState animationPredicate(AnimationState<E> e) {
        if (activeAnimation == null || activeAnimation.getAnimationStages().isEmpty())
            return PlayState.STOP;
        e.getController().setAnimation(activeAnimation);
        return PlayState.CONTINUE;
    }
    public void nextSection() {
        jumpToSection(currentSectionIndex + 1);
    }

    public void jumpToSection(int sectionIndex) {
        endSection(getCurrentSection());
        currentSectionIndex = sectionIndex;
        ticksInSection = 0;
        if (currentSectionIndex >= getSectionTrack().length) {
            complete();
        } else {
            beginSection(getCurrentSection());
            releaseLearningTrial(getCurrentSection());
        }
    }


    public boolean isOverlayAbility() {
        return false;
    }
    public void tickUsing() {}
    public void tickNotUsing() {}
    protected void beginSection(DragonAbilitySection section) {}
    protected void endSection(DragonAbilitySection section) {}
    public boolean canUse() {
        return !isUsing() && cooldownTimer == 0;
    }
    public boolean tryAbility() {
        return true;
    }
    protected boolean canContinueUsing() {
        return true;
    }

    public int getRecoveryTicks() {
        return 10;
    }

    public int getInterruptRecoveryTicks() {
        return getRecoveryTicks();
    }

    @SuppressWarnings("unused")
    public boolean damageInterrupts() {
        return false;
    }

    public boolean isUsing() {
        return isUsing;
    }

    public T getUser() {
        return user;
    }

    public final DragonAttack attack() {
        if (attack == null) {
            attack = user instanceof DragonEntity dragon ? DragonAttack.begin(dragon) : DragonAttack.NONE;
        }
        return attack;
    }

    protected final void linkAttack(DragonAttackLink projectile) {
        if (user instanceof DragonEntity dragon) {
            delayedAttack.link(dragon, attack(), projectile);
        }
    }

    public Level getLevel() {
        return user.level();
    }

    @SuppressWarnings("unused")
    public int getTicksInUse() {
        return ticksInUse;
    }

    public int getTicksInSection() {
        return ticksInSection;
    }

    public int getCooldownTimer() {
        return cooldownTimer;
    }

    public DragonAbilitySection getCurrentSection() {
        if (currentSectionIndex >= getSectionTrack().length) return null;
        return getSectionTrack()[currentSectionIndex];
    }

    @SuppressWarnings("unused")
    public int getCurrentSectionIndex() {
        return currentSectionIndex;
    }

    public DragonAbilitySection[] getSectionTrack() {
        return sectionTrack;
    }

    public int getMaxCooldown() {
        return cooldownMax;
    }

    public DragonAbilityType<T, ? extends DragonAbility<T>> getAbilityType() {
        return abilityType;
    }

    @SuppressWarnings("unused")
    public boolean isAnimating() {
        return isUsing();
    }

    @SuppressWarnings("unused")
    public interface DragonAbilityEntity {
        void setActiveAbility(DragonAbility<?> ability);
        DragonAbility<?> getActiveAbility();
        void playDragonAnimation(RawAnimation animation);
        DragonAbilityType<?, ?>[] getDragonAbilities();
    }
}
