package com.leon.saintsdragons.server.entity.ability.abilities.stegonaut;

import com.leon.saintsdragons.common.config.dragon.profile.StegonautStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.handlers.StegonautAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class StegonautChinSlamAbility extends DragonAbility<Stegonaut> {
    private static final float BASE_DAMAGE = StegonautStatProfile.ChinSlamAbility.BASE_DAMAGE;
    private static final int HIT_TICK = StegonautStatProfile.ChinSlamAbility.HIT_TICK;
    private static final float ARMOR_PENETRATION = StegonautStatProfile.ChinSlamAbility.ARMOR_PENETRATION;
    private static final double RANGE = StegonautStatProfile.ChinSlamAbility.RANGE;
    private static final double SLAM_ANGLE_DEG = StegonautStatProfile.ChinSlamAbility.SLAM_ANGLE_DEG;
    private static final double SWEEP_HORIZONTAL = StegonautStatProfile.ChinSlamAbility.SWEEP_HORIZONTAL;
    private static final double SWEEP_VERTICAL = StegonautStatProfile.ChinSlamAbility.SWEEP_VERTICAL;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, StegonautStatProfile.ChinSlamAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, StegonautStatProfile.ChinSlamAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, StegonautStatProfile.ChinSlamAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public StegonautChinSlamAbility(DragonAbilityType<Stegonaut, StegonautChinSlamAbility> type, Stegonaut user) {
        super(type, user, TRACK, StegonautStatProfile.ChinSlamAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            getUser().triggerAnim(StegonautAnimationHandler.ACTION_CONTROLLER, "chin_slam");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(ModSounds.STEGONAUT_CHIN_SLAM.get(), 1.0f, getUser().isBaby() ? 1.6f : 1.0f, StegonautStatProfile.ChinSlamAbility.SOUND_TICKS);
            }
            appliedHit = false;
        }
    }

    @Override
    public void tickUsing() {
        if (!appliedHit && getTicksInUse() >= HIT_TICK) {
            List<LivingEntity> targets = findTargets();
            for (LivingEntity target : targets) {
                applyHit(target);
            }
            appliedHit = true;
        }
    }

    private void applyHit(LivingEntity target) {
        Stegonaut dragon = getUser();
        float damage = (resolveDamage() + ARMOR_PENETRATION) * dragon.getHungerMeleeDamageMultiplier();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        target.hurt(source, damage);

        Vec3 push = dragon.getLookAngle().scale(StegonautStatProfile.ChinSlamAbility.PUSH_STRENGTH);
        target.push(push.x, StegonautStatProfile.ChinSlamAbility.LIFT_FORCE, push.z);
    }

    private List<LivingEntity> findTargets() {
        Stegonaut dragon = getUser();
        double range = RANGE;

        if (dragon.getControllingPassenger() == null) {
            LivingEntity target = dragon.getTarget();
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            return List.of();
        }

        return DragonMeleeGeometry.findForwardTargets(
                dragon,
                range,
                SWEEP_HORIZONTAL,
                SWEEP_VERTICAL,
                SLAM_ANGLE_DEG,
                range * 0.4D,
                entity -> !dragon.isAlly(entity)
        );
    }

    private float resolveDamage() {
        return (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.STEGONAUT_ID)
                .abilityDamage("chin_slam", BASE_DAMAGE);
    }
}
