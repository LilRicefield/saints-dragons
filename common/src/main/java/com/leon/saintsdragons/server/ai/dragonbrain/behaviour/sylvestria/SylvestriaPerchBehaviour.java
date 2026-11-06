package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;

public final class SylvestriaPerchBehaviour extends SylvestriaTaskBehaviour {
    @Override
    public float idleDesire(DragonBrainContext<Sylvestria> context) {
        return context.dragon().getWildHandler().perchDesire();
    }

    @Override
    protected String idleRejection(DragonBrainContext<Sylvestria> context) {
        return context.dragon().getWildHandler().perchRejection();
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<Sylvestria> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<Sylvestria> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean taskActive(Sylvestria dragon) {
        return !dragon.isTame() && dragon.getWildHandler().hasTask() && dragon.getWildHandler().isPerching();
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<Sylvestria> context) {
        return canYieldMovement(context);
    }

    @Override
    public boolean allowsNapping(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        return dragon.getWildHandler().isPerching() && dragon.getWildHandler().canRest();
    }

    @Override
    protected void start(DragonBrainContext<Sylvestria> context) {
        context.dragon().getWildHandler().beginPerching();
        super.start(context);
    }

    @Override
    protected void stop(DragonBrainContext<Sylvestria> context) {
        super.stop(context);
        context.dragon().getWildHandler().stopPerching();
    }
}
