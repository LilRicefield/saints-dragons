package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;

public class VarasuchusOnslaughtAbility extends DragonAbility<Varasuchus> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(ACTIVE, VarasuchusStatProfile.OnslaughtAbility.ACTIVE_TICKS)
    };

    private static final int TOTAL_TICKS = VarasuchusStatProfile.OnslaughtAbility.TOTAL_TICKS;
    private static final int SOUND_TICKS = VarasuchusStatProfile.OnslaughtAbility.SOUND_TICKS;
    private static final int[] HIT_TICKS = VarasuchusStatProfile.OnslaughtAbility.HIT_TICKS.stream()
            .mapToInt(Integer::intValue).toArray();
    private static final float HIT_DAMAGE = VarasuchusStatProfile.OnslaughtAbility.HIT_DAMAGE;
    private static final double CLAW_RANGE = VarasuchusStatProfile.OnslaughtAbility.CLAW_RANGE;
    private static final double CLAW_HORIZONTAL = VarasuchusStatProfile.OnslaughtAbility.CLAW_HORIZONTAL;
    private static final double CLAW_VERTICAL = VarasuchusStatProfile.OnslaughtAbility.CLAW_VERTICAL;
    private static final double CLAW_ANGLE_DEG = VarasuchusStatProfile.OnslaughtAbility.CLAW_ANGLE_DEG;

    private final boolean[] hitsApplied = new boolean[HIT_TICKS.length];

    public VarasuchusOnslaughtAbility(DragonAbilityType<Varasuchus, VarasuchusOnslaughtAbility> type, Varasuchus user) {
        super(type, user, TRACK, VarasuchusStatProfile.OnslaughtAbility.COOLDOWN_TICKS);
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

        if (section.sectionType == ACTIVE) {
            Varasuchus dragon = getUser();
            dragon.triggerHitboxAnimation(VarasuchusAnimationHandler.FAST_ACTION_CONTROLLER, "slash_barrage");
            dragon.lockAbilities(TOTAL_TICKS);
            if (!dragon.level().isClientSide) {
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.VARASUCHUS_SLASH_BARRAGE.get(), 1.0f, 1.0f, SOUND_TICKS);
            }
            enforceWalkOnly(dragon);
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE || getUser().level().isClientSide) {
            return;
        }

        Varasuchus dragon = getUser();
        int ticks = getTicksInSection();
        enforceWalkOnly(dragon);

        for (int i = 0; i < HIT_TICKS.length; i++) {
            if (!hitsApplied[i] && ticks >= HIT_TICKS[i]) {
                applyHit(dragon);
                hitsApplied[i] = true;
            }
        }
    }

    private void enforceWalkOnly(Varasuchus dragon) {
        dragon.setAccelerating(false);

        if (dragon.isVehicle()) {
            boolean moving = Math.abs(dragon.getLastRiderForward()) > 0.05F || Math.abs(dragon.getLastRiderStrafe()) > 0.05F;
            dragon.setGroundMoveStateFromRider(moving ? 1 : 0);
            return;
        }

        LivingEntity target = dragon.getTarget();
        if (target != null && target.isAlive()) {
            dragon.getAIMovement().requestGroundMovement(DragonGroundRequest.travel(
                    target.position(), false, DragonGroundRequest.Arrival.near(dragon)));
            dragon.setGroundMoveStateFromAI(1);
        } else {
            dragon.setGroundMoveStateFromAI(0);
        }
    }

    private void applyHit(Varasuchus dragon) {
        List<LivingEntity> targets = findClawTargets(dragon);
        if (targets.isEmpty()) {
            return;
        }

        float damage = dragon.getConfiguredAbilityDamage("onslaught", HIT_DAMAGE) * dragon.getHungerMeleeDamageMultiplier();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        Vec3 push = dragon.getLookAngle().scale(VarasuchusStatProfile.OnslaughtAbility.PUSH_DIRECTION_SCALE);

        for (LivingEntity target : targets) {
            attack().hurtPhysical(dragon, target, source, damage);
            target.setDeltaMovement(Vec3.ZERO);
            target.push(push.x * VarasuchusStatProfile.OnslaughtAbility.PUSH_STRENGTH, 0.0D, push.z * VarasuchusStatProfile.OnslaughtAbility.PUSH_STRENGTH);
            target.hurtMarked = true;
            target.hasImpulse = true;
        }
    }

    private List<LivingEntity> findClawTargets(Varasuchus dragon) {
        boolean ridden = dragon.getControllingPassenger() != null;

        double range = CLAW_RANGE;

        if (!ridden) {
            LivingEntity target = dragon.getTarget();
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            return List.of();
        }

        return DragonMeleeGeometry.findForwardTargets(
                dragon,
                range,
                CLAW_HORIZONTAL,
                CLAW_VERTICAL,
                CLAW_ANGLE_DEG,
                range * 0.4D,
                entity -> !dragon.isAlly(entity)
        );
    }

}
