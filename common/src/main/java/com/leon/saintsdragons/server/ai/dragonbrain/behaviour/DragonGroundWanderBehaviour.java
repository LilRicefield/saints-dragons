package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

public final class DragonGroundWanderBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private final int interval;
    private final int targetAttempts;
    private final int horizontalRange;
    private final int verticalRange;
    private final Predicate<T> eligibility;
    private final BiPredicate<T, Vec3> targetFilter;
    private Vec3 target;

    public DragonGroundWanderBehaviour(int interval) {
        this(interval, 1, dragon -> true, (dragon, position) -> true);
    }

    public DragonGroundWanderBehaviour(int interval,
                                       int targetAttempts,
                                       Predicate<T> eligibility,
                                       BiPredicate<T, Vec3> targetFilter) {
        this(interval, targetAttempts, 20, 8, eligibility, targetFilter);
    }

    public DragonGroundWanderBehaviour(int interval,
                                       int targetAttempts,
                                       int horizontalRange,
                                       int verticalRange,
                                       Predicate<T> eligibility,
                                       BiPredicate<T, Vec3> targetFilter) {
        this.interval = interval;
        this.targetAttempts = Math.max(1, targetAttempts);
        this.horizontalRange = Math.max(1, horizontalRange);
        this.verticalRange = Math.max(0, verticalRange);
        this.eligibility = Objects.requireNonNull(eligibility);
        this.targetFilter = Objects.requireNonNull(targetFilter);
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return 0.2F;
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        return basicConditions(context.dragon()) ? null : "cannot-wander";
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return dragon.onGround() && !dragon.isAerial() && !hasCommittedAction(dragon);
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!basicConditions(dragon) || dragon.getRandom().nextInt(interval) != 0) {
            return false;
        }
        target = null;
        for (int attempt = 0; attempt < targetAttempts; attempt++) {
            Vec3 candidate = DefaultRandomPos.getPos(dragon, horizontalRange, verticalRange);
            if (candidate != null && targetFilter.test(dragon, candidate)) {
                target = candidate;
                break;
            }
        }
        return target != null;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return basicConditions(context.dragon()) && context.dragon().getAIMovement().isPathing();
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        if (target != null) {
            context.dragon().getAIMovement().requestTravelMovement(DragonGroundRequest.complete(
                    target, false, DragonGroundRequest.Arrival.near(context.dragon())));
        }
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        if (target != null && context.dragon().getAIMovement().hasTravelFlight()) {
            context.dragon().getAIMovement().requestTravelMovement(DragonGroundRequest.complete(
                    target, false, DragonGroundRequest.Arrival.near(context.dragon())));
        }
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        if (!context.dragon().isAerial() || context.dragon().getAIMovement().hasTravelCrossing()) {
            context.dragon().getAIMovement().stop();
        }
        target = null;
    }

    private boolean basicConditions(T dragon) {
        return DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT) == null
                && (!dragon.isAerial() || dragon.getAIMovement().hasTravelFlight())
                && !dragon.isSittingDownAnimation()
                && (dragon.canSwim() || !dragon.isInWaterOrBubble() || dragon.getAIMovement().hasTravelCrossing())
                && (!dragon.isTame() || dragon.getCommand() == 2)
                && (dragon.getAIMovement().hasTravelCrossing() || eligibility.test(dragon));
    }
}
