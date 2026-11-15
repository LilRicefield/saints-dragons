package com.leon.saintsdragons.server.entity.ability.abilities.atroxiia;

import com.leon.saintsdragons.common.config.dragon.profile.AtroxiiaStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class AtroxiiaSwipeAbility extends DragonAbility<Atroxiia> {
    private static final float BASE_DAMAGE = AtroxiiaStatProfile.SwipeAbility.BASE_DAMAGE;
    private static final double RANGE = AtroxiiaStatProfile.SwipeAbility.RANGE;
    private static final double SWEEP_HORIZONTAL = AtroxiiaStatProfile.SwipeAbility.SWEEP_HORIZONTAL;
    private static final double SWEEP_VERTICAL = AtroxiiaStatProfile.SwipeAbility.SWEEP_VERTICAL;
    private static final double ANGLE_DEG = AtroxiiaStatProfile.SwipeAbility.ANGLE_DEG;
    private static final int HIT_TICK = AtroxiiaStatProfile.SwipeAbility.HIT_TICK;
    private static final int ACTIVE_TICKS = AtroxiiaStatProfile.SwipeAbility.ACTIVE_TICKS;
    private static final int RECOVERY_TICKS = AtroxiiaStatProfile.SwipeAbility.RECOVERY_TICKS;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, HIT_TICK),
            new AbilitySectionDuration(ACTIVE, ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, RECOVERY_TICKS)
    };

    private boolean appliedHit;
    private final boolean rightSide;

    public AtroxiiaSwipeAbility(DragonAbilityType<Atroxiia, AtroxiiaSwipeAbility> type, Atroxiia user) {
        super(type, user, TRACK, AtroxiiaStatProfile.SwipeAbility.COOLDOWN_TICKS);
        this.rightSide = user.useRightMeleeSide();
    }

    @Override
    public boolean tryAbility() {
        return getUser().canUseGroundCombatAbility();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == STARTUP) {
            Atroxiia dragon = getUser();
            dragon.triggerAnim(AnimationHelper.MOVEMENT_CONTROLLER, rightSide ? "swipe_right" : "swipe_left");
            dragon.getSoundHandler().playMovingEntitySound(ModSounds.ATROXIIA_SWIPE.get(), 1.0f, 1.0f, AtroxiiaStatProfile.SwipeAbility.SOUND_TICKS);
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
        List<LivingEntity> targets = DragonMeleeGeometry.findForwardTargets(
                dragon,
                RANGE,
                SWEEP_HORIZONTAL,
                SWEEP_VERTICAL,
                ANGLE_DEG,
                RANGE * 0.45D,
                entity -> !dragon.isAlly(entity)
        );

        for (LivingEntity target : targets) {
            applyHit(dragon, target);
        }
        appliedHit = true;
    }

    private void applyHit(Atroxiia dragon, LivingEntity target) {
        float damage = (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.ATROXIIA_ID)
                .abilityDamage("swipe", BASE_DAMAGE);
        damage *= dragon.getHungerMeleeDamageMultiplier();

        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        target.hurt(source, damage);

        Vec3 push = DragonMeleeGeometry.forwardAttack(dragon).forward().scale(AtroxiiaStatProfile.SwipeAbility.PUSH_STRENGTH);
        target.push(push.x, AtroxiiaStatProfile.SwipeAbility.LIFT_FORCE, push.z);
    }
}
