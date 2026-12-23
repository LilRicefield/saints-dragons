package com.leon.saintsdragons.server.entity.effect.volitans;

import com.leon.saintsdragons.server.entity.ability.DragonAttackLink;
import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.effect.DragonFireballHits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class VolitansSpineEntity extends ThrowableProjectile implements GeoEntity {
    private final DragonAttackLink attackLink = new DragonAttackLink();

    public DragonAttackLink attackLink() {
        return attackLink;
    }
    private static final int LIFETIME_TICKS = VolitansStatProfile.SpineEffect.LIFETIME_TICKS;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("volitans_spine");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private float impactDamage = 0.0F;
    private int poisonDurationTicks = 0;
    private int poisonAmplifier = 0;

    public VolitansSpineEntity(EntityType<? extends VolitansSpineEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public VolitansSpineEntity(Level level, LivingEntity owner) {
        this(ModEntities.VOLITANS_SPINE.get(), level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData() {
    }

    public void setImpactEffects(float damage, int poisonDurationTicks, int poisonAmplifier) {
        this.impactDamage = Math.max(0.0F, damage);
        this.poisonDurationTicks = Math.max(0, poisonDurationTicks);
        this.poisonAmplifier = Math.max(0, poisonAmplifier);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && this.tickCount >= LIFETIME_TICKS) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide) {
            LivingEntity target = DragonFireballHits.struckTarget(result.getEntity());
            if (impactDamage > 0.0F && target != null) {
                LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;
                boolean poisonActive = poisonDurationTicks > 0 && !(owner instanceof Volitans volitans && volitans.isVenomNeutralized());
                boolean validTarget = owner == null || (target != owner && !isAlliedTarget(owner, target));
                if (poisonActive && DragonElementalImmunity.isPoisonImmune(target)) {
                    validTarget = false;
                }
                if (validTarget) {
                    float damage = owner instanceof DragonEntity dragon
                            ? dragon.scalePhysicalHitDamage(target, impactDamage) : impactDamage;
                    attackLink.hurt(owner, target, owner != null ? this.damageSources().mobProjectile(this, owner)
                            : this.damageSources().thrown(this, null), damage);
                    if (poisonActive) {
                        target.addEffect(new MobEffectInstance(MobEffects.POISON, poisonDurationTicks, poisonAmplifier));
                    }
                    discard();
                }
            } else {
                discard();
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) {
            return false;
        }
        if (target == getOwner() || getOwner() != null && target.isPassengerOfSameVehicle(getOwner())) {
            return false;
        }
        if (target instanceof LivingEntity living && this.getOwner() instanceof LivingEntity owner) {
            if (isAlliedTarget(owner, living)) {
                return false;
            }
        }
        return true;
    }

    private boolean isAlliedTarget(LivingEntity owner, LivingEntity target) {
        if (owner == null || target == null) {
            return false;
        }
        if (owner.isAlliedTo(target)) {
            return true;
        }
        if (owner instanceof DragonEntity dragon) {
            return dragon.isAlly(target);
        }
        return false;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            discard();
        }
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        this.setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        attackLink.write(tag);
        super.addAdditionalSaveData(tag);
        tag.putFloat("ImpactDamage", impactDamage);
        tag.putInt("PoisonDuration", poisonDurationTicks);
        tag.putInt("PoisonAmplifier", poisonAmplifier);
        tag.putInt("SpineAge", tickCount);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        attackLink.read(tag);
        super.readAdditionalSaveData(tag);
        setImpactEffects(tag.getFloat("ImpactDamage"), tag.getInt("PoisonDuration"), tag.getInt("PoisonAmplifier"));
        tickCount = Math.max(0, tag.getInt("SpineAge"));
        setNoGravity(true);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        registerSpineAnimation(this, controllers);
    }

    static void registerSpineAnimation(GeoEntity spine, AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(spine, "controller", 0, state -> {
            state.getController().setAnimation(IDLE);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
