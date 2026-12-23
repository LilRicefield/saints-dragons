package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncSwimController;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.FluidTags;

import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleBiFunction;

public class AsyncWaterChaseTargetBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final int FLOOR_SEARCH_DEPTH = 16;

    private final ToDoubleBiFunction<T, LivingEntity> speedModifier;
    private final BiPredicate<T, LivingEntity> movementLocked;
    private final BiFunction<T, LivingEntity, Vec3> destination;
    private final float turnSpeed;
    private boolean leavingWater;

    public AsyncWaterChaseTargetBehaviour(double speedModifier, float turnSpeed) {
        this((dragon, target) -> speedModifier, turnSpeed, (dragon, target) -> false);
    }

    public AsyncWaterChaseTargetBehaviour(ToDoubleBiFunction<T, LivingEntity> speedModifier,
                                          float turnSpeed) {
        this(speedModifier, turnSpeed, (dragon, target) -> false);
    }

    public AsyncWaterChaseTargetBehaviour(ToDoubleBiFunction<T, LivingEntity> speedModifier,
                                          float turnSpeed,
                                          BiPredicate<T, LivingEntity> movementLocked) {
        this(speedModifier, turnSpeed, movementLocked,
                (dragon, target) -> DragonTargetingHelper.movementAnchor(target).getBoundingBox().getCenter());
    }

    public AsyncWaterChaseTargetBehaviour(ToDoubleBiFunction<T, LivingEntity> speedModifier,
                                          float turnSpeed,
                                          BiPredicate<T, LivingEntity> movementLocked,
                                          BiFunction<T, LivingEntity, Vec3> destination) {
        super(Map.of(DragonMemories.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT));
        this.speedModifier = speedModifier;
        this.turnSpeed = turnSpeed;
        this.movementLocked = movementLocked;
        this.destination = destination;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        return isWaterCombatContext(context);
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        return isWaterCombatContext(context);
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        leavingWater = false;
        if (!context.dragon().getAIMovement().beginSwimMovement()) return;
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null) {
            return;
        }

        AsyncSwimController controller = dragon.getAiSwimController();
        if (context.memories().has(DragonMemories.MOVEMENT_INTENT)) {
            return;
        }
        if (movementLocked.test(dragon, target)) {
            if (leavingWater) dragon.getAIMovement().beginSwimMovement();
            controller.pause();
            return;
        }
        Entity movementAnchor = DragonTargetingHelper.movementAnchor(target);
        if (leavingWater && isOverWater(movementAnchor)) {
            leavingWater = false;
            dragon.getAIMovement().beginSwimMovement();
        }
        if (leavingWater) {
            context.memories().erase(DragonMemories.WALK_TARGET);
            boolean travelling = dragon.getAIMovement().requestTravelMovement(DragonGroundRequest.travel(
                    movementAnchor.position(), true, DragonGroundRequest.Arrival.atPosition(1.0D)));
            if (travelling || !dragon.isInWaterOrBubble()) return;
        }
        Vec3 targetPosition = destination.apply(dragon, target);
        double speed = speedModifier.applyAsDouble(dragon, target);
        if (dragon instanceof SemiAquaticDragon swimmer) {
            speed *= swimmer.getSwimSpeed();
        }
        if (dragon.distanceToSqr(movementAnchor) > 225.0D) {
            speed *= 1.5D;
        }
        controller.trackTarget(targetPosition, speed, turnSpeed);
        controller.serverTick();
        if (!leavingWater) {
            leavingWater = (dragon.horizontalCollision || !controller.hasRouteOrSearch() || controller.failedSearches() > 0)
                    && !isOverWater(movementAnchor);
        }
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        if (leavingWater) context.dragon().getAIMovement().stop();
        leavingWater = false;
        context.dragon().getAiSwimController().stop();
    }

    private boolean isWaterCombatContext(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity target = context.memories().get(DragonMemories.ATTACK_TARGET).orElse(null);
        return (dragon.isInWaterOrBubble() || leavingWater && !dragon.onGround())
                && !dragon.isAerial()
                && !DragonWaterCombatProfile.avoidsSwimming(dragon)
                && !dragon.isVehicle()
                && target != null
                && dragon.isTargetValid(target);
    }

    private static boolean isOverWater(Entity anchor) {
        if (anchor.isInWaterOrBubble()) return true;
        Level level = anchor.level();
        BlockPos.MutableBlockPos cursor = anchor.blockPosition().mutable();
        for (int depth = 0; depth < FLOOR_SEARCH_DEPTH; depth++) {
            if (level.getFluidState(cursor).is(FluidTags.WATER)) return true;
            if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) return false;
            cursor.move(Direction.DOWN);
        }
        return true;
    }
}
