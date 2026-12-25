package com.leon.saintsdragons.server.entity.base;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public interface DragonPartEntity {
    @Nullable Entity getDragonParent();
    int getPartIndex();
    float getDamageMultiplier();
    void updateBounds(AABB bounds);

    static boolean sameMount(@Nullable Entity entity, @Nullable Entity dragon) {
        return entity != null && dragon != null && entity.getRootVehicle() == dragon.getRootVehicle();
    }

    default boolean ridesWith(@Nullable Entity entity) {
        return sameMount(entity, getDragonParent());
    }

    default boolean hurtParent(DamageSource source, float amount) {
        Entity parent = getDragonParent();
        Entity part = (Entity) this;
        if (parent == null || !parent.isAlive() || parent.isRemoved() || part.isRemoved()
                || parent.level() != part.level() || !Float.isFinite(amount) || amount <= 0
                || part.isInvulnerableTo(source) || source.getEntity() == parent) return false;
        if (part.level().isClientSide) return !parent.isInvulnerableTo(source);
        return parent instanceof DragonEntity dragon
                ? dragon.hurtFromPart(getPartIndex(), source, amount * getDamageMultiplier())
                : parent.hurt(source, amount * getDamageMultiplier());
    }
}
