package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import org.jetbrains.annotations.Nullable;

public final class DragonReturnToSeatBehaviour<T extends RideableDragonBase> extends ReturnToRoostBehaviour<T> {
    private static final float DESIRE = 0.95F;

    public DragonReturnToSeatBehaviour(double swimSpeedModifier, float swimTurnSpeed) {
        super(swimSpeedModifier, swimTurnSpeed);
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return DESIRE;
    }

    @Override
    protected @Nullable String idleRejection(DragonBrainContext<T> context) {
        return wantsToReturn(context) ? null : "not-returning";
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<T> context) {
        return wantsToReturn(context);
    }

    @Override
    protected boolean wantsToReturn(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return dragon.isReturningFromForaging() && !dragon.isInLove() && destination(context) != null
                && needsMovement(context);
    }

    @Override
    protected boolean stillReturning(DragonBrainContext<T> context) {
        return wantsToReturn(context);
    }

    @Override
    protected boolean needsMovement(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return dragon.isAerial() || !dragon.getForagingComponent().isAtSeat();
    }

    @Override
    protected @Nullable GlobalPos destination(DragonBrainContext<T> context) {
        BlockPos seat = context.dragon().getForagingComponent().seat();
        return seat == null ? null : GlobalPos.of(context.level().dimension(), seat);
    }

    @Override
    protected double arrivalRadius(T dragon) {
        return dragon.getForagingComponent().seatRadius();
    }
}
