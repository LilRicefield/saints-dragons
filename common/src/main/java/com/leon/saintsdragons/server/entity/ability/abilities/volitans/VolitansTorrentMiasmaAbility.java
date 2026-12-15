package com.leon.saintsdragons.server.entity.ability.abilities.volitans;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.dragons.volitans.handlers.VolitansAnimationHandler;
import net.minecraft.world.phys.Vec3;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class VolitansTorrentMiasmaAbility extends DragonAbility<Volitans> {

    private static final int STARTUP_TICKS = VolitansStatProfile.TorrentMiasmaAbility.STARTUP_TICKS;
    private static final int ACTIVE_TICKS_CAP = 20 * 60; // hard failsafe cap, real duration is config-driven
    private static final int COOLDOWN_TICKS = VolitansStatProfile.TorrentMiasmaAbility.COOLDOWN_TICKS;
    private static final int BREATH_START_SOUND_TICKS = VolitansStatProfile.TorrentMiasmaAbility.BREATH_START_SOUND_TICKS;
    private static final int BREATH_END_SOUND_TICKS = VolitansStatProfile.TorrentMiasmaAbility.BREATH_END_SOUND_TICKS;
    private static final float BREATH_VOLUME = VolitansStatProfile.TorrentMiasmaAbility.BREATH_VOLUME;
    private boolean aiControlled;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, ACTIVE_TICKS_CAP)
    };

    public VolitansTorrentMiasmaAbility(DragonAbilityType<Volitans, VolitansTorrentMiasmaAbility> type, Volitans user) {
        super(type, user, TRACK, COOLDOWN_TICKS);
    }

    @Override
    public boolean canUse() {
        return super.canUse() && getUser().canUseCurrentBreathMode();
    }

    @Override
    protected void endSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == ACTIVE) {
            getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "breath_end");
            getUser().setBreathing(false);
            playBreathEndSound();
            getUser().setBreathMode(0); // always revert to water when breath stops
        }
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        Volitans dragon = getUser();
        if (section.sectionType == STARTUP) {
            aiControlled = !dragon.level().isClientSide && dragon.getControllingPassenger() == null;
            if (aiControlled) dragon.getBreathCombat().begin();
            if (!dragon.canUseCurrentBreathMode()) {
                interrupt();
                return;
            }
            dragon.triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "breath_start");
            dragon.setBreathing(false);
            dragon.startBreathIntro();
            playBreathStartSound();
            return;
        }
        if (section.sectionType == ACTIVE) {
            dragon.triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "breathing");
            dragon.setBreathing(true);
            if (aiControlled) dragon.getBreathCombat().startedBreathing();
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        Volitans dragon = getUser();
        if (section == null || dragon.level().isClientSide) {
            return;
        }
        if (aiControlled && !dragon.getBreathCombat().continueBreath(
                dragon.getTarget(), section.sectionType == ACTIVE, getTicksInSection())) {
            interrupt();
            return;
        }
        if (!aiControlled && dragon.getControllingPassenger() == null) {
            interrupt();
            return;
        }
        if (section.sectionType != ACTIVE) return;

        int activeTicksMax = Math.max(1, (int) Math.round(dragon.getConfiguredExtra("breath_active_ticks_max", 20.0D * 12.0D)));
        if (getTicksInSection() >= activeTicksMax) {
            interrupt();
            return;
        }

        Vec3 origin = dragon.getBreathOrigin();
        Vec3 direction = dragon.refreshBreathAimDirection(origin);
        if (direction == null || direction.lengthSqr() < 1.0E-6) {
            return;
        }

        float drainPerTick = (float) dragon.getConfiguredExtra("breath_drain_per_tick", 1.0D / (20.0D * 12.0D));
        if (!dragon.drainCurrentBreathEnergy(drainPerTick)) {
            interrupt();
            return;
        }
        // Only emission is throttled; energy, duration and AI aiming update every tick.
        if ((dragon.tickCount & 1) == 0) dragon.emitBreathSection(origin, direction);
    }

    @Override
    protected boolean canContinueUsing() {
        Volitans dragon = getUser();
        return dragon.isAlive() && !dragon.isRemoved();
    }

    @Override
    public void end() {
        getUser().getCombatAim().clear();
        if (aiControlled) getUser().getBreathCombat().end();
        aiControlled = false;
        super.end();
    }

    @Override
    public void interrupt() {
        getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "breath_end");
        getUser().setBreathing(false);
        playBreathEndSound();
        getUser().setBreathMode(0); // always revert to water when breath is interrupted/released
        super.interrupt();
    }

    private void playBreathStartSound() {
        Volitans dragon = getUser();
        if (dragon.level().isClientSide) {
            return;
        }
        float pitch = 0.96f + dragon.getRandom().nextFloat() * 0.08f;
        dragon.getSoundHandler().playMovingEntitySound(
                ModSounds.VOLITANS_BREATH_START.get(),
                BREATH_VOLUME,
                pitch,
                BREATH_START_SOUND_TICKS
        );
    }

    private void playBreathEndSound() {
        Volitans dragon = getUser();
        if (dragon.level().isClientSide) {
            return;
        }
        float pitch = 0.96f + dragon.getRandom().nextFloat() * 0.08f;
        dragon.getSoundHandler().playMovingEntitySound(
                ModSounds.VOLITANS_BREATH_END.get(),
                BREATH_VOLUME,
                pitch,
                BREATH_END_SOUND_TICKS
        );
    }
}
