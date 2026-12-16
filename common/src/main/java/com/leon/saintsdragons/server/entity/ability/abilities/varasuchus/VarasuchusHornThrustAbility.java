package com.leon.saintsdragons.server.entity.ability.abilities.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.handlers.VarasuchusAnimationHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.*;


public class VarasuchusHornThrustAbility extends DragonAbility<Varasuchus> {
    private static final float DEFAULT_DAMAGE = VarasuchusStatProfile.HornThrustAbility.DEFAULT_DAMAGE;
    private static final float DEFAULT_UNSHACKLED_DAMAGE = VarasuchusStatProfile.HornThrustAbility.DEFAULT_UNSHACKLED_DAMAGE;
    private static final float DEFAULT_ATTACK_DAMAGE = VarasuchusStatProfile.HornThrustAbility.DEFAULT_ATTACK_DAMAGE;
    private static final double GORE_RANGE = VarasuchusStatProfile.HornThrustAbility.GORE_RANGE;
    private static final double GORE_ANGLE_DEG = VarasuchusStatProfile.HornThrustAbility.GORE_ANGLE_DEG;
    private static final double AI_DIRECT_EXTRA_REACH = VarasuchusStatProfile.HornThrustAbility.AI_DIRECT_EXTRA_REACH;
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(AbilitySectionType.STARTUP, VarasuchusStatProfile.HornThrustAbility.STARTUP_TICKS),
            new AbilitySectionDuration(AbilitySectionType.ACTIVE, VarasuchusStatProfile.HornThrustAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(AbilitySectionType.RECOVERY, VarasuchusStatProfile.HornThrustAbility.RECOVERY_TICKS)
    };

    private final Set<Integer> hitIdsThisUse = new HashSet<>();

    public VarasuchusHornThrustAbility(DragonAbilityType<Varasuchus, VarasuchusHornThrustAbility> type, Varasuchus user) {
        super(type, user, TRACK, VarasuchusStatProfile.HornThrustAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) return;
        if (section.sectionType == AbilitySectionType.STARTUP) {
            getUser().triggerHitboxAnimation(VarasuchusAnimationHandler.ACTION_CONTROLLER, "horn_gore");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(ModSounds.VARASUCHUS_HORNGORE.get(), 1.0f, 1.0f, VarasuchusStatProfile.HornThrustAbility.SOUND_TICKS);
            }
            hitIdsThisUse.clear();
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null) return;
        if (section.sectionType != AbilitySectionType.ACTIVE) return;
        List<LivingEntity> candidates = findTargets();
        List<LivingEntity> newHits = new ArrayList<>();
        for (LivingEntity le : candidates) {
            if (hitIdsThisUse.add(le.getId())) {
                newHits.add(le);
            }
        }
        if (!newHits.isEmpty()) {
            for (LivingEntity le : newHits) {
                applyGore(le);
            }
        }
    }

    private List<LivingEntity> findTargets() {
        Varasuchus dragon = getUser();
        boolean ridden = dragon.getControllingPassenger() != null;
        double range = GORE_RANGE;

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
                range,
                range,
                GORE_ANGLE_DEG,
                range * 0.6D,
                entity -> !isAllied(dragon, entity)
        );
    }

    private void applyGore(LivingEntity target) {
        Varasuchus dragon = getUser();
        DamageSource src = dragon.level().damageSources().mobAttack(dragon);

        boolean phaseTwo = dragon.isPhaseTwoActive();
        float configuredDamage = resolveBaseDamage(phaseTwo);
        configuredDamage *= dragon.getHungerMeleeDamageMultiplier();
        AttributeInstance attackAttr = dragon.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null && DEFAULT_ATTACK_DAMAGE > 0.0f) {
            double value = attackAttr.getValue();
            if (value > 0) {
                configuredDamage *= value / DEFAULT_ATTACK_DAMAGE;
            }
        }
        float armorPenetration = phaseTwo ? VarasuchusStatProfile.HornThrustAbility.BOOSTED_ARMOR_PENETRATION : VarasuchusStatProfile.HornThrustAbility.BASE_ARMOR_PENETRATION;
        float armor = (float) target.getAttributeValue(Attributes.ARMOR);
        float toughness = (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float damage = dragon.scalePhysicalHitDamage(target, configuredDamage);
        float desiredPostArmor = damageAfterArmor(damage, Math.max(0f, armor - armorPenetration), toughness);
        float rawToDeal = solveRawDamageForPostArmor(desiredPostArmor, armor, toughness);
        attack().hurt(dragon, target, src, rawToDeal);
        Vec3 look = dragon.getLookAngle().normalize();
        double strength = phaseTwo ? VarasuchusStatProfile.HornThrustAbility.BOOSTED_KNOCKBACK : VarasuchusStatProfile.HornThrustAbility.BASE_KNOCKBACK;
        target.knockback((float) strength, -look.x, -look.z);
        Vec3 dv = target.getDeltaMovement();
        float verticalLift = phaseTwo ? VarasuchusStatProfile.HornThrustAbility.BOOSTED_LIFT : VarasuchusStatProfile.HornThrustAbility.BASE_LIFT;
        target.setDeltaMovement(dv.x, Math.max(dv.y, verticalLift), dv.z);

    }

    private static float damageAfterArmor(float damage, float armor, float toughness) {
        float f = 2.0F + toughness / 4.0F;
        float reduction = Mth.clamp(armor - damage / f, armor * 0.2F, 20.0F);
        return damage * (1.0F - reduction / 25.0F);
    }

    private static float solveRawDamageForPostArmor(float desiredPostArmor, float armor, float toughness) {
        float lo = 0.0f;
        float hi = Math.max(desiredPostArmor + 16.0f, 16.0f);
        for (int i = 0; i < 8 && damageAfterArmor(hi, armor, toughness) < desiredPostArmor; i++) {
            hi *= 2.0f;
        }
        for (int it = 0; it < 20; it++) {
            float mid = (lo + hi) * 0.5f;
            float val = damageAfterArmor(mid, armor, toughness);
            if (val < desiredPostArmor) lo = mid; else hi = mid;
        }
        return (lo + hi) * 0.5f;
    }

    private boolean isAllied(Varasuchus dragon, Entity other) {
        return dragon.isAlly(other);
    }

    private float resolveBaseDamage(boolean phaseTwo) {
        String key = phaseTwo ? "horn_thrust_unshackled" : "horn_thrust";
        float fallback = phaseTwo ? DEFAULT_UNSHACKLED_DAMAGE : DEFAULT_DAMAGE;
        return getUser().getConfiguredAbilityDamage(key, fallback);
    }
}
