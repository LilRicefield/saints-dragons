package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonLocomotionMode;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.dragons.util.DragonBreedingRules;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class DragonBreedBehaviour<T extends DragonEntity> extends DragonBehaviour<T> {
    private static final double CONTACT_BREED_DISTANCE = 2.0D;
    private static final double MAX_CENTER_BREED_DISTANCE_SQR = 16.0D;
    private static final int MIN_COURTSHIP_TICKS = 60;
    private static final int MAX_COURTSHIP_TICKS = 109;
    private static final int MAX_ATTEMPT_TICKS = 300;
    private static final int MIN_RETRY_COOLDOWN_TICKS = 40;
    private static final int MAX_RETRY_COOLDOWN_TICKS = 80;
    private static final int EGG_SEARCH_RADIUS = 4;
    private static final int EGG_SEARCH_DEPTH = 8;

    protected final double speedModifier;
    private final Class<T> partnerClass;
    private final double partnerRange;
    private final double breedDistanceSqr;
    @Nullable
    protected T partner;
    protected int loveTime;
    private boolean suspendedSitCommand;
    private int landingRetryTicks;
    private boolean movementIssued;
    private boolean coordinator;
    private long courtshipStartedAt;
    private long spawnEggAt;
    private long attemptEndsAt;
    private String startState = "not_checked";
    private String mateState = "not_checked";
    private int nearbyCandidates;
    private double nearestCandidateDistance = -1.0D;

    public DragonBreedBehaviour(double speedModifier,
                                Class<T> partnerClass,
                                double partnerRange,
                                double breedDistanceSqr) {
        this.speedModifier = speedModifier;
        this.partnerClass = partnerClass;
        this.partnerRange = partnerRange;
        this.breedDistanceSqr = breedDistanceSqr;
    }

    @Override
    public boolean canYieldTo(DragonBrainContext<T> context, DragonBehaviourInterruption interruption) {
        return interruption == DragonBehaviourInterruption.WATER_ESCAPE
                && !context.dragon().canSwim();
    }

    @Override
    public float idleDesire(DragonBrainContext<T> context) {
        return 0.88F;
    }

    @Override
    protected @Nullable String idleRejection(DragonBrainContext<T> context) {
        return breedingRejection(context.dragon());
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        String rejection = idleRejection(context);
        if (rejection != null) {
            startState = rejection;
            partner = null;
            return false;
        }
        startState = "eligible";
        partner = reservedMate(dragon);
        if (partner == null) {
            releaseReservation(dragon);
            partner = findMate(context.level(), dragon);
        }
        if (partner == null) {
            startState = "no_eligible_mate";
        }
        return partner != null;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return partner != null && partner.isAlive() && partner.isInLove()
                && partner.level() == context.level()
                && breedingAllowed(partner)
                && breedingAllowed(context.dragon())
                && !context.dragon().isOrderedToSit()
                && reciprocalReservation(context.dragon(), partner)
                && context.gameTime() <= attemptEndsAt
                && !(movementIssued
                && context.dragon() instanceof RideableDragonBase rideable
                && rideable.getAIMovement().hasFailed());
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        reservePair(dragon, partner);
        suspendedSitCommand = dragon.isOrderedToSit() && dragon.getCommand() == 1;
        if (suspendedSitCommand) {
            dragon.setOrderedToSit(false);
            dragon.setInSittingPose(false);
        }
        movementIssued = false;
        landingRetryTicks = 0;
        courtshipStartedAt = context.gameTime();
        attemptEndsAt = courtshipStartedAt + MAX_ATTEMPT_TICKS;
        coordinator = partner != null && dragon.getUUID().compareTo(partner.getUUID()) < 0;
        spawnEggAt = coordinator
                ? courtshipStartedAt + MIN_COURTSHIP_TICKS
                + dragon.getRandom().nextInt(MAX_COURTSHIP_TICKS - MIN_COURTSHIP_TICKS + 1)
                : Long.MAX_VALUE;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (partner == null) {
            return;
        }
        dragon.getLookControl().setLookAt(partner, 10.0F, dragon.getMaxHeadXRot());
        if (suspendedSitCommand && dragon.isInRestState()) return;
        boolean close = closeEnough(dragon);
        if (close && dragon instanceof RideableDragonBase rideable && rideable.isAerial()) {
            if (landingRetryTicks > 0) {
                landingRetryTicks--;
            }
            if (!rideable.getAIMovement().isPathing() && landingRetryTicks <= 0) {
                movementIssued = rideable.getAIMovement().requestGroundTransition(partner, speedModifier)
                        || movementIssued;
                landingRetryTicks = 20;
            }
        } else if (close) {
            stopMovement(dragon);
        } else {
            double speed = speedModifier;
            if (dragon instanceof RideableDragonBase rideable) {
                if (dragon.getLocomotionMode() == DragonLocomotionMode.WATER
                        && dragon instanceof SemiAquaticDragon swimmer) {
                    speed *= swimmer.getSwimSpeed();
                }
                boolean accepted = dragon.getLocomotionMode() == DragonLocomotionMode.GROUND
                        ? rideable.getAIMovement().requestGroundMovement(DragonGroundRequest.travel(
                                partner.position(), false, DragonGroundRequest.Arrival.within(
                                        Math.sqrt(Math.min(breedDistanceSqr, MAX_CENTER_BREED_DISTANCE_SQR)))))
                        : rideable.getAIMovement().setWaypoint(partner, speed, false);
                movementIssued = accepted || movementIssued;
            } else {
                movementIssued = dragon.getNavigation().moveTo(partner, speed) || movementIssued;
            }
        }
        loveTime = (int)Math.min(Integer.MAX_VALUE, context.gameTime() - courtshipStartedAt);
        if (coordinator && context.gameTime() >= spawnEggAt && close && readyToBreed(dragon)) {
            breed(context.level(), dragon);
        }
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        boolean reciprocal = partner != null && reciprocalReservation(dragon, partner);
        releaseReservation(dragon);
        stopMovement(dragon);
        if (reciprocal) {
            stopMovement(partner);
        }
        if (suspendedSitCommand && dragon.getCommand() == 1) {
            dragon.setOrderedToSit(true);
        }
        suspendedSitCommand = false;
        landingRetryTicks = 0;
        movementIssued = false;
        coordinator = false;
        courtshipStartedAt = 0L;
        spawnEggAt = 0L;
        attemptEndsAt = 0L;
        partner = null;
        loveTime = 0;
    }

    @Override
    protected int cooldownForTicks(DragonBrainContext<T> context) {
        return MIN_RETRY_COOLDOWN_TICKS
                + context.dragon().getRandom().nextInt(MAX_RETRY_COOLDOWN_TICKS - MIN_RETRY_COOLDOWN_TICKS + 1);
    }

    protected boolean breedingAllowed(T dragon) {
        return breedingRejection(dragon) == null;
    }

    protected @Nullable String breedingRejection(T dragon) {
        if (!DragonBreedingRules.isEnabled()) return "breeding_disabled";
        if (!dragon.isVariantBreedable()) return "variant_not_breedable";
        if (!dragon.isTame()) return "not_tamed";
        if (!dragon.isInLove()) return "not_in_love";
        if (!dragon.isValidBreedingLocation(dragon.blockPosition())) return "wrong_location";
        return dragon.isInWaterOrBubble() && !canBreedInWater(dragon) ? "wrong_medium" : null;
    }

    protected boolean canBreedInWater(T dragon) {
        return false;
    }

    protected boolean readyToBreed(T dragon) {
        if (partner == null) {
            return false;
        }
        if (dragon instanceof RideableDragonBase rideable && rideable.isAerial()) {
            return false;
        }
        return !(partner instanceof RideableDragonBase rideablePartner) || !rideablePartner.isAerial();
    }

    @Nullable
    protected T findMate(ServerLevel level, T dragon) {
        List<T> candidates = dragon.getBrainUtilities().nearby().find(level,
                partnerClass,
                dragon.getBoundingBox().inflate(partnerRange),
                candidate -> candidate != dragon && candidate.isAlive()
        );
        nearbyCandidates = candidates.size();
        nearestCandidateDistance = -1.0D;
        mateState = candidates.isEmpty() ? "none_in_range" : "no_eligible_mate";
        T closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (T candidate : candidates) {
            double distance = dragon.distanceToSqr(candidate);
            double candidateDistance = Math.sqrt(distance);
            if (nearestCandidateDistance < 0.0D || candidateDistance < nearestCandidateDistance) {
                nearestCandidateDistance = candidateDistance;
                mateState = mateRejection(dragon, candidate);
            }
            AgeableMob reservation = candidate.getBrain()
                    .getMemory(DragonMemories.BREED_TARGET)
                    .orElse(null);
            boolean available = reservation == null || reservation == dragon;
            if (available && dragon.canMate(candidate) && breedingAllowed(candidate)) {
                if (distance < closestDistance) {
                    closest = candidate;
                    closestDistance = distance;
                    mateState = "eligible";
                }
            }
        }
        return closest;
    }

    @Nullable
    private T reservedMate(T dragon) {
        AgeableMob reserved = dragon.getBrain()
                .getMemory(DragonMemories.BREED_TARGET)
                .orElse(null);
        if (!partnerClass.isInstance(reserved)) {
            return null;
        }
        T candidate = partnerClass.cast(reserved);
        return candidate != dragon
                && candidate.isAlive()
                && candidate.level() == dragon.level()
                && dragon.canMate(candidate)
                && breedingAllowed(candidate)
                && reciprocalReservation(dragon, candidate)
                ? candidate
                : null;
    }

    private void reservePair(T dragon, @Nullable T mate) {
        if (mate == null) {
            return;
        }
        dragon.getBrain().setMemory(DragonMemories.BREED_TARGET, mate);
        mate.getBrain().setMemory(DragonMemories.BREED_TARGET, dragon);
    }

    private boolean reciprocalReservation(T dragon, T mate) {
        return dragon.getBrain()
                .getMemory(DragonMemories.BREED_TARGET)
                .filter(target -> target == mate)
                .isPresent()
                && mate.getBrain()
                .getMemory(DragonMemories.BREED_TARGET)
                .filter(target -> target == dragon)
                .isPresent();
    }

    static void releaseReservation(DragonEntity dragon) {
        AgeableMob mate = dragon.getBrain()
                .getMemory(DragonMemories.BREED_TARGET)
                .orElse(null);
        dragon.getBrain().eraseMemory(DragonMemories.BREED_TARGET);
        if (mate != null && mate.getBrain()
                .getMemory(DragonMemories.BREED_TARGET)
                .filter(target -> target == dragon)
                .isPresent()) {
            mate.getBrain().eraseMemory(DragonMemories.BREED_TARGET);
        }
    }

    private String mateRejection(T dragon, T candidate) {
        if (!candidate.isTame()) {
            return "mate_not_tamed";
        }
        if (!candidate.isInLove()) {
            return "mate_not_in_love";
        }
        if (candidate.isBaby()) {
            return "mate_is_baby";
        }
        if (candidate.getAge() != 0) {
            return "mate_age=" + candidate.getAge();
        }
        if (dragon.isFemale() == candidate.isFemale()) {
            return "same_sex";
        }
        if (!breedingAllowed(candidate)) {
            return "mate_ineligible";
        }
        if (!dragon.canMate(candidate)) {
            return "can_mate_false";
        }
        return "eligible";
    }

    protected boolean closeEnough(T dragon) {
        if (partner == null) {
            return false;
        }
        if (dragon.distanceToSqr(partner) <= Math.min(breedDistanceSqr, MAX_CENTER_BREED_DISTANCE_SQR)) {
            return true;
        }
        return dragon.getBoundingBox().inflate(CONTACT_BREED_DISTANCE, 0.5D, CONTACT_BREED_DISTANCE)
                .intersects(partner.getBoundingBox());
    }

    protected static @Nullable ServerPlayer breedingPlayer(DragonEntity dragon, DragonEntity partner) {
        ServerPlayer player = dragon.getLoveCause();
        return player != null ? player : partner.getLoveCause();
    }

    protected static void awardBreeding(@Nullable ServerPlayer player, DragonEntity dragon,
                                        DragonEntity partner, @Nullable AgeableMob baby) {
        if (player == null) return;
        player.awardStat(Stats.ANIMALS_BRED);
        CriteriaTriggers.BRED_ANIMALS.trigger(player, dragon, partner, baby);
        DragonAdvancements.A_GROWING_FAMILY.award(player);
    }

    protected void breed(ServerLevel level, T dragon) {
        if (partner == null || !dragon.canBreedHere() || !partner.canBreedHere()) {
            return;
        }
        if (!DragonBreedingRules.isEnabled()) {
            dragon.resetLove();
            partner.resetLove();
            return;
        }
        T female = dragon.isFemale() ? dragon : partner;
        T male = dragon.isFemale() ? partner : dragon;
        BlockPos eggPos = findEggLayingPosition(level, female);
        BlockState eggState = female.getEggBlockState();
        if (eggPos == null || eggState == null) {
            return;
        }
        ServerPlayer player = breedingPlayer(dragon, partner);
        if (eggState.hasProperty(BlockStateProperties.WATERLOGGED)) {
            eggState = eggState.setValue(BlockStateProperties.WATERLOGGED,
                    level.getFluidState(eggPos).getType() == Fluids.WATER);
        }
        if (!level.setBlock(eggPos, eggState, 3)) return;
        dragon.resetLove();
        partner.resetLove();
        if (dragon.getAge() == 0) dragon.setAge(6000);
        if (partner.getAge() == 0) partner.setAge(6000);
        BlockEntity blockEntity = level.getBlockEntity(eggPos);
        if (blockEntity != null) {
            female.configureEggBlockEntity(blockEntity, male);
        }
        level.playSound(null, eggPos, SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.8F, 1.0F);
        level.broadcastEntityEvent(female, (byte)18);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(new ExperienceOrb(level, female.getX(), female.getY(), female.getZ(),
                    dragon.getRandom().nextInt(7) + 1));
        }
        awardBreeding(player, dragon, partner, null);
        stopMovement(female);
        stopMovement(male);
    }

    @Nullable
    protected BlockPos findEggLayingPosition(ServerLevel level, T female) {
        BlockPos midpoint = partner == null ? female.blockPosition() : BlockPos.containing(
                (female.getX() + partner.getX()) * 0.5D,
                Math.min(female.getY(), partner.getY()),
                (female.getZ() + partner.getZ()) * 0.5D);
        BlockPos result = findNearestEggPosition(level, female, midpoint);
        return result != null ? result : findNearestEggPosition(level, female, female.blockPosition());
    }

    @Nullable
    private BlockPos findNearestEggPosition(ServerLevel level, T female, BlockPos center) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int radius = 0; radius <= EGG_SEARCH_RADIUS; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (radius > 0 && Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    BlockPos egg = findEggPositionInColumn(level, center.offset(x, 0, z));
                    if (egg == null || !female.isValidBreedingLocation(egg)) continue;
                    double distance = egg.distSqr(center);
                    if (distance < bestDistance) {
                        best = egg;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    @Nullable
    private BlockPos findEggPositionInColumn(ServerLevel level, BlockPos position) {
        for (int depth = 0; depth <= EGG_SEARCH_DEPTH; depth++) {
            BlockPos check = position.below(depth);
            BlockState ground = level.getBlockState(check);
            if (ground.isAir() || ground.is(Blocks.SNOW)) continue;
            if (!ground.isSolidRender(level, check) && !ground.is(BlockTags.ICE)) continue;

            BlockPos egg = check.above();
            BlockState space = level.getBlockState(egg);
            if (space.isAir() || space.is(Blocks.SNOW)) return egg;
        }
        return null;
    }

    protected void stopMovement(DragonEntity dragon) {
        if (dragon instanceof RideableDragonBase rideable) {
            rideable.getAIMovement().stop();
            rideable.setGroundMoveStateFromAI(0);
            rideable.setRunning(false);
        } else {
            dragon.getNavigation().stop();
        }
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "partner", partner == null ? "none" : partner.getName().getString(),
                "love_time", Integer.toString(loveTime),
                "start_state", startState,
                "mate_state", mateState,
                "nearby_candidates", Integer.toString(nearbyCandidates),
                "nearest_candidate_distance", nearestCandidateDistance < 0.0D
                        ? "none"
                        : Double.toString(nearestCandidateDistance)
        );
    }
}
