package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonHuntingStrategy;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;

import java.util.Map;

public final class SylvestriaHuntingStrategy extends SylvestriaTaskBehaviour implements DragonHuntingStrategy<Sylvestria> {
    @Override
    public int startHunger() {
        return Wild.HUNT_START_HUNGER;
    }

    @Override
    public float baseDesire() {
        return Wild.FOOD_BASE_DESIRE;
    }

    @Override
    public float hungerDesire() {
        return Wild.FOOD_HUNGER_DESIRE;
    }

    @Override
    public String rejection(DragonBrainContext<Sylvestria> context) {
        return context.dragon().getWildHandler().foodActivityRejection();
    }

    @Override
    public boolean active(DragonBrainContext<Sylvestria> context) {
        return taskActive(context.dragon());
    }

    @Override
    public boolean finishingMovement(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        return !dragon.isVehicle() && !dragon.isPassenger() && (dragon.isTakeoff() || dragon.isLanding()
                || dragon.getAIMovement().hasActiveLandingTransition());
    }

    @Override
    protected boolean taskActive(Sylvestria dragon) {
        return !dragon.isTame() && !dragon.isBaby() && dragon.isAlive() && !dragon.isDying()
                && !dragon.hasAssignedCombatTarget()
                && dragon.getWildHandler().isSeekingFood()
                && (dragon.isHungerEnabled() && dragon.isHungry() || dragon.isTakeoff() || dragon.isLanding()
                || dragon.getAIMovement().hasActiveLandingTransition());
    }

    @Override
    public boolean ownsFoodPursuit() {
        return true;
    }

    @Override
    public boolean canYield(DragonBrainContext<Sylvestria> context) {
        return context.dragon().getWildHandler().isFoodSearchIdle() && canYieldMovement(context);
    }

    @Override
    public boolean canInterrupt(DragonBrainContext<Sylvestria> context, DragonBehaviourInterruption interruption) {
        return canYield(context);
    }

    @Override
    public void start(DragonBrainContext<Sylvestria> context) {
        context.dragon().getWildHandler().beginFoodSeeking();
        super.start(context);
    }

    @Override
    public void tick(DragonBrainContext<Sylvestria> context) {
        super.tick(context);
    }

    @Override
    public Map<String, String> debugDetails() {
        return getDragonBrainDebugDetails();
    }

    @Override
    public void stop(DragonBrainContext<Sylvestria> context) {
        super.stop(context);
        context.dragon().getWildHandler().stopFoodSeeking();
    }
}
