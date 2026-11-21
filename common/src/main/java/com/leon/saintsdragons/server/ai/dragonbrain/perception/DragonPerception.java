package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatFlightState;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.part.DragonPartProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class DragonPerception {
    private static final int SIGHT_INTERRUPTION_TICKS = 8;
    private static final int FLIGHT_MANEUVER_SIGHT_TICKS = 100;
    private static final int FELT_TICKS = 30;
    private static final double FELT_REACH = 3.0D;
    private static final long HEARD_CLOSE_TICKS = 10L;
    private static final double HEARD_CLOSE_REACH = 4.0D;

    private DragonPerception() {
    }

    public static @Nullable LivingEntity refreshTargetVisibility(Brain<?> brain,
                                                                 DragonEntity dragon,
                                                                 long gameTime) {
        LivingEntity target = brain.getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        if (!DragonTargetLifecycle.isValidTarget(dragon, target)) {
            DragonTargetLifecycle.clearPerceptionMemories(brain);
            if (target != null) {
                DragonSensoryObservation investigation = brain
                        .getMemory(DragonMemories.INVESTIGATION_TARGET)
                        .orElse(null);
                if (investigation != null && target.getUUID().equals(investigation.sourceUuid())) {
                    brain.eraseMemory(DragonMemories.INVESTIGATION_TARGET);
                }
                if (target.isAlive()) {
                    DragonTargetMemory.markLost(brain, gameTime);
                } else {
                    DragonTargetMemory.forget(brain);
                }
            }
            return null;
        }

        boolean visible = dragon.getVision().canSee(target) || feelsAttacker(dragon, target);
        brain.setMemoryWithExpiry(DragonMemories.TARGET_VISIBLE, visible, 3L);
        if (visible) {
            dragon.getImpressions().noteCombatContact(target, gameTime);
            LivingEntity opponent = dragon.getCombatTargetSource();
            if (opponent != null && opponent != target && dragon.getVision().recognizes(opponent)) {
                dragon.getImpressions().noteCombatContact(opponent, gameTime);
            }
            DragonTargetMemory.observeVisible(brain, target, gameTime);
            brain.setMemoryWithExpiry(DragonMemories.RECENT_TARGET_SIGHT, true, SIGHT_INTERRUPTION_TICKS);
            brain.eraseMemory(DragonMemories.INVESTIGATION_TARGET);
            DragonPerceptionProfile profile = DragonPerceptionProfile.forDragon(dragon);
            WalkTarget walking = brain.getMemory(DragonMemories.WALK_TARGET)
                    .orElse(brain.getMemory(DragonMemories.LAST_SEEN_WALK_TARGET).orElse(null));
            float chaseSpeed = walking == null ? 1.25F : walking.getSpeedModifier();
            // A fixed position and speed, never an EntityTracker that follows a hidden target.
            brain.setMemoryWithExpiry(DragonMemories.LAST_SEEN_WALK_TARGET,
                    new WalkTarget(DragonTargetingHelper.movementAnchor(target).position(), chaseSpeed, 1),
                    profile.targetMemoryTicks());
            brain.setMemoryWithExpiry(
                    DragonMemories.LAST_SEEN_TARGET,
                    new DragonSensoryObservation(
                            target.getBoundingBox().getCenter(),
                            target.getUUID(),
                            DragonSensoryObservation.Kind.SIGHT,
                            1.0F,
                            gameTime
                    ),
                    profile.targetMemoryTicks()
            );
        } else {
            DragonTargetMemory.markLost(brain, gameTime);
            DragonCombatFlightState flight = DragonCombatFlightState.get(dragon);
            DragonSensoryObservation lastSeen = brain.getMemory(DragonMemories.LAST_SEEN_TARGET).orElse(null);
            if (flight != null && flight.hasCommittedManeuver() && lastSeen != null
                    && target.getUUID().equals(lastSeen.sourceUuid())
                    && gameTime - lastSeen.observedAt() <= FLIGHT_MANEUVER_SIGHT_TICKS) {
                brain.setMemoryWithExpiry(DragonMemories.RECENT_TARGET_SIGHT, true, 2L);
            }
        }
        if (!visible && isSightInterruption(brain) && brain.getActiveActivities().contains(Activity.FIGHT)
                && !dragon.isAerial() && !dragon.isInWaterOrBubble()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked()
                && (brain.hasMemoryValue(DragonMemories.WALK_TARGET) || dragon.getActiveAbility() == null)) {
            brain.getMemory(DragonMemories.LAST_SEEN_WALK_TARGET)
                    .ifPresent(walking -> brain.setMemory(DragonMemories.WALK_TARGET, walking));
        }
        return target;
    }

    public static @Nullable String closeSense(DragonEntity dragon, LivingEntity target, long gameTime) {
        AABB body = dragon.getBoundingBox();
        if (feelsAttacker(dragon, target)) {
            return "felt";
        }
        DragonSoundTrack track = DragonAwarenessMemory.get(dragon).soundTrack(target.getUUID(), gameTime);
        return track != null && gameTime - track.updatedAt() <= HEARD_CLOSE_TICKS
                && body.inflate(HEARD_CLOSE_REACH).contains(track.estimate()) ? "heard" : null;
    }

    public static boolean feelsAttacker(DragonEntity dragon, LivingEntity target) {
        if (dragon.getLastHurtByMob() != target || dragon.tickCount - dragon.getLastHurtByMobTimestamp() > FELT_TICKS) {
            return false;
        }
        DragonEncounterMemory.Encounter encounter = dragon.getEncounters().get(target.getUUID(), dragon.level().getGameTime());
        return encounter != null && encounter.hurtTick() >= 0 && !encounter.projectile() && withinContactReach(dragon, target)
                && (dragon.tickCount - encounter.hurtTick() <= 1 || dragon.hasLineOfSight(target));
    }

    private static boolean withinContactReach(DragonEntity dragon, LivingEntity target) {
        AABB targetBounds = target.getBoundingBox();
        if (dragon.getBoundingBox().inflate(FELT_REACH).intersects(targetBounds)) return true;
        if (dragon instanceof DragonPartProvider multipart) {
            for (Entity part : multipart.dragonParts()) {
                if (part == null || part.isRemoved() || part.level() != dragon.level()) continue;
                AABB bounds = part.getBoundingBox();
                if (bounds.getXsize() > 0.0D && bounds.getYsize() > 0.0D && bounds.getZsize() > 0.0D
                        && bounds.inflate(FELT_REACH).intersects(targetBounds)) return true;
            }
        }
        return false;
    }

    public static boolean isSightInterruption(Brain<?> brain) {
        return brain.hasMemoryValue(DragonMemories.ATTACK_TARGET)
                && !brain.getMemory(DragonMemories.TARGET_VISIBLE).orElse(true)
                && brain.getMemory(DragonMemories.RECENT_TARGET_SIGHT).orElse(false)
                && !brain.hasMemoryValue(DragonMemories.RESCUE_TARGET)
                && !brain.hasMemoryValue(DragonMemories.INTERCEPT_PROJECTILE);
    }
}
