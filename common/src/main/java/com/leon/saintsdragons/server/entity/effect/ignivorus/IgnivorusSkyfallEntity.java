package com.leon.saintsdragons.server.entity.effect.ignivorus;

import com.leon.saintsdragons.server.entity.ability.DragonAttackLink;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.SkyfallEffect;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class IgnivorusSkyfallEntity extends Entity {
    private final DragonAttackLink attackLink = new DragonAttackLink();

    public DragonAttackLink attackLink() {
        return attackLink;
    }

    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(IgnivorusSkyfallEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUUID;
    private Entity owner;
    private int age;
    private boolean detonated;

    public IgnivorusSkyfallEntity(EntityType<? extends IgnivorusSkyfallEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public IgnivorusSkyfallEntity(Level level, Vec3 position, Entity owner, float damage) {
        this(ModEntities.IGNIVORUS_NOVA.get(), level);
        setPos(position);
        this.ownerUUID = owner != null ? owner.getUUID() : null;
        this.owner = owner;
        setDamage(damage);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DAMAGE, SkyfallEffect.DEFAULT_DAMAGE);
    }

    public void setDamage(float damage) {
        this.entityData.set(DATA_DAMAGE, damage);
    }

    public float getDamage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    public int getAge() {
        return this.age;
    }

    public int getDuration() {
        return SkyfallEffect.DURATION;
    }

    public float getScale(float partialTicks) {
        float ageFrac = (this.age + partialTicks) / (float) SkyfallEffect.DURATION;
        return ageFrac * 5.0F;
    }

    public float getOpacity(float partialTicks) {
        float ageFrac = (this.age + partialTicks) / (float) SkyfallEffect.DURATION;
        return (float) Math.max((1.0 - ageFrac * ageFrac) * 0.8, 0.0);
    }

    @Override
    public void tick() {
        super.tick();
        this.age++;

        if (!this.level().isClientSide) {
            if (this.age >= SkyfallEffect.DURATION) {
                this.discard();
                return;
            }

            detonate();
        }
    }

    public void detonate() {
        if (level().isClientSide || detonated) return;
        detonated = true;

        Vec3 center = position();
        double radius = SkyfallEffect.MAX_RADIUS;
        double radiusSqr = radius * radius;
        AABB searchBox = this.getBoundingBox().inflate(radius);
        List<LivingEntity> targets = level().getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                entity -> entity.isAlive() && entity.attackable()
        );

        Entity owner = getOwner();
        DamageSource damageSource;
        if (owner instanceof LivingEntity livingOwner) {
            damageSource = level().damageSources().mobAttack(livingOwner);
        } else {
            damageSource = level().damageSources().generic();
        }

        for (LivingEntity target : targets) {
            if (target.getUUID().equals(ownerUUID)) continue;
            if (owner != null && owner.getPassengers().contains(target)) continue;
            if (target instanceof Ignivorus baby && baby.isBaby()) continue;
            if (owner instanceof Ignivorus ignivorus && ignivorus.isAlly(target)) continue;
            if (DragonElementalImmunity.isFireImmune(target)) continue;

            Vec3 outward = target.position().subtract(center);
            if (outward.lengthSqr() <= radiusSqr) {
                attackLink.hurt(owner, target, damageSource, getDamage());
                target.setSecondsOnFire(SkyfallEffect.FIRE_SECONDS);

                Vec3 knockback = outward.normalize().scale(SkyfallEffect.KNOCKBACK_STRENGTH);
                target.push(knockback.x, SkyfallEffect.LIFT_FORCE, knockback.z);
            }
        }
    }

    private Entity getOwner() {
        if (owner == null && ownerUUID != null && level() instanceof ServerLevel serverLevel) {
            Entity resolved = serverLevel.getEntity(ownerUUID);
            if (resolved != null) {
                owner = resolved;
            }
        }
        return owner;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        attackLink.read(tag);
        this.age = tag.getInt("Age");
        // Older novas that already started ticking have delivered part of their damage.
        this.detonated = tag.contains("Detonated") ? tag.getBoolean("Detonated") : this.age > 0;
        if (tag.hasUUID("Owner")) {
            this.ownerUUID = tag.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        attackLink.write(tag);
        tag.putInt("Age", this.age);
        tag.putBoolean("Detonated", this.detonated);
        if (this.ownerUUID != null) {
            tag.putUUID("Owner", this.ownerUUID);
        }
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0;
    }
}
