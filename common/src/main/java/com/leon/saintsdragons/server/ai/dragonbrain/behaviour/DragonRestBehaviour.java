package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonRestTuning;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.component.DragonRestComponent;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DragonRestBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final double OWNER_START_RADIUS = 8.0D;
    private static final double OWNER_STAY_RADIUS = 12.0D;
    private static final double OWNER_STILL_SQR = 0.0025D;
    private static final int COMMITMENT_TICKS = 100;
    private static final int HURT_DISTURBANCE_TICKS = 20 * 5;
    private boolean dozed;
    private String outcome = "none";

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return context.dragon().getRestComponent().desire(context.gameTime());
    }

    @Override
    protected @Nullable String idleRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        String held = holdRejection(dragon, OWNER_START_RADIUS, true);
        if (held != null) return held;
        String ambient = DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT);
        if (ambient != null) return ambient;
        if (dragon.isSittingDownAnimation() || dragon.isStandingUpAnimation()) return "sit-transition";
        return null;
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (dragon.isRestingSeated()) return holdRejection(dragon, OWNER_STAY_RADIUS, false) == null;
        return idleRejection(context) == null && !hasCommittedAction(dragon)
                && dragon.getRestComponent().desire(context.gameTime()) > 0.0F;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        DragonRestComponent rest = dragon.getRestComponent();
        return dragon.isRestingSeated() && (!rest.isDue(context.gameTime()) || dragon.isPlayingSeatedVocal())
                && holdRejection(dragon, OWNER_STAY_RADIUS, false) == null;
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        return true;
    }

    @Override
    public int idleCommitmentTicks() {
        return COMMITMENT_TICKS;
    }

    @Override
    public boolean allowsNapping(DragonBrainContext<T> context) {
        return context.dragon().isRestingSeated();
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        long now = context.gameTime();
        dozed = false;
        DragonRestComponent rest = dragon.getRestComponent();
        if (!dragon.isRestingSeated()) {
            rest.begin(now, rest.plannedTicks(now), rest.desire(now), false);
        }
        dragon.getAIMovement().stop();
        dragon.getAIMovement().setGroundIdle();
        dragon.getNavigation().stop();
        rest.hold(now);
        outcome = rest.isLingering() ? "lingering" : "resting";
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("rest", "start:" + outcome);
        }
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        dragon.getRestComponent().hold(context.gameTime());
        if (!dragon.getNavigation().isDone()) dragon.getNavigation().stop();
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        long now = context.gameTime();
        DragonRestComponent rest = dragon.getRestComponent();
        dozed = dragon.isSleepLocked();
        outcome = dozed ? DragonRestComponent.DOZED
                : rest.isDue(now) ? DragonRestComponent.DONE
                : disturbed(context) ? DragonRestComponent.DISTURBED
                : DragonRestComponent.REPLACED;
        rest.end(now, outcome);
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("rest", "end:" + outcome);
        }
    }

    @Override
    protected int cooldownForTicks(DragonBrainContext<T> context) {
        if (dozed) return 0;
        DragonRestTuning tuning = context.dragon().getRestTuning();
        int spread = Math.max(0, tuning.restCooldownMaxTicks() - tuning.restCooldownMinTicks());
        return tuning.restCooldownMinTicks() + (spread == 0 ? 0 : context.dragon().getRandom().nextInt(spread + 1));
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("outcome", outcome);
        details.put("dozed", Boolean.toString(dozed));
        return details;
    }

    private boolean disturbed(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (context.memories().has(DragonMemories.INVESTIGATION_TARGET)
                || context.memories().has(DragonMemories.ATTACK_TARGET)) {
            return true;
        }
        int since = dragon.tickCount - dragon.getLastHurtByMobTimestamp();
        return dragon.getLastHurtByMobTimestamp() > 0 && since >= 0 && since < HURT_DISTURBANCE_TICKS;
    }

    static <T extends RideableDragonBase> @Nullable String holdRejection(T dragon, double ownerRadius,
                                                                         boolean ownerMustBeStill) {
        if (!dragon.supportsResting()) return "unsupported";
        if (dragon.isVehicle() || dragon.isPassenger()) return "ridden";
        if (dragon.isAerial() || !dragon.onGround() && !dragon.isGroundedForAi()) return "not-grounded";
        if (dragon.isInWaterOrBubble() || dragon.isInLava()) return "in-liquid";
        if (dragon.isAggressive() || dragon.getTarget() != null && dragon.getTarget().isAlive()) return "combat";
        if (dragon.isSleepLocked()) return "sleep";
        if (!dragon.isTame()) return null;
        int command = dragon.getCommand();
        if (command == 2) return null;
        if (command != 0) return "command";
        LivingEntity owner = dragon.getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != dragon.level()) return null;
        if (dragon.distanceToSqr(owner) > ownerRadius * ownerRadius) return "owner-far";
        if (!ownerMustBeStill) return null;
        double moved = owner.position().distanceToSqr(owner.xo, owner.yo, owner.zo);
        return moved > OWNER_STILL_SQR || owner.getDeltaMovement().horizontalDistanceSqr() > OWNER_STILL_SQR
                ? "owner-moving" : null;
    }
}
