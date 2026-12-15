package com.leon.saintsdragons.server.entity.ability.abilities.volitans;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAimHelper;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.dragons.volitans.handlers.VolitansAnimationHandler;
import com.leon.saintsdragons.server.entity.effect.volitans.VolitansPoisonOrbEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionInfinite;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;

public class VolitansVenomGlobulesAbility extends DragonAbility<Volitans> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionInfinite(ACTIVE)
    };

    private static final int COOLDOWN_TICKS = VolitansStatProfile.VenomGlobulesAbility.COOLDOWN_TICKS;
    private static final int READY_TICKS = VolitansStatProfile.VenomGlobulesAbility.READY_TICKS;
    private static final int SHOOT_RELEASE_TICKS = VolitansStatProfile.VenomGlobulesAbility.SHOOT_RELEASE_TICKS;
    private static final int RELEASE_TAKEOFF_BLOCK_TICKS = VolitansStatProfile.VenomGlobulesAbility.RELEASE_TAKEOFF_BLOCK_TICKS;
    private static final int READY_SOUND_TICKS = VolitansStatProfile.VenomGlobulesAbility.READY_SOUND_TICKS;
    private static final int SHOOT_SOUND_TICKS = VolitansStatProfile.VenomGlobulesAbility.SHOOT_SOUND_TICKS;

    private static final int PROJECTILE_LIFETIME_TICKS = VolitansStatProfile.VenomGlobulesAbility.PROJECTILE_LIFETIME_TICKS;
    private static final double PROJECTILE_SPEED = VolitansStatProfile.VenomGlobulesAbility.PROJECTILE_SPEED;
    private static final float PROJECTILE_SCALE = VolitansStatProfile.VenomGlobulesAbility.PROJECTILE_SCALE;
    private static final double IMPACT_RADIUS = VolitansStatProfile.VenomGlobulesAbility.IMPACT_RADIUS;
    private static final float IMPACT_DAMAGE = VolitansStatProfile.VenomGlobulesAbility.IMPACT_DAMAGE;
    private static final int POISON_DURATION_TICKS = VolitansStatProfile.VenomGlobulesAbility.POISON_DURATION_TICKS;
    private static final int POISON_AMPLIFIER = VolitansStatProfile.VenomGlobulesAbility.POISON_AMPLIFIER;
    private static final double TARGET_LEAD_FACTOR = VolitansStatProfile.VenomGlobulesAbility.TARGET_LEAD_FACTOR;

    private int chargeTicks = 0;
    private boolean holdLoopActive = false;
    private boolean releaseRequested = false;
    private boolean shootAnimTriggered = false;
    private int releaseTicks = 0;
    private boolean resolved = false;
    private Vec3 committedAim;

    public VolitansVenomGlobulesAbility(DragonAbilityType<Volitans, VolitansVenomGlobulesAbility> type, Volitans user) {
        super(type, user, TRACK, COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null || section.sectionType != ACTIVE) {
            return;
        }
        chargeTicks = 0;
        holdLoopActive = false;
        releaseRequested = false;
        shootAnimTriggered = false;
        releaseTicks = 0;
        resolved = false;
        committedAim = null;
        getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_ready");
        getUser().setPoisonBallCharging(true);
        if (!getUser().level().isClientSide) {
            getUser().getSoundHandler().playMovingEntitySound(
                    ModSounds.VOLITANS_POISON_BALL_READY.get(),
                    2.0f,
                    1.0f,
                    READY_SOUND_TICKS
            );
        }
    }

    @Override
    protected boolean canContinueUsing() {
        Volitans dragon = getUser();
        return dragon.isAlive() && !dragon.isRemoved();
    }

    @Override
    public void tickUsing() {
        if (resolved) {
            return;
        }

        if (!releaseRequested) {
            chargeTicks++;
            if (!holdLoopActive && chargeTicks >= READY_TICKS) {
                holdLoopActive = true;
                getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_hold");
            }
            return;
        }

        if (chargeTicks < READY_TICKS) {
            chargeTicks++;
            return;
        }

        if (!shootAnimTriggered) {
            Volitans dragon = getUser();
            if (!dragon.level().isClientSide && dragon.getControllingPassenger() == null) {
                LivingEntity target = dragon.getTarget();
                if (!dragon.isTargetValid(target) || !dragon.getSensing().hasLineOfSight(target)
                        || !dragon.hasAiAirPoisonBallShot(target, VolitansStatProfile.AirCombatBehaviour.POISON_MAX_RANGE)) {
                    interrupt();
                    return;
                }
                committedAim = getAimDirection(dragon);
            }
            shootAnimTriggered = true;
            releaseTicks = 0;
            getUser().triggerHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_shoot");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(
                        ModSounds.VOLITANS_POISON_BALL_SHOOT.get(),
                        2.0f,
                        1.0f,
                        SHOOT_SOUND_TICKS
                );
            }
        }

        releaseTicks++;
        if (releaseTicks >= SHOOT_RELEASE_TICKS) {
            resolved = firePoisonBall();
            end();
        }
    }

    @Override
    public void interrupt() {
        Volitans dragon = getUser();
        dragon.blockTakeoffInput(RELEASE_TAKEOFF_BLOCK_TICKS);
        dragon.setGoingUp(false);
        dragon.setGoingDown(false);
        resetState();
        super.interrupt();
    }

    @Override
    public void end() {
        Volitans dragon = getUser();
        dragon.blockTakeoffInput(RELEASE_TAKEOFF_BLOCK_TICKS);
        dragon.setGoingUp(false);
        dragon.setGoingDown(false);
        resetState();
        super.end();
    }

    public void requestRelease() {
        if (resolved || releaseRequested) {
            return;
        }
        releaseRequested = true;
        releaseTicks = 0;
        Volitans dragon = getUser();
        dragon.blockTakeoffInput(SHOOT_RELEASE_TICKS + RELEASE_TAKEOFF_BLOCK_TICKS);
        dragon.setGoingUp(false);
        dragon.setGoingDown(false);
    }

    private boolean firePoisonBall() {
        Volitans dragon = getUser();
        if (!(dragon.level() instanceof ServerLevel server)) {
            return false;
        }
        Vec3 direction = committedAim != null ? committedAim : getAimDirection(dragon);
        if (committedAim != null && dragon.isTargetValid(dragon.getTarget())
                && dragon.getSensing().hasLineOfSight(dragon.getTarget())
                && dragon.hasAiAirPoisonBallShot(dragon.getTarget(), VolitansStatProfile.AirCombatBehaviour.POISON_MAX_RANGE)) {
            direction = getAimDirection(dragon);
        }
        Vec3 spawnPos = dragon.getBreathOrigin();

        int poisonDurationTicks = (int) Math.round(dragon.getConfiguredExtra("venom_globules_poison_duration_ticks", POISON_DURATION_TICKS));
        int poisonAmplifier = dragon.getConfiguredPoisonAmplifier("venom_globules_poison_level", POISON_AMPLIFIER + 1);
        VolitansPoisonOrbEntity projectile = new VolitansPoisonOrbEntity(
                server, spawnPos, dragon,
                IMPACT_RADIUS, dragon.getConfiguredAbilityDamage("venom_globules", IMPACT_DAMAGE),
                Math.max(0, poisonDurationTicks), Math.max(-1, poisonAmplifier), PROJECTILE_LIFETIME_TICKS
        );
        projectile.setVisualScale(PROJECTILE_SCALE);
        projectile.setDeltaMovement(direction.scale(PROJECTILE_SPEED));
        projectile.hasImpulse = true;
        linkAttack(projectile.attackLink());
        if (!server.addFreshEntity(projectile)) return false;
        dragon.markPoisonBallFired();
        return true;
    }

    private Vec3 getAimDirection(Volitans dragon) {
        return DragonAimHelper.riderTargetOrLookDirection(
                dragon,
                dragon.getBreathOrigin(),
                dragon.getTarget(),
                TARGET_LEAD_FACTOR
        );
    }

    private void resetState() {
        Volitans dragon = getUser();
        if (!dragon.level().isClientSide) {
            dragon.stopHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_ready");
            dragon.stopHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_hold");
            if (!resolved) dragon.stopHitboxAnimation(VolitansAnimationHandler.ACTION_CONTROLLER, "poison_ball_shoot");
        }
        committedAim = null;
        getUser().setPoisonBallCharging(false);
        chargeTicks = 0;
        holdLoopActive = false;
        releaseRequested = false;
        shootAnimTriggered = false;
        releaseTicks = 0;
        resolved = false;
    }
}
