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
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class VolitansBiteAbility extends DragonAbility<Volitans> {
    private static final int SOUND_TICKS = VolitansStatProfile.BiteAbility.SOUND_TICKS;
    private static final float BASE_DAMAGE = VolitansStatProfile.BiteAbility.BASE_DAMAGE;
    private static final double RANGE = VolitansStatProfile.BiteAbility.RANGE;
    private static final double HITBOX_FORWARD_OFFSET = VolitansStatProfile.BiteAbility.HITBOX_FORWARD_OFFSET;
    private static final int DEBUG_COLOR = VolitansStatProfile.BiteAbility.DEBUG_COLOR;
    private static final int DEBUG_TICKS = VolitansStatProfile.BiteAbility.DEBUG_TICKS;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VolitansStatProfile.BiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VolitansStatProfile.BiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VolitansStatProfile.BiteAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public VolitansBiteAbility(DragonAbilityType<Volitans, VolitansBiteAbility> type, Volitans user) {
        super(type, user, TRACK, VolitansStatProfile.BiteAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            getUser().triggerHitboxAnimation(VolitansAnimationHandler.FAST_ACTION_CONTROLLER, "bite");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(
                        ModSounds.VOLITANS_BITE.get(),
                        1.4f,
                        1.0f,
                        SOUND_TICKS
                );
            }
            appliedHit = false;
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE || appliedHit) {
            return;
        }

        List<LivingEntity> targets = findTargets();
        for (LivingEntity target : targets) {
            applyHit(target);
        }
        appliedHit = true;
    }

    private List<LivingEntity> findTargets() {
        Volitans dragon = getUser();

        if (dragon.getControllingPassenger() == null) {
            LivingEntity target = dragon.getTarget();
            sendDebugBox(dragon);
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            return List.of();
        }

        sendDebugBox(dragon);
        return DragonMeleeGeometry.findBodySweepTargets(
                dragon,
                RANGE,
                VolitansStatProfile.BiteAbility.HITBOX_HORIZONTAL_INFLATE,
                VolitansStatProfile.BiteAbility.HITBOX_VERTICAL_INFLATE,
                HITBOX_FORWARD_OFFSET,
                entity -> !dragon.isAlly(entity)
        );
    }

    private void sendDebugBox(Volitans dragon) {
        if (dragon.level().isClientSide) {
            return;
        }
        if (!DragonAbilityDebug.watching(dragon)) return;
        DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon).offset(HITBOX_FORWARD_OFFSET);
        DragonAbilityDebug.sendBox(dragon, attack.sweep(RANGE, VolitansStatProfile.BiteAbility.HITBOX_HORIZONTAL_INFLATE, VolitansStatProfile.BiteAbility.HITBOX_VERTICAL_INFLATE), DEBUG_COLOR, DEBUG_TICKS);
    }

    private void applyHit(LivingEntity target) {
        Volitans dragon = getUser();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);

        float damage = dragon.getConfiguredAbilityDamage("bite", BASE_DAMAGE);
        damage *= dragon.getHungerMeleeDamageMultiplier();

        attack().hurtPhysical(dragon, target, source, damage);
        Vec3 push = dragon.getLookAngle().scale(VolitansStatProfile.BiteAbility.PUSH_STRENGTH);
        target.push(push.x, VolitansStatProfile.BiteAbility.LIFT_FORCE, push.z);
    }

    @Override
    protected DragonCombatLearning.Attack learningAttack() {
        return DragonCombatLearning.Attack.MELEE;
    }
}
