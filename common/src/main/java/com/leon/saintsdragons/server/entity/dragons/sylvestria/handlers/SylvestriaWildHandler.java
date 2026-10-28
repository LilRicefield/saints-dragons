package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVision;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class SylvestriaWildHandler {
    private final Sylvestria dragon;
    private final SylvestriaPerchHandler perching;
    private Phase phase = Phase.IDLE;
    private String decision = "idle";
    private long nextObservationAt;
    private long phaseStartedAt;
    private long nextMoveAt;
    private long nextHuntAt;
    private long nextTameAt;
    private long threatUntil;
    private long sessionDeadline;
    private long trustExpiresAt;
    private long lastFeedAt = Long.MIN_VALUE;
    private long lastProjectileAt = Long.MIN_VALUE;
    private long nextScareAt;
    private int calmTicks;
    private int scares;
    private int acceptedFeeds;
    private int failedRetreatPaths;
    private boolean flashPending;
    private boolean flashUsed;
    private @Nullable UUID tamingPlayer;
    private @Nullable Vec3 threatPosition;
    private @Nullable Vec3 escapeTarget;
    private @Nullable LivingEntity prey;
    private List<DragonVision.Observation> observations = List.of();
    private List<ItemEntity> foodOfferings = List.of();

    public SylvestriaWildHandler(Sylvestria dragon) {
        this.dragon = dragon;
        this.perching = new SylvestriaPerchHandler(dragon);
    }

    public boolean hasTask() {
        return !dragon.isTame() && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && phase != Phase.IDLE;
    }

    public boolean canRest() {
        return (phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting()) && now() >= threatUntil;
    }

    public boolean canPursueFood() {
        return phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting()
                || phase == Phase.STALK || phase == Phase.RUSH || phase == Phase.STRIKE;
    }

    public boolean isPerching() {
        return phase == Phase.PERCH;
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
        return phase == Phase.RETREAT && (dragon.isAerial() || failedRetreatPaths >= 2);
    }

    public boolean wantsToLand() {
        return phase == Phase.SETTLE;
    }

    public @Nullable Vec3 getThreatPosition() {
        return threatPosition;
    }

    public void observe() {
        long now = now();
        if (dragon.isTame() || !dragon.isAlive() || dragon.isDying() || dragon.isVehicle() || dragon.isPassenger()) {
            if (phase != Phase.IDLE) clearTask();
            perching.consider("wild-adult-unavailable", 0);
            return;
        }
        if (phase == Phase.IDLE && perching.restoreResting()) setPhase(Phase.PERCH, "restored-perch");
        if (acceptedFeeds > 0 && now >= trustExpiresAt) clearTrust();
        if (now < nextObservationAt) return;
        nextObservationAt = now + Wild.OBSERVATION_INTERVAL_TICKS;
        observations = dragon.getVision().recentObservations();
        boolean noticeFood = !dragon.isAerial() && !dragon.isBaby() && !dragon.isSleepLocked()
                && dragon.level().players().stream().anyMatch(player -> isCalmPlayer(player)
                        && dragon.distanceToSqr(player) <= Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE);
        foodOfferings = noticeFood ? dragon.level().getEntitiesOfClass(ItemEntity.class,
                dragon.getBoundingBox().inflate(Wild.TAME_NOTICE_RANGE, 4.0D, Wild.TAME_NOTICE_RANGE),
                item -> item.isAlive() && !item.getItem().isEmpty() && dragon.isFood(item.getItem())
                        && item.getAge() <= Wild.THROWN_FOOD_MAX_AGE_TICKS && item.getOwner() instanceof Player)
                : List.of();

        LivingEntity apex = dragon.getVision().nearestVisible(LivingEntity.class,
                entity -> entity.getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS)
                        && dragon.distanceToSqr(entity) <= Wild.APEX_FEAR_RANGE * Wild.APEX_FEAR_RANGE);
        if (apex != null) {
            rememberThreat(apex.position());
            beginRetreat("apex", false);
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

        Player currentPlayer = getTamingPlayer();
        if (currentPlayer != null && !isCalmOffering(currentPlayer) && canObservePlayer(currentPlayer)
                && dragon.distanceToSqr(currentPlayer) <= Wild.PLAYER_FEAR_RANGE * Wild.PLAYER_FEAR_RANGE) {
            spook(currentPlayer);
            return;
        }

        Player nearby = dragon.getVision().nearestVisible(Player.class,
                player -> dragon.distanceToSqr(player) <= Wild.PLAYER_FEAR_RANGE * Wild.PLAYER_FEAR_RANGE
                        && !isCalmOffering(player));
        if (nearby != null) {
            spook(nearby);
            return;
        }
        if (phase == Phase.IDLE && dragon.isAerial() && !dragon.isHuntFoodPursuitActive()) {
            setPhase(Phase.SETTLE, "landing-after-retreat");
        }
        if (now >= nextTameAt && now >= threatUntil && !dragon.isAerial() && !dragon.isBaby()) {
            Player offering = getTamingPlayer();
            if (offering == null || !canObserveOffering(offering)) {
                offering = dragon.getVision().nearestVisible(Player.class,
                        player -> isCalmOffering(player)
                                && dragon.distanceToSqr(player) <= Wild.TAME_NOTICE_RANGE * Wild.TAME_NOTICE_RANGE
                                && (acceptedFeeds == 0 || player.getUUID().equals(tamingPlayer)));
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
        if (prey == null && now >= nextHuntAt && now >= threatUntil && !dragon.isAerial()
                && !dragon.isBaby() && !dragon.isHuntFoodPursuitActive() && dragon.isHungerEnabled()
                && dragon.getHunger() <= Wild.HUNT_START_HUNGER
                && (phase == Phase.IDLE || phase == Phase.PERCH && perching.isResting())) {
            LivingEntity candidate = dragon.getVision().nearest(LivingEntity.class,
                    entity -> isPrey(entity) && isIsolated(entity));
            if (candidate != null) {
                perching.pauseForHunt();
                prey = candidate;
                setPhase(Phase.STALK, "assessing-prey");
                return;
            }
        }
        if (phase != Phase.PERCH && perching.consider(perchBlocker(), Wild.OBSERVATION_INTERVAL_TICKS)) {
            setPhase(Phase.PERCH, "seeking-elevated-rest");
        }
    }

    private @Nullable String perchBlocker() {
        if (dragon.isTame()) return "tamed";
        if (dragon.isBaby()) return "baby";
        if (phase != Phase.IDLE) return "phase-" + phase.name().toLowerCase(Locale.ROOT);
        if (now() < threatUntil) return "threat-memory";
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
            case STALK, RUSH, STRIKE -> actHunting(context);
            default -> { }
        }
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (dragon.isTame() || !dragon.isFood(stack)) return InteractionResult.PASS;
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isAlive() || dragon.isDying() || dragon.isBaby() || dragon.isAerial()
                || dragon.isVehicle() || dragon.isPassenger() || dragon.isSleepLocked()
                || dragon.getActiveAbility() != null || player.isSpectator() || now() < nextTameAt
                || now() < threatUntil || phase == Phase.RETREAT) return InteractionResult.CONSUME;
        if (!isCalmOffering(player)) {
            spook(player);
            return InteractionResult.CONSUME;
        }
        if (tamingPlayer != null && !player.getUUID().equals(tamingPlayer) && now() < trustExpiresAt) {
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
                || now() < lastFeedAt + Wild.TAME_FEED_INTERVAL_TICKS) return InteractionResult.CONSUME;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        acceptFeed(player);
        return InteractionResult.CONSUME;
    }

    private void acceptFeed(Player player) {
        acceptedFeeds++;
        lastFeedAt = now();
        trustExpiresAt = now() + Wild.TAME_PROGRESS_MEMORY_TICKS;
        dragon.applyFeedingHunger(false);
        dragon.playEatingFeedback();
        dragon.level().broadcastEntityEvent(dragon, (byte) 7);
        if (acceptedFeeds >= Wild.TAME_FEEDS_REQUIRED) {
            dragon.awardDragonEncounterAdvancement(player);
            dragon.tame(player);
            dragon.setCommand(0);
            dragon.setOrderedToSit(false);
            dragon.getAIMovement().stopAndClearAllMovement();
            clearTask();
            clearTrust();
            decision = "tamed";
        }
    }

    public void onHurt(DamageSource source) {
        if (dragon.isTame() || dragon.level().isClientSide || !dragon.isAlive()) return;
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (attacker.getUUID().equals(tamingPlayer)) clearTrust();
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
            clearTrust();
            tamingPlayer = player.getUUID();
            sessionDeadline = 0;
            scares = 0;
        }
        if (sessionDeadline <= 0) sessionDeadline = now() + Wild.TAME_WINDOW_TICKS;
        calmTicks = 0;
        setPhase(Phase.WATCH, "watching-offering");
    }

    private void spook(Player player) {
        if (phase == Phase.RETREAT || now() < nextScareAt) return;
        boolean taming = player.getUUID().equals(tamingPlayer);
        if (taming) scares++;
        nextScareAt = now() + Wild.RETREAT_MIN_TICKS;
        rememberThreat(player.position());
        if (taming && scares >= Wild.TAME_MAX_SCARES) {
            giveUpTaming("too-many-scares");
        } else {
            beginRetreat("startled-player", false);
        }
    }

    private void giveUpTaming(String reason) {
        Player player = getTamingPlayer();
        if (player != null && canObserveOffering(player)) rememberThreat(player.position());
        if (threatPosition == null) rememberThreat(dragon.position().add(dragon.getLookAngle()));
        clearTrust();
        sessionDeadline = 0;
        scares = 0;
        nextTameAt = now() + Wild.TAME_RETRY_TICKS;
        beginRetreat(reason, true);
    }

    private boolean isCalmOffering(Player player) {
        return isCalmPlayer(player) && (dragon.isFood(player.getMainHandItem())
                || dragon.isFood(player.getOffhandItem()) || findDroppedOffering(player) != null
                || acceptedFeeds > 0 && player.getUUID().equals(tamingPlayer) && now() < sessionDeadline);
    }

    private boolean isCalmPlayer(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && player.isShiftKeyDown() && !player.isSprinting()
                && player.getDeltaMovement().horizontalDistanceSqr() <= 0.0121D;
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
                    || acceptedFeeds > 0 && !player.getUUID().equals(tamingPlayer)) continue;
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
                if (now() < lastFeedAt + Wild.TAME_FEED_INTERVAL_TICKS || now() >= sessionDeadline
                        || dragon.isSleepLocked() || dragon.getActiveAbility() != null
                        || !isCalmPlayer(player)) return;
                ItemStack remainder = offering.getItem().copy();
                remainder.shrink(1);
                if (remainder.isEmpty()) offering.discard();
                else offering.setItem(remainder);
                acceptFeed(player);
            } else {
                moveGround(context, offering.position(), Wild.TAME_APPROACH_SPEED, false,
                        DragonGroundRequest.Arrival.within(Wild.THROWN_FOOD_EAT_RANGE));
            }
            return;
        }
        context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(player, true));
        if (phase == Phase.WATCH || dragon.distanceToSqr(player) <= approachDistance() * approachDistance()) {
            stop(context, "calm-offering");
        } else {
            moveGround(context, player.position(), Wild.TAME_APPROACH_SPEED, false,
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
            perching.interrupt();
            abandonHunt();
            if (dragon.isSleepLocked()) dragon.wakeUpImmediately();
            dragon.suppressSleep(Wild.THREAT_MEMORY_TICKS);
            dragon.getBrain().eraseMemory(DragonMemories.INVESTIGATION_TARGET);
            escapeTarget = null;
            failedRetreatPaths = 0;
            flashUsed = false;
            calmTicks = 0;
            setPhase(Phase.RETREAT, reason);
        }
        if ("apex".equals(reason)) sessionDeadline = 0;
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
        if (escapeTarget != null && dragon.getAIMovement().isPathing()) return;
        if (now() < nextMoveAt && !dragon.getAIMovement().hasArrived()) return;
        if (dragon.getAIMovement().hasFailed()) failedRetreatPaths++;
        if (escapeTarget == null || dragon.getAIMovement().hasFailed()
                || dragon.position().distanceToSqr(escapeTarget) < 4.0D || !dragon.getAIMovement().isPathing()) {
            escapeTarget = findEscapeTarget();
            nextMoveAt = 0;
        }
        if (escapeTarget == null) {
            failedRetreatPaths++;
            nextMoveAt = now() + Wild.RETREAT_REPATH_TICKS;
            stop(context, "no-safe-retreat");
            return;
        }
        moveGround(context, DragonGroundRequest.complete(escapeTarget, Wild.RETREAT_SPEED, true,
                DragonGroundRequest.Arrival.atPosition(1.5D)));
    }

    private void actSettling(DragonBrainContext<Sylvestria> context) {
        if (!dragon.isAerial()) {
            setPhase(Phase.IDLE, "grounded-after-retreat");
            stop(context, "grounded-after-retreat");
        }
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

    private boolean isPrey(LivingEntity entity) {
        return entity instanceof Animal animal && !animal.isBaby() && entity.isAlive()
                && entity.getType().is(ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY)
                && !(entity instanceof TamableAnimal tameable && tameable.isTame());
    }

    public boolean isHuntingPrey(LivingEntity entity) {
        return entity == prey && (phase == Phase.STALK || phase == Phase.RUSH || phase == Phase.STRIKE);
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
            stop(context, "ambush-strike");
            if (!dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) finishHunt("ambush-complete");
            return;
        }
        if (prey == null || !prey.isAlive()) {
            finishHunt("prey-down");
            stop(context, "prey-down");
            return;
        }
        String interruption = !dragon.getVision().canSee(prey) ? "hunt-lost-sight"
                : !isIsolated(prey) ? "hunt-prey-grouped"
                : dragon.isAerial() ? "hunt-airborne"
                : dragon.getAIMovement().hasFailed() ? "hunt-route-failed"
                : now() - phaseStartedAt >= (phase == Phase.STALK
                        ? Wild.HUNT_STALK_MAX_TICKS : Wild.HUNT_RUSH_MAX_TICKS) ? "hunt-expired" : null;
        if (interruption != null) {
            finishHunt(interruption);
            stop(context, interruption);
            return;
        }
        context.memories().set(DragonMemories.LOOK_TARGET, new EntityTracker(prey, true));
        if (phase == Phase.STALK && now() - phaseStartedAt < Wild.HUNT_ASSESS_TICKS) {
            stop(context, "assessing-prey");
            return;
        }
        double distance = dragon.distanceTo(prey);
        if (phase == Phase.STALK && distance <= Wild.HUNT_RUSH_DISTANCE) {
            dragon.markPassiveHuntTarget(prey);
            dragon.setTarget(prey);
            setPhase(Phase.RUSH, "ambush-rush");
        }
        if (phase == Phase.RUSH && distance <= SylvestriaStatProfile.ClawAbility.RANGE) {
            if (face(prey.position())
                    && dragon.combatManager.tryUseAiAbility(ModAbilities.SYLVESTRIA_CLAW, false, 20, 0, 0, 0)) {
                setPhase(Phase.STRIKE, "ambush-strike");
                stop(context, "ambush-strike");
                return;
            }
        }
        moveGround(context, prey.position(), phase == Phase.STALK ? Wild.HUNT_STALK_SPEED : Wild.HUNT_RUSH_SPEED,
                phase == Phase.RUSH, DragonGroundRequest.Arrival.within(2.0D));
    }

    private void finishHunt(String reason) {
        abandonHunt();
        nextHuntAt = now() + Wild.HUNT_RETRY_TICKS;
        setPhase(Phase.IDLE, reason);
    }

    private void abandonHunt() {
        if (dragon.isAbilityActive(ModAbilities.SYLVESTRIA_CLAW)) dragon.forceEndAbility(ModAbilities.SYLVESTRIA_CLAW);
        prey = null;
        dragon.clearPassiveHuntTarget();
        DragonTargetLifecycle.clearCombatTarget(dragon, true);
    }

    private void moveGround(DragonBrainContext<Sylvestria> context, Vec3 position, double speed, boolean running,
                            DragonGroundRequest.Arrival arrival) {
        moveGround(context, DragonGroundRequest.travel(position, speed, running, arrival));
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
        dragon.combatManager.recordAiDecision("wild", next.name().toLowerCase(Locale.ROOT) + ":" + reason);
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

    private void clearTrust() {
        tamingPlayer = null;
        acceptedFeeds = 0;
        trustExpiresAt = 0;
        lastFeedAt = Long.MIN_VALUE;
    }

    public void save(CompoundTag tag) {
        if (dragon.isTame()) return;
        perching.save(tag);
        if (tamingPlayer != null && acceptedFeeds > 0) {
            tag.putUUID("SylvestriaTrustPlayer", tamingPlayer);
            tag.putInt("SylvestriaTrustFeeds", acceptedFeeds);
            tag.putLong("SylvestriaTrustExpiresAt", trustExpiresAt);
            tag.putLong("SylvestriaLastFeedAt", lastFeedAt);
        }
        tag.putLong("SylvestriaNextTameAt", nextTameAt);
        tag.putLong("SylvestriaNextHuntAt", nextHuntAt);
    }

    public void load(CompoundTag tag) {
        if (phase == Phase.PERCH) phase = Phase.IDLE;
        perching.load(tag);
        clearTrust();
        if (!dragon.isTame() && tag.hasUUID("SylvestriaTrustPlayer")) {
            tamingPlayer = tag.getUUID("SylvestriaTrustPlayer");
            acceptedFeeds = Mth.clamp(tag.getInt("SylvestriaTrustFeeds"), 0, Wild.TAME_FEEDS_REQUIRED - 1);
            trustExpiresAt = Math.min(tag.getLong("SylvestriaTrustExpiresAt"), now() + Wild.TAME_PROGRESS_MEMORY_TICKS);
            lastFeedAt = Math.min(tag.getLong("SylvestriaLastFeedAt"), now());
            if (now() >= trustExpiresAt) clearTrust();
        }
        nextTameAt = Math.min(tag.getLong("SylvestriaNextTameAt"), now() + Wild.TAME_RETRY_TICKS);
        nextHuntAt = Math.min(tag.getLong("SylvestriaNextHuntAt"), now() + Wild.HUNT_RETRY_TICKS);
    }

    public Map<String, String> debugDetails() {
        Map<String, String> details = new LinkedHashMap<>(Map.of("phase", phase.name().toLowerCase(Locale.ROOT), "decision", decision,
                "calmTicks", Integer.toString(calmTicks), "feeds", Integer.toString(acceptedFeeds),
                "scares", Integer.toString(scares), "tamingTicksLeft", Long.toString(Math.max(0, sessionDeadline - now())),
                "prey", prey == null ? "none" : prey.getStringUUID(),
                "retreatPathFailures", Integer.toString(failedRetreatPaths)));
        perching.addDebugDetails(details);
        details.put("thrownFoodOffers", Integer.toString(foodOfferings.size()));
        return Map.copyOf(details);
    }

    private long now() {
        return dragon.level().getGameTime();
    }

    private enum Phase {
        IDLE, WATCH, APPROACH, RETREAT, SETTLE, STALK, RUSH, STRIKE, PERCH
    }
}
