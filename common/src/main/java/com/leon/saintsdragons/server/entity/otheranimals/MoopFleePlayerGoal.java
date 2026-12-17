package com.leon.saintsdragons.server.entity.otheranimals;

import com.leon.saintsdragons.server.ai.navigation.SwimTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

final class MoopFleePlayerGoal extends Goal {
    private static final TargetingConditions THREAT = TargetingConditions.forNonCombat().range(8.0D)
            .selector(EntitySelector.NO_CREATIVE_OR_SPECTATOR::test);
    private final Moop fish;
    private Player player;
    private Path escape;
    private int nextSearch;

    MoopFleePlayerGoal(Moop fish) {
        this.fish = fish;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!fish.isInWater() || fish.tickCount < nextSearch) return false;
        nextSearch = fish.tickCount + 6;
        Player nearest = fish.level().getNearestPlayer(THREAT, fish);
        if (nearest == null) return false;

        Vec3 away = fish.position().subtract(nearest.position());
        float heading = away.horizontalDistanceSqr() < 1.0E-4D ? fish.getYRot()
                : (float) Math.toDegrees(Math.atan2(-away.x, away.z));
        Set<BlockPos> targets = new HashSet<>();
        addEscapeTarget(targets, heading);
        addEscapeTarget(targets, heading + 55.0F);
        addEscapeTarget(targets, heading - 55.0F);
        if (targets.isEmpty()) {
            addEscapeTarget(targets, heading + 90.0F);
            addEscapeTarget(targets, heading - 90.0F);
        }
        if (Math.abs(away.y) > 1.0D) {
            BlockPos vertical = fish.blockPosition().offset(0, away.y < 0.0D ? -4 : 4, 0);
            if (SwimTargets.isOpenWater(fish, vertical)) targets.add(vertical);
        }
        if (targets.isEmpty()) return false;
        Path route = fish.getNavigation().createPath(targets, 0);
        if (route == null || !leadsAway(route, nearest)) return false;
        player = nearest;
        escape = route;
        return true;
    }

    private void addEscapeTarget(Set<BlockPos> targets, float heading) {
        Vec3 direction = Vec3.directionFromRotation(0.0F, heading);
        for (int range = 8; range >= 2; range -= 3) {
            BlockPos pos = BlockPos.containing(fish.position().add(direction.scale(range)));
            if (SwimTargets.isOpenWater(fish, pos)) {
                targets.add(pos);
                return;
            }
        }
    }

    private boolean leadsAway(Path path, Player threat) {
        var end = path.getEndNode();
        return end != null && !end.asBlockPos().equals(fish.blockPosition())
                && Vec3.atCenterOf(end.asBlockPos()).distanceToSqr(threat.position()) > fish.distanceToSqr(threat);
    }

    @Override
    public void start() {
        fish.setFleeing(fish.getNavigation().moveTo(escape, 2.0D));
    }

    @Override
    public boolean canContinueToUse() {
        return fish.isInWater() && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                && fish.distanceToSqr(player) < 12.0D * 12.0D
                && !fish.getNavigation().isDone() && leadsAway(escape, player);
    }

    @Override
    public void stop() {
        fish.setFleeing(false);
        fish.getNavigation().stop();
        player = null;
        escape = null;
    }
}
