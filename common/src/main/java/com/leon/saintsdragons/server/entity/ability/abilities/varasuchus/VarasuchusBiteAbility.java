package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusBaskingHandler;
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

public class VarasuchusBiteAbility extends DragonAbility<Varasuchus> {
    private static final int SOUND_TICKS = VarasuchusStatProfile.BiteAbility.SOUND_TICKS;
    private static final float BASE_DAMAGE = VarasuchusStatProfile.BiteAbility.BASE_DAMAGE;
    private static final float DEFAULT_ATTACK_DAMAGE = VarasuchusStatProfile.BiteAbility.DEFAULT_ATTACK_DAMAGE;
    private static final double RANGE = VarasuchusStatProfile.BiteAbility.RANGE;
    private static final double HITBOX_HALF_WIDTH = VarasuchusStatProfile.BiteAbility.HITBOX_HALF_WIDTH;
    private static final double HITBOX_HALF_HEIGHT = VarasuchusStatProfile.BiteAbility.HITBOX_HALF_HEIGHT;
    private static final double CLOSE_HIT_RANGE = VarasuchusStatProfile.BiteAbility.CLOSE_HIT_RANGE;
    private static final double ANGLE_DEGREES = VarasuchusStatProfile.BiteAbility.ANGLE_DEGREES;
    private static final double AI_DIRECT_EXTRA_REACH = VarasuchusStatProfile.BiteAbility.AI_DIRECT_EXTRA_REACH;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VarasuchusStatProfile.BiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, VarasuchusStatProfile.BiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, VarasuchusStatProfile.BiteAbility.RECOVERY_TICKS)
    };
    private static final DragonAbilitySection[] BASKING_TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, VarasuchusStatProfile.Basking.BITE_HIT_TICK - 1),
            new AbilitySectionDuration(ACTIVE, 1),
            new AbilitySectionDuration(RECOVERY,
                    VarasuchusStatProfile.Basking.BITE_TICKS - VarasuchusStatProfile.Basking.BITE_HIT_TICK)
    };

    private final boolean baskingBite;
    private boolean appliedHit;
    private LivingEntity baskingTarget;

    public VarasuchusBiteAbility(DragonAbilityType<Varasuchus, VarasuchusBiteAbility> type,
                                 Varasuchus user) {
        this(type, user, false);
    }

    private VarasuchusBiteAbility(DragonAbilityType<Varasuchus, VarasuchusBiteAbility> type,
                                  Varasuchus user, boolean baskingBite) {
        super(type, user, baskingBite ? BASKING_TRACK : TRACK, VarasuchusStatProfile.BiteAbility.COOLDOWN_TICKS);
        this.baskingBite = baskingBite;
    }

    public static VarasuchusBiteAbility baskingBite(DragonAbilityType<Varasuchus, VarasuchusBiteAbility> type,
                                                  Varasuchus user) {
        return new VarasuchusBiteAbility(type, user, true);
    }

    @Override
    public boolean tryAbility() {
        if (!baskingBite) return super.tryAbility();
        Varasuchus dragon = getUser();
        LivingEntity target = dragon.getTarget();
        if (dragon.getBaskingPhase() != VarasuchusBaskingHandler.Phase.BASKING
                || !VarasuchusBaskingHandler.canSnapAt(dragon, target)) return false;
        baskingTarget = target;
        return true;
    }

    @Override
    protected boolean canContinueUsing() {
        return !baskingBite || getUser().getBaskingPhase() == VarasuchusBaskingHandler.Phase.BITE
                && !getUser().isInWaterOrBubble() && !getUser().isVehicle();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == STARTUP) {
            Varasuchus dragon = getUser();
            if (baskingBite) {
                if (!dragon.level().isClientSide) {
                    dragon.getSoundHandler().playMovingEntityClip(ModSounds.VARASUCHUS_BASKING_BITE.get(),
                            1.0F, 1.0F, VarasuchusStatProfile.Basking.BITE_SOUND_TICKS);
                }
            } else {
                dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.ACTION_CONTROLLER, "bite");
                if (!dragon.level().isClientSide) {
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.VARASUCHUS_BITE1.get(), 1.0f, 1.0f, SOUND_TICKS);
                }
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

        Vec3 push = dragon.getLookAngle().scale(VarasuchusStatProfile.BiteAbility.PUSH_STRENGTH);
        target.push(push.x, dragon.isSwimming() ? VarasuchusStatProfile.BiteAbility.AERIAL_OR_SWIM_LIFT : VarasuchusStatProfile.BiteAbility.GROUND_LIFT, push.z);
    }

    private List<LivingEntity> findAllTargetsInCone() {
        Varasuchus dragon = getUser();
        if (baskingBite) {
            return dragon.getTarget() == baskingTarget && VarasuchusBaskingHandler.canSnapAt(dragon, baskingTarget)
                    ? List.of(baskingTarget) : List.of();
        }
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
        return getUser().getConfiguredAbilityDamage("bite_phase1", BASE_DAMAGE);
    }
}
