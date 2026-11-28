package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.WingSwipeAbility;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers.IgnivorusAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;


public class IgnivorusWingSwipeAbility extends DragonAbility<Ignivorus> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, WingSwipeAbility.HIT_TICK),
            new AbilitySectionDuration(ACTIVE, WingSwipeAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, WingSwipeAbility.DURATION_TICKS - WingSwipeAbility.HIT_TICK - WingSwipeAbility.ACTIVE_TICKS)
    };

    private boolean appliedHit;
    private boolean attackRight;

    public IgnivorusWingSwipeAbility(DragonAbilityType<Ignivorus, IgnivorusWingSwipeAbility> type,
                                     Ignivorus user) {
        super(type, user, TRACK, WingSwipeAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        return getUser().isPhase2Active() && getUser().isGroundedForAction();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == STARTUP) {
            Ignivorus dragon = getUser();
            dragon.lockRiderControls(WingSwipeAbility.DURATION_TICKS);
            attackRight = dragon.shouldUseRightWingSwipe();
            String animationName = attackRight ? "wing_swipe_right" : "wing_swipe_left";
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.MOVEMENT_CONTROLLER, animationName);
            if (!dragon.level().isClientSide) {
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_WING_SWIPE.get(), 1.0f, 1.0f, WingSwipeAbility.SOUND_TICKS);
            }
            dragon.toggleWingSwipeSide();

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

            for (LivingEntity target : targets) {
                applyHit(dragon, target);
            }

            appliedHit = true;
        }
    }

    private void applyHit(Ignivorus dragon, LivingEntity target) {
        DamageSource physicalSource = dragon.level().damageSources().mobAttack(dragon);
        dragon.hurtWithPhysicalDamage(target, physicalSource, resolveDamage() * dragon.getHungerMeleeDamageMultiplier());
        Vec3 knockbackDir = target.position().subtract(dragon.position()).normalize();
        Vec3 push = knockbackDir.scale(WingSwipeAbility.KNOCKBACK_STRENGTH);
        target.push(push.x, WingSwipeAbility.LIFT_FORCE, push.z);
        target.hurtMarked = true;
    }

    private float resolveDamage() {
        return getUser().getConfiguredAbilityDamage("wing_swipe", WingSwipeAbility.DEFAULT_DAMAGE);
    }

    private List<LivingEntity> selectTargets() {
        Ignivorus dragon = getUser();

        Vec3 dragonPos = dragon.position().add(0, dragon.getBbHeight() * WingSwipeAbility.HITBOX_HEIGHT_FRACTION, 0);
        Vec3 lookDir = dragon.getLookAngle();
        double dragonYaw = Math.atan2(lookDir.z, lookDir.x);
        AABB detectionBox = new AABB(dragonPos, dragonPos).inflate(WingSwipeAbility.AOE_RADIUS);
        List<LivingEntity> candidates = dragon.level().getEntitiesOfClass(LivingEntity.class, detectionBox,
                entity -> {
                    if (entity == dragon || !entity.isAlive() || !entity.attackable() || dragon.isAlly(entity)) {
                        return false;
                    }

                    Vec3 entityCenter = entity.getBoundingBox().getCenter();
                    double distSqr = entityCenter.distanceToSqr(dragonPos);
                    if (distSqr > (WingSwipeAbility.AOE_RADIUS * WingSwipeAbility.AOE_RADIUS)) {
                        return false;
                    }

                    Vec3 toEntity = entityCenter.subtract(dragonPos);
                    double angleToEntity = Math.atan2(toEntity.z, toEntity.x);
                    double relativeAngle = angleToEntity - dragonYaw;
                    while (relativeAngle > Math.PI) relativeAngle -= 2 * Math.PI;
                    while (relativeAngle < -Math.PI) relativeAngle += 2 * Math.PI;
                    if (attackRight) {
                        return relativeAngle >= WingSwipeAbility.RIGHT_MIN_ANGLE_RADIANS && relativeAngle <= WingSwipeAbility.RIGHT_MAX_ANGLE_RADIANS;
                    } else {
                        return relativeAngle >= WingSwipeAbility.LEFT_MIN_ANGLE_RADIANS || relativeAngle <= WingSwipeAbility.LEFT_MAX_ANGLE_RADIANS;
                    }
                });
        candidates.sort(Comparator.comparingDouble(e ->
            e.getBoundingBox().getCenter().distanceToSqr(dragonPos)
        ));

        return candidates;
    }

    @Override
    protected DragonCombatLearning.Attack learningAttack() {
        return DragonCombatLearning.Attack.MELEE;
    }
}
