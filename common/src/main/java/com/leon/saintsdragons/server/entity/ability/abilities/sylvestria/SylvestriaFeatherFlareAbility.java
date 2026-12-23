package com.leon.saintsdragons.server.entity.ability.abilities.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareAbility;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareVisuals;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaAnimationHandler;
import com.leon.saintsdragons.server.entity.effect.FeatherFlareStun;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;

public final class SylvestriaFeatherFlareAbility extends DragonAbility<Sylvestria> {
    private static final DragonAbilitySection[] TRACK = {
            new AbilitySectionDuration(STARTUP, FeatherFlareAbility.ANIMATION_TICKS),
            new AbilitySectionDuration(RECOVERY, FeatherFlareAbility.RECOVERY_TICKS)
    };
    private boolean aerial;
    private boolean revealed;
    private boolean visualsStarted;

    public SylvestriaFeatherFlareAbility(DragonAbilityType<Sylvestria, SylvestriaFeatherFlareAbility> type, Sylvestria dragon) {
        super(type, dragon, TRACK, FeatherFlareAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Sylvestria dragon = getUser();
        return dragon.isAlive() && !dragon.isDying() && !dragon.isBaby() && !dragon.isOrderedToSit()
                && !dragon.isInSitTransition() && !dragon.isSleeping() && !dragon.isTakeoff() && !dragon.isLanding();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null || section.sectionType != STARTUP) return;
        aerial = getUser().isAerial();
        revealed = false;
        visualsStarted = false;
        if (!aerial) getUser().setGroundFeatherFlareLocked(true);
        getUser().triggerHitboxAnimation(controller(), animation());
        if (!getUser().level().isClientSide) {
            getUser().getSoundHandler().playMovingEntitySound(
                    (aerial ? ModSounds.SYLVESTRIA_FEATHER_FLARE_AIR : ModSounds.SYLVESTRIA_FEATHER_FLARE).get(),
                    FeatherFlareAbility.SOUND_VOLUME, 1.0F,
                    (aerial ? FeatherFlareAbility.AIR_SOUND_TICKS : FeatherFlareAbility.SOUND_TICKS)
                            + FeatherFlareAbility.SOUND_TAIL_TICKS);
        }
    }

    @Override
    protected boolean canContinueUsing() {
        return tryAbility() && getUser().isAerial() == aerial;
    }

    @Override
    public void tickUsing() {
        if (getUser().level().isClientSide) return;
        int visualStartTick = aerial ? FeatherFlareVisuals.AIR_START_TICK : FeatherFlareVisuals.START_TICK;
        if (!visualsStarted && getTicksInUse() >= visualStartTick) {
            visualsStarted = true;
            getUser().broadcastFeatherFlareReveal();
        }
        if (revealed || getTicksInUse() < FeatherFlareAbility.REVEAL_TICK) return;
        revealed = true;
        reveal();
    }

    private void reveal() {
        Sylvestria dragon = getUser();
        int stunTicks = (int) Math.round(Math.max(0.0D, Math.min(72000.0D,
                dragon.getConfiguredExtra("feather_flare_stun_ticks", FeatherFlareAbility.MOB_STUN_TICKS))));
        if (stunTicks == 0) return;
        double scale = dragon.getModelScale();
        Vec3 forward = Vec3.directionFromRotation(0.0F,
                dragon.yBodyRot + (float) FeatherFlareAbility.FACING_OFFSET_DEGREES);
        Vec3 center = dragon.position().add(0, FeatherFlareAbility.DISPLAY_HEIGHT * scale, 0)
                .add(forward.scale(FeatherFlareAbility.DISPLAY_FORWARD_OFFSET * scale));
        Vec3 side = new Vec3(forward.z, 0, -forward.x).scale(FeatherFlareAbility.WING_SAMPLE_OFFSET * scale);
        Vec3[] samples = {center.add(side), center.subtract(side)};
        double coneCos = Math.cos(Math.toRadians(FeatherFlareAbility.CONE_DEGREES * 0.5D));
        double viewCos = Math.cos(Math.toRadians(FeatherFlareAbility.TARGET_VIEW_DEGREES * 0.5D));
        boolean debug = DragonAbilityDebug.watching(dragon);
        if (debug) {
            for (Vec3 sample : samples) {
                DragonAbilityDebug.sendBox(dragon, new AABB(sample, sample).inflate(0.2D),
                        FeatherFlareAbility.DEBUG_COLOR, FeatherFlareAbility.DEBUG_TICKS);
            }
        }
        for (LivingEntity target : dragon.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(FeatherFlareAbility.RANGE),
                entity -> entity != dragon && entity.isAlive() && !entity.isSpectator() && !isAsleep(entity)
                        && !dragon.isAlly(entity) && !entity.isPassengerOfSameVehicle(dragon)
                        && !(entity instanceof Player player && player.isCreative()))) {
            Vec3 eye = target.getEyePosition();
            Vec3 relative = eye.subtract(center);
            if (relative.lengthSqr() > FeatherFlareAbility.RANGE * FeatherFlareAbility.RANGE
                    || relative.normalize().dot(forward) < coneCos) continue;
            for (Vec3 sample : samples) {
                if (FeatherFlareAbility.REQUIRE_TARGET_FACING
                        && target.getLookAngle().dot(sample.subtract(eye).normalize()) < viewCos) continue;
                if (dragon.level().clip(new ClipContext(eye, sample, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, target)).getType() != HitResult.Type.MISS) continue;
                if (target instanceof Player player) {
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                            stunTicks, 0, false, false, true));
                } else if (target instanceof Mob mob) {
                    FeatherFlareStun.apply(mob, stunTicks);
                }
                if (debug) DragonAbilityDebug.sendBox(dragon, target.getBoundingBox(),
                        FeatherFlareAbility.DEBUG_COLOR, FeatherFlareAbility.DEBUG_TICKS);
                break;
            }
        }
    }

    private static boolean isAsleep(LivingEntity entity) {
        return entity.isSleeping() || entity instanceof DragonEntity other && other.isSleepingEntering();
    }

    @Override
    public void end() {
        if (!aerial) getUser().setGroundFeatherFlareLocked(false);
        getUser().stopHitboxAnimation(controller(), animation());
        super.end();
    }

    private String controller() {
        return aerial ? AnimationHelper.FLIGHT_CONTROLLER : AnimationHelper.MOVEMENT_CONTROLLER;
    }

    private String animation() {
        return aerial ? SylvestriaAnimationHandler.AIR_FLARE_TRIGGER : SylvestriaAnimationHandler.FLARE_TRIGGER;
    }
}
