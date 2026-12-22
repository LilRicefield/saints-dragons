package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPreySearchMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonNeeds;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonInvestigateTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonDemeanor;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonEvidence;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressionKeeper;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressions;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonInvestigation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetMemory;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonTargetTrack;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVision;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightSpace;
import com.leon.saintsdragons.server.entity.ability.abilities.sylvestria.SylvestriaClawAbility;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class SylvestriaWildHandler {
    private static final DragonGroundRequest.Arrival BERRY_EAT_ARRIVAL =
            DragonGroundRequest.Arrival.atPosition(Wild.BERRY_EAT_RANGE);
    private static final DragonGroundRequest.Arrival BERRY_APPROACH_ARRIVAL =
            DragonGroundRequest.Arrival.atPosition(Wild.BERRY_EAT_RANGE - 0.5D);

    private static final int[] RETREAT_ANGLES = {0, -30, 30, -60, 60, -90, 90};
    private static final int[] RETREAT_STEPS = {0, 1, -1};
    private final Sylvestria dragon;
    private final SylvestriaPerchHandler perching;
    private final SylvestriaBerryForaging berryForaging;
    private Phase phase = Phase.IDLE;
    private String decision = "idle";
    private long nextObservationAt;
    private long phaseStartedAt;
    private long nextMoveAt;
    private long nextTameAt;
    private long threatUntil;
    private long sessionDeadline;
    private long lastProjectileAt = Long.MIN_VALUE;
    private long nextScareAt;
    private long nextWarnAt;
    private int calmTicks;
    private int scares;
    private int failedRetreatPaths;
    private boolean seekingOpening;
    private boolean flashPending;
    private boolean flashUsed;
    private @Nullable UUID tamingPlayer;
    private @Nullable Vec3 threatPosition;
    private @Nullable Vec3 escapeTarget;
    private @Nullable LivingEntity prey;
    private long preyLastSeenAt;
    private final DragonPreySearchMemory preyMemory = new DragonPreySearchMemory();
    private final DragonInvestigateTargetBehaviour<Sylvestria> preyPursuit = new DragonInvestigateTargetBehaviour<>();
    private @Nullable Vec3 foodSearchTarget;
    private @Nullable UUID foodSearchSource;
    private @Nullable BlockPos berryTarget;
    private @Nullable Vec3 huntingGround;
    private long huntingGroundUntil;
    private long nextFoodScanAt;
    private long nextFoodSearchAt;
    private long foodSearchDeadline;
    private boolean foodSurfaceMovementIssued;
    private boolean foodFlightAttempted;
    private boolean foodCloseRouteRetried;
    private boolean airHuntMovementIssued;
    private boolean airHuntFailed;
    private long nextFoodFlightAt;
    private long foodFlightDeadline;
    private long foodProgressAt;
    private @Nullable Vec3 foodProgressPosition;
    private String foodLocomotion = "idle";
    private String foodDecision = "idle";
    private String foodCandidates = "unobserved";
    private List<DragonVision.Observation> observations = List.of();
    private List<ItemEntity> foodOfferings = List.of();

    public SylvestriaWildHandler(Sylvestria dragon) {
        this.dragon = dragon;
        this.perching = new SylvestriaPerchHandler(dragon);
        this.berryForaging = new SylvestriaBerryForaging(dragon);
    }

    public boolean hasTask() {
        return (!dragon.isTame() || phase == Phase.RETREAT || phase == Phase.SETTLE)
                && !dragon.hasAssignedCombatTarget()
                && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && phase != Phase.IDLE;
    }

    public boolean canRest() {
        return (phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting()) && now() >= threatUntil;
    }

    public boolean canPursueFood() {
        return phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting()
                || isSeekingFood();
    }

    public boolean hasPriorityTask() {
        return hasTask() && !isPerching() && !isSeekingFood();
    }

    public boolean isSeekingFood() {
        return phase == Phase.FORAGE || phase == Phase.STALK || phase == Phase.RUSH || phase == Phase.STRIKE;
    }

    public boolean isFoodSearchIdle() {
        return phase == Phase.FORAGE && !dragon.isHuntFoodPursuitActive();
    }

    public boolean canExploreForFood() {
        return isFoodSearchIdle() && prey == null && berryTarget == null
                && !berryForaging.hasPendingFollowUpScan() && foodSearchSource == null && foodFlightDeadline == 0;
    }

    public boolean isInHuntingGround(Vec3 position) {
        return huntingGround == null || now() >= huntingGroundUntil
                || position.subtract(huntingGround).horizontalDistanceSqr()
                <= Wild.HUNTING_GROUND_RADIUS * Wild.HUNTING_GROUND_RADIUS;
    }

    public boolean isScoutingHuntingGround() {
        return huntingGround != null && now() < huntingGroundUntil && canExploreForFood();
    }

    public boolean isAirHunting() {
        return prey != null && !airHuntFailed && dragon.isAerial() && !dragon.isLanding()
                && !dragon.getAIMovement().hasActiveLandingTransition()
                && (phase == Phase.STALK || phase == Phase.RUSH || phase == Phase.STRIKE);
    }

    public float foodDesire() {
        return DragonNeeds.foodDesire(dragon, Wild.FOOD_BASE_DESIRE, Wild.FOOD_HUNGER_DESIRE);
    }

    public float perchDesire() {
        return Math.max(0.0F, Wild.PERCH_BASE_DESIRE + Wild.PERCH_SLEEP_DESIRE * dragon.getSleepDesire()
                - Wild.PERCH_HUNGER_PENALTY * DragonNeeds.hunger(dragon));
    }

    public @Nullable String foodRejection() {
        String rejection = foodActivityRejection();
        return rejection != null ? rejection
                : DragonNeeds.foodRejection(dragon, isSeekingFood(), Wild.HUNT_START_HUNGER);
    }

    public @Nullable String foodActivityRejection() {
        return routineRejection();
    }

    public @Nullable String perchRejection() {
        if (dragon.hasAssignedCombatTarget()) return "assigned-combat";
        if (isPerching()) return null;
        String rejection = perchBlocker();
        return rejection != null ? rejection : perching.startRejection();
    }

    private @Nullable String routineRejection() {
        if (dragon.hasAssignedCombatTarget()) return "assigned-combat";
        if (dragon.isTame()) return "tamed";
        if (dragon.isBaby()) return "baby";
        if (hasPriorityTask()) return "priority-task";
        if (now() < threatUntil) return "threat-memory";
        return DragonBehaviourEligibility.rejection(dragon, isSeekingFood()
                ? DragonBehaviourEligibility.INVESTIGATION.also(DragonBehaviourEligibility.Blocker.BREEDING)
                : DragonBehaviourEligibility.AMBIENT);
    }

    public void beginFoodSeeking() {
        perching.pauseForHunt();
        foodSearchTarget = null;
        foodSearchSource = null;
        berryTarget = null;
        nextFoodScanAt = nextFoodSearchAt = 0;
        foodFlightDeadline = 0;
        foodLocomotion = "searching";
        resetFoodMovement();
        setPhase(Phase.FORAGE, "finding-food");
    }

    public void stopFoodSeeking() {
        if (!isSeekingFood()) return;
        abandonHunt();
        foodSearchTarget = null;
        foodSearchSource = null;
        foodFlightDeadline = 0;
        foodLocomotion = "idle";
        setPhase(Phase.IDLE, "food-goal-released");
    }

    public void beginPerching() {
        if (perching.consider(perchBlocker(), 0)) setPhase(Phase.PERCH, "seeking-elevated-rest");
    }

    public void stopPerching() {
        if (!isPerching()) return;
        if (perching.isResting() && dragon.isSleepLocked()) return;
        perching.interrupt();
        setPhase(Phase.IDLE, "perch-goal-released");
    }

    public @Nullable Vec3 getFoodSearchTarget() {
        return isSeekingFood() ? foodSearchTarget : null;
    }

    public boolean isPerching() {
        return phase == Phase.PERCH;
    }

    public boolean isAtEase() {
        return !dragon.isTame() && (phase == Phase.IDLE || phase == Phase.WATCH || phase == Phase.APPROACH);
    }

    public boolean wantsPerchFlight() {
        return isPerching() && perching.wantsFlight();
    }

    public boolean isPerchScouting() {
        return isPerching() && perching.isScouting();
    }

    public @Nullable Vec3 nextPerchFlightTarget() {
        return isPerching() ? perching.nextFlightTarget() : null;
    }

    public @Nullable Vec3 getPerchTarget() {
        return isPerching() ? perching.target() : null;
    }

    public boolean wantsFlightRetreat() {
        return phase == Phase.RETREAT && (dragon.isAerial() || seekingOpening || failedRetreatPaths >= 2);
    }

    public boolean wantsToLand() {
        return phase == Phase.SETTLE
                || isSeekingFood() && dragon.isAerial() && !canExploreForFood() && !isAirHunting();
    }

    public @Nullable Vec3 getThreatPosition() {
        return threatPosition;
    }

    public void observe() {
        long now = now();
        if (!dragon.isAlive() || dragon.isDying() || dragon.isVehicle() || dragon.isPassenger()) {
            if (phase != Phase.IDLE) clearTask();
            perching.consider("wild-adult-unavailable", 0);
            return;
        }
        if (dragon.hasAssignedCombatTarget()) return;
        if (dragon.isTame()) {
            observeTamedFear(now);
            return;
        }
        if (tamingPlayer != null && phase != Phase.WATCH && phase != Phase.APPROACH && progress() == 0) {
            tamingPlayer = null;
        }
        if (now < nextObservationAt) return;
        nextObservationAt = now + Wild.OBSERVATION_INTERVAL_TICKS;
        observations = dragon.getVision().recentObservations();
        preyMemory.expire(now, Wild.FOOD_MEMORY_TICKS);
        boolean noticeFood = !dragon.isAerial() && !dragon.isBaby() && !dragon.isSleepLocked()
                && dragon.level().players().stream().anyMatch(player -> DragonDemeanor.isCalm(player)
                        && dragon.distanceToSqr(player) <= Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE);
        foodOfferings = noticeFood ? dragon.level().getEntitiesOfClass(ItemEntity.class,
                dragon.getBoundingBox().inflate(Wild.TAME_NOTICE_RANGE, Wild.TAME_NOTICE_VERTICAL_RANGE, Wild.TAME_NOTICE_RANGE),
                item -> item.isAlive() && !item.getItem().isEmpty() && dragon.isFood(item.getItem())
                        && item.getAge() <= Wild.THROWN_FOOD_MAX_AGE_TICKS && item.getOwner() instanceof Player)
                : List.of();

        DragonImpressions.Fear fear = dragon.getImpressions().mostFeared();
        if (fear != null) {
            String reason = "afraid:" + fear.cause().label();
            boolean flash = fear.cause() == DragonEvidence.HURT;
            if (fear.entity() instanceof Player player) {
                if (flash || dragon.distanceToSqr(player) <= Wild.WARN_FLARE_DISTANCE * Wild.WARN_FLARE_DISTANCE) {
                    spook(player, reason, flash);
                }
            } else {
                if (fear.cause() == DragonEvidence.DREAD) sessionDeadline = 0;
                rememberThreat(fear.entity().position());
                beginRetreat(reason, flash);
            }
        }
        DragonSensoryObservation evidence = dragon.getBrain().getMemory(DragonMemories.INVESTIGATION_TARGET).orElse(null);
        if (evidence != null && evidence.kind() == DragonSensoryObservation.Kind.PROJECTILE
                && evidence.observedAt() > lastProjectileAt && now - evidence.observedAt() <= Wild.THREAT_MEMORY_TICKS) {
            lastProjectileAt = evidence.observedAt();
            rememberThreat(evidence.position());
            beginRetreat("projectile", true);
        }
        if (phase == Phase.RETREAT || dragon.isSleepLocked() || dragon.isOrderedToSit()) {
            if (!perching.isActive()) perching.consider(phase == Phase.RETREAT ? "retreat"
                    : dragon.isSleepLocked() ? "sleep" : "ordered-sit", 0);
            return;
        }

        if (phase == Phase.IDLE && dragon.isAerial() && !dragon.isHuntFoodPursuitActive()
                && !dragon.getAIMovement().hasTravelFlight()) {
            setPhase(Phase.SETTLE, "landing-after-retreat");
        }
        if ((phase == Phase.IDLE || phase == Phase.FORAGE || phase == Phase.PERCH) && tryWarn(now)) return;
        if (now >= nextTameAt && now >= threatUntil && !dragon.isAerial() && !dragon.isBaby()) {
            Player offering = getTamingPlayer();
            if (offering == null || !canObserveOffering(offering)) {
                offering = dragon.getVision().nearestVisible(Player.class,
                        player -> isCalmOffering(player)
                                && dragon.distanceToSqr(player) <= Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE
                                && (progress() == 0 || player.getUUID().equals(tamingPlayer)));
                if (offering == null) offering = findDroppedFoodPlayer();
            }
            if (offering != null && canObserveOffering(offering)) {
                updateTaming(offering);
                return;
            }
        }
        if (phase == Phase.WATCH || phase == Phase.APPROACH) {
            calmTicks = 0;
            if (phase == Phase.APPROACH) setPhase(Phase.WATCH, "offering-interrupted");
            if (now >= sessionDeadline) {
                giveUpTaming("taming-timeout");
            }
            return;
        }
        perching.observe(perchBlocker(), Wild.OBSERVATION_INTERVAL_TICKS);
    }

    private void observeTamedFear(long now) {
        if (dragon.isOrderedToSit()) {
            if (phase != Phase.IDLE) clearTask();
            return;
        }
        if (phase != Phase.IDLE && phase != Phase.RETREAT && phase != Phase.SETTLE) clearTask();
        if (now < nextObservationAt) return;
        nextObservationAt = now + Wild.OBSERVATION_INTERVAL_TICKS;
        DragonImpressions.Fear fear = dragon.isBaby() ? dragon.getImpressions().mostFeared()
                : dragon.getImpressions().mostFeared(entity -> entity.getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS));
        if (fear != null && (fear.entity().getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS)
                || fear.cause() == DragonEvidence.HURT)) {
            rememberThreat(fear.entity().position());
            beginRetreat("afraid:" + fear.cause().label(), fear.cause() == DragonEvidence.HURT);
        }
    }

    private @Nullable String perchBlocker() {
        if (dragon.isTame()) return "tamed";
        if (dragon.isBaby()) return "baby";
        if (phase != Phase.IDLE) return "phase-" + phase.name().toLowerCase(Locale.ROOT);
        if (now() < threatUntil) return "threat-memory";
        if (DragonImpressionKeeper.watched(dragon) != null) return "watching";
        if (!dragon.isGroundedForAi()) return "not-on-ground";
        if (dragon.isAerial()) return "aerial";
        if (dragon.isInWaterOrBubble() || dragon.isInLava()) return "in-fluid";
        if (dragon.isHuntFoodPursuitActive()) return "hunt-food";
        if (dragon.isSleepSuppressed()) return "sleep-suppressed";
        if (dragon.isDancing()) return "dancing";
        String ambient = DragonBehaviourEligibility.rejection(dragon, DragonBehaviourEligibility.AMBIENT);
        if (ambient != null) return ambient;
        if (dragon.getBrain().hasMemoryValue(DragonMemories.INVESTIGATION_TARGET)) return "investigating";
        if (dragon.getBrain().hasMemoryValue(DragonMemories.RESCUE_TARGET)) return "rescuing";
        if (dragon.getBrain().hasMemoryValue(DragonMemories.BREED_TARGET)) return "breeding";
        return null;
    }

    public void act(DragonBrainContext<Sylvestria> context) {
        if (!hasTask()) return;
        if (isSeekingFood() && dragon.isHuntFoodPursuitActive()) {
            foodDecision = "collecting-food";
            if (berryTarget != null) resetFoodMovement();
            return;
        }
        switch (phase) {
            case WATCH, APPROACH -> actTaming(context);
            case RETREAT -> actRetreat(context);
            case SETTLE -> actSettling(context);
            case PERCH -> {
                perching.act(context);
                if (!perching.isActive()) {
                    setPhase(dragon.isAerial() ? Phase.SETTLE : Phase.IDLE, "perch-attempt-finished");
                    if (!dragon.isAerial()) stop(context, "perch-attempt-finished");
                }
            }
            case FORAGE -> actForaging(context);
            case STALK, RUSH, STRIKE -> actHunting(context);
            default -> { }
        }
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (dragon.isTame() || !dragon.isFood(stack)) return InteractionResult.PASS;
        if (dragon.isBaby()) return interactBaby(player, stack);
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isAlive() || dragon.isDying() || dragon.isAerial()
                || dragon.isVehicle() || dragon.isPassenger() || dragon.isSleepLocked()
                || dragon.getActiveAbility() != null || player.isSpectator() || now() < nextTameAt
                || now() < threatUntil || phase == Phase.RETREAT) return InteractionResult.CONSUME;
        if (!isCalmOffering(player)) {
            dragon.getImpressions().recordStartle(player);
            spook(player, "startled-player", false);
            return InteractionResult.CONSUME;
        }
        if (tamingPlayer != null && !player.getUUID().equals(tamingPlayer) && progress() > 0) {
            return InteractionResult.CONSUME;
        }
        if (!canObserveOffering(player)) return InteractionResult.CONSUME;
        if (phase != Phase.APPROACH || !player.getUUID().equals(tamingPlayer)) {
            if (phase != Phase.WATCH || !player.getUUID().equals(tamingPlayer)) startTaming(player);
            return InteractionResult.CONSUME;
        }
        if (now() >= sessionDeadline) {
            giveUpTaming("taming-timeout");
            return InteractionResult.CONSUME;
        }
        double reach = approachDistance() + 1.0D;
        if (dragon.distanceToSqr(player) > reach * reach
                || now() < lastFedAt(player) + Wild.TAME_FEED_INTERVAL_TICKS) return InteractionResult.CONSUME;
        boolean heartyMeal = stack.is(ModItems.HEARTY_DRAGON_MEAL.get());
        if (!player.getAbilities().instabuild) stack.shrink(1);
        acceptFeed(player, heartyMeal);
        return InteractionResult.CONSUME;
    }

    private void acceptFeed(Player player, boolean heartyMeal) {
        dragon.getImpressions().recordFeeding(player);
        dragon.applyFeedingHunger(heartyMeal);
        dragon.playEatingFeedback();
        sessionDeadline = now() + Wild.TAME_WINDOW_TICKS;
        boolean tamed = DragonTamingChance.rollPercent(dragon.getRandom(), tamingChance(heartyMeal));
        dragon.level().broadcastEntityEvent(dragon, (byte) (tamed ? 7 : 6));
        if (tamed) {
            completeTaming(player);
        }
    }

    private InteractionResult interactBaby(Player player, ItemStack stack) {
        var baby = dragon.getBabyComponent();
        if (baby == null || !dragon.isAlive() || dragon.isDying() || dragon.isSleepLocked()
                || dragon.getActiveAbility() != null || player.isSpectator()) {
            return InteractionResult.sidedSuccess(dragon.level().isClientSide);
        }
        boolean heartyMeal = stack.is(ModItems.HEARTY_DRAGON_MEAL.get());
        return baby.tryHandleBabyFoodTaming(player, stack, "entity.saintsdragons.sylvestria", true,
                dragon.canFeed(), 0, heartyMeal, dragon::playEatingFeedback, ticks -> { },
                tamingChance(heartyMeal), () -> completeTaming(player));
    }

    private double tamingChance(boolean heartyMeal) {
        return dragon.getConfiguredExtra(heartyMeal ? "taming_chance_hearty" : "taming_chance_base",
                heartyMeal ? Wild.TAME_CHANCE_HEARTY : Wild.TAME_CHANCE_BASE);
    }

    private void completeTaming(Player player) {
        DragonAdvancements.ENCOUNTER_DRAGON.award(player);
        dragon.tame(player);
        DragonAdvancements.TAME_SYLVESTRIA.award(player);
        dragon.setCommand(0);
        dragon.setOrderedToSit(false);
        dragon.getAIMovement().stopAndClearAllMovement();
        clearTask();
        clearTamingProgress();
        decision = "tamed";
    }

    public void onHarvestAttempt(Player player) {
        if (dragon.isTame() || dragon.level().isClientSide || !dragon.isAlive() || dragon.isDying()) return;
        spook(player, "harvest-attempt", true);
    }

    public void onHurt(DamageSource source) {
        if (dragon.isTame() || dragon.hasAssignedCombatTarget() || dragon.level().isClientSide || !dragon.isAlive()) return;
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (attacker.getUUID().equals(tamingPlayer)) clearTamingProgress();
            rememberThreat(attacker.position());
        } else {
            rememberThreat(dragon.position().subtract(dragon.getLookAngle()));
        }
        beginRetreat("hurt", true);
        nextTameAt = now() + Wild.TAME_RETRY_TICKS;
    }

    private void updateTaming(Player player) {
        if (phase != Phase.WATCH && phase != Phase.APPROACH || !player.getUUID().equals(tamingPlayer)) {
            startTaming(player);
        }
        if (now() >= sessionDeadline) {
            giveUpTaming("taming-timeout");
            return;
        }
        calmTicks = Math.min(Wild.TAME_CALM_TICKS, calmTicks + Wild.OBSERVATION_INTERVAL_TICKS);
        if (calmTicks >= Wild.TAME_CALM_TICKS && phase == Phase.WATCH) {
            setPhase(Phase.APPROACH, "accepting-food");
            ((ServerLevel) dragon.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    dragon.getX(), dragon.getEyeY(), dragon.getZ(), 5, 0.4D, 0.3D, 0.4D, 0.0D);
        }
    }

    private void startTaming(Player player) {
        perching.interrupt();
        abandonHunt();
        if (!player.getUUID().equals(tamingPlayer)) {
            clearTamingProgress();
            tamingPlayer = player.getUUID();
            sessionDeadline = 0;
            scares = 0;
        }
        if (sessionDeadline <= 0) sessionDeadline = now() + Wild.TAME_WINDOW_TICKS;
        calmTicks = 0;
        setPhase(Phase.WATCH, "watching-offering");
    }

    private void spook(Player player, String reason, boolean flash) {
        if (phase == Phase.RETREAT || now() < nextScareAt) return;
        boolean taming = player.getUUID().equals(tamingPlayer);
        if (taming) scares++;
        nextScareAt = now() + Wild.RETREAT_MIN_TICKS;
        rememberThreat(player.position());
        if (taming && scares >= Wild.TAME_MAX_SCARES) {
            giveUpTaming("too-many-scares");
        } else {
            beginRetreat(reason, flash);
        }
    }

    private void giveUpTaming(String reason) {
        Player player = getTamingPlayer();
        if (player != null && canObserveOffering(player)) rememberThreat(player.position());
        if (threatPosition == null) rememberThreat(dragon.position().add(dragon.getLookAngle()));
        clearTamingProgress();
        sessionDeadline = 0;
        scares = 0;
        nextTameAt = now() + Wild.TAME_RETRY_TICKS;
        beginRetreat(reason, true);
    }

    private boolean isCalmOffering(Player player) {
        return DragonDemeanor.isCalm(player) && (dragon.isFood(player.getMainHandItem())
                || dragon.isFood(player.getOffhandItem()) || findDroppedOffering(player) != null
                || progress() > 0 && player.getUUID().equals(tamingPlayer) && now() < sessionDeadline);
    }

    private int progress() {
        return dragon.getImpressions().recentFeedings(tamingPlayer, Wild.TAME_PROGRESS_MEMORY_TICKS);
    }

    private long lastFedAt(Player player) {
        return dragon.getImpressions().lastFedAt(player.getUUID());
    }

    private @Nullable ItemEntity findDroppedOffering(Player player) {
        ItemEntity nearest = null;
        double distance = Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE;
        for (ItemEntity item : foodOfferings) {
            if (!item.isAlive() || item.getItem().isEmpty() || !dragon.isFood(item.getItem())
                    || item.getAge() > Wild.THROWN_FOOD_MAX_AGE_TICKS || item.getOwner() != player
                    || !dragon.hasLineOfSight(item)) continue;
            double next = dragon.distanceToSqr(item);
            if (next < distance) {
                nearest = item;
                distance = next;
            }
        }
        return nearest;
    }

    private @Nullable Player findDroppedFoodPlayer() {
        Player nearest = null;
        double distance = Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE;
        for (ItemEntity item : foodOfferings) {
            if (!(item.getOwner() instanceof Player player) || !canObserveOffering(player)
                    || progress() > 0 && !player.getUUID().equals(tamingPlayer)) continue;
            double next = dragon.distanceToSqr(player);
            if (next < distance) {
                nearest = player;
                distance = next;
            }
        }
        return nearest;
    }

    private boolean canObserveOffering(Player player) {
        if (!isCalmOffering(player) || player.level() != dragon.level()
                || dragon.distanceToSqr(player) > Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE) return false;
        return canObservePlayer(player);
    }

    private boolean canObservePlayer(Player player) {
        return dragon.getVision().canSee(player) || player.isCreative() && dragon.hasLineOfSight(player)
                && dragon.getVision().profile().contains(dragon.getEyePosition(), dragon.getVision().forward(),
                player.getEyePosition(), false);
    }

    private @Nullable Player getTamingPlayer() {
        return tamingPlayer == null ? null : dragon.level().getPlayerByUUID(tamingPlayer);
    }

    private void actTaming(DragonBrainContext<Sylvestria> context) {
        Player player = getTamingPlayer();
        if (player == null || !canObserveOffering(player)) {
            stop(context, "waiting-for-offering");
            return;
        }
        ItemEntity offering = phase == Phase.APPROACH ? findDroppedOffering(player) : null;
        if (offering != null) {
            context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(offering, true));
            if (dragon.distanceToSqr(offering) <= Wild.THROWN_FOOD_EAT_RANGE * Wild.THROWN_FOOD_EAT_RANGE) {
                stop(context, "accepting-thrown-food");
                if (now() < lastFedAt(player) + Wild.TAME_FEED_INTERVAL_TICKS || now() >= sessionDeadline
                        || dragon.isSleepLocked() || dragon.getActiveAbility() != null
                        || !DragonDemeanor.isCalm(player)) return;
                ItemStack remainder = offering.getItem().copy();
                boolean heartyMeal = remainder.is(ModItems.HEARTY_DRAGON_MEAL.get());
                remainder.shrink(1);
                if (remainder.isEmpty()) offering.discard();
                else offering.setItem(remainder);
                acceptFeed(player, heartyMeal);
            } else {
                moveGround(context, offering.position(), false,
                        DragonGroundRequest.Arrival.within(Wild.THROWN_FOOD_EAT_RANGE));
            }
            return;
        }
        context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(player, true));
        if (phase == Phase.WATCH || dragon.distanceToSqr(player) <= approachDistance() * approachDistance()) {
            stop(context, "calm-offering");
        } else {
            moveGround(context, player.position(), false,
                    DragonGroundRequest.Arrival.within(approachDistance()));
        }
    }

    private double approachDistance() {
        return dragon.getBbWidth() * 0.5D + 2.0D;
    }

    private void rememberThreat(Vec3 position) {
        threatPosition = position;
        threatUntil = now() + Wild.THREAT_MEMORY_TICKS;
    }

    private void beginRetreat(String reason, boolean flash) {
        if (phase != Phase.RETREAT) {
            if (dragon.isAbilityActive(ModAbilities.SYLVESTRIA_WARNING)) {
                dragon.forceEndAbility(ModAbilities.SYLVESTRIA_WARNING);
            }
            perching.interrupt();
            abandonHunt();
            if (dragon.isSleepLocked()) dragon.wakeUpImmediately();
            dragon.suppressSleep(Wild.THREAT_MEMORY_TICKS);
            dragon.getBrain().eraseMemory(DragonMemories.INVESTIGATION_TARGET);
            escapeTarget = null;
            failedRetreatPaths = 0;
            seekingOpening = false;
            flashUsed = dragon.isAbilityActive(ModAbilities.SYLVESTRIA_FEATHER_FLARE);
            calmTicks = 0;
            setPhase(Phase.RETREAT, reason);
        }
        flashPending |= flash;
    }

    private void actRetreat(DragonBrainContext<Sylvestria> context) {
        long elapsed = now() - phaseStartedAt;
        if (threatPosition == null || elapsed >= Wild.RETREAT_MAX_TICKS
                || elapsed >= Wild.RETREAT_MIN_TICKS && now() >= threatUntil) {
            flashPending = false;
            setPhase(dragon.isAerial() ? Phase.SETTLE : Phase.IDLE, "retreat-finished");
            if (!dragon.isAerial()) stop(context, "safe-reassessment");
            return;
        }
        double distance = dragon.position().distanceTo(threatPosition);
        if (!dragon.isBaby() && !flashUsed && (flashPending || distance <= Wild.FLARE_DISTANCE)
                && dragon.combatManager.getStartBlockReason(ModAbilities.SYLVESTRIA_FEATHER_FLARE) == null) {
            if (dragon.isAerial() ? !isFacing(threatPosition) : !face(threatPosition)) {
                if (!dragon.isAerial()) stop(context, "facing-threat");
                return;
            }
            if (dragon.combatManager.tryUseAbility(ModAbilities.SYLVESTRIA_FEATHER_FLARE)) {
                flashUsed = true;
                flashPending = false;
                nextMoveAt = 0;
            }
        }
        if (dragon.isAerial() || dragon.isGroundFeatherFlareLocked()) return;
        var movement = dragon.getAIMovement();
        if (escapeTarget != null && movement.isPathing()) return;
        if (now() < nextMoveAt && !movement.hasArrived()) return;

        // A failed wander before the flare isn't a failed escape.
        Vec3 rejected = escapeTarget != null && movement.hasFailed() ? escapeTarget : null;
        if (rejected != null) failedRetreatPaths++;
        boolean covered = !dragon.isBaby() && !dragon.hasStandardTakeoffClearance(3);
        boolean preferShortRun = covered || rejected != null;
        escapeTarget = preferShortRun ? findOpening(dragon, threatPosition, rejected) : findEscapeTarget();
        if (escapeTarget == null) {
            escapeTarget = preferShortRun ? findEscapeTarget() : findOpening(dragon, threatPosition, null);
        }
        // Keep the flight request through arrival so the task can launch on the first clear tick.
        if (covered && escapeTarget != null) seekingOpening = true;
        nextMoveAt = 0;
        if (escapeTarget == null) {
            if (rejected == null) failedRetreatPaths++;
            nextMoveAt = now() + Wild.RETREAT_REPATH_TICKS;
            stop(context, "no-safe-retreat");
            return;
        }
        moveGround(context, DragonGroundRequest.complete(escapeTarget, true,
                DragonGroundRequest.Arrival.atPosition(seekingOpening ? 0.8D : 1.5D)));
    }

    private boolean tryWarn(long now) {
        if (dragon.isBaby() || dragon.isAerial() || dragon.isSleepLocked() || dragon.isOrderedToSit()
                || !(DragonImpressionKeeper.watched(dragon) instanceof Player player)
                || !canObservePlayer(player)
                || DragonDemeanor.isCalm(player)
                || dragon.distanceToSqr(player) > Wild.WARN_DISTANCE * Wild.WARN_DISTANCE
                || dragon.getImpressions().trustOf(player) >= Wild.WARN_TRUST_LIMIT) {
            return false;
        }
        boolean close = dragon.distanceToSqr(player) <= Wild.WARN_FLARE_DISTANCE * Wild.WARN_FLARE_DISTANCE;
        if (dragon.getActiveAbility() != null || dragon.areRiderControlsLocked()) return false;
        if (!close && (now < nextWarnAt
                || dragon.combatManager.getStartBlockReason(ModAbilities.SYLVESTRIA_WARNING) != null)) return false;
        if (close && dragon.combatManager.getStartBlockReason(ModAbilities.SYLVESTRIA_FEATHER_FLARE) != null) return false;
        perching.interrupt();
        if (close) {
            rememberThreat(player.position());
            beginRetreat("warning-flare", true);
        } else {
            if (!face(player.position()) || !dragon.combatManager.tryUseAbility(ModAbilities.SYLVESTRIA_WARNING)) return false;
            decision = "warning-display";
        }
        nextWarnAt = now + Wild.WARN_COOLDOWN_TICKS;
        return true;
    }

    private void actSettling(DragonBrainContext<Sylvestria> context) {
        if (!dragon.isAerial()) {
            setPhase(Phase.IDLE, "grounded-after-retreat");
            stop(context, "grounded-after-retreat");
        }
    }

    // The forest floor can be walkable even when a vertical launch and distant runs are blocked.
    // Probe short runs away or sideways. The normal ground navigator still validates the full route.
    static @Nullable Vec3 findOpening(Sylvestria dragon, Vec3 threat, @Nullable Vec3 rejected) {
        Vec3 start = dragon.position();
        Vec3 away = start.subtract(threat).multiply(1, 0, 1).normalize();
        if (away.lengthSqr() < 1.0E-6D) away = Vec3.directionFromRotation(0, dragon.getYRot() + 180);
        DragonFlightSpace space = dragon.getAIMovement().flightSpace();
        Vec3 fallback = null;
        // Match the centres used by AsyncGroundPathSearch for even and odd footprints.
        double offset = (Mth.floor(dragon.getBbWidth() + 1.0F) & 1) * 0.5D;
        for (int radius = 4; radius >= 2; radius -= 2) {
            for (int angle : RETREAT_ANGLES) {
                Vec3 step = away.yRot(angle * Mth.DEG_TO_RAD).scale(radius);
                double x = Math.round(start.x + step.x - offset) + offset;
                double z = Math.round(start.z + step.z - offset) + offset;
                Vec3 feet = new Vec3(x, start.y, z);
                if (feet.distanceToSqr(start) < 4.0D || feet.distanceToSqr(threat) <= start.distanceToSqr(threat)
                        || rejected != null && feet.subtract(rejected).horizontalDistanceSqr() < 2.25D) continue;
                for (int dy : RETREAT_STEPS) {
                    Vec3 target = feet.add(0, dy, 0);
                    if (!space.fits(target)) continue;
                    AABB body = dragon.getBoundingBox().move(target.subtract(start)).deflate(1.0E-4D);
                    AABB floor = new AABB(body.minX, target.y - 0.0625D, body.minZ, body.maxX, target.y, body.maxZ);
                    if (!dragon.level().getBlockCollisions(dragon, floor).iterator().hasNext()) continue;
                    if (dy == 0 && space.corridorClear(start, target)
                            && space.corridorClear(target, target.add(0, 3, 0))) return target;
                    if (fallback == null) fallback = target;
                    break;
                }
            }
        }
        return fallback;
    }

    private @Nullable Vec3 findEscapeTarget() {
        if (threatPosition == null) return null;
        for (int i = 0; i < 4; i++) {
            Vec3 candidate = DefaultRandomPos.getPosAway(dragon, (int) Wild.RETREAT_DISTANCE, 7, threatPosition);
            if (candidate != null && candidate.distanceToSqr(threatPosition) > dragon.position().distanceToSqr(threatPosition)
                    && dragon.getAIMovement().flightSpace().fits(candidate)) return candidate;
        }
        return null;
    }

    private void actForaging(DragonBrainContext<Sylvestria> context) {
        if (context.utilities().food().nearest(dragon) != null) {
            foodDecision = "dropped-food-detected";
            if (berryTarget != null) resetFoodMovement();
            return;
        }
        long now = now();
        if (dragon.isTakeoff()) return;
        if (huntingGround != null && now >= huntingGroundUntil) huntingGround = null;
        if (dragon.isAerial() && prey != null && !airHuntFailed && !dragon.isLanding()
                && !dragon.getAIMovement().hasActiveLandingTransition()
                && isPrey(prey) && dragon.getVision().canSee(prey)) {
            foodFlightDeadline = 0;
            resetFoodMovement();
            foodSearchTarget = prey.position();
            preyLastSeenAt = now;
            DragonTargetMemory.observeVisible(dragon.getBrain(), prey, now);
            setPhase(Phase.RUSH, "air-hunt-acquired");
            return;
        }
        if (berryTarget == null && prey == null && !dragon.isLanding()
                && !dragon.getAIMovement().hasActiveLandingTransition()) {
            BlockPos ripeBush = berryForaging.findRipeBush(context.level(), this::isInHuntingGround);
            if (ripeBush != null) {
                berryTarget = ripeBush;
                foodSearchTarget = Vec3.atBottomCenterOf(ripeBush);
                foodSearchSource = null;
                foodSearchDeadline = now + Wild.FOOD_SEARCH_MAX_TICKS;
                nextMoveAt = 0;
                resetFoodMovement();
                if (!dragon.isAerial()) {
                    dragon.getAIMovement().stopAndClearAllMovement();
                    dragon.getAIMovement().clearGroundPathFailureRetry();
                }
                rememberHuntingGround(foodSearchTarget);
            }
        }
        if (dragon.isAerial() && canExploreForFood()) foodSearchTarget = null;
        if (dragon.isAerial() && !canExploreForFood() || dragon.getAIMovement().hasActiveLandingTransition()) {
            if (foodFlightDeadline == 0) foodFlightDeadline = now + Wild.FOOD_FLIGHT_MAX_TICKS;
            if (now >= foodFlightDeadline && foodSearchTarget != null) {
                if (berryTarget != null) berryForaging.reject(context.level(), berryTarget);
                if (prey != null) preyMemory.reject(prey.getUUID(), now + Wild.HUNT_RETRY_TICKS);
                if (foodSearchSource != null) preyMemory.searched(foodSearchSource, now);
                abandonHunt();
                berryTarget = null;
                foodSearchTarget = null;
                foodSearchSource = null;
                dragon.getAIMovement().stopAndClearAllMovement();
                foodDecision = "flight-route-expired";
            }
            foodLocomotion = dragon.isTakeoff() ? "taking-off" : "landing-for-food";
            return;
        }
        if (berryTarget != null) {
            if (foodFlightDeadline != 0) foodSearchDeadline = now + Wild.FOOD_SEARCH_MAX_TICKS;
            foodFlightDeadline = 0;
            actBerryForaging(context, berryTarget);
            return;
        }
        if (berryForaging.hasPendingFollowUpScan()) {
            foodDecision = "checking-for-more-ripe-berries";
            return;
        }
        foodFlightDeadline = 0;
        if (now >= nextFoodScanAt) {
            nextFoodScanAt = now + Wild.FOOD_SCAN_INTERVAL_TICKS;
            LivingEntity candidate = dragon.getVision().nearest(LivingEntity.class,
                    entity -> isInHuntingGround(entity.position()) && isPrey(entity)
                            && !preyMemory.isRejected(entity.getUUID()) && isIsolated(entity));
            if (candidate != null) {
                foodSearchTarget = candidate.position();
                rememberHuntingGround(foodSearchTarget);
                foodSearchDeadline = now + Wild.FOOD_SEARCH_MAX_TICKS;
                resetFoodMovement();
                dragon.getAIMovement().stopAndClearAllMovement();
                prey = candidate;
                preyLastSeenAt = now;
                DragonTargetMemory.observeVisible(dragon.getBrain(), candidate, now);
                foodDecision = "prey-selected";
                foodCandidates = "selected=" + candidate.getStringUUID();
                setPhase(dragon.isAerial() ? Phase.RUSH : Phase.STALK,
                        dragon.isAerial() ? "air-hunt-acquired" : "assessing-prey");
                return;
            } else {
                describeFoodCandidates();
            }
        }
        if (dragon.isAerial()) {
            foodLocomotion = "flying";
            return;
        }
        if (foodSearchTarget != null) recordFoodProgress(foodSearchTarget);
        boolean failedRoute = foodSurfaceMovementIssued && foodSearchTarget != null
                && !DragonGroundRequest.Arrival.within(2.5D).reached(dragon.position(), foodSearchTarget)
                && (dragon.getAIMovement().hasFailed()
                || now - foodProgressAt >= Wild.FOOD_MOVEMENT_STALL_TICKS);
        if (foodSearchTarget != null && failedRoute && now < foodSearchDeadline
                && tryFoodFlightRecovery(context, foodSearchTarget)) return;
        if (foodSearchTarget != null && (now >= foodSearchDeadline || failedRoute
                || DragonGroundRequest.Arrival.within(2.5D).reached(dragon.position(), foodSearchTarget))) {
            if (foodSearchSource != null) preyMemory.searched(foodSearchSource, now);
            foodSearchTarget = null;
            foodSearchSource = null;
            nextFoodSearchAt = now + Wild.FOOD_SEARCH_INTERVAL_TICKS;
            stop(context, "food-search-look-around");
        }
        if (foodSearchTarget == null && now >= nextFoodSearchAt) {
            DragonVision.Observation remembered = preyMemory.nearest(dragon, observations,
                    ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY, now, Wild.FOOD_MEMORY_TICKS,
                    observation -> isInHuntingGround(observation.position()) && !isRejectedVisibleFoodMemory(observation));
            if (remembered != null) {
                foodSearchTarget = remembered.position();
                rememberHuntingGround(foodSearchTarget);
                foodSearchSource = remembered.uuid();
                foodDecision = "checking-last-seen-prey";
            } else {
                foodSearchTarget = huntingGround == null
                        ? DefaultRandomPos.getPos(dragon, Wild.FOOD_SEARCH_RANGE, Wild.FOOD_SEARCH_HEIGHT)
                        : DefaultRandomPos.getPosTowards(dragon, Wild.FOOD_SEARCH_RANGE, Wild.FOOD_SEARCH_HEIGHT,
                                huntingGround, Math.PI / 2.0D);
                if (foodSearchTarget != null && !isInHuntingGround(foodSearchTarget)) foodSearchTarget = null;
                foodSearchSource = null;
                foodDecision = foodSearchTarget == null ? "no-search-route" : "exploring-for-food";
            }
            foodSearchDeadline = now + Wild.FOOD_SEARCH_MAX_TICKS;
            nextFoodSearchAt = now + Wild.FOOD_SEARCH_INTERVAL_TICKS;
            nextMoveAt = 0;
            resetFoodMovement();
        }
        if (foodSearchTarget != null) {
            moveForFood(context, foodSearchTarget, false, DragonGroundRequest.Arrival.within(2.5D));
        }
    }

    private void rememberHuntingGround(Vec3 foodPosition) {
        if (huntingGround == null) huntingGround = foodPosition;
        huntingGroundUntil = now() + Wild.HUNTING_GROUND_MEMORY_TICKS;
    }

    private void actBerryForaging(DragonBrainContext<Sylvestria> context, BlockPos bush) {
        ServerLevel level = context.level();
        if (!berryForaging.isAvailable(level, bush)) {
            finishBerryForaging(context, "berries-unavailable");
            return;
        }

        Vec3 target = Vec3.atBottomCenterOf(bush);
        if (dragon.isGroundedForAi() && BERRY_EAT_ARRIVAL.reached(dragon.position(), target)
                && berryForaging.canSee(level, bush)) {
            foodLocomotion = "eating";
            face(target);
            if (dragon.getActiveAbility() != null) {
                stop(context, "waiting-to-harvest");
                return;
            }
            if (berryForaging.harvest(level, bush)) {
                rememberHuntingGround(target);
                finishBerryForaging(context, "ate-ripe-berries");
            } else {
                berryForaging.reject(level, bush);
                finishBerryForaging(context, "berry-harvest-denied");
            }
            return;
        }

        recordFoodProgress(target);
        boolean failedRoute = foodSurfaceMovementIssued && (dragon.getAIMovement().hasFailed()
                || now() - foodProgressAt >= Wild.FOOD_MOVEMENT_STALL_TICKS);
        if (now() < foodSearchDeadline && !failedRoute) {
            foodDecision = "approaching-ripe-berries";
            moveForFood(context, target, false, BERRY_APPROACH_ARRIVAL);
            return;
        }
        if (now() < foodSearchDeadline
                && dragon.distanceToSqr(target) > Wild.BERRY_WALK_ONLY_RANGE * Wild.BERRY_WALK_ONLY_RANGE
                && tryFoodFlightRecovery(context, target)) return;
        berryForaging.reject(level, bush);
        finishBerryForaging(context, "berry-route-failed");
    }

    private void finishBerryForaging(DragonBrainContext<Sylvestria> context, String reason) {
        berryTarget = null;
        foodSearchTarget = null;
        berryForaging.requestFollowUpScan();
        nextFoodSearchAt = now() + Wild.FOOD_SEARCH_INTERVAL_TICKS;
        foodDecision = reason;
        resetFoodMovement();
        stop(context, reason);
    }

    private void resetFoodMovement() {
        foodSurfaceMovementIssued = false;
        foodFlightAttempted = false;
        foodCloseRouteRetried = false;
        airHuntMovementIssued = false;
        airHuntFailed = false;
        foodProgressPosition = null;
        foodProgressAt = now();
    }

    private void recordFoodProgress(Vec3 target) {
        Vec3 position = dragon.position();
        if (foodProgressPosition == null
                || position.distanceTo(target) + 0.5D < foodProgressPosition.distanceTo(target)) {
            foodProgressPosition = position;
            foodProgressAt = now();
        }
    }

    private void moveForFood(DragonBrainContext<Sylvestria> context, Vec3 target, boolean running,
                             DragonGroundRequest.Arrival arrival) {
        recordFoodProgress(target);
        boolean swimming = dragon.isInWaterOrBubble() && dragon.canSwim() && dragon instanceof SemiAquaticDragon;
        foodLocomotion = swimming ? "swimming" : running ? "running" : "walking";
        if (now() < nextMoveAt) return;
        foodSurfaceMovementIssued = true;
        if (swimming) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.auto(target, Wild.FOOD_WATER_SPEED));
            nextMoveAt = now() + Wild.RETREAT_REPATH_TICKS;
        } else if (prey != null && isHuntingPrey(prey)
                && dragon.distanceToSqr(target) <= Wild.HUNT_RUSH_DISTANCE * Wild.HUNT_RUSH_DISTANCE) {
            moveGround(context, DragonGroundRequest.travel(target, running,
                    DragonGroundRequest.Arrival.within(Math.max(0.5D, SylvestriaStatProfile.ClawAbility.RANGE - 0.25D))));
        } else {
            moveGround(context, target, running, arrival);
        }
    }

    private boolean retryCloseFoodRoute(DragonBrainContext<Sylvestria> context, Vec3 target) {
        if (foodCloseRouteRetried || dragon.isInWaterOrBubble()
                || dragon.distanceToSqr(target) > Wild.HUNT_RUSH_DISTANCE * Wild.HUNT_RUSH_DISTANCE) return false;
        foodCloseRouteRetried = true;
        dragon.getAIMovement().stopAndClearAllMovement();
        dragon.getAIMovement().clearGroundPathFailureRetry();
        foodProgressPosition = null;
        foodProgressAt = now();
        nextMoveAt = 0;
        moveForFood(context, target, phase == Phase.RUSH, DragonGroundRequest.Arrival.within(2.0D));
        foodDecision = "retrying-close-ground-route";
        dragon.combatManager.recordAiDecision("hunt", "retry-close-ground-route");
        return true;
    }

    private boolean isRejectedVisibleFoodMemory(DragonVision.Observation observation) {
        return dragon.level() instanceof ServerLevel level
                && level.getEntity(observation.uuid()) instanceof LivingEntity living
                && (!isPrey(living) || dragon.getVision().recognizes(living));
    }

    private boolean tryFoodFlightRecovery(DragonBrainContext<Sylvestria> context, Vec3 target) {
        if (!foodSurfaceMovementIssued || foodFlightAttempted || now() < nextFoodFlightAt || !dragon.canFly()
                || dragon.isAerial() || dragon.getAIMovement().hasActiveLandingTransition()
                || !dragon.hasStandardTakeoffClearance(3)) return false;
        foodFlightAttempted = true;
        nextFoodFlightAt = now() + Wild.FOOD_FLIGHT_RETRY_TICKS;
        dragon.getAIMovement().stopAndClearAllMovement();
        dragon.startTakeoffSequence(0.12D, SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS);
        if (!dragon.isTakeoff() && !dragon.isAerial()) return false;
        foodSearchTarget = target;
        foodFlightDeadline = now() + Wild.FOOD_FLIGHT_MAX_TICKS;
        dragon.clearPassiveHuntTarget();
        DragonTargetLifecycle.clearCombatTarget(dragon, true);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        foodLocomotion = "flight-recovery";
        foodDecision = "surface-route-failed";
        setPhase(Phase.FORAGE, "food-flight-recovery");
        return true;
    }

    private void describeFoodCandidates() {
        int recent = 0;
        int visible = 0;
        int recognized = 0;
        int isolated = 0;
        int retrying = 0;
        if (dragon.level() instanceof ServerLevel level) {
            for (DragonVision.Observation observation : observations) {
                if (!(level.getEntity(observation.uuid()) instanceof LivingEntity living) || !isPrey(living)) continue;
                recent++;
                if (!dragon.getVision().canSee(living)) continue;
                visible++;
                if (!dragon.getVision().recognizes(living)) continue;
                recognized++;
                if (!isIsolated(living)) continue;
                isolated++;
                if (preyMemory.isRejected(living.getUUID())) retrying++;
            }
        }
        foodCandidates = "recent=" + recent + ",visible=" + visible + ",recognized=" + recognized
                + ",isolated=" + isolated + ",retrying=" + retrying;
        foodDecision = visible == 0 ? "no-visible-prey" : recognized == 0 ? "prey-not-recognized"
                : isolated == 0 ? "prey-grouped" : retrying == isolated ? "prey-retry-cooldown" : "prey-not-targetable";
    }

    private boolean isPrey(LivingEntity entity) {
        return entity instanceof Animal && DragonPreySearchMemory.isPrey(
                dragon, entity, ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY);
    }

    public boolean isHuntingPrey(LivingEntity entity) {
        return entity != null && entity == huntedPrey();
    }

    public @Nullable LivingEntity huntedPrey() {
        return phase == Phase.STALK || phase == Phase.RUSH || phase == Phase.STRIKE ? prey : null;
    }

    private boolean isIsolated(LivingEntity candidate) {
        int companions = 0;
        double radiusSqr = Wild.HUNT_COMPANION_RADIUS * Wild.HUNT_COMPANION_RADIUS;
        for (DragonVision.Observation observation : observations) {
            if (!observation.uuid().equals(candidate.getUUID())
                    && observation.type().is(ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY)
                    && observation.position().distanceToSqr(candidate.position()) <= radiusSqr
                    && ++companions >= Wild.HUNT_MAX_GROUP_SIZE) return false;
        }
        return true;
    }

    private void actHunting(DragonBrainContext<Sylvestria> context) {
        if (phase == Phase.STRIKE) {
            if (dragon.isAerial()) context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
            else stop(context, "ambush-strike");
            if (!dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) {
                if (prey != null && isPrey(prey)) {
                    foodProgressAt = now();
                    foodProgressPosition = null;
                    setPhase(Phase.RUSH, "prey-survived-strike");
                } else {
                    finishHunt("ambush-complete");
                }
            }
            return;
        }
        if (prey == null || !prey.isAlive()) {
            finishHunt("prey-down");
            stop(context, "prey-down");
            return;
        }
        if (dragon.isAerial() && !isAirHunting() || dragon.getAIMovement().hasActiveLandingTransition()) {
            stopPreyPursuit();
            dragon.clearPassiveHuntTarget();
            DragonTargetLifecycle.clearCombatTarget(dragon, true);
            setPhase(Phase.FORAGE, "landing-before-hunt");
            return;
        }
        boolean visible = dragon.getVision().canSee(prey);
        String interruption = !isPrey(prey) ? "hunt-invalid-prey"
                : visible && !isIsolated(prey) ? "hunt-prey-grouped" : null;
        if (interruption != null) {
            finishHunt(interruption);
            stop(context, interruption);
            return;
        }
        if (!visible) {
            pursueRememberedPrey(context);
            return;
        }
        if (preyPursuit.getStatus() == Behavior.Status.RUNNING) {
            stopPreyPursuit();
            resetFoodMovement();
            foodDecision = "prey-reacquired";
        }
        if (phase == Phase.RUSH && dragon.getTarget() != prey) {
            dragon.markPassiveHuntTarget(prey);
            dragon.setBrainTarget(prey);
        }
        preyLastSeenAt = now();
        foodSearchTarget = prey.position();
        DragonTargetMemory.observeVisible(dragon.getBrain(), prey, now());
        if (foodSearchTarget != null) recordFoodProgress(foodSearchTarget);
        if (isAirHunting()) {
            actAirHunting(context);
            return;
        }
        boolean inStrikeRange = SylvestriaClawAbility.reachesPrey(dragon, prey, false, 0.0D);
        boolean stalled = now() - foodProgressAt >= Wild.HUNT_PROGRESS_TIMEOUT_TICKS;
        if (foodSurfaceMovementIssued && foodSearchTarget != null
                && (stalled || !inStrikeRange && dragon.getAIMovement().hasFailed())) {
            if (!inStrikeRange) {
                if (retryCloseFoodRoute(context, foodSearchTarget)) return;
                if (tryFoodFlightRecovery(context, foodSearchTarget)) return;
            }
            String reason = stalled ? "hunt-stalled" : "hunt-route-failed";
            finishHunt(reason);
            stop(context, reason);
            return;
        }
        context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(prey, true));
        dragon.getLookControl().setLookAt(prey, Wild.HUNT_LOOK_TURN_DEGREES, dragon.getMaxHeadXRot());
        if (phase == Phase.STALK && now() - phaseStartedAt < Wild.HUNT_ASSESS_TICKS) {
            moveForFood(context, prey.position(), false,
                    DragonGroundRequest.Arrival.within(Math.max(
                            SylvestriaStatProfile.Brain.COMBAT_MIN_APPROACH_RANGE,
                            SylvestriaStatProfile.ClawAbility.RANGE - SylvestriaStatProfile.Brain.CLAW_APPROACH_BUFFER)));
            return;
        }
        double distance = dragon.distanceTo(prey);
        if (phase == Phase.STALK && distance <= Wild.HUNT_RUSH_DISTANCE) {
            dragon.markPassiveHuntTarget(prey);
            dragon.setBrainTarget(prey);
            DragonTargetMemory.observeVisible(dragon.getBrain(), prey, now());
            setPhase(Phase.RUSH, "ambush-rush");
        }
        if (phase == Phase.RUSH && inStrikeRange) {
            if (face(prey.position())
                    && dragon.combatManager.tryUseAiAbility(ModAbilities.SYLVESTRIA_CLAW, false, Wild.HUNT_ATTACK_CADENCE_TICKS, 0, 0, 0)) {
                setPhase(Phase.STRIKE, "ambush-strike");
                stop(context, "ambush-strike");
                return;
            }
        }
        moveForFood(context, prey.position(), phase == Phase.RUSH,
                DragonGroundRequest.Arrival.within(Wild.HUNT_GROUND_ARRIVAL_RADIUS));
    }

    private void actAirHunting(DragonBrainContext<Sylvestria> context) {
        foodLocomotion = "flying-after-prey";
        context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(prey, true));
        dragon.getLookControl().setLookAt(prey, Wild.HUNT_LOOK_TURN_DEGREES, dragon.getMaxHeadXRot());
        double clearance = Wild.HUNT_AIR_CLEARANCE;
        if (face(prey.position())
                && SylvestriaClawAbility.reachesPrey(dragon, prey, true, 0.0D)
                && dragon.combatManager.tryUseAiAbility(ModAbilities.SYLVESTRIA_CLAW, false, Wild.HUNT_ATTACK_CADENCE_TICKS, 0, 0, 0)) {
            foodDecision = "air-claw-started";
            setPhase(Phase.STRIKE, "air-ambush-strike");
            context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.holdPosition());
            return;
        }
        if (airHuntMovementIssued && (dragon.getAIMovement().hasFailed()
                || now() - foodProgressAt >= Wild.HUNT_PROGRESS_TIMEOUT_TICKS)) {
            landAfterAirHunt(context, "air-hunt-route-failed");
            return;
        }
        if (now() < nextMoveAt) return;
        Vec3 away = dragon.position().subtract(prey.position()).multiply(1.0D, 0.0D, 1.0D);
        if (away.lengthSqr() < 1.0E-6D) away = Vec3.directionFromRotation(0.0F, dragon.getYRot()).scale(-1.0D);
        double separation = (dragon.getBbWidth() + prey.getBbWidth()) * 0.5D + Wild.HUNT_AIR_TARGET_PADDING;
        Vec3 approach = prey.position().add(away.normalize().scale(separation)).add(0.0D, clearance, 0.0D);
        if (clearance < Wild.HUNT_AIR_MIN_CLEARANCE || !dragon.getAIMovement().flightSpace().fits(approach)) {
            landAfterAirHunt(context, "air-hunt-no-clear-approach");
            return;
        }
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.flight(DragonFlightRequest.track(approach, Wild.HUNT_AIR_SPEED,
                        Wild.HUNT_AIR_ARRIVAL_RADIUS)));
        airHuntMovementIssued = true;
        nextMoveAt = now() + Wild.HUNT_AIR_REPATH_TICKS;
        foodDecision = "approaching-for-air-claw";
    }

    private void landAfterAirHunt(DragonBrainContext<Sylvestria> context, String reason) {
        airHuntFailed = true;
        stopPreyPursuit();
        dragon.clearPassiveHuntTarget();
        DragonTargetLifecycle.clearCombatTarget(dragon, true);
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        dragon.getAIMovement().stopAndClearAllMovement();
        foodLocomotion = "landing-for-food";
        foodDecision = reason;
        setPhase(Phase.FORAGE, reason);
    }

    private void pursueRememberedPrey(DragonBrainContext<Sylvestria> context) {
        var brain = dragon.getBrain();
        if (dragon.getTarget() == prey || context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null) == prey) {
            DragonSensoryObservation sight = foodSearchTarget == null ? null : new DragonSensoryObservation(
                    foodSearchTarget, prey.getUUID(), DragonSensoryObservation.Kind.SIGHT, 1.0F, preyLastSeenAt);
            dragon.clearPassiveHuntTarget();
            DragonTargetLifecycle.clearCombatTarget(dragon, true);
            if (sight != null) DragonTargetMemory.observe(brain, sight, false, now());
        }
        DragonTargetMemory.markLost(brain, now());
        DragonTargetTrack track = DragonTargetMemory.get(brain);
        if (track == null || !track.sourceUuid().equals(prey.getUUID())
                || !DragonTargetMemory.hasSearchable(brain, now())) {
            finishHunt("hunt-lost-contact");
            stop(context, "hunt-lost-contact");
            return;
        }
        if (context.memories().get(DragonMemories.LOOK_TARGET).orElse(null) instanceof EntityTracker tracker
                && tracker.getEntity() == prey) context.memories().erase(DragonMemories.LOOK_TARGET);
        DragonInvestigation.remember(dragon, new DragonSensoryObservation(
                track.lastKnownPosition(), track.sourceUuid(), track.lastEvidenceKind(),
                track.confidence(), track.lastEvidenceAt()));
        DragonSensoryObservation lead = context.memories().get(DragonMemories.INVESTIGATION_TARGET).orElse(null);
        if (lead == null || !prey.getUUID().equals(lead.sourceUuid())) {
            finishHunt("hunt-search-interrupted");
            stop(context, "hunt-search-interrupted");
            return;
        }
        if (preyPursuit.getStatus() != Behavior.Status.RUNNING
                && !preyPursuit.tryStart(context.level(), dragon, context.gameTime())) {
            finishHunt("hunt-search-unavailable");
            stop(context, "hunt-search-unavailable");
            return;
        }
        preyPursuit.tickOrStop(context.level(), dragon, context.gameTime());
        foodLocomotion = "searching-for-prey";
        foodDecision = "pursuing-remembered-prey";
        if (preyPursuit.getStatus() != Behavior.Status.RUNNING
                || !DragonTargetMemory.hasSearchable(brain, now()) && !dragon.getVision().canSee(prey)) {
            finishHunt("hunt-search-finished");
            stop(context, "hunt-search-finished");
        }
    }

    private void stopPreyPursuit() {
        if (preyPursuit.getStatus() == Behavior.Status.RUNNING && dragon.level() instanceof ServerLevel level) {
            preyPursuit.doStop(level, dragon, now());
        }
    }

    private void finishHunt(String reason) {
        if (prey != null && prey.isAlive()) preyMemory.reject(prey.getUUID(), now() + Wild.HUNT_RETRY_TICKS);
        abandonHunt();
        foodSearchTarget = null;
        foodSearchSource = null;
        nextFoodSearchAt = now() + Wild.FOOD_SEARCH_INTERVAL_TICKS;
        foodDecision = reason;
        setPhase(Phase.FORAGE, reason);
    }

    private void abandonHunt() {
        LivingEntity assignedTarget = dragon.getAssignedCombatTarget();
        stopPreyPursuit();
        if (assignedTarget == null && dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) {
            dragon.forceEndAbility(ModAbilities.SYLVESTRIA_CLAW);
        }
        if (dragon.getBrain().getMemory(DragonMemories.LOOK_TARGET).orElse(null) instanceof EntityTracker tracker
                && tracker.getEntity() == prey) {
            dragon.getBrain().eraseMemory(DragonMemories.LOOK_TARGET);
        }
        prey = null;
        preyLastSeenAt = 0;
        airHuntMovementIssued = false;
        airHuntFailed = false;
        dragon.clearPassiveHuntTarget();
        if (assignedTarget == null) {
            DragonTargetLifecycle.clearCombatTarget(dragon, true);
        } else if (dragon.getTarget() != assignedTarget || !dragon.hasAssignedCombatTarget()) {
            dragon.setTarget(assignedTarget);
        }
    }

    private void moveGround(DragonBrainContext<Sylvestria> context, Vec3 position, boolean running,
                            DragonGroundRequest.Arrival arrival) {
        moveGround(context, DragonGroundRequest.travel(position, running, arrival));
    }

    private void moveGround(DragonBrainContext<Sylvestria> context, DragonGroundRequest request) {
        if (now() < nextMoveAt) return;
        context.memories().set(DragonMemories.MOVEMENT_INTENT,
                DragonMovementIntent.ground(request));
        nextMoveAt = now() + Wild.RETREAT_REPATH_TICKS;
    }

    private void stop(DragonBrainContext<Sylvestria> context, String reason) {
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.stop(reason));
    }

    private boolean face(Vec3 position) {
        Vec3 offset = position.subtract(dragon.position());
        float yaw = (float) (Math.atan2(offset.z, offset.x) * Mth.RAD_TO_DEG) - 90.0F;
        dragon.setYRot(Mth.approachDegrees(dragon.getYRot(), yaw, 30.0F));
        dragon.setYHeadRot(dragon.getYRot());
        dragon.yBodyRot = dragon.getYRot();
        return isFacing(position);
    }

    private boolean isFacing(Vec3 position) {
        Vec3 offset = position.subtract(dragon.position());
        float yaw = (float) (Math.atan2(offset.z, offset.x) * Mth.RAD_TO_DEG) - 90.0F;
        return Math.abs(Mth.wrapDegrees(yaw - dragon.getYRot())) <= 15.0F;
    }

    private void setPhase(Phase next, String reason) {
        if (next != Phase.FORAGE && berryTarget != null) {
            berryTarget = null;
            foodSearchTarget = null;
        }
        phase = next;
        dragon.setProwling(next == Phase.STALK);
        phaseStartedAt = now();
        nextMoveAt = 0;
        decision = reason;
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("wild", next.name().toLowerCase(Locale.ROOT) + ":" + reason);
        }
    }

    private void clearTask() {
        perching.interrupt();
        abandonHunt();
        escapeTarget = null;
        threatPosition = null;
        threatUntil = 0;
        flashPending = false;
        foodOfferings = List.of();
        calmTicks = 0;
        setPhase(Phase.IDLE, "idle");
    }

    private void clearTamingProgress() {
        dragon.getImpressions().resetFeedings(tamingPlayer);
        tamingPlayer = null;
    }

    public void save(CompoundTag tag) {
        if (dragon.isTame()) return;
        perching.save(tag);
        if (tamingPlayer != null && progress() > 0) tag.putUUID("SylvestriaTrustPlayer", tamingPlayer);
        tag.putLong("SylvestriaNextTameAt", nextTameAt);
    }

    public void load(CompoundTag tag) {
        if (phase == Phase.PERCH) phase = Phase.IDLE;
        perching.load(tag);
        tamingPlayer = !dragon.isTame() && tag.hasUUID("SylvestriaTrustPlayer") ? tag.getUUID("SylvestriaTrustPlayer") : null;
        if (tamingPlayer != null && tag.contains("SylvestriaTrustFeeds")
                && tag.getLong("SylvestriaTrustExpiresAt") > now()) {
            dragon.getImpressions().restoreFeedings(tamingPlayer, EntityType.PLAYER,
                    Mth.clamp(tag.getInt("SylvestriaTrustFeeds"), 0, 1),
                    Math.min(tag.getLong("SylvestriaLastFeedAt"), now()));
        }
        nextTameAt = Math.min(tag.getLong("SylvestriaNextTameAt"), now() + Wild.TAME_RETRY_TICKS);
    }

    public Map<String, String> debugDetails() {
        Map<String, String> details = new LinkedHashMap<>(Map.of("phase", phase.name().toLowerCase(Locale.ROOT), "decision", decision,
                "calmTicks", Integer.toString(calmTicks), "feeds", Integer.toString(progress()),
                "scares", Integer.toString(scares), "tamingTicksLeft", Long.toString(Math.max(0, sessionDeadline - now())),
                "prey", prey == null ? "none" : prey.getStringUUID(),
                "retreatPathFailures", Integer.toString(failedRetreatPaths)));
        if (phase == Phase.RETREAT) {
            details.put("retreatTarget", escapeTarget == null ? "none" : BlockPos.containing(escapeTarget).toShortString());
            details.put("seekingOpening", Boolean.toString(seekingOpening));
        }
        perching.addDebugDetails(details);
        details.put("thrownFoodOffers", Integer.toString(foodOfferings.size()));
        details.put("huntVisible", Boolean.toString(prey != null && dragon.getVision().canSee(prey)));
        details.put("airHunting", Boolean.toString(isAirHunting()));
        details.put("airHuntFailed", Boolean.toString(airHuntFailed));
        details.put("huntSightAge", prey == null ? "none" : Long.toString(Math.max(0, now() - preyLastSeenAt)));
        if (preyPursuit.getStatus() == Behavior.Status.RUNNING) {
            var pursuitDetails = preyPursuit.getDragonBrainDebugDetails();
            details.put("huntPursuit", pursuitDetails.get("phase") + ":" + pursuitDetails.get("outcome"));
        } else {
            details.put("huntPursuit", "inactive");
        }
        details.put("huntProgressTicksLeft", prey == null ? "none"
                : Long.toString(Math.max(0, Wild.HUNT_PROGRESS_TIMEOUT_TICKS - (now() - foodProgressAt))));
        details.put("huntRetryTargets", Integer.toString(preyMemory.rejectedCount()));
        details.put("foodDesire", String.format(Locale.ROOT, "%.2f", foodDesire()));
        details.put("perchDesire", String.format(Locale.ROOT, "%.2f", perchDesire()));
        details.put("foodGate", java.util.Objects.toString(foodRejection(), "ready"));
        details.put("perchGoalGate", java.util.Objects.toString(perchRejection(), "ready"));
        details.put("foodDecision", foodDecision);
        details.put("foodCandidates", foodCandidates);
        details.put("foodSearchTarget", java.util.Objects.toString(foodSearchTarget, "none"));
        details.put("berryTarget", java.util.Objects.toString(berryTarget, "none"));
        details.put("huntingGround", now() < huntingGroundUntil
                ? huntingGround + " radius=" + Wild.HUNTING_GROUND_RADIUS : "none");
        details.put("foodLocomotion", foodLocomotion);
        details.put("prowling", Boolean.toString(dragon.isProwling()));
        details.put("foodFlightAttempted", Boolean.toString(foodFlightAttempted));
        details.put("foodCloseRouteRetried", Boolean.toString(foodCloseRouteRetried));
        details.put("foodFlightRetryTicks", Long.toString(Math.max(0, nextFoodFlightAt - now())));
        details.put("goalSelection", hasPriorityTask() ? "priority:" + phase.name().toLowerCase(Locale.ROOT)
                : dragon.getBrain().getMemory(DragonMemories.IDLE_FOCUS)
                .map(focus -> focus.source() + "=" + String.format(Locale.ROOT, "%.2f", focus.desire()))
                .orElse("none"));
        return Map.copyOf(details);
    }

    private long now() {
        return dragon.level().getGameTime();
    }

    private enum Phase {
        IDLE, WATCH, APPROACH, RETREAT, SETTLE, FORAGE, STALK, RUSH, STRIKE, PERCH
    }
}
