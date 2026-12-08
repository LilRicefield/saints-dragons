package com.leon.saintsdragons.server.entity.effect.volitans;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class VolitansBurstArrowEntity extends Arrow implements GeoEntity {
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public VolitansBurstArrowEntity(EntityType<? extends VolitansBurstArrowEntity> type, Level level) {
        super(type, level);
        pickup = Pickup.DISALLOWED;
        setSilent(true);
    }

    public static void launchFromRing(Volitans dragon, Vec3 center, Vec3 direction, double radius, float speed) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        Vec3 outward = horizontal.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : horizontal.normalize();
        Vec3 origin = center.add(outward.scale(radius));

        VolitansBurstArrowEntity arrow = new VolitansBurstArrowEntity(ModEntities.VOLITANS_BURST_ARROW.get(), dragon.level());
        arrow.setOwner(dragon);
        arrow.setPos(origin.x, origin.y, origin.z);
        arrow.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
        dragon.level().addFreshEntity(arrow);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= VolitansStatProfile.SpineEffect.LIFETIME_TICKS) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target) && target != owner
                && (owner == null || !target.isPassengerOfSameVehicle(owner))
                && !(owner instanceof Volitans dragon && target instanceof LivingEntity && dragon.isAlly(target));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // Roar and Venomfall resolve their damage separately from the volley.
        if (!level().isClientSide) discard();
    }

    @Override
    protected float getWaterInertia() {
        return 0.99F; // Match normal arrow flight in air.
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        VolitansSpineEntity.registerSpineAnimation(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
