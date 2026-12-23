package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.common.config.dragon.DragonTamingChance;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonNeeds;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonDemeanor;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonEvidence;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressionKeeper;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressions;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightSpace;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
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
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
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
        return (phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting()) && now() >= threatUntil
                && !isSeekingFood();
    }

    public boolean canPursueFood() {
        return phase == Phase.IDLE || phase == Phase.PERCH;
    }

    public boolean hasPriorityTask() {
        return hasTask() && !isPerching();
    }

    private boolean isSeekingFood() {
        return isHunting() || dragon.isHuntFoodPursuitActive()
                || dragon.getBrain().getMemory(DragonMemories.FOOD_SEARCH_ACTIVE).orElse(false);
    }

    private boolean isHunting() {
        return dragon.isPassiveHuntTarget(dragon.getTarget());
    }

    public SylvestriaBerryForaging getBerryForaging() {
        return berryForaging;
    }

    public float perchDesire() {
        return Math.max(0.0F, Wild.PERCH_BASE_DESIRE + Wild.PERCH_SLEEP_DESIRE * dragon.getSleepDesire()
                - Wild.PERCH_HUNGER_PENALTY * DragonNeeds.hunger(dragon));
    }

    public @Nullable String foodRejection() {
        if (dragon.isTame()) return null;
        if (dragon.hasAssignedCombatTarget()) return "assigned-combat";
        if (hasPriorityTask()) return "priority-task";
        return now() < threatUntil ? "threat-memory" : null;
    }

    public @Nullable String perchRejection() {
        if (dragon.hasAssignedCombatTarget()) return "assigned-combat";
        if (isPerching()) return null;
        String rejection = perchBlocker();
        return rejection != null ? rejection : perching.startRejection();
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

    public boolean isPerching() {
        return phase == Phase.PERCH;
    }

    public boolean isAtEase() {
        return !dragon.isTame() && (phase == Phase.IDLE || phase == Phase.WATCH || phase == Phase.APPROACH)
                && !isSeekingFood();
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
        return phase == Phase.SETTLE;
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

        if (phase == Phase.IDLE && dragon.isAerial() && !isSeekingFood()
                && !dragon.getAIMovement().hasTravelFlight()) {
            setPhase(Phase.SETTLE, "landing-after-retreat");
        }
        if ((phase == Phase.IDLE || phase == Phase.PERCH) && !isHunting() && tryWarn(now)) return;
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
        if (isSeekingFood()) return "seeking-food";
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

    private void abandonHunt() {
        LivingEntity assignedTarget = dragon.getAssignedCombatTarget();
        if (assignedTarget == null && dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) {
            dragon.forceEndAbility(ModAbilities.SYLVESTRIA_CLAW);
        }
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
        phase = next;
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
                "retreatPathFailures", Integer.toString(failedRetreatPaths)));
        if (phase == Phase.RETREAT) {
            details.put("retreatTarget", escapeTarget == null ? "none" : BlockPos.containing(escapeTarget).toShortString());
            details.put("seekingOpening", Boolean.toString(seekingOpening));
        }
        perching.addDebugDetails(details);
        details.put("thrownFoodOffers", Integer.toString(foodOfferings.size()));
        details.put("perchDesire", String.format(Locale.ROOT, "%.2f", perchDesire()));
        details.put("foodGate", java.util.Objects.toString(foodRejection(), "ready"));
        details.put("perchGoalGate", java.util.Objects.toString(perchRejection(), "ready"));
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
        IDLE, WATCH, APPROACH, RETREAT, SETTLE, PERCH
    }
}
