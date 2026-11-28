package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.PyroclastAbility;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatDecisionSupport;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.entity.ability.DragonAimHelper;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers.IgnivorusAnimationHandler;
import com.leon.saintsdragons.server.entity.effect.ignivorus.IgnivorusFireballEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionInfinite;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;

public class IgnivorusPyroclastAbility extends DragonAbility<Ignivorus> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionInfinite(ACTIVE)
    };

    private static final DragonCombatAim.Profile AIR_AIM = new DragonCombatAim.Profile(PyroclastAbility.AI_AIR_MAX_YAW_DEGREES,
            PyroclastAbility.AI_AIR_MAX_PITCH_DEGREES, PyroclastAbility.AI_AIR_TURN_DEGREES, PyroclastAbility.AI_AIR_LEAD_TICKS,
            IgnivorusStatProfile.InfernalBreathAbility.AI_AIR_AIM_TURN_DEGREES,
            IgnivorusStatProfile.InfernalBreathAbility.AI_AIR_BODY_TURN_DEGREES);
    private int chargeTicks = 0;
    private int lastChargeAnimLevel = 0;
    private boolean hasFired = false;
    private boolean releaseRequested = false;
    private int releaseTicks = 0;
    private int releaseChargeTicks = 0;
    private boolean aiAirCast;
    private boolean aiControlled;
    private long learningTrial;
    private int aiReleaseTicks;
    private int aiLostSightTicks;
    private boolean aiReleasePending;
    private int aiHoldTicks;
    private int aiHoldDurationTicks;
    private int aiAlignmentTicks;
    private @Nullable AiLaunch committedAiLaunch;
    private @Nullable String activeChargeAnimation;
    private @Nullable String activeShootAnimation;
    private int aiAimTick = Integer.MIN_VALUE;
    private String aiAimFailure = "no-visible-observation";
    private DragonCombatAim.Shot aiShot = DragonCombatAim.Shot.NO_TARGET;
    private @Nullable AiSolution aiSolution;
    private @Nullable LivingEntity aiTarget;

    public IgnivorusPyroclastAbility(DragonAbilityType<Ignivorus, IgnivorusPyroclastAbility> type,
                                    Ignivorus user) {
        super(type, user, TRACK, PyroclastAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Ignivorus dragon = getUser();
        boolean hasRider = dragon.getControllingPassenger() != null;
        boolean aiUse = !dragon.isVehicle() && dragon.isTargetValid(dragon.getTarget())
                && !dragon.isBaby() && !dragon.isInWaterOrBubble();
        return hasRider || aiUse;
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == ACTIVE) {
            Ignivorus dragon = getUser();
            aiControlled = !dragon.isVehicle();
            learningTrial = aiControlled && !dragon.level().isClientSide
                    ? dragon.getCombatLearning().beginAttack(DragonCombatLearning.Attack.PROJECTILE,
                            dragon.getTarget(), PyroclastAbility.LEARNING_START_TICKS) : 0;
            if (aiControlled) dragon.setAiFireballDecision("windup");
            aiAirCast = dragon.getControllingPassenger() == null && dragon.isAerial();
            aiReleaseTicks = aiAirCast ? PyroclastAbility.AI_AIR_RELEASE_MIN_TICKS + dragon.getRandom().nextInt(
                    PyroclastAbility.AI_AIR_RELEASE_MAX_TICKS - PyroclastAbility.AI_AIR_RELEASE_MIN_TICKS + 1) : 0;
            aiLostSightTicks = 0;
            aiReleasePending = false;
            aiHoldTicks = 0;
            aiHoldDurationTicks = aiControlled ? PyroclastAbility.AI_HOLD_MIN_TICKS + dragon.getRandom().nextInt(
                    PyroclastAbility.AI_HOLD_MAX_TICKS - PyroclastAbility.AI_HOLD_MIN_TICKS + 1) : 0;
            committedAiLaunch = null;
            activeChargeAnimation = null;
            activeShootAnimation = null;
            aiAlignmentTicks = 0;
            aiAimTick = Integer.MIN_VALUE;
            aiSolution = null;
            aiShot = DragonCombatAim.Shot.NO_TARGET;
            aiTarget = aiControlled ? dragon.getTarget() : null;
            chargeTicks = 0;
            hasFired = false;
            releaseRequested = false;
            releaseTicks = 0;
            releaseChargeTicks = 0;
            lastChargeAnimLevel = 0;
            getUser().setFireballChargeLevel(0);
        }
    }

    @Override
    protected boolean canContinueUsing() {
        Ignivorus dragon = getUser();
        return dragon.isAlive() && !dragon.isRemoved() && !dragon.isInWaterOrBubble();
    }

    @Override
    public void tickUsing() {
        if (hasFired) {
            return;
        }

        if (aiControlled && !getUser().level().isClientSide) {
            Ignivorus dragon = getUser();
            if (dragon.isVehicle() || !releaseRequested && (aiTarget == null || aiTarget != dragon.getTarget()
                    || !aiTarget.isAlive() || !dragon.isTargetValid(aiTarget))) {
                cancelAiCast("target-changed");
                return;
            }
            updateAiAim();
        }

        if (aiAirCast && !releaseRequested && !getUser().level().isClientSide) {
            Ignivorus dragon = getUser();
            var target = dragon.getTarget();
            if (dragon.getControllingPassenger() != null || !dragon.isAerial()
                    || target == null || !target.isAlive() || !dragon.isTargetValid(target)) {
                cancelAiCast("flight-ended");
                return;
            }
            double gap = dragon.distanceTo(target) - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
            aiLostSightTicks = dragon.getSensing().hasLineOfSight(target) ? 0 : aiLostSightTicks + 1;
            if (gap <= PyroclastAbility.AI_STOP_GAP || aiLostSightTicks >= PyroclastAbility.AI_LOST_SIGHT_TICKS) {
                cancelAiCast(gap <= PyroclastAbility.AI_STOP_GAP ? "close-melee" : "lost-sight");
                return;
            }
            // Ground AI and riders retain their own release controls.
            if (!releaseRequested && chargeTicks >= aiReleaseTicks) requestRelease();
        }

        if (aiReleasePending && !getUser().level().isClientSide) {
            if (aiHoldTicks < aiHoldDurationTicks) {
                aiHoldTicks++;
                getUser().setAiFireballDecision("holding:stage-" + getChargeLevel(releaseChargeTicks) + ":" + aiHoldTicks);
            } else {
                aiAlignmentTicks++;
                boolean aligned = aiShot == DragonCombatAim.Shot.ALIGNED
                        && getUser().getCombatAim().ready(PyroclastAbility.AI_ALIGNED_TICKS) && aiSolution != null;
                boolean clear = aligned && clearTrajectory(getUser(), getFireballOrigin(getUser()), aiSolution.direction(),
                        aiSolution.travelTicks(), PyroclastAbility.BASE_SCALE * getChargeMultiplier(releaseChargeTicks));
                if (clear) {
                    committedAiLaunch = new AiLaunch(aiSolution.direction(), aiSolution.expectedDistance());
                    beginRelease();
                } else {
                    String reason = aligned ? "trajectory-blocked" : aiSolution == null ? aiAimFailure : aiShot.reason();
                    getUser().setAiFireballDecision("aligning:" + reason + ":" + aiAlignmentTicks);
                    if (aiAlignmentTicks >= PyroclastAbility.AI_ALIGNMENT_TICKS) {
                        cancelAiCast(aligned ? "trajectory-blocked" : "alignment-timeout:" + reason);
                        return;
                    }
                }
            }
        }

        if (releaseRequested) {
            releaseTicks++;
            if (!getUser().level().isClientSide && getChargeLevel(releaseChargeTicks) == 3
                    && releaseTicks == PyroclastAbility.FIRE_RELEASE_TICKS - 2) {
                getUser().level().broadcastEntityEvent(getUser(), Ignivorus.FIREBALL_PRE_SHOT_STAR_EVENT);
            }
            if (releaseTicks >= PyroclastAbility.FIRE_RELEASE_TICKS) {
                hasFired = fireFireball(releaseChargeTicks);
                end();
            }
            return;
        }
        if (!aiReleasePending && chargeTicks < PyroclastAbility.MAX_CHARGE_TICKS) {
            chargeTicks++;
        }
        int currentChargeLevel = getChargeLevel(chargeTicks);

        boolean displayCharge = chargeTicks >= PyroclastAbility.MIN_CHARGE_DISPLAY_TICKS;
        getUser().setFireballChargeLevel(displayCharge ? currentChargeLevel : 0);

        if (displayCharge && currentChargeLevel > lastChargeAnimLevel) {
            triggerChargeAnimation(currentChargeLevel);
            lastChargeAnimLevel = currentChargeLevel;
        }

    }

    @Override
    public void interrupt() {
        resetChargeState();
        super.interrupt();
    }

    @Override
    public void end() {
        if (aiControlled && ("windup".equals(getUser().getAiFireballDecision())
                || getUser().getAiFireballDecision().startsWith("release:")
                || getUser().getAiFireballDecision().startsWith("aligning:")
                || getUser().getAiFireballDecision().startsWith("holding:"))) {
            getUser().setAiFireballDecision("cancelled");
        }
        if (learningTrial != 0) {
            getUser().getCombatLearning().finishAttack(learningTrial, DragonCombatLearning.Outcome.CANCELLED);
            learningTrial = 0;
        }
        if (aiControlled) getUser().getCombatAim().clear();
        resetChargeState();
        super.end();
    }

    public void requestRelease() {
        if (hasFired || releaseRequested || aiReleasePending) {
            return;
        }
        releaseChargeTicks = Math.max(1, chargeTicks);
        if (aiControlled && !getUser().level().isClientSide) {
            aiReleasePending = true;
            return;
        }
        beginRelease();
    }

    private void beginRelease() {
        aiReleasePending = false;
        releaseRequested = true;
        releaseTicks = 0;
        if (aiControlled) getUser().setAiFireballDecision("release:stage-" + getChargeLevel(releaseChargeTicks));
        getUser().setFireballChargeLevel(0);
        triggerShootAnimation(getChargeLevel(releaseChargeTicks));
    }

    private int getChargeLevel(int ticks) {
        if (ticks >= PyroclastAbility.CHARGE_LEVEL_3_TICKS) {
            return 3;
        } else if (ticks >= PyroclastAbility.CHARGE_LEVEL_2_TICKS) {
            return 2;
        } else {
            return 1;
        }
    }

    private float getChargeMultiplier(int ticks) {
        int level = getChargeLevel(ticks);
        return switch (level) {
            case 3 -> PyroclastAbility.LEVEL_3_MULTIPLIER;
            case 2 -> PyroclastAbility.LEVEL_2_MULTIPLIER;
            default -> 1.0F;
        };
    }

    private boolean fireFireball(int chargeAtRelease) {
        Ignivorus dragon = getUser();
        if (!(dragon.level() instanceof ServerLevel server)) {
            return false;
        }

        Vec3 spawnPos = getFireballOrigin(dragon);

        float multiplier = getChargeMultiplier(chargeAtRelease);
        float damage = resolveImpactDamage() * multiplier;
        double radius = PyroclastAbility.BASE_IMPACT_RADIUS * multiplier;
        float scale = PyroclastAbility.BASE_SCALE * multiplier;
        AiLaunch launch = aiControlled ? committedAiLaunch : null;
        if (aiControlled && launch == null) return false;
        if (aiControlled && aiTarget != null && aiTarget == dragon.getTarget() && dragon.isTargetValid(aiTarget)) {
            AiSolution latest = predictAiSolution(dragon, spawnPos, scale);
            if (latest != null && dragon.getCombatAim().assessDirection(latest.direction(),
                    PyroclastAbility.AI_SHOT_TOLERANCE_DEGREES) == DragonCombatAim.Shot.ALIGNED
                    && clearTrajectory(dragon, spawnPos, latest.direction(), latest.travelTicks(), scale)) {
                launch = new AiLaunch(latest.direction(), latest.expectedDistance());
            }
        }
        Vec3 direction = aiControlled ? launch.direction() : getAimDirection(dragon);

        IgnivorusFireballEntity fireball = new IgnivorusFireballEntity(server, spawnPos, dragon,
                radius, damage, PyroclastAbility.MAGMA_LIFETIME_TICKS);
        fireball.setDeltaMovement(direction.scale(PyroclastAbility.FIREBALL_SPEED));
        fireball.setVisualScale(scale);
        fireball.hasImpulse = true;
        linkAttack(fireball.attackLink());
        if (server.addFreshEntity(fireball)) {
            if (aiControlled) dragon.setAiFireballDecision("fired:stage-" + getChargeLevel(chargeAtRelease));
            if (learningTrial != 0) {
                dragon.getCombatLearning().releaseAttack(learningTrial);
                // A missing impact (unload/removal) is neutral when this bounded fallback expires.
                dragon.getCombatLearning().deferAttackResult(learningTrial,
                        DragonCombatLearning.Outcome.CANCELLED, PyroclastAbility.MAGMA_LIFETIME_TICKS + 2);
                fireball.trackCombatResult(learningTrial, launch.expectedDistance());
                learningTrial = 0;
            }
            server.broadcastEntityEvent(dragon, switch (getChargeLevel(chargeAtRelease)) {
                case 3 -> Ignivorus.FIREBALL_LEVEL_THREE_MOUTH_EVENT;
                case 2 -> Ignivorus.FIREBALL_LEVEL_TWO_MOUTH_EVENT;
                default -> Ignivorus.FIREBALL_MOUTH_EVENT;
            });
            return true;
        } else if (aiControlled) {
            dragon.setAiFireballDecision("spawn-rejected");
        }
        return false;
    }

    private void resetChargeState() {
        if (!getUser().level().isClientSide) {
            if (activeChargeAnimation != null) {
                getUser().stopHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeChargeAnimation);
            }
            if (!hasFired && activeShootAnimation != null) {
                getUser().stopHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeShootAnimation);
            }
        }
        activeChargeAnimation = null;
        activeShootAnimation = null;
        committedAiLaunch = null;
        aiHoldTicks = 0;
        aiHoldDurationTicks = 0;
        chargeTicks = 0;
        lastChargeAnimLevel = 0;
        hasFired = false;
        releaseRequested = false;
        releaseTicks = 0;
        releaseChargeTicks = 0;
        aiReleasePending = false;
        aiAlignmentTicks = 0;
        aiAimTick = Integer.MIN_VALUE;
        aiSolution = null;
        aiShot = DragonCombatAim.Shot.NO_TARGET;
        aiTarget = null;
        getUser().setFireballChargeLevel(0);
    }

    private Vec3 getFireballOrigin(Ignivorus dragon) {
        Vec3 origin = dragon.getFireBreathStartAnchor(1.0f);
        return origin != null ? origin : dragon.getEyePosition();
    }

    private Vec3 getAimDirection(Ignivorus dragon) {
        return DragonAimHelper.riderTargetOrLookDirection(
                dragon,
                getFireballOrigin(dragon),
                dragon.getTarget(),
                PyroclastAbility.AIM_TARGET_HEIGHT_FRACTION
        );
    }

    public DragonCombatAim.Shot updateAiAim() {
        Ignivorus dragon = getUser();
        if (!aiControlled || dragon.level().isClientSide || aiAimTick == dragon.tickCount) return aiShot;
        if (aiTarget == null || aiTarget != dragon.getTarget() || !dragon.isTargetValid(aiTarget)) {
            return DragonCombatAim.Shot.NO_TARGET;
        }
        aiAimTick = dragon.tickCount;
        Vec3 origin = getFireballOrigin(dragon);
        float scale = PyroclastAbility.BASE_SCALE * getChargeMultiplier(aiReleasePending || releaseRequested ? releaseChargeTicks : chargeTicks);
        aiSolution = predictAiSolution(dragon, origin, scale);
        dragon.getCombatAim().trackPoint(dragon.getTarget(), origin,
                dragon.isAerial() ? AIR_AIM : DragonCombatAim.FIRE,
                aiSolution == null ? null : aiSolution.aimPoint());
        Vec3 aimedOrigin = getFireballOrigin(dragon);
        if (aimedOrigin.distanceToSqr(origin) > 1.0E-8D) {
            aiSolution = predictAiSolution(dragon, aimedOrigin, scale);
        }
        aiShot = dragon.getCombatAim().assessDirection(aiSolution == null ? null : aiSolution.direction(), PyroclastAbility.AI_SHOT_TOLERANCE_DEGREES);
        return aiShot;
    }

    public void cancelAiCast(String reason) {
        getUser().setAiFireballDecision(reason);
        var decisions = getUser().getCombatDecisionSupport();
        if (decisions != null && aiControlled) {
            if ("trajectory-blocked".equals(reason)) decisions.fail(
                    DragonCombatDecisionSupport.Failure.BLOCKED_TRAJECTORY, getUser().position());
            else if ("alignment-route-blocked".equals(reason)) decisions.fail(
                    DragonCombatDecisionSupport.Failure.ROUTE_FAILED, getUser().getAIMovement().getDebugMovementTarget());
            else if (reason.startsWith("alignment-timeout")) decisions.failSetup(getUser().position());
        }
        if (learningTrial != 0) {
            getUser().getCombatLearning().finishAttack(learningTrial, "trajectory-blocked".equals(reason)
                    ? DragonCombatLearning.Outcome.BLOCKED : DragonCombatLearning.Outcome.CANCELLED);
            learningTrial = 0;
        }
        getUser().forceEndAbility(getAbilityType());
    }

    private @Nullable AiSolution predictAiSolution(Ignivorus dragon, Vec3 origin, float scale) {
        LivingEntity target = dragon.getTarget();
        Vec3 predicted = dragon.getCombatLearning().predictCenter(target, 0, PyroclastAbility.AI_PREDICTION_TICKS);
        if (predicted == null) return unavailableAiSolution("no-visible-observation");
        Vec3 aimPoint = predicted;
        // A few bounded passes solve travel time and the same delayed gravity used by the entity.
        for (int iteration = 0; iteration < PyroclastAbility.AI_PREDICTION_ITERATIONS; iteration++) {
            double ticks = origin.distanceTo(aimPoint) / PyroclastAbility.FIREBALL_SPEED;
            if (!Double.isFinite(ticks) || ticks < 1.0E-4D || ticks > PyroclastAbility.AI_MAX_TRAVEL_TICKS) return unavailableAiSolution("out-of-range");
            predicted = dragon.getCombatLearning().predictCenter(target, ticks, PyroclastAbility.AI_PREDICTION_TICKS);
            if (predicted == null) return unavailableAiSolution("no-visible-observation");
            Vec3 direction = aimPoint.subtract(origin).normalize();
            Vec3 displacement = simulateDisplacement(direction, ticks, scale);
            double drop = direction.y * PyroclastAbility.FIREBALL_SPEED * ticks - displacement.y;
            aimPoint = predicted.add(0, drop, 0);
        }
        double ticks = origin.distanceTo(aimPoint) / PyroclastAbility.FIREBALL_SPEED;
        if (!Double.isFinite(ticks) || ticks < 1.0E-4D || ticks > PyroclastAbility.AI_MAX_TRAVEL_TICKS) return unavailableAiSolution("out-of-range");
        return new AiSolution(aimPoint, aimPoint.subtract(origin).normalize(), ticks, origin.distanceTo(predicted));
    }

    private @Nullable AiSolution unavailableAiSolution(String reason) {
        aiAimFailure = reason;
        return null;
    }

    private Vec3 simulateDisplacement(Vec3 direction, double ticks, float scale) {
        Vec3 motion = direction.scale(PyroclastAbility.FIREBALL_SPEED);
        Vec3 displacement = Vec3.ZERO;
        double travelled = 0;
        for (int tick = 0; tick < Math.ceil(ticks); tick++) {
            motion = IgnivorusFireballEntity.motionForTick(motion, travelled, scale);
            Vec3 step = motion.scale(Math.min(1, ticks - tick));
            displacement = displacement.add(step);
            travelled += step.length();
        }
        return displacement;
    }

    private boolean clearTrajectory(Ignivorus dragon, Vec3 origin, Vec3 direction, double ticks, float scale) {
        Vec3 position = origin;
        Vec3 motion = direction.scale(PyroclastAbility.FIREBALL_SPEED);
        double travelled = 0;
        for (int tick = 0; tick < Math.ceil(ticks); tick++) {
            motion = IgnivorusFireballEntity.motionForTick(motion, travelled, scale);
            Vec3 step = motion.scale(Math.min(1, ticks - tick));
            Vec3 next = position.add(step);
            if (!dragon.level().hasChunkAt(BlockPos.containing(next))
                    || dragon.level().clip(new ClipContext(position, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, dragon)).getType() != HitResult.Type.MISS) return false;
            position = next;
            travelled += step.length();
        }
        return true;
    }

    private record AiLaunch(Vec3 direction, double expectedDistance) { }
    private record AiSolution(Vec3 aimPoint, Vec3 direction, double travelTicks, double expectedDistance) { }

    private float resolveImpactDamage() {
        return getUser().getConfiguredAbilityDamage("pyroclast", PyroclastAbility.DEFAULT_IMPACT_DAMAGE);
    }

    private String fireballAnimation(String animation) {
        Ignivorus dragon = getUser();
        boolean airborne = dragon.isFlying() || dragon.isTakeoff() || dragon.isLanding() || dragon.isHovering();
        return !dragon.isPhase2Active() && !airborne && dragon.onGround() ? animation + "_ground" : animation;
    }

    private void triggerChargeAnimation(int level) {
        Ignivorus dragon = getUser();
        activeChargeAnimation = fireballAnimation("fireball_level" + level + "_charge");
        switch (level) {
            case 1 -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeChargeAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.level().broadcastEntityEvent(dragon, Ignivorus.FIREBALL_CHARGE_EVENT);
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL1_CHARGE.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_1_CHARGE_SOUND_TICKS);
                }
            }
            case 2 -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeChargeAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.level().broadcastEntityEvent(dragon, Ignivorus.FIREBALL_LEVEL_TWO_CHARGE_EVENT);
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL2_CHARGE.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_2_CHARGE_SOUND_TICKS);
                }
            }
            case 3 -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeChargeAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.level().broadcastEntityEvent(dragon, Ignivorus.FIREBALL_LEVEL_THREE_CHARGE_EVENT);
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL3_CHARGE.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_3_CHARGE_SOUND_TICKS);
                }
            }
            default -> { }
        }
    }


    private void triggerShootAnimation(int level) {
        Ignivorus dragon = getUser();
        activeShootAnimation = fireballAnimation("fireball_level" + level + "_shoot");
        switch (level) {
            case 2 -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeShootAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL2_SHOOTS.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_2_SHOOT_SOUND_TICKS);
                }
            }
            case 3 -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeShootAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL3_SHOOTS.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_3_SHOOT_SOUND_TICKS);
                }
            }
            default -> {
                dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.FAST_ACTION_CONTROLLER, activeShootAnimation);
                if (!dragon.level().isClientSide) {
                    dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_LEVEL1_SHOOTS.get(), 1.0f, 1.0f, PyroclastAbility.LEVEL_1_SHOOT_SOUND_TICKS);
                }
            }
        }
    }
}
