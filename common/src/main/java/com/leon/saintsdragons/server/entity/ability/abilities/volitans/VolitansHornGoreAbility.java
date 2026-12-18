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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class VolitansHornGoreAbility extends DragonAbility<Volitans> {
    private static final int HORN_GORE_SOUND_TICKS = VolitansStatProfile.HornGoreAbility.HORN_GORE_SOUND_TICKS; // 1.5s
    private static final float BASE_DAMAGE = VolitansStatProfile.HornGoreAbility.BASE_DAMAGE;
    private static final double RANGE = VolitansStatProfile.HornGoreAbility.RANGE;
    private static final double HITBOX_FORWARD_OFFSET = VolitansStatProfile.HornGoreAbility.HITBOX_FORWARD_OFFSET;
    private static final int DEBUG_COLOR = VolitansStatProfile.HornGoreAbility.DEBUG_COLOR;
    private static final int DEBUG_TICKS = VolitansStatProfile.HornGoreAbility.DEBUG_TICKS;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VolitansStatProfile.HornGoreAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VolitansStatProfile.HornGoreAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VolitansStatProfile.HornGoreAbility.RECOVERY_TICKS)
    };

    private final Set<Integer> hitIds = new HashSet<>();
    private boolean sentDebugThisUse;

    public VolitansHornGoreAbility(DragonAbilityType<Volitans, VolitansHornGoreAbility> type, Volitans user) {
        super(type, user, TRACK, VolitansStatProfile.HornGoreAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "horn_gore");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(
                        ModSounds.VOLITANS_HORN_GORE.get(),
                        1.4f,
                        1.0f,
                        HORN_GORE_SOUND_TICKS
                );
            }
            hitIds.clear();
            sentDebugThisUse = false;
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE) {
            return;
        }

        for (LivingEntity target : findTargets()) {
            if (hitIds.add(target.getId())) {
                applyGore(target);
            }
        }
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
                VolitansStatProfile.HornGoreAbility.HITBOX_HORIZONTAL_INFLATE,
                VolitansStatProfile.HornGoreAbility.HITBOX_VERTICAL_INFLATE,
                HITBOX_FORWARD_OFFSET,
                entity -> !dragon.isAlly(entity)
        );
    }

    private void sendDebugBox(Volitans dragon, double range) {
        if (sentDebugThisUse || dragon.level().isClientSide) {
            return;
        }
        if (!DragonAbilityDebug.watching(dragon)) return;
        DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon).offset(HITBOX_FORWARD_OFFSET);
        DragonAbilityDebug.sendBox(dragon, attack.sweep(range, VolitansStatProfile.HornGoreAbility.HITBOX_HORIZONTAL_INFLATE, VolitansStatProfile.HornGoreAbility.HITBOX_VERTICAL_INFLATE), DEBUG_COLOR, DEBUG_TICKS);
        sentDebugThisUse = true;
    }

    private void applyGore(LivingEntity target) {
        Volitans dragon = getUser();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        float damage = dragon.getConfiguredAbilityDamage("horn_gore", BASE_DAMAGE) * dragon.getHungerMeleeDamageMultiplier();
        attack().hurtPhysical(dragon, target, source, damage);

        Vec3 look = dragon.getLookAngle().normalize();
        target.knockback(VolitansStatProfile.HornGoreAbility.KNOCKBACK_STRENGTH, -look.x, -look.z);
        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(motion.x, Math.max(motion.y, 0.35), motion.z);
    }

    @Override
    protected DragonCombatLearning.Attack learningAttack() {
        return DragonCombatLearning.Attack.MELEE;
    }
}
