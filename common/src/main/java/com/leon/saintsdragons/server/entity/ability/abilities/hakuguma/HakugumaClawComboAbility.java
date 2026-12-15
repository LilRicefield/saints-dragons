package com.leon.saintsdragons.server.entity.ability.abilities.hakuguma;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.ClawCombo;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonAttack;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Arrays;
import java.util.function.Supplier;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;

public final class HakugumaClawComboAbility extends DragonAbility<Hakuguma> {
    public enum Stage {
        RIGHT_START("claw_right_start", ClawCombo.OPENING_HIT_TICK, ModSounds.HAKUGUMA_CLAW_RIGHT_START, 24),
        LEFT_SWIPE("claw_right_to_claw_left", ClawCombo.FOLLOW_UP_HIT_TICK, ModSounds.HAKUGUMA_CLAW_RIGHT_TO_CLAW_LEFT, 18),
        RIGHT_SWIPE("claw_left_to_claw_right", ClawCombo.FOLLOW_UP_HIT_TICK, ModSounds.HAKUGUMA_CLAW_LEFT_TO_CLAW_RIGHT, 16),
        RIGHT_END("claw_right_end", -1, ModSounds.HAKUGUMA_CLAW_RIGHT_END, 26),
        LEFT_END("claw_left_end", -1, ModSounds.HAKUGUMA_CLAW_LEFT_END, 34);

        private final String clip;
        private final int hitTick;
        private final Supplier<SoundEvent> sound;
        private final int soundTicks;

        Stage(String clip, int hitTick, Supplier<SoundEvent> sound, int soundTicks) {
            this.clip = clip;
            this.hitTick = hitTick;
            this.sound = sound;
            this.soundTicks = soundTicks;
        }

        public String clip() {
            return clip;
        }

        public boolean isSwipe() {
            return hitTick >= 0;
        }
    }

    private static final Stage[] STAGES = Stage.values();
    private static final DragonAbilitySection[] TRACK = Arrays.stream(STAGES)
            .map(stage -> new AbilitySectionDuration(stage.isSwipe() ? ACTIVE : RECOVERY, ClawCombo.CLIP_TICKS))
            .toArray(DragonAbilitySection[]::new);

    private boolean nextClickQueued;
    private int swipesStarted;

    public HakugumaClawComboAbility(DragonAbilityType<Hakuguma, HakugumaClawComboAbility> type, Hakuguma dragon) {
        super(type, dragon, TRACK);
    }

    @Override
    public boolean tryAbility() {
        return getUser().canUseGroundAttack();
    }

    public void queueNextClick() {
        if (isUsing() && tryAbility()) nextClickQueued = true;
    }

    public boolean isSwiping() {
        return isUsing() && stage().isSwipe();
    }

    public boolean isFollowUpQueued() {
        return nextClickQueued;
    }

    public int getSwipesStarted() {
        return swipesStarted;
    }

    @Override
    public void tick() {
        if (isUsing() && !tryAbility()) {
            interrupt();
            return;
        }
        super.tick();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        Hakuguma dragon = getUser();
        Stage stage = stage();
        if (stage.isSwipe()) swipesStarted++;
        dragon.triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, stage.clip());
        dragon.getSoundHandler().playMovingEntityClip(stage.sound.get(), 1.0F, 1.0F, stage.soundTicks);
    }

    @Override
    public void tickUsing() {
        if (getTicksInSection() != stage().hitTick) return;

        Hakuguma dragon = getUser();
        double attributeBonus = dragon.getAttributeValue(Attributes.ATTACK_DAMAGE)
                - HakugumaStatProfile.Entity.ATTRIBUTE_ATTACK_DAMAGE;
        double baseDamage = dragon.getConfiguredDragonAttributes().abilityDamage("claw", ClawCombo.BASE_DAMAGE);
        float damage = dragon.scaleAbilityDamage("claw", baseDamage + attributeBonus)
                * dragon.getHungerMeleeDamageMultiplier();
        DragonAttack swipe = DragonAttack.begin(dragon);
        for (LivingEntity target : DragonMeleeGeometry.findBodySweepTargets(dragon, ClawCombo.RANGE,
                ClawCombo.HITBOX_HALF_WIDTH, ClawCombo.HITBOX_HALF_HEIGHT, ClawCombo.FORWARD_OFFSET,
                entity -> dragon.canTarget(entity) && !dragon.hasPassenger(entity) && dragon.hasLineOfSight(entity))) {
            swipe.hurtPhysical(dragon, target, dragon.damageSources().mobAttack(dragon), damage);
        }
    }

    @Override
    public void nextSection() {
        boolean repeat = nextClickQueued;
        nextClickQueued = false;
        switch (stage()) {
            case RIGHT_START, RIGHT_SWIPE -> jumpToSection((repeat ? Stage.LEFT_SWIPE : Stage.RIGHT_END).ordinal());
            case LEFT_SWIPE -> jumpToSection((repeat ? Stage.RIGHT_SWIPE : Stage.LEFT_END).ordinal());
            case RIGHT_END, LEFT_END -> {
                if (repeat) jumpToSection(Stage.RIGHT_START.ordinal());
                else complete();
            }
        }
    }

    @Override
    public void end() {
        getUser().stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, stage().clip());
        nextClickQueued = false;
        super.end();
    }

    @Override
    public int getRecoveryTicks() {
        return 0; // The end clip already supplies recovery.
    }

    private Stage stage() {
        return STAGES[getCurrentSectionIndex()];
    }
}
