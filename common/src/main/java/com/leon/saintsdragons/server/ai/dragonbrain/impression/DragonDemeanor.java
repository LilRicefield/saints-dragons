package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record DragonDemeanor(double distance, double closing, boolean sneaking, boolean aiming, boolean calm) {
    private static final double STILL_SPEED_SQR = 0.0121D;
    private static final double SPRINT_CLOSING = 0.28D;
    private static final float SNEAK_FACTOR = 0.3F;
    private static final float AIMING_PUSH = 0.35F;
    private static final double AIMED_AT_DOT = 0.9D;

    public static DragonDemeanor read(DragonEntity dragon, LivingEntity other, @Nullable Vec3 previous, long elapsed) {
        Vec3 here = other.position();
        Vec3 toDragon = dragon.position().subtract(here).multiply(1.0D, 0.0D, 1.0D);
        double closing = 0.0D;
        Vec3 direction = toDragon.lengthSqr() > 1.0E-6D ? toDragon.normalize() : Vec3.ZERO;
        if (previous != null && elapsed > 0) {
            closing = here.subtract(previous).multiply(1.0D, 0.0D, 1.0D).scale(1.0D / elapsed).dot(direction);
        }
        boolean aiming = isArmedAndReady(other) && other.getLookAngle().dot(direction) >= AIMED_AT_DOT;
        return new DragonDemeanor(dragon.distanceTo(other), closing,
                other.isShiftKeyDown() || other.isCrouching(), aiming, isCalm(other));
    }

    public static boolean isCalm(LivingEntity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger()
                && entity.isShiftKeyDown() && !entity.isSprinting()
                && entity.getDeltaMovement().horizontalDistanceSqr() <= STILL_SPEED_SQR;
    }

    private static boolean isArmedAndReady(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof ProjectileWeaponItem
                || CrossbowItem.isCharged(entity.getMainHandItem())
                || CrossbowItem.isCharged(entity.getOffhandItem());
    }

    public float pushiness() {
        float approach = (float) Mth.clamp(closing / SPRINT_CLOSING, 0.0D, 1.0D);
        if (sneaking) approach *= SNEAK_FACTOR;
        return Mth.clamp(approach + (aiming ? AIMING_PUSH : 0.0F), 0.0F, 1.0F);
    }
}
