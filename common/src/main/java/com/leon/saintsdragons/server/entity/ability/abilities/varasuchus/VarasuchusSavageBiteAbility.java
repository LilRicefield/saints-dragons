package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class VarasuchusSavageBiteAbility extends DragonAbility<Varasuchus> {
    private static final int SOUND_TICKS = VarasuchusStatProfile.SavageBiteAbility.SOUND_TICKS;
    private static final float BASE_DAMAGE = VarasuchusStatProfile.SavageBiteAbility.BASE_DAMAGE;
    private static final float DEFAULT_ATTACK_DAMAGE = VarasuchusStatProfile.SavageBiteAbility.DEFAULT_ATTACK_DAMAGE;
    private static final double RANGE = VarasuchusStatProfile.SavageBiteAbility.RANGE;
    private static final double HITBOX_HALF_WIDTH = VarasuchusStatProfile.SavageBiteAbility.HITBOX_HALF_WIDTH;
    private static final double HITBOX_HALF_HEIGHT = VarasuchusStatProfile.SavageBiteAbility.HITBOX_HALF_HEIGHT;
    private static final double CLOSE_HIT_RANGE = VarasuchusStatProfile.SavageBiteAbility.CLOSE_HIT_RANGE;
    private static final double ANGLE_DEGREES = VarasuchusStatProfile.SavageBiteAbility.ANGLE_DEGREES;


    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VarasuchusStatProfile.SavageBiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VarasuchusStatProfile.SavageBiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VarasuchusStatProfile.SavageBiteAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public VarasuchusSavageBiteAbility(DragonAbilityType<Varasuchus, VarasuchusSavageBiteAbility> type,
                                  Varasuchus user) {
        super(type, user, TRACK, VarasuchusStatProfile.SavageBiteAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        return getUser().isPhaseTwoActive();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == STARTUP) {
            Varasuchus dragon = getUser();
            dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.ACTION_CONTROLLER, "bite2");
            if (!dragon.level().isClientSide) {
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.VARASUCHUS_BITE2.get(), 1.0f, 1.0f, SOUND_TICKS);
            }
            appliedHit = false;
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null) {
            return;
        }

        if (section.sectionType == ACTIVE && !appliedHit) {
            Varasuchus dragon = getUser();
            List<LivingEntity> targets = findAllTargetsInCone();

            for (LivingEntity target : targets) {
                applyHit(dragon, target);
            }

            appliedHit = true;
        }
    }

    private void applyHit(Varasuchus dragon, LivingEntity target) {
        float damage = resolveBaseDamage();
        AttributeInstance attackAttr = dragon.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            double value = attackAttr.getValue();
            if (value > 0) {
                damage *= (float) (value / DEFAULT_ATTACK_DAMAGE);
            }
        }

        damage *= dragon.getHungerMeleeDamageMultiplier();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        attack().hurtPhysical(dragon, target, source, damage);
        Vec3 push = dragon.getLookAngle().scale(VarasuchusStatProfile.SavageBiteAbility.PUSH_STRENGTH);
        target.push(push.x, dragon.isSwimming() ? VarasuchusStatProfile.SavageBiteAbility.AERIAL_OR_SWIM_LIFT : VarasuchusStatProfile.SavageBiteAbility.GROUND_LIFT, push.z);
    }

    private List<LivingEntity> findAllTargetsInCone() {
        Varasuchus dragon = getUser();
        boolean ridden = dragon.getControllingPassenger() != null;

        if (!ridden) {
            LivingEntity target = dragon.getTarget();
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            return List.of();
        }

        return DragonMeleeGeometry.findForwardTargets(
                dragon,
                RANGE,
                HITBOX_HALF_WIDTH,
                HITBOX_HALF_HEIGHT,
                ANGLE_DEGREES,
                CLOSE_HIT_RANGE,
                entity -> !dragon.isAlly(entity)
        );
    }

    private float resolveBaseDamage() {
        return getUser().getConfiguredAbilityDamage("savage_bite", BASE_DAMAGE);
    }
}
