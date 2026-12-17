package com.leon.saintsdragons.server.entity.otheranimals;

import com.leon.saintsdragons.server.ai.navigation.SwimTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MoopSwimGoal extends RandomSwimmingGoal {
    private final Moop fish;
    private int nextVisit;

    MoopSwimGoal(Moop fish) {
        super(fish, 1.0D, 30);
        this.fish = fish;
        scheduleVisit();
    }

    private void scheduleVisit() {
        nextVisit = fish.tickCount + 20 * (25 + fish.getRandom().nextInt(26));
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        if (!fish.isInWater()) return null;
        if (fish.tickCount >= nextVisit) {
            scheduleVisit();
            Vec3 nearby = visitNeighbor();
            if (nearby != null) return nearby;
        }
        Vec3 target = BehaviorUtils.getRandomSwimmablePos(fish, 6, 3);
        return target != null && SwimTargets.isOpenWater(fish, BlockPos.containing(target)) ? target : null;
    }

    private @Nullable Vec3 visitNeighbor() {
        var neighbors = fish.level().getEntitiesOfClass(Moop.class, fish.getBoundingBox().inflate(10, 4, 10),
                other -> other != fish && other.isAlive() && other.isInWater() && !other.isFleeing()
                        && fish.distanceToSqr(other) > 9.0D && fish.hasLineOfSight(other));
        if (neighbors.isEmpty()) return null;
        Moop other = neighbors.get(fish.getRandom().nextInt(neighbors.size()));
        Vec3 separation = fish.position().subtract(other.position()).normalize().scale(2.0D);
        BlockPos pos = BlockPos.containing(other.position().add(separation));
        return SwimTargets.isOpenWater(fish, pos) ? Vec3.atCenterOf(pos) : null;
    }
}
