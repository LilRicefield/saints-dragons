package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.FlamingBiteAbility;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers.IgnivorusAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class IgnivorusFlamingBiteAbility extends DragonAbility<Ignivorus> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, FlamingBiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, FlamingBiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, FlamingBiteAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public IgnivorusFlamingBiteAbility(DragonAbilityType<Ignivorus, IgnivorusFlamingBiteAbility> type,
                                Ignivorus user) {
        super(type, user, TRACK, FlamingBiteAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == STARTUP) {
            Ignivorus dragon = getUser();
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "bite");
            if (!dragon.level().isClientSide) {
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_BITE.get(), 1.0f, 1.0f, FlamingBiteAbility.SOUND_TICKS);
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
            Ignivorus dragon = getUser();

            List<LivingEntity> targets = selectTargets();

            if (targets.isEmpty()) {
                LivingEntity currentTarget = dragon.getTarget();
                if (currentTarget != null && currentTarget.isAlive() && !dragon.isAlly(currentTarget)) {
                    targets = List.of(currentTarget);
                }
            }

            for (LivingEntity target : targets) {
                applyHit(dragon, target);
            }

            appliedHit = true;
        }
    }

    private void applyHit(Ignivorus dragon, LivingEntity target) {
        float damage = resolveBiteDamage();
        float hungerMult = dragon.getHungerMeleeDamageMultiplier();
        DamageSource physicalSource = dragon.level().damageSources().mobAttack(dragon);
        float armorPenDamage = (damage + dragon.scaleAbilityDamage("flaming_bite", FlamingBiteAbility.ARMOR_PENETRATION)) * hungerMult;

        attack().hurt(dragon, target, physicalSource, armorPenDamage);
        target.setSecondsOnFire(FlamingBiteAbility.FIRE_SECONDS);

        Vec3 push = dragon.getLookAngle().scale(dragon.isFlying() ? FlamingBiteAbility.AIR_PUSH : FlamingBiteAbility.GROUND_PUSH);
        target.push(push.x, dragon.isFlying() ? FlamingBiteAbility.AIR_LIFT : FlamingBiteAbility.GROUND_LIFT, push.z);
    }

    private float resolveBiteDamage() {
        return getUser().getConfiguredAbilityDamage("flaming_bite", FlamingBiteAbility.BASE_DAMAGE);
    }

    private List<LivingEntity> selectTargets() {
        Ignivorus dragon = getUser();

        double range = FlamingBiteAbility.RANGE;
        if (dragon.isFlying()) {
            range += FlamingBiteAbility.AIR_RANGE_BONUS;
        }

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
                horizontalInflate(dragon),
                verticalInflate(dragon),
                FlamingBiteAbility.HITBOX_FORWARD_OFFSET,
                entity -> !dragon.isAlly(entity)
        );
    }

    private void sendDebugBox(Ignivorus dragon, double range) {
        if (dragon.level().isClientSide) {
            return;
        }
        if (!DragonAbilityDebug.watching(dragon)) return;
        DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon).offset(FlamingBiteAbility.HITBOX_FORWARD_OFFSET);
        DragonAbilityDebug.sendBox(dragon, attack.sweep(range, horizontalInflate(dragon), verticalInflate(dragon)), FlamingBiteAbility.DEBUG_COLOR, FlamingBiteAbility.DEBUG_TICKS);
    }

    private static double horizontalInflate(Ignivorus dragon) {
        return FlamingBiteAbility.HITBOX_HORIZONTAL_INFLATE
                + (dragon.isFlying() ? FlamingBiteAbility.AIR_HITBOX_INFLATE_BONUS : 0.0D);
    }

    private static double verticalInflate(Ignivorus dragon) {
        return FlamingBiteAbility.HITBOX_VERTICAL_INFLATE
                + (dragon.isFlying() ? FlamingBiteAbility.AIR_HITBOX_INFLATE_BONUS : 0.0D);
    }

    @Override
    protected DragonCombatLearning.Attack learningAttack() {
        return DragonCombatLearning.Attack.MELEE;
    }
}
