package com.leon.saintsdragons.server.entity.ability.abilities.raevyx;

import com.leon.saintsdragons.server.entity.ability.DragonAttack;

import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;

import com.leon.saintsdragons.common.item.tools.SwordAbilityTargeting;
import com.leon.saintsdragons.common.registry.ModDamageTypes;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import com.leon.saintsdragons.server.entity.effect.LightningVisualEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public final class RaevyxChainLightningAbility {
    private static final float BITE_CHAIN_DAMAGE = RaevyxStatProfile.ChainLightningAbility.BITE_CHAIN_DAMAGE;
    private static final double BITE_CHAIN_RADIUS = RaevyxStatProfile.ChainLightningAbility.BITE_CHAIN_RADIUS;
    private static final int BITE_CHAIN_JUMPS = RaevyxStatProfile.ChainLightningAbility.BITE_CHAIN_JUMPS;
    private static final float BITE_CHAIN_FALLOFF = RaevyxStatProfile.ChainLightningAbility.BITE_CHAIN_FALLOFF;
    private static final int CHAIN_VISUAL_LIFETIME = RaevyxStatProfile.ChainLightningAbility.CHAIN_VISUAL_LIFETIME;

    private static final float IMPACT_CHAIN_DAMAGE_MIN = RaevyxStatProfile.ChainLightningAbility.IMPACT_CHAIN_DAMAGE_MIN;
    private static final float IMPACT_CHAIN_DAMAGE_MAX = RaevyxStatProfile.ChainLightningAbility.IMPACT_CHAIN_DAMAGE_MAX;
    private static final double IMPACT_CHAIN_RADIUS = RaevyxStatProfile.ChainLightningAbility.IMPACT_CHAIN_RADIUS;
    private static final int IMPACT_CHAIN_JUMPS = RaevyxStatProfile.ChainLightningAbility.IMPACT_CHAIN_JUMPS;
    private static final float IMPACT_CHAIN_FALLOFF = RaevyxStatProfile.ChainLightningAbility.IMPACT_CHAIN_FALLOFF;

    private RaevyxChainLightningAbility() {
    }

    public static void chainFromBite(DragonAttack attack, Raevyx wyvern, LivingEntity start) {
        chainFromTarget(attack, wyvern, start, BITE_CHAIN_DAMAGE, BITE_CHAIN_RADIUS, BITE_CHAIN_JUMPS,
                BITE_CHAIN_FALLOFF, true, Set.of(start));
    }

    public static void chainFromKatana(ServerPlayer player, LivingEntity start) {
        chainFromTarget(DragonAttack.NONE, player, start, BITE_CHAIN_DAMAGE, BITE_CHAIN_RADIUS, BITE_CHAIN_JUMPS,
                BITE_CHAIN_FALLOFF, true, Set.of());
    }

    public static void chainFromImpact(DragonAttack attack, Raevyx wyvern, Vec3 origin, Collection<LivingEntity> impactTargets, double power) {
        LivingEntity start = nearestTarget(origin, impactTargets);
        if (start == null) {
            return;
        }

        float damage = (float) (IMPACT_CHAIN_DAMAGE_MIN + (IMPACT_CHAIN_DAMAGE_MAX - IMPACT_CHAIN_DAMAGE_MIN) * power);
        chainFromTarget(attack, wyvern, start, damage, IMPACT_CHAIN_RADIUS, IMPACT_CHAIN_JUMPS,
                IMPACT_CHAIN_FALLOFF, true, Set.copyOf(impactTargets));
    }

    private static void chainFromTarget(DragonAttack attack, LivingEntity caster, LivingEntity start, float baseDamage, double radius,
                                        int maxJumps, float falloff, boolean dischargeIfBlocked, Set<LivingEntity> impactTargets) {
        if (!(caster.level() instanceof ServerLevel)) {
            return;
        }

        Set<LivingEntity> hit = new HashSet<>();
        hit.add(start);

        LivingEntity current = start;
        float damage = baseDamage;
        boolean jumped = false;

        for (int i = 0; i < maxJumps; i++) {
            LivingEntity next = findNearestChainTarget(caster, centerOf(current), hit, radius);
            if (next == null) {
                if (!jumped && dischargeIfBlocked) {
                    dischargeInto(attack, caster, current, damage, impactTargets.contains(current));
                }
                return;
            }

            hurtWithLightning(attack, caster, next, damage, impactTargets.contains(next));
            noteDragonAggro(caster, next);
            spawnArc(caster, centerOf(current), centerOf(next), false);

            hit.add(next);
            current = next;
            damage *= falloff;
            jumped = true;
        }
    }

    private static LivingEntity nearestTarget(Vec3 origin, Collection<LivingEntity> targets) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : targets) {
            double distance = target.position().distanceToSqr(origin);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = target;
            }
        }
        return best;
    }

    private static LivingEntity findNearestChainTarget(LivingEntity caster, Vec3 origin, Set<LivingEntity> exclude,
                                                       double radius) {
        AABB area = new AABB(origin, origin).inflate(radius, radius, radius);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : caster.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> distanceToSqr(entity.getBoundingBox(), origin) <= radius * radius)) {
            if (!isValidChainTarget(caster, target, exclude)) {
                continue;
            }
            double distance = distanceToSqr(target.getBoundingBox(), origin);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = target;
            }
        }
        return best;
    }

    private static boolean isValidChainTarget(LivingEntity caster, LivingEntity target, Set<LivingEntity> exclude) {
        if (caster instanceof ServerPlayer player) {
            return !exclude.contains(target)
                    && SwordAbilityTargeting.canDamage(player, target)
                    && !DragonElementalImmunity.isElectricityImmune(target);
        }
        return target != null
                && target != caster
                && !exclude.contains(target)
                && target.isAlive()
                && target.attackable()
                && !isAllied(caster, target)
                && !isProtectedTamedPet(target)
                && !DragonElementalImmunity.isElectricityImmune(target);
    }

    private static void dischargeInto(DragonAttack attack, LivingEntity caster, LivingEntity target, float damage, boolean followup) {
        Vec3 center = centerOf(target);
        if (isValidDischargeTarget(caster, target)) {
            hurtWithLightning(attack, caster, target, damage, followup);
            noteDragonAggro(caster, target);
        }
        spawnArc(caster, center.add(0.0D, 0.35D, 0.0D), center, true);
    }

    private static boolean isValidDischargeTarget(LivingEntity caster, LivingEntity target) {
        if (caster instanceof ServerPlayer player) {
            return SwordAbilityTargeting.canDamage(player, target)
                    && !DragonElementalImmunity.isElectricityImmune(target);
        }
        return target != null
                && target != caster
                && target.isAlive()
                && target.attackable()
                && !isAllied(caster, target)
                && !isProtectedTamedPet(target)
                && !DragonElementalImmunity.isElectricityImmune(target);
    }

    private static void hurtWithLightning(DragonAttack attack, LivingEntity caster, LivingEntity target, float damage, boolean followup) {
        float scaledDamage = caster instanceof Raevyx wyvern
                ? wyvern.scaleAbilityDamage("chain_lightning", damage) * wyvern.getDamageMultiplier()
                : damage;
        DamageSource source = caster instanceof ServerPlayer player
                ? caster.level().damageSources().playerAttack(player)
                : followup ? ModDamageTypes.lightningFollowup(caster)
                : target instanceof DragonEntity
                        ? caster.level().damageSources().mobAttack(caster)
                        : ModDamageTypes.raevyxLightning(caster);
        if (caster instanceof DragonEntity dragon) {
            attack.hurt(dragon, target, source, scaledDamage);
        } else {
            target.hurt(source, scaledDamage);
        }
    }

    private static boolean isAllied(LivingEntity caster, LivingEntity target) {
        return caster instanceof DragonEntity dragon
                ? dragon.isAlly(target)
                : caster.isAlliedTo(target);
    }

    private static void noteDragonAggro(LivingEntity caster, LivingEntity target) {
        if (caster instanceof Raevyx wyvern) {
            wyvern.noteAggroFrom(target);
        }
    }

    private static boolean isProtectedTamedPet(LivingEntity entity) {
        if (entity instanceof DragonEntity) {
            return false;
        }
        if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        return entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
    }

    private static Vec3 centerOf(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    private static double distanceToSqr(AABB box, Vec3 point) {
        double dx = Math.max(Math.max(box.minX - point.x, 0.0D), point.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - point.y, 0.0D), point.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - point.z, 0.0D), point.z - box.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private static void spawnArc(LivingEntity caster, Vec3 from, Vec3 to, boolean discharge) {
        if (!(caster.level() instanceof ServerLevel server)) {
            return;
        }

        boolean katanaCast = caster instanceof ServerPlayer;
        LightningVisualEntity.VisualStyle style;
        if (katanaCast) {
            style = LightningVisualEntity.VisualStyle.BLOOD_TEMPEST;
        } else if (discharge) {
            style = LightningVisualEntity.VisualStyle.raevyxDischarge(isNightGold(caster));
        } else {
            style = LightningVisualEntity.VisualStyle.raevyxBeamBolt(isNightGold(caster));
        }
        server.addFreshEntity(new LightningVisualEntity(server, from, to,
                1.0F, CHAIN_VISUAL_LIFETIME, server.random.nextLong(), style));

        if (katanaCast) {
            Vec3 midpoint = from.lerp(to, 0.5D);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    midpoint.x, midpoint.y, midpoint.z,
                    2, 0.06D, 0.06D, 0.06D, 0.0D);
        }
    }

    private static boolean isNightGold(LivingEntity caster) {
        return caster instanceof Raevyx raevyx && raevyx.getTextureVariant() == Raevyx.VARIANT_NIGHT_GOLD;
    }
}
