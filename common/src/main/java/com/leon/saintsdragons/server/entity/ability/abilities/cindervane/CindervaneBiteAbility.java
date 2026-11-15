package com.leon.saintsdragons.server.entity.ability.abilities.cindervane;

import com.leon.saintsdragons.common.config.dragon.profile.CindervaneStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.cindervane.handlers.CindervaneAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class CindervaneBiteAbility extends DragonAbility<Cindervane> {
    private static final float BASE_DAMAGE = CindervaneStatProfile.BiteAbility.BASE_DAMAGE;
    private static final double RANGE = CindervaneStatProfile.BiteAbility.RANGE;
    private static final double AIR_RANGE_BONUS = CindervaneStatProfile.BiteAbility.AIR_RANGE_BONUS;
    private static final double HITBOX_FORWARD_OFFSET = CindervaneStatProfile.BiteAbility.HITBOX_FORWARD_OFFSET;
    private static final int DEBUG_COLOR = CindervaneStatProfile.BiteAbility.DEBUG_COLOR;
    private static final int DEBUG_TICKS = CindervaneStatProfile.BiteAbility.DEBUG_TICKS;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, CindervaneStatProfile.BiteAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, CindervaneStatProfile.BiteAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, CindervaneStatProfile.BiteAbility.RECOVERY_TICKS)
    };

    private boolean appliedHit;

    public CindervaneBiteAbility(DragonAbilityType<Cindervane, CindervaneBiteAbility> type,
                                 Cindervane user) {
        super(type, user, TRACK, CindervaneStatProfile.BiteAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == STARTUP) {
            Cindervane dragon = getUser();
            String animation = dragon.isFlying() ? "bite_air" : "bite";
            dragon.triggerAnim(CindervaneAnimationHandler.ACTION_CONTROLLER, animation);
            if (!dragon.level().isClientSide) {
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.CINDERVANE_BITE.get(), 1.0f, 0.95f, CindervaneStatProfile.BiteAbility.SOUND_TICKS);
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
            Cindervane dragon = getUser();

            List<LivingEntity> targets = selectTargets();

            for (LivingEntity target : targets) {
                applyHit(dragon, target);
            }

            appliedHit = true;
        }
    }

    static boolean applyHit(Cindervane dragon, LivingEntity target, String damageKey, float baseDamage) {
        float damage = (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.CINDERVANE_ID)
                .abilityDamage(damageKey, baseDamage);
        damage *= dragon.getHungerMeleeDamageMultiplier();
        DamageSource source = dragon.level().damageSources().mobAttack(dragon);
        boolean hurt = target.hurt(source, damage);

        Vec3 push = dragon.getLookAngle().scale(CindervaneStatProfile.BiteAbility.PUSH_STRENGTH);
        target.push(push.x, dragon.isFlying() ? CindervaneStatProfile.BiteAbility.AERIAL_OR_SWIM_LIFT : CindervaneStatProfile.BiteAbility.GROUND_LIFT, push.z);
        return hurt;
    }

    static List<LivingEntity> selectTargets(Cindervane dragon) {
        double range = RANGE;
        if (dragon.isFlying()) {
            range += AIR_RANGE_BONUS;
        }

        if (dragon.getControllingPassenger() == null) {
            LivingEntity target = dragon.getTarget();
            sendDebugBox(dragon, range);
            if (DragonMeleeGeometry.isDirectAiTargetValid(dragon, target)) {
                return List.of(target);
            }
            if (target != null && target.isAlive() && !dragon.isAlly(target)) {
                return List.of(target);
            }
            return List.of();
        }

        sendDebugBox(dragon, range);
        return DragonMeleeGeometry.findBodySweepTargets(
                dragon,
                range,
                CindervaneStatProfile.BiteAbility.HITBOX_HORIZONTAL_INFLATE + (dragon.isFlying() ? AIR_RANGE_BONUS : 0.0D),
                CindervaneStatProfile.BiteAbility.HITBOX_VERTICAL_INFLATE + (dragon.isFlying() ? AIR_RANGE_BONUS : 0.0D),
                HITBOX_FORWARD_OFFSET,
                entity -> !dragon.isAlly(entity)
        );
    }

    private static void sendDebugBox(Cindervane dragon, double range) {
        if (dragon.level().isClientSide) {
            return;
        }
        DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon).offset(HITBOX_FORWARD_OFFSET);
        DragonAbilityDebug.sendBox(dragon, attack.sweep(range, CindervaneStatProfile.BiteAbility.HITBOX_HORIZONTAL_INFLATE + (dragon.isFlying() ? AIR_RANGE_BONUS : 0.0D), CindervaneStatProfile.BiteAbility.HITBOX_VERTICAL_INFLATE + (dragon.isFlying() ? AIR_RANGE_BONUS : 0.0D)), DEBUG_COLOR, DEBUG_TICKS);
    }

    private void applyHit(Cindervane dragon, LivingEntity target) {
        applyHit(dragon, target, "bite", BASE_DAMAGE);
    }

    private List<LivingEntity> selectTargets() {
        return selectTargets(getUser());
    }

}
