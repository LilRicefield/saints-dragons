/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Ground walk-target execution is adapted from SmartBrainLib's
 * MoveToWalkTarget behaviour.
 */
package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.entity.base.DragonLocomotionMode;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import com.leon.saintsdragons.server.ai.navigation.PathNavigateGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class MoveToGroundWalkTargetBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    @Nullable
    private Path path;
    @Nullable
    private BlockPos lastTargetPos;
    private boolean waterHandoffActive;
    private float originalWaterMalus;
    private float originalWaterBorderMalus;
    @Nullable
    private Vec3 resolvedPathTarget;
    private boolean enteringWater;

    public MoveToGroundWalkTargetBehaviour() {
        super(Map.of(
                DragonMemories.CANT_REACH_WALK_TARGET_SINCE, MemoryStatus.REGISTERED,
                DragonMemories.PATH, MemoryStatus.VALUE_ABSENT,
                DragonMemories.WALK_TARGET, MemoryStatus.VALUE_PRESENT
        ));
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        WalkTarget walkTarget = context.memories().get(DragonMemories.WALK_TARGET).orElse(null);
        if (walkTarget == null || !isGroundMovementContext(context)) {
            releaseWaterHandoff(context.dragon());
            context.memories().erase(DragonMemories.WALK_TARGET);
            context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
            return false;
        }

        ensureGroundNavigation(context.dragon());
        configureWaterHandoff(context);
        boolean requiresWaterEntry = requiresWaterEntry(context);
        if ((requiresWaterEntry || !hasReachedTarget(context.dragon(), walkTarget))
                && requestPath(context, walkTarget)) {
            lastTargetPos = walkTarget.getTarget().currentBlockPosition();
            return true;
        }

        if (!requiresWaterEntry && hasReachedTarget(context.dragon(), walkTarget)) {
            releaseWaterHandoff(context.dragon());
            context.memories().erase(DragonMemories.WALK_TARGET);
            context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
        }
        return false;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        if (enteringWater && context.dragon().isInWaterOrBubble()) {
            context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
            return false;
        }
        if (lastTargetPos == null || !isGroundMovementContext(context)) {
            return false;
        }
        WalkTarget walkTarget = context.memories().get(DragonMemories.WALK_TARGET).orElse(null);
        if (context.dragon().getAIMovement().hasFailed()) {
            markCantReach(context);
            return false;
        }
        return context.dragon().getAIMovement().isPathing()
                && walkTarget != null
                && (requiresWaterEntry(context) || !hasReachedTarget(context.dragon(), walkTarget));
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        syncPathMemory(context);
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        syncPathMemory(context);

        WalkTarget walkTarget = context.memories().get(DragonMemories.WALK_TARGET).orElse(null);
        if (lastTargetPos != null && walkTarget != null
                && (requiresWaterEntry(context) || !hasReachedTarget(dragon, walkTarget))
                && requestPath(context, walkTarget)) {
            lastTargetPos = walkTarget.getTarget().currentBlockPosition();
        }

        if (dragon.getAIMovement().hasFailed()) {
            markCantReach(context);
        } else if (path != null && path.canReach()) {
            context.memories().erase(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
        }
        syncPathMemory(context);
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        context.dragon().getAIMovement().stop();
        releaseWaterHandoff(context.dragon());
        context.memories().erase(DragonMemories.WALK_TARGET);
        context.memories().erase(DragonMemories.PATH);
        path = null;
        lastTargetPos = null;
        resolvedPathTarget = null;
        enteringWater = false;
    }

    private boolean requestPath(DragonBrainContext<T> context, WalkTarget walkTarget) {
        T dragon = context.dragon();
        enteringWater = requiresWaterEntry(context);
        if (enteringWater) {
            LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElseThrow();
            resolvedPathTarget = DragonTargetingHelper.movementAnchor(target).position();
            return dragon.getAIMovement().requestTravelMovement(DragonGroundRequest.travel(
                    resolvedPathTarget, true, DragonGroundRequest.Arrival.atPosition(1.0D)));
        }
        resolvedPathTarget = walkTarget.getTarget().currentPosition();
        return dragon.getAIMovement().requestGroundMovement(DragonGroundRequest.travel(
                resolvedPathTarget, !dragon.isStalkingPrey(), DragonGroundRequest.Arrival.within(walkTarget.getCloseEnoughDist())));
    }

    private boolean requiresWaterEntry(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        return (dragon instanceof SemiAquaticDragon && dragon.canSwim()
                || DragonWaterCombatProfile.isFishing(dragon, target))
                && !dragon.isInWaterOrBubble()
                && target != null
                && target.isAlive()
                && DragonTargetingHelper.isMovementAnchorInWater(target);
    }

    private void syncPathMemory(DragonBrainContext<T> context) {
        Path navigationPath = context.dragon().getNavigation().getPath();
        if (path == navigationPath) {
            return;
        }
        path = navigationPath;
        if (path != null) {
            context.memories().set(DragonMemories.PATH, path);
        } else {
            context.memories().erase(DragonMemories.PATH);
        }
    }

    private void markCantReach(DragonBrainContext<T> context) {
        if (context.memories().get(DragonMemories.CANT_REACH_WALK_TARGET_SINCE).isEmpty()) {
            context.memories().set(DragonMemories.CANT_REACH_WALK_TARGET_SINCE, context.gameTime());
        }
    }

    private boolean hasReachedTarget(T dragon, WalkTarget walkTarget) {
        return DragonGroundRequest.Arrival.within(walkTarget.getCloseEnoughDist())
                .reached(dragon.position(), walkTarget.getTarget().currentPosition());
    }

    private boolean isGroundMovementContext(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        return !dragon.isInWaterOrBubble()
                && dragon.getLocomotionMode() == DragonLocomotionMode.GROUND
                && !(dragon instanceof RideableFlyingDragon flyingDragon
                && (flyingDragon.isAerial() || flyingDragon.isAiLandingRecoveryActive()))
                && !context.memories().get(DragonMemories.GROUND_ROUTE_ABANDONED).orElse(false);
    }

    private void ensureGroundNavigation(T dragon) {
        if (dragon instanceof RideableFlyingDragon flyingDragon) {
            flyingDragon.switchToGroundNavigation();
        }
    }

    private void configureWaterHandoff(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        if (!context.memories().has(DragonMemories.ATTACK_TARGET)
                || !(dragon.getNavigation() instanceof PathNavigateGround navigation)) {
            releaseWaterHandoff(dragon);
            return;
        }
        if (waterHandoffActive) {
            return;
        }

        originalWaterMalus = dragon.getPathfindingMalus(BlockPathTypes.WATER);
        originalWaterBorderMalus = dragon.getPathfindingMalus(BlockPathTypes.WATER_BORDER);
        waterHandoffActive = true;
        navigation.setWaterEntryAllowed(true);
        dragon.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        dragon.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0.0F);
    }

    private void releaseWaterHandoff(T dragon) {
        if (!waterHandoffActive) {
            return;
        }
        if (dragon.getNavigation() instanceof PathNavigateGround navigation) {
            navigation.setWaterEntryAllowed(false);
        }
        dragon.setPathfindingMalus(BlockPathTypes.WATER, originalWaterMalus);
        dragon.setPathfindingMalus(BlockPathTypes.WATER_BORDER, originalWaterBorderMalus);
        waterHandoffActive = false;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "path_target", resolvedPathTarget == null ? "none" : resolvedPathTarget.toString(),
                "water_handoff", Boolean.toString(waterHandoffActive),
                "entering_water", Boolean.toString(enteringWater)
        );
    }
}
