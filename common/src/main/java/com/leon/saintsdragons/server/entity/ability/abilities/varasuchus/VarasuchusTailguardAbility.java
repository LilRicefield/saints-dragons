package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler.TailguardMotion;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionInfinite;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;

public class VarasuchusTailguardAbility extends DragonAbility<Varasuchus> {
    private static final int STARTUP_TICKS = VarasuchusStatProfile.TailguardAbility.STARTUP_TICKS;
    private static final int BLEND_TICKS = VarasuchusStatProfile.TailguardAbility.BLEND_TICKS;
    private static final int MAX_HOLD_TICKS = VarasuchusStatProfile.TailguardAbility.MAX_HOLD_TICKS;
    private static final int CANCEL_TICKS = VarasuchusStatProfile.TailguardAbility.CANCEL_TICKS;
    private static final int PARRY_TICKS = VarasuchusStatProfile.TailguardAbility.PARRY_TICKS;
    private static final int GUARD_COOLDOWN_TICKS = VarasuchusStatProfile.TailguardAbility.GUARD_COOLDOWN_TICKS;
    private static final int PARRY_COOLDOWN_TICKS = VarasuchusStatProfile.TailguardAbility.PARRY_COOLDOWN_TICKS;
    private static final float DEFAULT_PARRY_DAMAGE = VarasuchusStatProfile.TailguardAbility.DEFAULT_PARRY_DAMAGE;
    private static final double PARRY_RANGE_SQR = VarasuchusStatProfile.TailguardAbility.PARRY_RANGE_SQR;
    private static final double PARRY_SWEEP_HORIZONTAL = VarasuchusStatProfile.TailguardAbility.PARRY_SWEEP_HORIZONTAL;
    private static final double PARRY_SWEEP_VERTICAL = VarasuchusStatProfile.TailguardAbility.PARRY_SWEEP_VERTICAL;
    private static final double KNOCKBACK_STRENGTH = VarasuchusStatProfile.TailguardAbility.KNOCKBACK_STRENGTH;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionInfinite(ACTIVE)
    };

    private boolean parried;
    private boolean releaseRequested;
    private LivingEntity parriedTarget;
    private String guardTrigger;
    private Phase phase = Phase.STARTUP;
    private int phaseTicks;

    private enum Phase {
        STARTUP,
        HOLD,
        CANCEL,
        PARRY
    }

    public VarasuchusTailguardAbility(DragonAbilityType<Varasuchus, VarasuchusTailguardAbility> type,
                                      Varasuchus user) {
        super(type, user, TRACK, GUARD_COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Varasuchus dragon = getUser();
        return !dragon.isPhaseTwoActive();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        Varasuchus dragon = getUser();
        if (section.sectionType == ACTIVE) {
            parried = false;
            releaseRequested = false;
            parriedTarget = null;
            phase = Phase.STARTUP;
            phaseTicks = 0;
            dragon.lockRiderControls(VarasuchusStatProfile.TailguardAbility.CONTROL_LOCK_REFRESH_TICKS);
            guardTrigger = TailguardMotion.GUARD.trigger(dragon);
            dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.MOVEMENT_CONTROLLER, guardTrigger);
            var guardSound = dragon.isInWaterOrBubble()
                    ? ModSounds.VARASUCHUS_GUARDING_UNDERWATER : ModSounds.VARASUCHUS_GUARDING;
            dragon.getSoundHandler().playClientSound(dragon, dragon.position(), guardSound.get(), 1.2f, 1.0f);
        }
    }

    @Override
    public void tickUsing() {
        Varasuchus dragon = getUser();
        switch (phase) {
            case STARTUP -> {
                phaseTicks++;
                dragon.lockRiderControls(VarasuchusStatProfile.TailguardAbility.CONTROL_LOCK_REFRESH_TICKS);
                if (phaseTicks >= STARTUP_TICKS + BLEND_TICKS) {
                    phase = Phase.HOLD;
                    phaseTicks = 0;
                }
            }
            case HOLD -> {
                phaseTicks++;
                dragon.lockRiderControls(VarasuchusStatProfile.TailguardAbility.CONTROL_LOCK_REFRESH_TICKS);
                if (phaseTicks >= MAX_HOLD_TICKS) {
                    requestRelease();
                }
            }
            case CANCEL -> {
                phaseTicks++;
                if (phaseTicks >= CANCEL_TICKS + BLEND_TICKS) {
                    end();
                }
            }
            case PARRY -> {
                phaseTicks++;
                if (phaseTicks >= PARRY_TICKS + BLEND_TICKS) {
                    end();
                }
            }
        }
    }

    public boolean tryParry(DamageSource source) {
        if (parried || releaseRequested || phase != Phase.HOLD || getCurrentSection() == null || getCurrentSection().sectionType != ACTIVE) {
            return false;
        }

        Entity attacker = source.getEntity();
        if (!(attacker instanceof LivingEntity livingAttacker) || attacker == getUser() || getUser().isAlly(livingAttacker)) {
            return false;
        }
        if (livingAttacker.distanceToSqr(getUser()) > PARRY_RANGE_SQR) {
            return false;
        }

        parried = true;
        parriedTarget = livingAttacker;
        phase = Phase.PARRY;
        phaseTicks = 0;
        Varasuchus dragon = getUser();
        dragon.lockRiderControls(PARRY_TICKS + BLEND_TICKS);
        dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.MOVEMENT_CONTROLLER, TailguardMotion.PARRY.trigger(dragon));
        dragon.getSoundHandler().playClientSound(dragon, dragon.position(), ModSounds.VARASUCHUS_PARRY.get(), 1.4f, 1.0f);
        applyParryHit();
        return true;
    }

    public void requestRelease() {
        if (releaseRequested || parried || phase == Phase.CANCEL || phase == Phase.PARRY || !isUsing()) {
            return;
        }
        releaseRequested = true;
        phase = Phase.CANCEL;
        phaseTicks = 0;
        Varasuchus dragon = getUser();
        dragon.lockRiderControls(CANCEL_TICKS + BLEND_TICKS);
        dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.MOVEMENT_CONTROLLER, TailguardMotion.CANCEL.trigger(dragon));
    }

    private void applyParryHit() {
        Varasuchus dragon = getUser();
        if (dragon.level().isClientSide) {
            return;
        }

        Entity rider = dragon.getControllingPassenger();
        if (rider == null) {
            applyParryHitTo(parriedTarget);
            return;
        }

        AABB sweepBox = dragon.getBoundingBox().inflate(PARRY_SWEEP_HORIZONTAL, PARRY_SWEEP_VERTICAL, PARRY_SWEEP_HORIZONTAL);
        List<LivingEntity> targets = dragon.level().getEntitiesOfClass(
                LivingEntity.class,
                sweepBox,
                target -> target != dragon && target != rider && target.isAlive() && target.attackable() && !dragon.isAlly(target)
        );
        for (LivingEntity target : targets) {
            applyParryHitTo(target);
        }
    }

    private void applyParryHitTo(LivingEntity target) {
        Varasuchus dragon = getUser();
        if (target == null || !target.isAlive()) {
            return;
        }
        attack().hurtPhysical(dragon, target, dragon.damageSources().mobAttack(dragon), resolveParryDamage() * dragon.getHungerMeleeDamageMultiplier());

        Vec3 direction = target.position().subtract(dragon.position());
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = dragon.getLookAngle();
        }
        Vec3 push = direction.normalize().scale(KNOCKBACK_STRENGTH);
        target.push(push.x, VarasuchusStatProfile.TailguardAbility.LIFT_FORCE, push.z);
        target.hurtMarked = true;
    }

    private float resolveParryDamage() {
        return getUser().getConfiguredAbilityDamage("tailguard_parry", DEFAULT_PARRY_DAMAGE);
    }

    @Override
    public int getMaxCooldown() {
        return parried ? PARRY_COOLDOWN_TICKS : GUARD_COOLDOWN_TICKS;
    }

    @Override
    public void end() {
        if (isUsing() && guardTrigger != null && (phase == Phase.STARTUP || phase == Phase.HOLD)) {
            getUser().stopHitboxAnimation(VarasuchusAnimationHandler.MOVEMENT_CONTROLLER, guardTrigger);
        }
        super.end();
        resetState();
    }

    private void resetState() {
        guardTrigger = null;
        parried = false;
        releaseRequested = false;
        parriedTarget = null;
        phase = Phase.STARTUP;
        phaseTicks = 0;
    }
}
