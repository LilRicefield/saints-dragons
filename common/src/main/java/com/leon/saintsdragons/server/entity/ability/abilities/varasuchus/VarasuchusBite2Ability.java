package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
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

public class VarasuchusBite2Ability extends DragonAbility<Varasuchus> {
    private static final int SOUND_TICKS = VarasuchusStatProfile.Bite2Ability.SOUND_TICKS;
    private static final float BASE_DAMAGE = VarasuchusStatProfile.Bite2Ability.BASE_DAMAGE;
    private static final float DEFAULT_ATTACK_DAMAGE = VarasuchusStatProfile.Bite2Ability.DEFAULT_ATTACK_DAMAGE;
    private static final double RANGE = VarasuchusStatProfile.Bite2Ability.RANGE;
    private static final double HITBOX_HALF_WIDTH = VarasuchusStatProfile.Bite2Ability.HITBOX_HALF_WIDTH;
    private static final double HITBOX_HALF_HEIGHT = VarasuchusStatProfile.Bite2Ability.HITBOX_HALF_HEIGHT;
    private static final double CLOSE_HIT_RANGE = VarasuchusStatProfile.Bite2Ability.CLOSE_HIT_RANGE;
    private static final double ANGLE_DEGREES = VarasuchusStatProfile.Bite2Ability.ANGLE_DEGREES;


    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VarasuchusStatProfile.Bite2Ability.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VarasuchusStatProfile.Bite2Ability.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VarasuchusStatProfile.Bite2Ability.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public VarasuchusBite2Ability(DragonAbilityType<Varasuchus, VarasuchusBite2Ability> type,
                                  Varasuchus user) {
        super(type, user, TRACK, VarasuchusStatProfile.Bite2Ability.COOLDOWN_TICKS);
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
            dragon.triggerAnim(VarasuchusAnimationHandler.ACTION_CONTROLLER, "bite2");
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
        target.hurt(source, damage);
        Vec3 push = dragon.getLookAngle().scale(VarasuchusStatProfile.Bite2Ability.PUSH_STRENGTH);
        target.push(push.x, dragon.isSwimming() ? VarasuchusStatProfile.Bite2Ability.AERIAL_OR_SWIM_LIFT : VarasuchusStatProfile.Bite2Ability.GROUND_LIFT, push.z);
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
        return (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.VARASUCHUS_ID)
                .abilityDamage("bite_phase2", BASE_DAMAGE);
    }
}
