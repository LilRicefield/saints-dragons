package com.leon.saintsdragons.server.entity.effect;

import com.leon.saintsdragons.server.entity.ability.DragonAttackLink;
import com.leon.saintsdragons.server.entity.base.DragonPartEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class DragonFireballHits {
    private static final double STRUCK_GROUND_REACH = 1.5D;

    private DragonFireballHits() {
    }

    @Nullable
    public static LivingEntity struckTarget(@Nullable Entity entity) {
        if (entity instanceof LivingEntity living) {
            return living;
        }
        if (entity instanceof DragonPartEntity part && entity.isPickable()
                && part.getDragonParent() instanceof LivingEntity parent) {
            return parent;
        }
        if (entity instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        return null;
    }

    public static float damageMultiplier(@Nullable Entity entity) {
        return entity instanceof DragonPartEntity part ? part.getDamageMultiplier() : 1.0F;
    }

    public static void directHit(DragonAttackLink link, @Nullable LivingEntity owner, Entity fireball,
                                 @Nullable Entity struck, float damage) {
        LivingEntity target = struckTarget(struck);
        if (target == null || !target.isAlive() || damage <= 0.0F || DragonElementalImmunity.isFireImmune(target)
                || !(fireball.level() instanceof ServerLevel level)) {
            return;
        }
        if (link.hurt(owner, target, level.damageSources().mobProjectile(fireball, owner),
                damage * damageMultiplier(struck))) {
            target.invulnerableTime = 0;
        }
    }

    @Nullable
    public static Vec3 impactGround(ServerLevel level, Entity fireball, Vec3 impact, double reach, boolean struck) {
        double depth = struck ? Math.min(reach, STRUCK_GROUND_REACH) : reach;
        HitResult ground = level.clip(new ClipContext(impact.add(0.0D, 0.5D, 0.0D), impact.add(0.0D, -depth, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, fireball));
        if (ground.getType() == HitResult.Type.BLOCK) {
            return ground.getLocation();
        }
        return struck ? impact : null;
    }

    public static List<LivingEntity> blastTargets(ServerLevel level, Entity fireball, AABB area,
                                                  Predicate<LivingEntity> filter) {
        Set<LivingEntity> targets = new LinkedHashSet<>();
        for (Entity entity : level.getEntities(fireball, area)) {
            LivingEntity target = struckTarget(entity);
            if (target != null && filter.test(target)) {
                targets.add(target);
            }
        }
        return new ArrayList<>(targets);
    }
}
