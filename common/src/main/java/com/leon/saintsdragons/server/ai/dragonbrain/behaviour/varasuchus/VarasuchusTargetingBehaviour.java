package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.varasuchus;

import com.leon.saintsdragons.common.config.dragon.profile.VarasuchusStatProfile;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonHuntAndEatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFindFoodBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonTargetingBehaviour;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import net.minecraft.server.level.ServerLevel;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class VarasuchusTargetingBehaviour extends DragonTargetingBehaviour<Varasuchus> {
    private static final double BABY_PROTECTION_RANGE = VarasuchusStatProfile.TargetingBehaviour.BABY_PROTECTION_RANGE;
    private static final double COMMITTED_RETENTION_MULTIPLIER = VarasuchusStatProfile.TargetingBehaviour.COMMITTED_RETENTION_MULTIPLIER;

    private int roostPollCooldown;
    private int playerPollCooldown;
    private int raidPollCooldown;
    private int huntPollCooldown;
    private boolean protectingBabies;
    private boolean defendingRoost;

    @Nullable
    @Override
    protected TargetChoice findPriorityTarget(DragonBrainContext<Varasuchus> context) {
        Varasuchus dragon = context.dragon();

        if (dragon.shouldSuspendRoostWandering()) {
            protectingBabies = false;
            TargetChoice retaliation = pollRetaliation(dragon, Source.RETALIATION.priority);
            if (retaliation != null) {
                return retaliation;
            }
            Player intruder = pollRoostIntruder(context.level(), dragon);
            if (intruder != null) {
                return choice(intruder, Source.ROOST_DEFENSE);
            }
            return null;
        }

        TargetChoice ownerDefense = pollOwnerDefense(dragon, Source.OWNER_HURT.priority, Source.OWNER_ATTACKED.priority);
        if (ownerDefense != null) {
            return ownerDefense;
        }

        List<Varasuchus> babies = protectableBabies(dragon);
        protectingBabies = dragon.isWildAggressionEnabled() && !babies.isEmpty();
        if (protectingBabies) {
            LivingEntity threat = newestBabyThreat(dragon, babies);
            if (threat != null) {
                return choice(threat, Source.PROTECT_BABY);
            }
        }

        TargetChoice retaliation = pollRetaliation(dragon, Source.RETALIATION.priority);
        if (retaliation != null) {
            return retaliation;
        }

        Player intruder = pollRoostIntruder(context.level(), dragon);
        if (intruder != null) {
            return choice(intruder, Source.ROOST_DEFENSE);
        }
        if (protectingBabies) {
            return null;
        }

        if (playerPollCooldown-- <= 0) {
            playerPollCooldown = 10;
            if (dragon.isWildAggressionEnabled() && dragon.hasNearbyWildBaby()) {
                Player player = nearest(context.level(), dragon, Player.class,
                        candidate -> !candidate.isCreative() && !candidate.isSpectator());
                if (player != null) {
                    return choice(player, Source.NEARBY_BABY_PLAYER);
                }
            }
        }

        if (raidPollCooldown-- <= 0) {
            raidPollCooldown = 10;
            Raider raider = nearest(context.level(), dragon, Raider.class,
                    DragonTargetingHelper::isActiveRaidTarget);
            if (raider != null) {
                return choice(raider, Source.RAID_DEFENSE);
            }
        }

        if (huntPollCooldown-- <= 0) {
            huntPollCooldown = 10;
            if (DragonHuntAndEatBehaviour.shouldAcquirePrey(dragon)) {
                LivingEntity prey = DragonFindFoodBehaviour.huntCandidate(
                        dragon, ModTags.EntityTypes.VARASUCHUS_HUNT_PREY);
                if (prey != null) {
                    return choice(prey, Source.HUNT);
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canAcquireTargets(Varasuchus dragon) {
        return dragon.isAlive()
                && !dragon.isDying()
                && !dragon.isBaby()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked();
    }

    @Override
    protected boolean isUsableTarget(Varasuchus dragon, @Nullable LivingEntity target) {
        return super.isUsableTarget(dragon, target)
                && (!dragon.hasRoostTerritory() || dragon.isWithinRoostTerritory(target.position()));
    }

    @Override
    protected boolean canInvestigateAttacker(Varasuchus dragon, LivingEntity attacker, DragonSensoryObservation lead) {
        return super.isUsableTarget(dragon, attacker)
                && (!dragon.hasRoostTerritory() || dragon.isWithinRoostTerritory(lead.position()));
    }

    @Override
    protected boolean canRetainTarget(Varasuchus dragon, LivingEntity target, String source) {
        if (Source.HUNT.debugName.equals(source)
                && !DragonHuntAndEatBehaviour.shouldRetainHuntTarget(dragon)) {
            return false;
        }
        if (Source.ROOST_DEFENSE.debugName.equals(source)
                && (!dragon.isWildAggressionEnabled()
                || !(dragon.getCombatTargetSource() instanceof Player player)
                || player.isCreative()
                || player.isSpectator()
                || !dragon.isInsideRoostStructure(target.position()))) {
            return false;
        }
        if (dragon.shouldSuspendRoostWandering()
                && !Source.ROOST_DEFENSE.debugName.equals(source)
                && (!Source.RETALIATION.debugName.equals(source)
                || !isRecentAttacker(dragon, target))) {
            return false;
        }
        double range = Math.max(16.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        if (Source.RETALIATION.debugName.equals(source)
                || Source.OWNER_HURT.debugName.equals(source)
                || Source.OWNER_ATTACKED.debugName.equals(source)
                || dragon.isInWaterOrBubble() && target.isInWaterOrBubble()) {
            range *= COMMITTED_RETENTION_MULTIPLIER;
        }
        return dragon.distanceToSqr(target) <= range * range;
    }

    @Override
    protected boolean suppressesTargetRetention(DragonBrainContext<Varasuchus> context) {
        return protectingBabies && !defendingRoost;
    }

    @Override
    protected void prepareTargetChange(Varasuchus dragon,
                                       @Nullable LivingEntity oldTarget,
                                       LivingEntity newTarget,
                                       String oldSource,
                                       String newSource) {
        if (Source.NEARBY_BABY_PLAYER.debugName.equals(newSource)) {
            dragon.markBabyProtectionAggroTarget(newTarget);
        } else {
            dragon.clearBabyProtectionAggroTarget();
        }
    }

    @Override
    protected void targetChanged(Varasuchus dragon,
                                 @Nullable LivingEntity oldTarget,
                                 LivingEntity newTarget,
                                 String oldSource,
                                 String newSource) {
        defendingRoost = Source.ROOST_DEFENSE.debugName.equals(newSource);
        if (Source.HUNT.debugName.equals(oldSource)
                && (oldTarget != newTarget || !Source.HUNT.debugName.equals(newSource))) {
            dragon.clearPassiveHuntTarget();
        }
        if (Source.HUNT.debugName.equals(newSource)
                && DragonTargetingHelper.isPassivePreyType(newTarget)) {
            dragon.markPassiveHuntTarget(newTarget);
        }
    }

    @Override
    protected void targetCleared(Varasuchus dragon,
                                 @Nullable LivingEntity oldTarget,
                                 String oldSource) {
        defendingRoost = false;
        if (Source.HUNT.debugName.equals(oldSource)) {
            dragon.clearPassiveHuntTarget();
        }
        dragon.clearBabyProtectionAggroTarget();
    }

    @Override
    protected Map<String, String> additionalDebugDetails() {
        return Map.of(
                "protecting_babies", Boolean.toString(protectingBabies),
                "defending_roost", Boolean.toString(defendingRoost)
        );
    }

    private List<Varasuchus> protectableBabies(Varasuchus dragon) {
        if (dragon.isBaby() || !dragon.isFemale()) {
            return List.of();
        }
        return dragon.level().getEntitiesOfClass(
                Varasuchus.class,
                dragon.getBoundingBox().inflate(BABY_PROTECTION_RANGE),
                baby -> baby.isBaby() && baby.isAlive() && assignedTo(dragon, baby)
        );
    }

    private boolean assignedTo(Varasuchus mother, Varasuchus baby) {
        UUID assigned = baby.getAssignedParentUuid();
        if (assigned != null) {
            return mother.getUUID().equals(assigned);
        }
        Varasuchus nearest = baby.level().getEntitiesOfClass(
                        Varasuchus.class,
                        baby.getBoundingBox().inflate(12.0D, 6.0D, 12.0D),
                        adult -> !adult.isBaby() && adult.isAlive() && adult.isFemale())
                .stream()
                .min(Comparator.comparingDouble(baby::distanceToSqr))
                .orElse(null);
        if (nearest != null) {
            baby.setAssignedParentUuid(nearest.getUUID());
        }
        return nearest == mother;
    }

    @Nullable
    private LivingEntity newestBabyThreat(Varasuchus dragon, List<Varasuchus> babies) {
        LivingEntity newest = null;
        int newestTimestamp = Integer.MIN_VALUE;
        for (Varasuchus baby : babies) {
            LivingEntity threat = baby.getLastDamager();
            int timestamp = baby.getLastDamagerTimestamp();
            if (threat == null) {
                threat = baby.getLastHurtByMob();
                timestamp = baby.getLastHurtByMobTimestamp();
            }
            if (threat != null
                    && timestamp > newestTimestamp
                    && !(threat instanceof Varasuchus)
                    && threat != dragon.getOwner()
                    && dragon.distanceToSqr(threat) <= BABY_PROTECTION_RANGE * BABY_PROTECTION_RANGE
                    && isUsableTarget(dragon, threat)) {
                newest = threat;
                newestTimestamp = timestamp;
            }
        }
        return newest;
    }

    @Override
    protected boolean canReactToRetaliation(Varasuchus dragon, @Nullable LivingEntity attacker, int timestamp) {
        return !dragon.shouldSuspendRoostWandering() || isRecentAttacker(dragon, attacker);
    }

    private boolean isRecentAttacker(Varasuchus dragon, @Nullable LivingEntity target) {
        if (target == null) return false;
        LivingEntity attacker = target == dragon.getTarget() ? dragon.getCombatTargetSource() : target;
        if (attacker == null) return false;
        int attackTimestamp = dragon.getLastHurtByMobTimestamp();
        if (dragon.getLastHurtByMob() != attacker) {
            var encounter = dragon.getEncounters().get(attacker.getUUID(), dragon.level().getGameTime());
            if (encounter == null || encounter.hurtTick() < 0) return false;
            attackTimestamp = encounter.hurtTick();
        }
        int age = dragon.tickCount - attackTimestamp;
        return age >= 0 && age < 20 * 30;
    }

    @Nullable
    private Player pollRoostIntruder(ServerLevel level, Varasuchus dragon) {
        if (roostPollCooldown-- > 0
                || !dragon.isWildAggressionEnabled()
                || !dragon.hasRoostTerritory()) {
            return null;
        }
        roostPollCooldown = 10;
        return nearest(level, dragon, Player.class,
                candidate -> !candidate.isCreative()
                        && !candidate.isSpectator()
                        && dragon.isInsideRoostStructure(candidate.position()));
    }

    @Nullable
    private <E extends LivingEntity> E nearest(ServerLevel level,
                                                Varasuchus dragon,
                                                Class<E> type,
                                                Predicate<E> predicate) {
        return dragon.getVision().nearest(type, predicate);
    }

    private TargetChoice choice(LivingEntity target, Source source) {
        return targetChoice(target, source.debugName, source.priority);
    }

    private enum Source {
        OWNER_HURT("owner_hurt", 0),
        OWNER_ATTACKED("owner_attacked", 1),
        PROTECT_BABY("protect_baby", 2),
        RETALIATION("retaliation", 3),
        ROOST_DEFENSE("roost_defense", 4),
        NEARBY_BABY_PLAYER("nearby_baby_player", 5),
        RAID_DEFENSE("raid_defense", 6),
        HUNT("hunt", 7);

        private final String debugName;
        private final int priority;

        Source(String debugName, int priority) {
            this.debugName = debugName;
            this.priority = priority;
        }
    }
}
