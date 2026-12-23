package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonNeeds;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPreySearchMemory;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

public final class DragonFindFoodBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final float BASE_DESIRE = 0.45F;
    private static final float HUNGER_DESIRE = 0.5F;

    private final DragonHuntingStrategy<T> strategy;
    private boolean seekingFood;

    public DragonFindFoodBehaviour(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed) {
        this(new DragonBasicHuntingStrategy<>(preyTag, targetingAllowed));
    }

    public DragonFindFoodBehaviour(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed,
                                   BiPredicate<T, Vec3> allowedDestination, boolean waterDiet) {
        this(new DragonBasicHuntingStrategy<>(preyTag, targetingAllowed, allowedDestination, waterDiet));
    }

    public DragonFindFoodBehaviour(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed,
                                   DragonBehaviour<T> explorationFlight) {
        this(new DragonBasicHuntingStrategy<>(preyTag, targetingAllowed,
                (dragon, position) -> true, false, explorationFlight));
    }

    public DragonFindFoodBehaviour(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed,
                                   BiPredicate<T, Vec3> allowedDestination, boolean waterDiet,
                                   DragonBehaviour<T> explorationFlight) {
        this(new DragonBasicHuntingStrategy<>(preyTag, targetingAllowed, allowedDestination, waterDiet, explorationFlight));
    }

    public DragonFindFoodBehaviour(DragonHuntingStrategy<T> strategy) {
        this.strategy = strategy;
    }

    public static @Nullable LivingEntity huntCandidate(DragonEntity dragon, TagKey<EntityType<?>> preyTag) {
        LivingEntity prey = dragon.getBrain().getMemory(DragonMemories.FOOD_SEARCH_PREY).orElse(null);
        return prey != null && DragonPreySearchMemory.isPrey(dragon, prey, preyTag)
                && dragon.getVision().recognizes(prey) ? prey : null;
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!dragon.isHungerEnabled() || !dragon.isHungry()) seekingFood = false;
        return DragonNeeds.foodDesire(dragon, BASE_DESIRE, HUNGER_DESIRE);
    }

    @Override
    protected String idleRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (dragon.isBaby()) return "baby";
        if (!dragon.isHungerEnabled() || !dragon.isHungry()) seekingFood = false;
        String hungerGate = DragonNeeds.foodRejection(dragon, seekingFood || dragon.isForaging(),
                DragonHuntAndEatBehaviour.HUNT_START_HUNGER);
        if (hungerGate != null) return hungerGate;
        if (dragon.isHuntFoodPursuitActive()) return "collecting-food";
        if (context.memories().has(DragonMemories.RESCUE_TARGET)) return "rescuing-owner";
        return strategy.rejection(context);
    }

    @Override
    protected boolean prepareIdle(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return idleRejection(context) == null;
    }

    @Override
    public boolean canYieldIdle(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return !hasCommittedAction(dragon) && !dragon.isTakeoff() && !dragon.isLanding()
                && !dragon.getAIMovement().hasActiveLandingTransition();
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        seekingFood = true;
        strategy.start(context);
        context.memories().setOwned(DragonMemories.FOOD_SEARCH_ACTIVE, true);
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        strategy.tick(context);
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        strategy.stop(context);
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        Map<String, String> details = new LinkedHashMap<>(strategy.debugDetails());
        details.put("strategy", strategy.getClass().getSimpleName());
        details.put("seeking_food", Boolean.toString(seekingFood));
        return Map.copyOf(details);
    }
}
