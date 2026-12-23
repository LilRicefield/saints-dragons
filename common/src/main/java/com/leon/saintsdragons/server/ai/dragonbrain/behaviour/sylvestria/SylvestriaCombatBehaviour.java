package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Brain;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.ClawAbility;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareAbility;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

public final class SylvestriaCombatBehaviour extends DragonBehaviour<Sylvestria> {
    private @Nullable UUID engagementTarget;
    private boolean openingFlareUsed;
    private boolean rushing;
    private long stalkStartedAt;
    private long nextLandingAttemptAt;
    private String decision = "idle";

    public SylvestriaCombatBehaviour() {
        super(Map.of(DragonMemories.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT));
    }

    public void beginEngagement(LivingEntity target) {
        if (target.getUUID().equals(engagementTarget)) return;
        engagementTarget = target.getUUID();
        openingFlareUsed = false;
        rushing = false;
        stalkStartedAt = 0;
        nextLandingAttemptAt = 0;
    }

    public void endEngagement() {
        engagementTarget = null;
        openingFlareUsed = false;
        rushing = false;
        stalkStartedAt = 0;
        nextLandingAttemptAt = 0;
    }

    public boolean isStalking() {
        return engagementTarget != null && !rushing;
    }

    private void updateStalk(Sylvestria dragon, LivingEntity target, long now) {
        if (dragon.isTame() || dragon.hasAssignedCombatTarget()) {
            rushing = true;
        } else if (!rushing) {
            if (stalkStartedAt == 0 || dragon.isAerial()) stalkStartedAt = now;
            rushing = now - stalkStartedAt >= Wild.HUNT_ASSESS_TICKS
                    && dragon.distanceToSqr(target) <= Wild.HUNT_RUSH_DISTANCE * Wild.HUNT_RUSH_DISTANCE;
        }
        dragon.setProwling(!rushing);
    }

    private boolean opensWithFlare(Sylvestria dragon, LivingEntity target) {
        return (!openingFlareUsed || !target.getUUID().equals(engagementTarget))
                && !DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target);
    }

    public double approachRange(Sylvestria dragon, LivingEntity target) {
        return opensWithFlare(dragon, target)
                ? Math.max(Brain.COMBAT_MIN_APPROACH_RANGE, FeatherFlareAbility.RANGE - Brain.FLARE_APPROACH_BUFFER)
                : Math.max(Brain.COMBAT_MIN_APPROACH_RANGE, ClawAbility.RANGE - Brain.CLAW_APPROACH_BUFFER);
    }

    public boolean isMovementLocked(Sylvestria dragon, LivingEntity target) {
        return hasCommittedAction(dragon)
                || opensWithFlare(dragon, target) && dragon.distanceToSqr(target) <= approachRange(dragon, target) * approachRange(dragon, target);
    }

    @Override
    protected boolean canStart(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        return dragon.isWillingToFight(target) && !dragon.isBaby() && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked() && !dragon.isInLove() && !dragon.getWildHandler().hasPriorityTask()
                && DragonTargetLifecycle.isValidTarget(dragon, target) && dragon.canTarget(target)
                && !target.getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS);
    }

    @Override
    protected boolean canContinue(DragonBrainContext<Sylvestria> context) {
        return canStart(context);
    }

    @Override
    protected void tick(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null) return;
        beginEngagement(target);
        updateStalk(dragon, target, context.gameTime());
        if (dragon.isAbilityActive(ModAbilities.SYLVESTRIA_FEATHER_FLARE)) {
            decision = "opening-flare-active";
            return;
        }
        if (dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) {
            decision = "melee-active";
            return;
        }
        if (hasCommittedAction(dragon) || dragon.isTakeoff() || dragon.isLanding()
                || dragon.getAIMovement().hasActiveLandingTransition()) {
            decision = "movement-or-action-committed";
            return;
        }
        if (!dragon.getVision().canSee(target)) {
            decision = "awaiting-visible-target";
            return;
        }
        if (isStalking() && !dragon.isAerial()) {
            decision = "stalking-prey";
            return;
        }
        boolean facing = face(dragon, target);
        boolean opensWithFlare = opensWithFlare(dragon, target);
        double approachRange = approachRange(dragon, target);
        if (dragon.isAerial() && (!opensWithFlare || dragon.distanceToSqr(target) > approachRange * approachRange)) {
            if (context.gameTime() >= nextLandingAttemptAt) {
                boolean accepted = dragon.getAIMovement().requestGroundTransition(target,
                        SylvestriaStatProfile.Landing.APPROACH_SPEED);
                decision = accepted ? "landing-for-combat" : "awaiting-combat-landing";
                nextLandingAttemptAt = context.gameTime() + Brain.COMBAT_LANDING_RETRY_TICKS;
            }
            return;
        }
        if (opensWithFlare) {
            if (dragon.distanceToSqr(target) > approachRange * approachRange) {
                decision = "approaching-for-flare";
                return;
            }
            holdMovement(context);
            if (!facing) {
                decision = "facing-for-flare";
                return;
            }
            if (dragon.combatManager.tryUseAiAbility(ModAbilities.SYLVESTRIA_FEATHER_FLARE, false, 0, 0, 0, 0)) {
                openingFlareUsed = true;
                decision = "opening-flare-started";
            } else {
                decision = "waiting-for-opening-flare";
            }
            return;
        }
        if (dragon.distanceToSqr(target) > ClawAbility.RANGE * ClawAbility.RANGE) {
            decision = "approaching-for-melee";
            return;
        }
        holdMovement(context);
        if (!facing) {
            decision = "facing-for-melee";
            return;
        }
        decision = dragon.combatManager.tryUseAiAbility(ModAbilities.SYLVESTRIA_CLAW,
                false, Brain.MELEE_CADENCE_TICKS, 0, 0, 0) ? "melee-started" : "waiting-for-melee";
    }

    @Override
    protected void stop(DragonBrainContext<Sylvestria> context) {
        if (!context.dragon().isWillingToFight(context.dragon().getTarget())
                || context.dragon().getWildHandler().hasPriorityTask()
                || !context.memories().has(DragonMemories.ATTACK_TARGET)) endEngagement();
        context.dragon().setProwling(false);
        decision = "stopped";
    }

    private void holdMovement(DragonBrainContext<Sylvestria> context) {
        context.memories().erase(DragonMemories.WALK_TARGET);
        context.dragon().getAIMovement().stopAndClearAllMovement();
    }

    private boolean face(Sylvestria dragon, LivingEntity target) {
        double dx = target.getX() - dragon.getX();
        double dz = target.getZ() - dragon.getZ();
        if (dx * dx + dz * dz <= 1.0E-6D) return true;
        float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float yaw = Mth.approachDegrees(dragon.getYRot(), targetYaw, Brain.COMBAT_TURN_DEGREES);
        dragon.setYRot(yaw);
        dragon.yBodyRot = yaw;
        dragon.setYHeadRot(yaw);
        return Math.abs(Mth.wrapDegrees(targetYaw - yaw)) <= Brain.COMBAT_FACING_TOLERANCE;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of("decision", decision, "stalking", Boolean.toString(isStalking()),
                "opening_flare_used", Boolean.toString(openingFlareUsed),
                "engagement_target", engagementTarget == null ? "none" : engagementTarget.toString());
    }
}
