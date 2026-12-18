package com.leon.saintsdragons.server.entity.ability.abilities.volitans;

import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.dragons.volitans.handlers.VolitansAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class VolitansClawAbility extends DragonAbility<Volitans> {
    private static final float BASE_DAMAGE = VolitansStatProfile.ClawAbility.BASE_DAMAGE;
    private static final double RANGE = VolitansStatProfile.ClawAbility.RANGE;
    private static final double HITBOX_FORWARD_OFFSET = VolitansStatProfile.ClawAbility.HITBOX_FORWARD_OFFSET;
    private static final int DEBUG_COLOR = VolitansStatProfile.ClawAbility.DEBUG_COLOR;
    private static final int DEBUG_TICKS = VolitansStatProfile.ClawAbility.DEBUG_TICKS;
    private static final int CLAW_SOUND_TICKS = VolitansStatProfile.ClawAbility.CLAW_SOUND_TICKS; // 1.3s

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VolitansStatProfile.ClawAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VolitansStatProfile.ClawAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VolitansStatProfile.ClawAbility.RECOVERY_TICKS)
    };

    private final boolean useLeftClaw;
    private boolean appliedHit;

    public VolitansClawAbility(DragonAbilityType<Volitans, VolitansClawAbility> type, Volitans user) {
        super(type, user, TRACK, VolitansStatProfile.ClawAbility.COOLDOWN_TICKS);
        // Alternate swipes to make spam look less repetitive.
        this.useLeftClaw = user.getRandom().nextBoolean();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            Volitans dragon = getUser();
            String controller = isAerial(dragon)
                    ? VolitansAnimationHandler.AIR_ACTION_CONTROLLER
                    : VolitansAnimationHandler.ACTION_CONTROLLER;
            dragon.triggerHitboxAnimation(controller, useLeftClaw ? "swipe_left" : "swipe_right");
            if (!dragon.level().isClientSide) {
                float pitch = 0.96f + dragon.getRandom().nextFloat() * 0.08f;
                dragon.getSoundHandler().playMovingEntitySound(
                        ModSounds.VOLITANS_CLAWS.get(),
                        1.9f,
                        pitch,
                        CLAW_SOUND_TICKS
                );
            }
            appliedHit = false;
        }
    }

    private boolean isAerial(Volitans dragon) {
        return dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE || appliedHit) {
            return;
        }

        for (LivingEntity target : findTargets()) {
            applyHit(target);
        }
        appliedHit = true;
    }

    private List<LivingEntity> findTargets() {
        Volitans dragon = getUser();
        double range = RANGE;

        if (dragon.getControllingPassenger() == null) {
            LivingEntity target = dragon.getTarget();
            sendDebugBox(dragon, range);
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            return List.of();
        }

        sendDebugBox(dragon, range);
        return DragonMeleeGeometry.findBodySweepTargets(
                dragon,
                range,
                VolitansStatProfile.ClawAbility.HITBOX_HORIZONTAL_INFLATE,
                VolitansStatProfile.ClawAbility.HITBOX_VERTICAL_INFLATE,
                HITBOX_FORWARD_OFFSET,
                entity -> !dragon.isAlly(entity)
        );
    }

    private void sendDebugBox(Volitans dragon, double range) {
        if (dragon.level().isClientSide) {
            return;
        }
        if (!DragonAbilityDebug.watching(dragon)) return;
        DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon).offset(HITBOX_FORWARD_OFFSET);
        DragonAbilityDebug.sendBox(dragon, attack.sweep(range, VolitansStatProfile.ClawAbility.HITBOX_HORIZONTAL_INFLATE, VolitansStatProfile.ClawAbility.HITBOX_VERTICAL_INFLATE), DEBUG_COLOR, DEBUG_TICKS);
    }

    private void applyHit(LivingEntity target) {
        Volitans dragon = getUser();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        float damage = dragon.getConfiguredAbilityDamage("claw", BASE_DAMAGE) * dragon.getHungerMeleeDamageMultiplier();
        attack().hurtPhysical(dragon, target, source, damage);
    }

    @Override
    protected DragonCombatLearning.Attack learningAttack() {
        return DragonCombatLearning.Attack.MELEE;
    }
}
