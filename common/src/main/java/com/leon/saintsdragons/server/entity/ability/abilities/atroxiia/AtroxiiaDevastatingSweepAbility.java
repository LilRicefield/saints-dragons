package com.leon.saintsdragons.server.entity.ability.abilities.atroxiia;

import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class AtroxiiaDevastatingSweepAbility extends DragonAbility<Atroxiia> {
    private static final float BASE_DAMAGE = AtroxiiaStatProfile.DevastatingSweepAbility.BASE_DAMAGE;
    private static final int HIT_TICK = AtroxiiaStatProfile.DevastatingSweepAbility.HIT_TICK;
    private static final int ACTIVE_TICKS = AtroxiiaStatProfile.DevastatingSweepAbility.ACTIVE_TICKS;
    private static final int RECOVERY_TICKS = AtroxiiaStatProfile.DevastatingSweepAbility.RECOVERY_TICKS;
    private static final double RADIUS = AtroxiiaStatProfile.DevastatingSweepAbility.RADIUS;
    private static final double VERTICAL_RANGE = AtroxiiaStatProfile.DevastatingSweepAbility.VERTICAL_RANGE;
    private static final double KNOCKBACK = AtroxiiaStatProfile.DevastatingSweepAbility.KNOCKBACK;
    private static final double KNOCKBACK_Y = AtroxiiaStatProfile.DevastatingSweepAbility.KNOCKBACK_Y;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, HIT_TICK),
            new AbilitySectionDuration(ACTIVE, ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public AtroxiiaDevastatingSweepAbility(DragonAbilityType<Atroxiia, AtroxiiaDevastatingSweepAbility> type, Atroxiia user) {
        super(type, user, TRACK, AtroxiiaStatProfile.DevastatingSweepAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        return getUser().canUseGroundCombatAbility();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == STARTUP) {
            Atroxiia dragon = getUser();
            dragon.triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, "devastating_sweep");
            dragon.getSoundHandler().playMovingEntitySound(ModSounds.ATROXIIA_DEVASTATING_SWEEP.get(), 1.4f, 1.0f, AtroxiiaStatProfile.DevastatingSweepAbility.SOUND_TICKS);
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

    private void applyHit(Atroxiia dragon, LivingEntity target) {
        var config = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.ATROXIIA_ID);
        float damage = dragon.getConfiguredAbilityDamage("devastating_sweep", BASE_DAMAGE);
        double knockback = config.abilityKnockback("devastating_sweep", KNOCKBACK);
        damage *= dragon.getHungerMeleeDamageMultiplier();

        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        attack().hurtPhysical(dragon, target, source, damage);

        Vec3 direction = target.getBoundingBox().getCenter().subtract(dragon.getBoundingBox().getCenter());
        Vec3 horizontalDirection = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontalDirection.lengthSqr() < 1.0E-6D) {
            horizontalDirection = Vec3.directionFromRotation(0.0F, dragon.getYRot());
        }

        Vec3 push = horizontalDirection.normalize().scale(knockback);
        target.push(push.x, KNOCKBACK_Y, push.z);
        target.hurtMarked = true;
    }

    private List<LivingEntity> findTargets(Atroxiia dragon) {
        Vec3 center = dragon.getBoundingBox().getCenter();
        AABB area = dragon.getBoundingBox().inflate(RADIUS, VERTICAL_RANGE, RADIUS);
        double radiusSqr = RADIUS * RADIUS;
        return dragon.level().getEntitiesOfClass(LivingEntity.class, area, entity -> {
            if (entity == dragon || !entity.isAlive() || !entity.attackable() || dragon.isAlly(entity)) {
                return false;
            }
            Vec3 targetCenter = entity.getBoundingBox().getCenter();
            double dx = targetCenter.x - center.x;
            double dz = targetCenter.z - center.z;
            return dx * dx + dz * dz <= radiusSqr;
        });
    }
}
