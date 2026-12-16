package com.leon.saintsdragons.server.entity.ability.abilities.hakuguma;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.IceBreath;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonFrostEffects;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers.HakugumaAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HakugumaIceBreathAbility extends DragonAbility<Hakuguma> {
    private static final DragonAbilitySection[] TRACK = {
            new DragonAbilitySection.AbilitySectionDuration(DragonAbilitySection.AbilitySectionType.STARTUP,
                    IceBreath.ANIMATION_TICKS)
    };
    private @Nullable Vec3 burstOrigin;
    private boolean burstHit;

    public HakugumaIceBreathAbility(DragonAbilityType<Hakuguma, HakugumaIceBreathAbility> type, Hakuguma dragon) {
        super(type, dragon, TRACK);
    }

    @Override
    public boolean tryAbility() {
        return getUser().canUseGroundAttack();
    }

    @Override
    public void tick() {
        if (isUsing() && !getUser().canMaintainGroundAttack()) {
            interrupt();
            return;
        }
        super.tick();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        burstOrigin = null;
        burstHit = false;
        Hakuguma dragon = getUser();
        dragon.setIceBreathActive(true);
        dragon.triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, HakugumaAnimationHandler.ICE_BREATH);
        dragon.getSoundHandler().playMovingEntityClip(ModSounds.HAKUGUMA_ICE_BREATH.get(), 1.0F, 1.0F, IceBreath.SOUND_TICKS);
    }

    @Override
    public void tickUsing() {
        Hakuguma dragon = getUser();
        if (burstHit || dragon.level().isClientSide) return;
        float releaseAge = dragon.getIceBreathElapsedTicks(0.0F) - IceBreath.CHARGE_END_TICK;
        if (releaseAge < 0.0F) return;
        if (burstOrigin == null) burstOrigin = resolveBurstOrigin(dragon);
        if (releaseAge < IceBreath.OUTER_PULSE_DELAY_TICKS) return;

        burstHit = true;
        hitBurstTargets(dragon, burstOrigin);
    }

    private Vec3 resolveBurstOrigin(Hakuguma dragon) {
        Vec3 headHeight = dragon.position().add(0.0D, IceBreath.MUZZLE_HEIGHT, 0.0D);
        Vec3 forward = Vec3.directionFromRotation(0.0F, dragon.yBodyRot);
        Vec3 mouth = headHeight.add(forward.scale(IceBreath.MUZZLE_FORWARD));
        var obstruction = dragon.level().clip(
                new ClipContext(headHeight, mouth, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        return obstruction.getType() == HitResult.Type.MISS ? mouth : obstruction.getLocation().subtract(forward.scale(0.05D));
    }

    private void hitBurstTargets(Hakuguma dragon, Vec3 center) {
        var level = dragon.level();
        double radius = IceBreath.BURST_RADIUS;
        float damage = dragon.getConfiguredAbilityDamage("ice_breath", IceBreath.BURST_DAMAGE)
                * dragon.getHungerMeleeDamageMultiplier();
        var source = level.damageSources().mobAttack(dragon);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> entity != dragon && entity.attackable() && dragon.canTarget(entity) && !dragon.hasPassenger(entity))) {
            Vec3 contact = DragonMeleeGeometry.closestPointOnAABB(center, target.getBoundingBox());
            if (center.distanceToSqr(contact) > radius * radius) continue;
            if (target instanceof Player player && dragon.getRidingPlayer() instanceof ServerPlayer rider
                    && !rider.canHarmPlayer(player)) continue;
            if (level.clip(new ClipContext(center, contact, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon))
                    .getType() != HitResult.Type.MISS) continue;
            if (attack().hurt(dragon, target, source, damage)) {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, IceBreath.DEBUFF_DURATION_TICKS), dragon);
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, IceBreath.DEBUFF_DURATION_TICKS), dragon);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, IceBreath.DEBUFF_DURATION_TICKS), dragon);
                DragonFrostEffects.freeze(target, IceBreath.FREEZE_TICKS);
                DragonFrostEffects.snowBurst(target, dragon.getRandom(), IceBreath.SNOW_BURST_PARTICLES);
                if (target instanceof Cindervane cindervane) {
                    cindervane.suppressFireBody(IceBreath.CINDERVANE_FIRE_BODY_SUPPRESSION_TICKS);
                }
            }
        }
    }

    @Override
    public void interrupt() {
        getUser().getSoundHandler().stopMovingEntitySound(ModSounds.HAKUGUMA_ICE_BREATH.get());
        super.interrupt();
    }

    @Override
    public void end() {
        Hakuguma dragon = getUser();
        dragon.setIceBreathActive(false);
        dragon.stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, HakugumaAnimationHandler.ICE_BREATH);
        super.end();
    }

    @Override
    public int getRecoveryTicks() {
        return 0;
    }
}
