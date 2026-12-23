package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVision;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPreySearchMemory;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

public class DragonBasicHuntingStrategy<T extends RideableDragonBase> implements DragonHuntingStrategy<T> {
    private static final int SCAN_INTERVAL_TICKS = 5;
    private static final int MOVE_INTERVAL_TICKS = 10;
    private static final int SEARCH_DURATION_TICKS = 200;
    private static final int SEARCH_PAUSE_TICKS = 20;
    private static final int MEMORY_TICKS = 80;
    private static final int PREY_WAIT_TICKS = 40;
    private static final double SEARCH_SWIM_SPEED = 0.20D;
    private static final double WATER_SURFACE_OFFSET = 0.05D;
    private static final int WATER_SEARCH_RADIUS = 24;
    private final TagKey<EntityType<?>> preyTag;
    private final BooleanSupplier targetingAllowed;
    private final BiPredicate<T, Vec3> allowedDestination;
    private final boolean waterDiet;
    private final @Nullable DragonBehaviour<T> explorationFlight;
    private final DragonPreySearchMemory preyMemory = new DragonPreySearchMemory();
    private @Nullable Vec3 destination;
    private @Nullable UUID memorySource;
    private @Nullable LivingEntity observedPrey;
    private long preyWaitUntil;
    private long nextScanAt;
    private long nextMoveAt;
    private long nextSearchAt;
    private long searchEndsAt;
    private String decision = "idle";
    private String locomotion = "idle";

    public DragonBasicHuntingStrategy(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed) {
        this(preyTag, targetingAllowed, (dragon, position) -> true, false);
    }

    public DragonBasicHuntingStrategy(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed,
                                   BiPredicate<T, Vec3> allowedDestination, boolean waterDiet) {
        this(preyTag, targetingAllowed, allowedDestination, waterDiet, null);
    }

    public DragonBasicHuntingStrategy(TagKey<EntityType<?>> preyTag, BooleanSupplier targetingAllowed,
                                      BiPredicate<T, Vec3> allowedDestination, boolean waterDiet,
                                      @Nullable DragonBehaviour<T> explorationFlight) {
        this.explorationFlight = explorationFlight;
        this.preyTag = preyTag;
        this.targetingAllowed = targetingAllowed;
        this.allowedDestination = allowedDestination;
        this.waterDiet = waterDiet;
    }

    @Override
    public String rejection(DragonBrainContext<T> context) {
        if (!context.dragon().canPursueHuntFood()) return "food-unavailable";
        if (context.dragon().isReturningFromForaging()) return "returning-to-seat";
        return targetingAllowed.getAsBoolean()
                ? DragonBehaviourEligibility.rejection(context.dragon(), DragonBehaviourEligibility.AMBIENT)
                : "targeting-reserved";
    }

    @Override
    public void start(DragonBrainContext<T> context) {
        destination = null;
        memorySource = null;
        observedPrey = null;
        nextScanAt = nextMoveAt = nextSearchAt = 0;
        decision = "searching";
    }

    @Override
    public void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        long now = context.gameTime();
        preyMemory.expire(now, MEMORY_TICKS);
        if (context.utilities().food().nearest(dragon,
                item -> canSearch(dragon, item.position())) != null) {
            stopExploration(context);
            context.memories().eraseOwned(DragonMemories.FOOD_SEARCH_PREY);
            observedPrey = null;
            decision = "dropped-food-detected";
            return;
        }
        if (now >= nextScanAt) {
            nextScanAt = now + SCAN_INTERVAL_TICKS;
            LivingEntity visible = dragon.getVision().nearest(LivingEntity.class,
                    prey -> DragonPreySearchMemory.isPrey(dragon, prey, preyTag)
                            && !preyMemory.isRejected(prey.getUUID()) && canSearch(dragon, prey.position())
                            && prefersPrey(dragon, prey.getUUID(), prey.position()));
            if (visible != null && visible == observedPrey && now >= preyWaitUntil) {
                preyMemory.reject(visible.getUUID(), now + SEARCH_DURATION_TICKS);
                visible = null;
            }
            if (visible != observedPrey) {
                observedPrey = visible;
                preyWaitUntil = now + PREY_WAIT_TICKS;
            }
            if (visible != null) {
                context.memories().setOwned(DragonMemories.FOOD_SEARCH_PREY, visible);
                context.memories().setOwned(DragonMemories.LOOK_TARGET, new EntityTracker(visible, true));
                dragon.getLookControl().setLookAt(visible, 30.0F, dragon.getMaxHeadXRot());
                decision = "prey-observed";
            } else {
                context.memories().eraseOwned(DragonMemories.FOOD_SEARCH_PREY);
            }
        }
        if (observedPrey != null) {
            stopExploration(context);
            return;
        }
        if (explorationFlight != null && explorationFlight.getStatus() == Behavior.Status.RUNNING
                && tickExploration(context)) return;
        if (dragon.isTakeoff() || dragon.isLanding() || dragon.getAIMovement().hasActiveLandingTransition()) return;
        if (destination != null && (now >= searchEndsAt || dragon.getAIMovement().hasFailed()
                || !needsWaterEntry(dragon)
                && DragonGroundRequest.Arrival.near(dragon).reached(dragon.position(), destination)
                || dragon.isAerial() && dragon.getAIMovement().hasArrived())) {
            if (memorySource != null) preyMemory.searched(memorySource, now);
            destination = null;
            memorySource = null;
            nextSearchAt = now + SEARCH_PAUSE_TICKS;
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.stop("food-search-pause"));
        }
        if (destination == null && now >= nextSearchAt) {
            chooseSearchDestination(context);
            nextSearchAt = now + SEARCH_PAUSE_TICKS;
            searchEndsAt = now + SEARCH_DURATION_TICKS;
            nextMoveAt = 0;
        }
        if (memorySource == null && tickExploration(context)) return;
        if (destination != null && now >= nextMoveAt) {
            nextMoveAt = now + MOVE_INTERVAL_TICKS;
            moveSearch(context);
        }
    }

    protected boolean prefersPrey(T dragon, UUID prey, Vec3 position) {
        return true;
    }

    private boolean canSearch(T dragon, Vec3 position) {
        return allowedDestination.test(dragon, position) && !dragon.isBeyondForagingRange(position);
    }

    private void chooseSearchDestination(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        DragonVision.Observation memory = preyMemory.nearest(dragon, dragon.getVision().recentObservations(),
                preyTag, context.gameTime(), MEMORY_TICKS,
                observation -> canSearch(dragon, observation.position())
                        && prefersPrey(dragon, observation.uuid(), observation.position()));
        if (memory != null) {
            destination = memory.position();
            memorySource = memory.uuid();
            decision = "checking-food-memory";
            return;
        }
        memorySource = null;
        destination = randomSearchDestination(context);
        decision = destination == null ? "no-search-route" : "exploring-for-food";
    }

    private @Nullable Vec3 randomSearchDestination(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (dragon.isInWaterOrBubble() && dragon.canSwim() && dragon instanceof SemiAquaticDragon) {
            for (int attempt = 0; attempt < 12; attempt++) {
                Vec3 point = dragon.position().add(dragon.getRandom().nextInt(33) - 16,
                        dragon.getRandom().nextInt(9) - 4, dragon.getRandom().nextInt(33) - 16);
                BlockPos block = BlockPos.containing(point);
                if (dragon.level().hasChunkAt(block) && dragon.level().getFluidState(block).is(FluidTags.WATER)
                        && dragon.level().noCollision(dragon, dragon.getBoundingBox().move(point.subtract(dragon.position())))
                        && canSearch(dragon, point)) return point;
            }
        }
        if (waterDiet) {
            Vec3 water = findFishingWater(context);
            if (water != null && canSearch(dragon, water)) return water;
        }
        if (dragon instanceof RideableFlyingDragon flying && dragon.isAerial()) {
            Vec3 point = flying.findStandardAiFlightTarget(180.0D, 12.0D, 20.0D,
                    flying.getPreferredFlightAltitude(), flying.isFlightControllerStuck());
            return point != null && canSearch(dragon, point) ? point : null;
        }
        for (int attempt = 0; attempt < 4; attempt++) {
            Vec3 point = DefaultRandomPos.getPos(dragon, 16, 8);
            if (point != null && canSearch(dragon, point)) return point;
        }
        return null;
    }

    private @Nullable Vec3 findFishingWater(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (DragonLandingSites.canLandOnWater(dragon)) {
            return DragonLandingSites.findWaterNear(dragon, dragon.position(), WATER_SEARCH_RADIUS, 0.0D);
        }
        if (dragon.isInWaterOrBubble() || !dragon.canSwim() || dragon.getRandom().nextBoolean()) return null;
        BlockPos water = DragonFindWaterBehaviour.findWater(context, WATER_SEARCH_RADIUS * 2,
                position -> dragon.level().getFluidState(position.below()).is(FluidTags.WATER)
                        && canSearch(dragon, Vec3.atBottomCenterOf(position.above())));
        return water == null ? null : Vec3.atBottomCenterOf(water.above());
    }

    private void moveSearch(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (needsWaterExit(dragon)) {
            locomotion = "leaving-water";
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.travel(
                    DragonGroundRequest.travel(destination, false, DragonGroundRequest.Arrival.atPosition(1.0D))));
        } else if (dragon.isInWaterOrBubble() && dragon.canSwim() && dragon instanceof SemiAquaticDragon swimmer) {
            locomotion = "swimming";
            context.memories().set(DragonMemories.MOVEMENT_INTENT,
                    DragonMovementIntent.auto(destination, swimmer.getSwimSpeed() * SEARCH_SWIM_SPEED));
        } else if (dragon.isAerial()) {
            boolean landing = memorySource != null || waterDiet && isWaterDestination(dragon);
            locomotion = landing ? "landing" : "flying";
            context.memories().set(DragonMemories.MOVEMENT_INTENT, landing
                    ? DragonMovementIntent.transitionToGround(destination,
                            dragon instanceof DragonAirCombatSettingsProvider settings
                                    ? settings.getAiAirCombatSettings().landingSpeed() : 1.0D)
                    : DragonMovementIntent.flight(DragonFlightRequest.cruise(destination, 1.0D)));
        } else if (needsWaterEntry(dragon)) {
            locomotion = "entering-water";
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.travel(
                    DragonGroundRequest.travel(waterPosition(destination), false,
                            DragonGroundRequest.Arrival.atPosition(1.0D))));
        } else {
            locomotion = "walking";
            context.memories().set(DragonMemories.MOVEMENT_INTENT,
                    DragonMovementIntent.ground(DragonGroundRequest.complete(destination, false,
                            DragonGroundRequest.Arrival.near(dragon))));
        }
    }

    private boolean needsWaterEntry(T dragon) {
        return dragon.canSwim() && !dragon.isAerial() && !dragon.isInWaterOrBubble() && isWaterDestination(dragon);
    }

    private boolean needsWaterExit(T dragon) {
        return dragon.canSwim() && !dragon.isAerial() && dragon.isInWaterOrBubble() && !isWaterDestination(dragon)
                && !dragon.level().getFluidState(BlockPos.containing(destination)).is(FluidTags.WATER);
    }

    private boolean isWaterDestination(T dragon) {
        return dragon.level().getFluidState(BlockPos.containing(waterPosition(destination))).is(FluidTags.WATER);
    }

    private static Vec3 waterPosition(Vec3 position) {
        return position.subtract(0.0D, WATER_SURFACE_OFFSET, 0.0D);
    }

    private boolean tickExploration(DragonBrainContext<T> context) {
        if (explorationFlight == null) return false;
        if (explorationFlight.getStatus() != Behavior.Status.RUNNING
                && !explorationFlight.tryStart(context.level(), context.dragon(), context.gameTime())) return false;
        destination = null;
        memorySource = null;
        explorationFlight.tickOrStop(context.level(), context.dragon(), context.gameTime());
        if (explorationFlight.getStatus() != Behavior.Status.RUNNING) return false;
        decision = "exploring-by-flight";
        locomotion = context.dragon().isTakeoff() ? "taking-off"
                : context.dragon().isLanding() ? "landing" : "flying";
        return true;
    }

    protected final void stopExploration(DragonBrainContext<T> context) {
        if (explorationFlight != null && explorationFlight.getStatus() == Behavior.Status.RUNNING) {
            explorationFlight.doStop(context.level(), context.dragon(), context.gameTime());
        }
    }

    @Override
    public void stop(DragonBrainContext<T> context) {
        stopExploration(context);
        decision = context.dragon().isPassiveHuntTarget(context.dragon().getTarget()) ? "chasing" : "released";
        context.dragon().getAIMovement().stop();
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        destination = null;
        observedPrey = null;
    }

    @Override
    public Map<String, String> debugDetails() {
        return Map.of("decision", decision,
                "diet", preyTag.location().toString(), "locomotion", locomotion,
                "destination", destination == null ? "none" : destination.toString(),
                "observed_prey", observedPrey == null ? "none" : observedPrey.getStringUUID());
    }
}
