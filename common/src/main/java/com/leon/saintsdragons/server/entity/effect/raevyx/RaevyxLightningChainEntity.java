package com.leon.saintsdragons.server.entity.effect.raevyx;

import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.particle.raevyx.RaevyxVfxColor;
import com.leon.saintsdragons.server.entity.variant.DragonVariantDefinition;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import com.leon.saintsdragons.server.entity.effect.LightningVisualEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

public class RaevyxLightningChainEntity extends Entity {
    private static final int BOLT_VISUAL_TICKS = 5;
    private static final EntityDataAccessor<Float> DAMAGE = SynchedEntityData.defineId(RaevyxLightningChainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RaevyxLightningChainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFESPAN = SynchedEntityData.defineId(RaevyxLightningChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(RaevyxLightningChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_CHAIN = SynchedEntityData.defineId(RaevyxLightningChainEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private LivingEntity owner;
    @Nullable
    private UUID ownerUUID;
    private Vec3 startPos;
    private Vec3 endPos;
    private int chainCount = 0;
    private int maxChains = 3;
    private int vfxColor = DragonVariantDefinition.NO_VFX_COLOR;

    public RaevyxLightningChainEntity(EntityType<? extends RaevyxLightningChainEntity> entityType, Level level) {
        super(entityType, level);
    }

    public RaevyxLightningChainEntity(Level level, double x, double y, double z, float damage, float size,
                                      LivingEntity caster, boolean isChain) {
        this(ModEntities.RAEVYX_LIGHTNING_CHAIN.get(), level);
        this.setPos(x, y, z);
        this.setDamage(damage);
        this.setSize(size);
        this.setCaster(caster);
        this.setIsChain(isChain);
        this.setDelay(0);
        this.setLifespan(0);
    }

    public RaevyxLightningChainEntity(Level level, Vec3 startPos, Vec3 endPos, float damage, float size,
                                      LivingEntity caster, boolean isChain) {
        this(level, startPos.x, startPos.y, startPos.z, damage, size, caster, isChain);
        this.startPos = startPos;
        this.endPos = endPos;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DAMAGE, 0F);
        this.entityData.define(SIZE, 1.0F);
        this.entityData.define(LIFESPAN, 0);
        this.entityData.define(DELAY, 0);
        this.entityData.define(IS_CHAIN, false);
    }

    public int getLifespan() {
        return this.entityData.get(LIFESPAN);
    }

    public void setLifespan(int lifespan) {
        this.entityData.set(LIFESPAN, lifespan);
    }

    public int getDelay() {
        return this.entityData.get(DELAY);
    }

    public void setDelay(int delay) {
        this.entityData.set(DELAY, delay);
    }

    public float getSize() {
        return this.entityData.get(SIZE);
    }

    public void setSize(float size) {
        if (!this.level().isClientSide) {
            this.entityData.set(SIZE, Mth.clamp(size, 0.5F, 3.0F));
        }
    }

    public float getDamage() {
        return entityData.get(DAMAGE);
    }

    public void setDamage(float damage) {
        entityData.set(DAMAGE, damage);
    }

    public boolean getIsChain() {
        return entityData.get(IS_CHAIN);
    }

    public void setIsChain(boolean isChain) {
        entityData.set(IS_CHAIN, isChain);
    }

    public void setCaster(@Nullable LivingEntity caster) {
        this.owner = caster;
        this.ownerUUID = caster == null ? null : caster.getUUID();
        this.vfxColor = caster instanceof Raevyx raevyx ? raevyx.getVfxColor() : RaevyxVfxColor.DEFAULT;
    }

    @Nullable
    public LivingEntity getCaster() {
        if (this.owner == null && this.ownerUUID != null && this.level() instanceof ServerLevel) {
            Entity entity = ((ServerLevel)this.level()).getEntity(this.ownerUUID);
            if (entity instanceof LivingEntity) {
                this.owner = (LivingEntity)entity;
            }
        }
        return this.owner;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double d0 = 64.0F * getViewScale();
        return distance < d0 * d0;
    }

    @Override
    public @NotNull PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@Nonnull Pose pose) {
        return EntityDimensions.scalable(this.getSize() * 0.5F, this.getSize());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) return;

        setLifespan(getLifespan() + 1);
        int adjustedLifespan = getLifespan() - getDelay();
        if (adjustedLifespan == 1) {
            spawnBoltVisual(server);
        }
        if (adjustedLifespan == 5) {
            dealDamage();
            if (getIsChain() && chainCount < maxChains) {
                attemptChainLightning();
            }
        }
        if (adjustedLifespan > 20) {
            discard();
        }
    }

    private void spawnBoltVisual(ServerLevel server) {
        if (vfxColor == DragonVariantDefinition.NO_VFX_COLOR) {
            // Older saved chains have only their caster UUID.
            vfxColor = getCaster() instanceof Raevyx raevyx ? raevyx.getVfxColor() : RaevyxVfxColor.DEFAULT;
        }
        Vec3 from = startPos;
        Vec3 to = endPos;
        if (from == null || to == null) {
            to = position();
            from = to.add(0.0D, getSize() * 2.0D, 0.0D);
        }
        server.addFreshEntity(new LightningVisualEntity(server, from, to,
                getSize(), BOLT_VISUAL_TICKS, server.random.nextLong(),
                LightningVisualEntity.VisualStyle.RAEVYX_BEAM_BOLT, vfxColor));
    }

    private void dealDamage() {
        AABB damageBox = this.getBoundingBox().inflate(getSize() * 2.0);
        
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, damageBox)) {
            if (entity.isAlive()
                    && !entity.isInvulnerable()
                    && entity != getCaster()
                    && !DragonElementalImmunity.isElectricityImmune(entity)) {
                LivingEntity caster = getCaster();
                if (isProtectedFromCaster(caster, entity)) {
                    DamageSource damageSource = caster != null ? 
                        this.damageSources().mobAttack(caster) : 
                        this.damageSources().magic();
                    
                    entity.hurt(damageSource, getDamage());
                }
            }
        }
    }

    private void attemptChainLightning() {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        
        AABB searchBox = this.getBoundingBox().inflate(getSize() * 4.0);
        LivingEntity nearestTarget = null;
        double nearestDistance = Double.MAX_VALUE;
        
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, searchBox)) {
            if (entity.isAlive()
                    && !entity.isInvulnerable()
                    && entity != getCaster()
                    && !DragonElementalImmunity.isElectricityImmune(entity)) {
                LivingEntity caster = getCaster();
                if (isProtectedFromCaster(caster, entity)) {
                    double distance = this.distanceTo(entity);
                    if (distance < nearestDistance) {
                        nearestTarget = entity;
                        nearestDistance = distance;
                    }
                }
            }
        }
        
        if (nearestTarget != null) {
            Vec3 chainStart = this.position();
            Vec3 chainEnd = nearestTarget.position().add(0, nearestTarget.getBbHeight() / 2, 0);
            RaevyxLightningChainEntity chainEntity = new RaevyxLightningChainEntity(
                serverLevel, chainStart, chainEnd, 
                getDamage() * 0.8f, getSize() * 0.9f, 
                getCaster(), true
            );
            chainEntity.chainCount = this.chainCount + 1;
            chainEntity.vfxColor = vfxColor;
            chainEntity.maxChains = this.maxChains;
            
            serverLevel.addFreshEntity(chainEntity);
        }
    }

    private boolean isProtectedFromCaster(@Nullable LivingEntity caster, LivingEntity target) {
        if (caster == null) {
            return true;
        }

        if (caster instanceof DragonEntity dragon && dragon.isAlly(target)) {
            return false;
        }

        return !caster.isAlliedTo(target);
    }

    @Override
    protected void addAdditionalSaveData(@Nonnull CompoundTag compound) {
        compound.putInt("lifespan", this.getLifespan());
        compound.putInt("delay", this.getDelay());
        compound.putFloat("damage", this.getDamage());
        compound.putFloat("size", this.getSize());
        compound.putBoolean("isChain", this.getIsChain());
        compound.putInt("chainCount", this.chainCount);
        compound.putInt("maxChains", this.maxChains);
        compound.putInt("VfxColor", vfxColor);
        
        if (this.ownerUUID != null) {
            compound.putUUID("Owner", this.ownerUUID);
        }
        
        if (startPos != null) {
            compound.putDouble("startX", startPos.x);
            compound.putDouble("startY", startPos.y);
            compound.putDouble("startZ", startPos.z);
        }
        
        if (endPos != null) {
            compound.putDouble("endX", endPos.x);
            compound.putDouble("endY", endPos.y);
            compound.putDouble("endZ", endPos.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(@Nonnull CompoundTag compound) {
        this.setLifespan(compound.getInt("lifespan"));
        this.setDelay(compound.getInt("delay"));
        this.setDamage(compound.getFloat("damage"));
        this.setSize(compound.getFloat("size"));
        this.setIsChain(compound.getBoolean("isChain"));
        this.chainCount = compound.getInt("chainCount");
        this.maxChains = compound.getInt("maxChains");
        
        if (compound.hasUUID("Owner")) {
            this.ownerUUID = compound.getUUID("Owner");
        }
        this.vfxColor = compound.contains("VfxColor") ? compound.getInt("VfxColor")
                : DragonVariantDefinition.NO_VFX_COLOR;
        
        if (compound.contains("startX")) {
            this.startPos = new Vec3(
                compound.getDouble("startX"),
                compound.getDouble("startY"),
                compound.getDouble("startZ")
            );
        }
        
        if (compound.contains("endX")) {
            this.endPos = new Vec3(
                compound.getDouble("endX"),
                compound.getDouble("endY"),
                compound.getDouble("endZ")
            );
        }
    }
}
