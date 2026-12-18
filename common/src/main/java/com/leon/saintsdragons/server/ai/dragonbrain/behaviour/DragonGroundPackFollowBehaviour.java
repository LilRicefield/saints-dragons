package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.PackMember;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class DragonGroundPackFollowBehaviour<T extends RideableDragonBase & PackMember<T>>
        extends DragonBehaviour<T> {
    private final Class<T> memberClass;
    private final DragonPackLeader<T> packLeader;
    private final double startDistanceSq;
    private final double stopDistanceSq;
    @Nullable
    private T leader;
    private boolean running;
    private boolean movementModeInitialized;

    public DragonGroundPackFollowBehaviour(Class<T> memberClass,
                                           double startDistance,
                                           double stopDistance) {
        this.memberClass = memberClass;
        this.packLeader = new DragonPackLeader<>(memberClass, this::usableLeader);
        this.startDistanceSq = startDistance * startDistance;
        this.stopDistanceSq = stopDistance * stopDistance;
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T member = context.dragon();
        if (!canFollow(member)) return false;
        refreshLeader(context);
        return leader != null && member.distanceToSqr(leader) > startDistanceSq;
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        T member = context.dragon();
        if (!canFollow(member)) return false;
        refreshLeader(context);
        return leader != null && (member.getAIMovement().hasTravelCrossing()
                || member.distanceToSqr(leader) > stopDistanceSq);
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        resetTracking();
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T member = context.dragon();
        if (!usableLeader(member, leader)) return;

        member.getLookControl().setLookAt(leader, 20.0F, 20.0F);
        double distance = member.distanceTo(leader);
        if (distance * distance <= stopDistanceSq && !member.getAIMovement().hasTravelCrossing()) {
            member.setAccelerating(false);
            member.getAIMovement().stop();
            running = false;
            movementModeInitialized = false;
            return;
        }
        boolean shouldRun = DragonFollowGait.running(distance, DragonAdultOwnerFollowTuning.RUN_DISTANCE,
                Math.sqrt(stopDistanceSq), running);
        member.setAccelerating(shouldRun);
        member.getAIMovement().requestTravelMovement(DragonGroundRequest.travel(
                leader.position(), shouldRun,
                DragonGroundRequest.Arrival.within(Math.sqrt(stopDistanceSq))));
        running = shouldRun;
        movementModeInitialized = true;
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        context.dragon().getAIMovement().stop();
        context.dragon().setAccelerating(false);
        leader = null;
        resetTracking();
    }

    private boolean canFollow(T member) {
        if (!member.canParticipateInPack()) {
            member.setPackLeaderUuid(null);
            return false;
        }
        if (!member.isBaby() && member.hasNearbyAssignedBabies(memberClass)) return false;
        if (member.isOrderedToSit() || member.isVehicle() || member.isPassenger() || member.isInLove()) return false;
        LivingEntity target = member.getTarget();
        return target == null || !member.isTargetValid(target);
    }

    private void refreshLeader(DragonBrainContext<T> context) {
        T previous = leader;
        leader = packLeader.resolve(context, leader);
        if (previous != leader) resetTracking();
    }

    private boolean usableLeader(T member, @Nullable T candidate) {
        return candidate != null && candidate != member && candidate.isAlive() && !candidate.isRemoved()
                && candidate.canLeadPack() && candidate.canParticipateInPack()
                && member.isTame() == candidate.isTame();
    }

    private void resetTracking() {
        running = false;
        movementModeInitialized = false;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "leader", leader == null ? "none" : leader.getName().getString(),
                "pace", movementModeInitialized ? running ? "run" : "walk" : "idle"
        );
    }
}
