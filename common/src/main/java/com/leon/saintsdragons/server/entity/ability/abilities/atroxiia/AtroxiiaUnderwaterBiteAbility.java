package com.leon.saintsdragons.server.entity.ability.abilities.atroxiia;

import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.handlers.AtroxiiaAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public final class AtroxiiaUnderwaterBiteAbility extends DragonAbility<Atroxiia> {
    private static final float BASE_DAMAGE = AtroxiiaStatProfile.UnderwaterBiteAbility.BASE_DAMAGE;
    private static final double RANGE = AtroxiiaStatProfile.UnderwaterBiteAbility.RANGE;
    private static final double HITBOX_HALF_WIDTH = AtroxiiaStatProfile.UnderwaterBiteAbility.HITBOX_HALF_WIDTH;
    private static final double HITBOX_HALF_HEIGHT = AtroxiiaStatProfile.UnderwaterBiteAbility.HITBOX_HALF_HEIGHT;
    private static final double ANGLE_DEGREES = AtroxiiaStatProfile.UnderwaterBiteAbility.ANGLE_DEGREES;
    private static final double CLOSE_HIT_RANGE = AtroxiiaStatProfile.UnderwaterBiteAbility.CLOSE_HIT_RANGE;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, AtroxiiaStatProfile.UnderwaterBiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, AtroxiiaStatProfile.UnderwaterBiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, AtroxiiaStatProfile.UnderwaterBiteAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public AtroxiiaUnderwaterBiteAbility(
            DragonAbilityType<Atroxiia, AtroxiiaUnderwaterBiteAbility> type,
            Atroxiia user) {
        super(type, user, TRACK, AtroxiiaStatProfile.UnderwaterBiteAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Atroxiia dragon = getUser();
        if (dragon.isBaby() || !dragon.isInWaterOrBubble()) {
            return false;
        }
        if (dragon.getControllingPassenger() != null) {
            return true;
        }
        LivingEntity target = dragon.getTarget();
        return !dragon.isVehicle()
                && !dragon.isPassenger()
                && dragon.isTargetValid(target)
                && dragon.canTarget(target);
    }

    @Override
    public boolean isOverlayAbility() {
        return true;
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == STARTUP) {
            Atroxiia dragon = getUser();
            dragon.triggerAnim(AtroxiiaAnimationHandler.FAST_ACTION_CONTROLLER, "underwater_bite");
            dragon.getSoundHandler().playMovingEntitySound(
                    ModSounds.ATROXIIA_UNDERWATER_BITE.get(), 1.0F, 1.0F, 20);
            appliedHit = false;
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE || appliedHit) {
            return;
        }

        Atroxiia dragon = getUser();
        for (LivingEntity target : findTargets(dragon)) {
            applyHit(dragon, target);
        }
        appliedHit = true;
    }

    private List<LivingEntity> findTargets(Atroxiia dragon) {
        if (dragon.getControllingPassenger() == null) {
            LivingEntity target = dragon.getTarget();
            double combinedRadii = target == null
                    ? 0.0D
                    : (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
            double gap = target == null
                    ? Double.MAX_VALUE
                    : Math.max(0.0D, dragon.distanceTo(target) - combinedRadii);
            return DragonMeleeGeometry.isDirectAiTargetValid(dragon, target) && gap <= RANGE
                    ? List.of(target)
                    : List.of();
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

    private void applyHit(Atroxiia dragon, LivingEntity target) {
        float damage = (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.ATROXIIA_ID)
                .abilityDamage("underwater_bite", BASE_DAMAGE);
        damage *= dragon.getHungerMeleeDamageMultiplier();

        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        target.hurt(source, damage);

        Vec3 push = DragonMeleeGeometry.forwardAttack(dragon).forward().scale(AtroxiiaStatProfile.UnderwaterBiteAbility.PUSH_STRENGTH);
        target.push(push.x, AtroxiiaStatProfile.UnderwaterBiteAbility.LIFT_FORCE, push.z);
    }
}
