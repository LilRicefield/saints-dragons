package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonFoodSense;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonFoodSenseProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetTrack;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class DragonHuntAndEatBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    public static final int HUNT_START_HUNGER = 60;
    private static final int DROP_RESCAN_INTERVAL = 5;
    private static final int MOVE_REFRESH_INTERVAL = 10;
    private static final int EAT_INTERVAL = 20;
    private static final double WATER_MOVE_SPEED = 0.25D;

    @Nullable
    private LivingEntity trackedPrey;
    @Nullable
    private Vec3 killSite;
    @Nullable
    private ItemEntity foodTarget;
    private @Nullable Vec3 foodPosition;
    private long foodPursuitEndsAt;
    private long foodProgressAt;
    private long foodFailureSequence;
    private double foodBestDistance;
    private String foodSense = "none";
    private String foodDecision = "idle";
    private String senseSummary = "idle";
    private long dropSearchEndsAt;
    private long dropWaitEndsAt;
    private int dropRescanCooldown;
    private int moveRefreshCooldown;
    private int eatCooldown;
    private String phase = "idle";

    public DragonHuntAndEatBehaviour() {
        super(false);
    }

    public static boolean shouldAcquirePrey(DragonEntity dragon) {
        return shouldRetainHuntTarget(dragon)
                && (shouldStartSeekingFood(dragon)
                || dragon.getBrain().getMemory(DragonMemories.FOOD_SEARCH_ACTIVE).orElse(false));
    }

    public static boolean shouldStartSeekingFood(DragonEntity dragon) {
        return dragon.isHungerEnabled() && dragon.getHunger() <= HUNT_START_HUNGER;
    }

    public static boolean shouldRetainHuntTarget(DragonEntity dragon) {
        return !dragon.isHuntFoodPursuitActive()
                && !dragon.isReturningFromForaging()
                && !DragonWaterCombatProfile.needsAir(dragon)
                && !(dragon.huntsOnLandOnly() && DragonWaterCombatProfile.isFishing(dragon, dragon.getTarget()))
                && SaintsDragonsConfig.HUNGER_DECAY_ENABLED.get()
                && dragon.isHungry();
    }

    private static boolean wantsHuntFood(DragonEntity dragon) {
        return SaintsDragonsConfig.HUNGER_DECAY_ENABLED.get() && dragon.isHungry();
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return true;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return true;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (eatCooldown > 0) eatCooldown--;
        if (dropRescanCooldown > 0) dropRescanCooldown--;
        if (moveRefreshCooldown > 0) moveRefreshCooldown--;

        if (context.memories().has(DragonMemories.RESCUE_TARGET)) {
            abandonFoodSearch(context, "rescuing_owner");
            return;
        }

        LivingEntity attackTarget = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        updateTrackedPrey(context, attackTarget);

        if (!canSeekFood(dragon)) {
            abandonFoodSearch(context, "idle");
            return;
        }
        if (attackTarget == null && isChasingAttacker(context)) {
            abandonFoodSearch(context, "interrupted");
            return;
        }
        if (attackTarget != null
                && attackTarget.isAlive()
                && killSite != null
                && dragon.isPassiveHuntTarget(attackTarget)) {
            clearDeferredPassiveHuntTarget(context, attackTarget);
            attackTarget = null;
        }
        if (attackTarget != null && attackTarget.isAlive()) {
            if (foodTarget != null || killSite != null) {
                abandonFoodSearch(context, "interrupted");
            } else {
                phase = trackedPrey == attackTarget
                        ? dragon.getActiveAbility() != null ? "attacking" : "chasing" : "interrupted";
            }
            return;
        }
        if (dragon.isAerial() && hasCommittedAction(dragon)) {
            phase = "finishing_airborne_action";
            return;
        }
        boolean foodGoal = context.memories().get(DragonMemories.FOOD_SEARCH_ACTIVE).orElse(false);
        if (!foodGoal && killSite == null && !dragon.isHuntFoodPursuitActive()) {
            abandonFoodSearch(context, "idle");
            return;
        }
        DragonFoodSense senses = context.utilities().food();
        DragonFoodSenseProfile profile = dragon.getFoodSenseProfile();
        if (foodTarget != null) {
            DragonFoodSense.Observation observation = senses.observation(dragon, foodTarget);
            if (observation == null || context.gameTime() > foodPursuitEndsAt
                    || context.gameTime() - foodProgressAt >= profile.stallTicks()
                    || dragon.getAIMovement().hasFailed()
                    && dragon.getAIMovement().getGroundFailureSequence() != foodFailureSequence) {
                foodDecision = observation == null ? "food-lost"
                        : context.gameTime() > foodPursuitEndsAt ? "food-pursuit-expired"
                        : context.gameTime() - foodProgressAt >= profile.stallTicks() ? "food-route-stalled"
                        : "food-route-failed";
                if (DragonPathDebugTracker.observingDecisions(dragon)) {
                    dragon.combatManager.recordAiDecision("food", foodDecision + ":item=" + foodTarget.getId());
                }
                senses.reject(dragon, foodTarget);
                context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.stop("food-route-abandoned"));
                context.memories().erase(DragonMemories.LOOK_TARGET);
                foodTarget = null;
                foodPosition = null;
                foodSense = "none";
                senses.focus(null);
                dropRescanCooldown = 0;
            } else {
                foodPosition = observation.position();
                foodSense = observation.sense();
            }
        }
        if (foodTarget == null && dropRescanCooldown <= 0) {
            DragonFoodSense.Observation observation = senses.nearest(dragon);
            dropRescanCooldown = Math.max(DROP_RESCAN_INTERVAL, profile.scanIntervalTicks());
            if (observation != null) {
                foodTarget = observation.item();
                senses.focus(foodTarget);
                foodPosition = observation.position();
                foodSense = observation.sense();
                foodPursuitEndsAt = context.gameTime() + profile.pursuitTicks();
                foodDecision = "selected-" + foodSense;
                foodProgressAt = context.gameTime();
                foodFailureSequence = dragon.getAIMovement().getGroundFailureSequence();
                foodBestDistance = Double.POSITIVE_INFINITY;
                moveRefreshCooldown = 0;
                dragon.setHuntFoodPursuitActive(true);
                context.memories().erase(DragonMemories.FOOD_SEARCH_PREY);
            }
        }
        senseSummary = senses.debugSummary();
        if (foodTarget == null) {
            if (killSite != null && context.gameTime() <= dropSearchEndsAt) {
                phase = "searching_drops";
                if (foodArrival(dragon).reached(dragon.position(), killSite)) {
                    if (dropWaitEndsAt == 0) dropWaitEndsAt = context.gameTime() + profile.memoryTicks();
                    if (context.gameTime() >= dropWaitEndsAt) {
                        abandonFoodSearch(context, foodGoal ? "searching" : "idle");
                    }
                    return;
                }
                dropWaitEndsAt = 0;
                if (moveRefreshCooldown <= 0) {
                    requestFoodMovement(context, killSite,
                            context.level().getFluidState(BlockPos.containing(killSite)).is(FluidTags.WATER));
                    moveRefreshCooldown = MOVE_REFRESH_INTERVAL;
                }
                return;
            }
            abandonFoodSearch(context, foodGoal ? "searching" : "idle");
            return;
        }
        double distance = dragon.position().distanceTo(foodPosition);
        if (distance + 0.5D < foodBestDistance) {
            foodBestDistance = distance;
            foodProgressAt = context.gameTime();
        }
        context.memories().set(DragonMemories.LOOK_TARGET,
                new BlockPosTracker(foodPosition));
        if (isCloseEnoughToEat(dragon, foodTarget)) {
            foodProgressAt = context.gameTime();
            consumeOne(context, foodTarget);
            return;
        }
        phase = "approaching_food";
        if (moveRefreshCooldown <= 0 || !dragon.getAIMovement().isPathing()) {
            requestFoodMovement(context, foodPosition,
                    context.level().getFluidState(BlockPos.containing(foodPosition)).is(FluidTags.WATER));
            moveRefreshCooldown = MOVE_REFRESH_INTERVAL;
        }
    }

    private void updateTrackedPrey(DragonBrainContext<T> context, @Nullable LivingEntity attackTarget) {
        T dragon = context.dragon();
        if (trackedPrey != null) {
            if (!trackedPrey.isAlive() || trackedPrey.isRemoved()) {
                if (wasKilledByDragon(dragon, trackedPrey)) {
                    killSite = trackedPrey.position();
                    dropSearchEndsAt = context.gameTime() + dragon.getFoodSenseProfile().pursuitTicks();
                    dropWaitEndsAt = 0;
                    dropRescanCooldown = 0;
                    moveRefreshCooldown = 0;
                    dragon.setHuntFoodPursuitActive(true);
                    phase = "waiting_for_drops";
                }
                trackedPrey = null;
            } else if (attackTarget != trackedPrey) {
                trackedPrey = null;
                phase = "idle";
            }
        }
        if (killSite != null) {
            return;
        }
        if (attackTarget != null && attackTarget.isAlive() && dragon.isPassiveHuntTarget(attackTarget)) {
            if (trackedPrey != attackTarget) {
                trackedPrey = attackTarget;
                foodTarget = null;
                dragon.setHuntFoodPursuitActive(false);
                phase = "hunting";
            }
        }
    }

    private boolean wasKilledByDragon(T dragon, LivingEntity prey) {
        return prey.getKillCredit() == dragon || prey.getLastHurtByMob() == dragon;
    }

    private boolean isChasingAttacker(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        DragonTargetTrack track = DragonTargetMemory.get(dragon.getBrain());
        return track != null && DragonTargetMemory.hasSearchable(track, context.gameTime())
                && dragon.getEncounters().get(track.sourceUuid(), context.gameTime()) != null
                && context.memories().has(DragonMemories.INVESTIGATION_TARGET)
                && context.level().getEntity(track.sourceUuid()) instanceof LivingEntity attacker && attacker.isAlive();
    }

    private boolean canSeekFood(T dragon) {
        return dragon.canPursueHuntFood()
                && dragon.isAlive()
                && !dragon.isDying()
                && !dragon.isBaby()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleeping()
                && !dragon.isSleepTransitioning()
                && !dragon.isIncapacitated()
                && !dragon.isInLove()
                && wantsHuntFood(dragon);
    }

    private boolean isCloseEnoughToEat(T dragon, ItemEntity food) {
        return food.isAlive() && !food.getItem().isEmpty() && dragon.isFood(food.getItem())
                && foodArrival(dragon).reached(dragon.position(), food.position())
                && DragonFoodSense.canEat(dragon, food);
    }

    private DragonGroundRequest.Arrival foodArrival(T dragon) {
        return DragonGroundRequest.Arrival.within(Math.max(1.5D, dragon.getBbWidth() * 0.75D + 0.75D));
    }

    private void requestFoodMovement(DragonBrainContext<T> context, Vec3 position, boolean inWater) {
        T dragon = context.dragon();
        boolean wet = dragon.isInWaterOrBubble();
        boolean crossing = dragon.getAIMovement().hasTravelFlight();
        if (dragon.isAerial() && !wet && !crossing) {
            context.memories().set(
                    DragonMemories.MOVEMENT_INTENT,
                    DragonMovementIntent.transitionToGround(position,
                            dragon instanceof DragonAirCombatSettingsProvider settings
                                    ? settings.getAiAirCombatSettings().landingSpeed() : 1.0D)
            );
            return;
        }
        if (crossing || !dragon.isAerial() && (dragon.canSwim() ? inWater != wet : inWater || wet)) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.travel(
                    DragonGroundRequest.travel(position, false, DragonGroundRequest.Arrival.atPosition(1.0D))));
            return;
        }
        context.memories().set(
                DragonMemories.MOVEMENT_INTENT,
                !dragon.isAerial() && !wet
                        ? DragonMovementIntent.ground(DragonGroundRequest.travel(
                                position, false, DragonGroundRequest.Arrival.atPosition(1.0D)))
                        : DragonMovementIntent.auto(position, WATER_MOVE_SPEED)
        );
    }

    private void consumeOne(DragonBrainContext<T> context, ItemEntity food) {
        T dragon = context.dragon();
        phase = "eating";
        context.memories().set(
                DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.stop("hunt-and-eat")
        );
        if (eatCooldown > 0 || dragon.getActiveAbility() != null) {
            return;
        }

        dragon.getLookControl().setLookAt(food, 30.0F, 30.0F);
        dragon.playEatingFeedback();
        ItemStack eaten = food.getItem().copy();
        eaten.setCount(1);
        spawnEatingParticles(context, eaten);
        ItemStack remaining = food.getItem().copy();
        remaining.shrink(1);
        dragon.applyFeedingHunger(false);
        foodDecision = "consumed-food";
        eatCooldown = EAT_INTERVAL;

        if (remaining.isEmpty()) {
            food.discard();
            foodTarget = null;
            foodPosition = null;
            context.utilities().food().focus(null);
        } else {
            food.setItem(remaining);
        }
        if (!wantsHuntFood(dragon)) {
            abandonFoodSearch(context, "sated");
        }
    }

    private void spawnEatingParticles(DragonBrainContext<T> context, ItemStack food) {
        T dragon = context.dragon();
        AABB bounds = dragon.getBoundingBox();
        double horizontalSpread = Math.max(0.15D,
                Math.min(bounds.getXsize(), bounds.getZsize()) * 0.35D);
        double verticalSpread = Math.max(0.15D, bounds.getYsize() * 0.25D);
        context.level().sendParticles(
                new ItemParticleOption(ParticleTypes.ITEM, food),
                dragon.getX(),
                bounds.minY + bounds.getYsize() * 0.65D,
                dragon.getZ(),
                12,
                horizontalSpread,
                verticalSpread,
                horizontalSpread,
                0.08D
        );
    }

    private void clearDeferredPassiveHuntTarget(DragonBrainContext<T> context, LivingEntity target) {
        T dragon = context.dragon();
        context.memories().erase(DragonMemories.ATTACK_TARGET);
        context.memories().erase(DragonMemories.TARGET_AIRBORNE);
        context.memories().erase(DragonMemories.TARGET_VISIBLE);
        context.memories().erase(DragonMemories.LAST_SEEN_TARGET);
        DragonSensoryObservation investigation = context.memories()
                .get(DragonMemories.INVESTIGATION_TARGET)
                .orElse(null);
        if (investigation != null && target.getUUID().equals(investigation.sourceUuid())) {
            context.memories().erase(DragonMemories.INVESTIGATION_TARGET);
        }
        context.memories().erase(DragonMemories.HEARD_TARGET);
        if (dragon.getTarget() == target) {
            dragon.setTarget(null);
        }
        dragon.clearPassiveHuntTarget();
    }

    private void abandonFoodSearch(DragonBrainContext<T> context, String nextPhase) {
        if (foodTarget != null || killSite != null) {
            context.memories().erase(DragonMemories.LOOK_TARGET);
        }
        foodTarget = null;
        context.utilities().food().focus(null);
        foodPosition = null;
        foodSense = "none";
        foodPursuitEndsAt = 0;
        killSite = null;
        dropSearchEndsAt = 0L;
        dropWaitEndsAt = 0L;
        dropRescanCooldown = 0;
        moveRefreshCooldown = 0;
        context.dragon().setHuntFoodPursuitActive(false);
        phase = nextPhase;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "phase", phase,
                "prey", trackedPrey == null ? "none" : trackedPrey.getStringUUID(),
                "food", foodTarget == null ? "none" : foodTarget.getItem().getHoverName().getString(),
                "food_position", foodPosition == null ? "none" : foodPosition.toString(),
                "food_sense", foodSense,
                "food_decision", foodDecision,
                "food_entity", foodTarget == null ? "none" : Integer.toString(foodTarget.getId()),
                "food_detection", senseSummary
        );
    }
}
