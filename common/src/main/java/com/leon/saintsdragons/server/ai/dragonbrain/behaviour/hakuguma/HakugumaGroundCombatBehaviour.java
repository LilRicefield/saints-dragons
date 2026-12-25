package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.GroundCombatBehaviour;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.IceBreath;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaClawComboAbility;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public final class HakugumaGroundCombatBehaviour extends DragonBehaviour<Hakuguma> {
    public enum Action {
        NONE,
        CLAW,
        ICE_BREATH
    }

    private int pauseTicks;
    private int comboSwipeGoal = GroundCombatBehaviour.MIN_COMBO_SWIPES;
    private boolean preferIceBreath;
    private boolean decisionRolled;
    private boolean wasAttacking;
    private double lastGap = -1.0D;
    private String lastDecision = "idle";

    public HakugumaGroundCombatBehaviour() {
        super(Map.of(DragonMemories.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT));
    }

    @Override
    protected boolean canStart(DragonBrainContext<Hakuguma> context) {
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        Hakuguma dragon = context.dragon();
        return target != null
                && dragon.isTargetValid(target)
                && dragon.canTarget(target)
                && !dragon.isVehicle()
                && !dragon.isOrderedToSit();
    }

    @Override
    protected boolean canContinue(DragonBrainContext<Hakuguma> context) {
        return canStart(context);
    }

    @Override
    protected void start(DragonBrainContext<Hakuguma> context) {
        context.dragon().setAggressive(true);
        pauseTicks = 0;
        decisionRolled = false;
        wasAttacking = false;
    }

    @Override
    protected void tick(DragonBrainContext<Hakuguma> context) {
        Hakuguma dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null) {
            decision(dragon, "no-target");
            return;
        }

        dragon.getLookControl().setLookAt(target, 30.0F, 30.0F);
        boolean hasLineOfSight = dragon.getSensing().hasLineOfSight(target);
        double gap = gapToTarget(dragon, target);
        lastGap = gap;
        if (dragon.isRecoveringOnGround()) {
            lastDecision = "getting-up";
            return;
        }
        if (hasLineOfSight && !dragon.isInWaterOrBubble()) {
            turnToward(dragon, target);
        }

        if (isAttacking(dragon)) {
            wasAttacking = true;
            continueCombo(dragon, gap);
            lastDecision = "attack-committed";
            return;
        }
        if (wasAttacking) {
            wasAttacking = false;
            decisionRolled = false;
            pauseTicks = GroundCombatBehaviour.POST_ATTACK_PAUSE_TICKS;
        }
        if (pauseTicks > 0) {
            pauseTicks--;
            lastDecision = "recovering";
            return;
        }
        if (dragon.getAiCombatPacing().getCadenceCooldownTicks() > 0) {
            decision(dragon, "cadence-cooldown");
            return;
        }
        if (!hasLineOfSight) {
            decision(dragon, "no-line-of-sight");
            return;
        }
        if (!decisionRolled) {
            decisionRolled = true;
            preferIceBreath = dragon.getRandom().nextFloat() < GroundCombatBehaviour.ICE_BREATH_CHANCE;
        }
        if (!isFacing(dragon, target)) {
            lastDecision = "turning";
            return;
        }

        MobEffectInstance slowness = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        boolean targetSlowed = slowness != null && (slowness.isInfiniteDuration()
                || slowness.getDuration() > GroundCombatBehaviour.ICE_BREATH_REFRESH_TICKS);
        boolean countThreats = !preferIceBreath && !targetSlowed && gap <= GroundCombatBehaviour.ICE_BREATH_REACH_GAP;
        int threats = countThreats ? countThreats(dragon, target) : 1;
        Action action = chooseAction(gap, targetSlowed, preferIceBreath, threats,
                !target.getType().is(ModTags.EntityTypes.HAKUGUMA_HUNT_PREY)
                        && dragon.combatManager.getAiStartBlockReason(ModAbilities.HAKUGUMA_ICE_BREATH, false) == null,
                dragon.combatManager.getAiStartBlockReason(ModAbilities.HAKUGUMA_CLAW_COMBO, false) == null);
        switch (action) {
            case ICE_BREATH -> startIceBreath(dragon);
            case CLAW -> startClaw(dragon);
            case NONE -> decision(dragon, gap > GroundCombatBehaviour.CLAW_REACH_GAP ? "out-of-range" : "no-usable-attack");
        }
    }

    private void startIceBreath(Hakuguma dragon) {
        if (dragon.combatManager.tryUseAiAbility(ModAbilities.HAKUGUMA_ICE_BREATH, false,
                GroundCombatBehaviour.ICE_BREATH_CADENCE_TICKS, GroundCombatBehaviour.ICE_BREATH_COOLDOWN_TICKS, 0, 0)) {
            lastDecision = "ice-breath";
        } else {
            lastDecision = "ice-breath-rejected";
        }
    }

    private void startClaw(Hakuguma dragon) {
        comboSwipeGoal = GroundCombatBehaviour.MIN_COMBO_SWIPES + dragon.getRandom().nextInt(
                GroundCombatBehaviour.MAX_COMBO_SWIPES - GroundCombatBehaviour.MIN_COMBO_SWIPES + 1);
        if (dragon.combatManager.tryUseAiAbility(ModAbilities.HAKUGUMA_CLAW_COMBO, false,
                GroundCombatBehaviour.CLAW_CADENCE_TICKS, 0, 0, 0)) {
            lastDecision = "claw-combo";
        } else {
            lastDecision = "claw-rejected";
        }
    }

    private void continueCombo(Hakuguma dragon, double gap) {
        if (dragon.combatManager.getActiveAbility() instanceof HakugumaClawComboAbility combo
                && combo.isSwiping()
                && !combo.isFollowUpQueued()
                && wantsFollowUpSwipe(combo.getSwipesStarted(), comboSwipeGoal, gap)) {
            combo.queueNextClick();
        }
    }

    @Override
    protected void stop(DragonBrainContext<Hakuguma> context) {
        if (!context.memories().has(DragonMemories.ATTACK_TARGET)) {
            context.dragon().setAggressive(false);
        }
        pauseTicks = 0;
        decisionRolled = false;
        wasAttacking = false;
        lastGap = -1.0D;
        lastDecision = "stopped";
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "decision", lastDecision,
                "gap", lastGap < 0.0D ? "none" : Double.toString(Math.round(lastGap * 10.0D) / 10.0D),
                "prefer_ice_breath", Boolean.toString(preferIceBreath),
                "combo_goal", Integer.toString(comboSwipeGoal),
                "pause_ticks", Integer.toString(pauseTicks));
    }

    private void decision(Hakuguma dragon, String reason) {
        lastDecision = reason;
        dragon.combatManager.recordAiDecision("hakuguma-combat", reason);
    }

    public static Action chooseAction(double gap, boolean targetSlowed, boolean preferIceBreath, int threats,
                                      boolean iceBreathReady, boolean clawReady) {
        if (iceBreathReady
                && !targetSlowed
                && gap <= GroundCombatBehaviour.ICE_BREATH_REACH_GAP
                && (preferIceBreath || threats >= GroundCombatBehaviour.ICE_BREATH_CROWD_SIZE)) {
            return Action.ICE_BREATH;
        }
        if (clawReady && gap <= GroundCombatBehaviour.CLAW_REACH_GAP) {
            return Action.CLAW;
        }
        return Action.NONE;
    }

    public static boolean wantsFollowUpSwipe(int swipesStarted, int swipeGoal, double gap) {
        return swipesStarted < swipeGoal && gap <= GroundCombatBehaviour.CLAW_REACH_GAP;
    }

    public static double meleeStopRange(Hakuguma dragon, LivingEntity target) {
        return GroundCombatBehaviour.MELEE_STOP_GAP + (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
    }

    public static boolean isMovementCommitted(Hakuguma dragon) {
        return dragon.combatManager.getActiveAbility() != null;
    }

    public static boolean isAttacking(Hakuguma dragon) {
        return dragon.isAbilityActive(ModAbilities.HAKUGUMA_CLAW_COMBO)
                || dragon.isAbilityActive(ModAbilities.HAKUGUMA_ICE_BREATH);
    }

    private static double gapToTarget(Hakuguma dragon, LivingEntity target) {
        double combinedRadii = (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
        return Math.max(0.0D, dragon.distanceTo(target) - combinedRadii);
    }

    private static float yawToward(Hakuguma dragon, LivingEntity target) {
        double dx = target.getX() - dragon.getX();
        double dz = target.getZ() - dragon.getZ();
        if (dx * dx + dz * dz <= 1.0E-6D) {
            return dragon.yBodyRot;
        }
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static boolean isFacing(Hakuguma dragon, LivingEntity target) {
        return Math.abs(Mth.degreesDifference(dragon.yBodyRot, yawToward(dragon, target)))
                <= GroundCombatBehaviour.ATTACK_FACING_DEGREES;
    }

    private static void turnToward(Hakuguma dragon, LivingEntity target) {
        float yaw = Mth.approachDegrees(dragon.getYRot(), yawToward(dragon, target),
                GroundCombatBehaviour.TURN_DEGREES_PER_TICK);
        dragon.setYRot(yaw);
        dragon.yBodyRot = yaw;
    }

    private static int countThreats(Hakuguma dragon, LivingEntity target) {
        Vec3 center = dragon.position()
                .add(0.0D, IceBreath.MUZZLE_HEIGHT, 0.0D)
                .add(Vec3.directionFromRotation(0.0F, dragon.yBodyRot).scale(IceBreath.MUZZLE_FORWARD));
        double radius = IceBreath.BURST_RADIUS;
        return dragon.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> entity != dragon
                        && entity.isAlive()
                        && dragon.canTarget(entity)
                        && !dragon.hasPassenger(entity)
                        && (entity == target || entity instanceof Mob mob && mob.getTarget() == dragon)).size();
    }
}
