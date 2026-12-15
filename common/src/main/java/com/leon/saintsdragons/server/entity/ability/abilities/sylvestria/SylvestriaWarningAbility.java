package com.leon.saintsdragons.server.entity.ability.abilities.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public final class SylvestriaWarningAbility extends DragonAbility<Sylvestria> {
    private static final DragonAbilitySection[] TRACK = {
            new AbilitySectionDuration(STARTUP, Wild.WARN_ANIMATION_TICKS)
    };

    public SylvestriaWarningAbility(DragonAbilityType<Sylvestria, SylvestriaWarningAbility> type, Sylvestria dragon) {
        super(type, dragon, TRACK, Wild.WARN_COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Sylvestria dragon = getUser();
        return !dragon.level().isClientSide && dragon.isAlive() && !dragon.isDying()
                && !dragon.isTame() && !dragon.isBaby() && !dragon.isVehicle() && !dragon.isPassenger()
                && !dragon.isAerial() && !dragon.isInWaterOrBubble() && !dragon.isInLava()
                && !dragon.isOrderedToSit() && !dragon.isInSitTransition() && !dragon.isSleepLocked();
    }

    @Override
    protected boolean canContinueUsing() {
        return tryAbility();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null || section.sectionType != STARTUP) return;
        getUser().setGroundFeatherFlareLocked(true);
        getUser().triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, SylvestriaAnimationHandler.WARNING_TRIGGER);
        if (!getUser().level().isClientSide) {
            getUser().getSoundHandler().playMovingEntitySound(ModSounds.SYLVESTRIA_WARNING.get(),
                    Wild.WARN_SOUND_VOLUME, 1.0F, Wild.WARN_ANIMATION_TICKS);
        }
    }

    @Override
    public boolean damageInterrupts() {
        return true;
    }

    @Override
    public int getRecoveryTicks() {
        return 0;
    }

    @Override
    public void end() {
        getUser().setGroundFeatherFlareLocked(false);
        getUser().stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, SylvestriaAnimationHandler.WARNING_TRIGGER);
        super.end();
    }
}
