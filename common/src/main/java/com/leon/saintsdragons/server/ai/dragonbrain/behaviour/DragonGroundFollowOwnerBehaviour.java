package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourInterruption;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonOwnerFollowTarget;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonOwnerTeleport;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class DragonGroundFollowOwnerBehaviour<T extends RideableDragonBase> extends DragonBehaviour<T> {
    private static final Config BABY_CONFIG = new Config(
            DragonBabyOwnerFollowTuning.START_DISTANCE,
            DragonBabyOwnerFollowTuning.STOP_DISTANCE,
            DragonBabyOwnerFollowTuning.TELEPORT_DISTANCE,
            DragonBabyOwnerFollowTuning.RUN_DISTANCE
    );

    private final Config adultConfig;
    private final DragonOwnerFollowWaterHandoff waterHandoff = new DragonOwnerFollowWaterHandoff();
    @Nullable
    private Vec3 lastFollowTarget;
    private boolean mountedOwner;
    private boolean running;

    public DragonGroundFollowOwnerBehaviour(Config config) {
        this.adultConfig = config;
    }

    @Override
    public DragonBehaviourInterruption interruptionType() {
        return DragonBehaviourInterruption.OWNER_FOLLOW;
    }

    @Override
    public boolean requestsInterruption(DragonBrainContext<T> context) {
        return canStart(context);
    }

    @Override
    protected @Nullable String idleRejection(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity owner = dragon.getOwner();
        String rejection = DragonOwnerFollowTarget.followRejection(dragon, owner);
        if (rejection != null) return rejection;
        var anchor = DragonOwnerFollowTarget.anchor(owner);
        if (anchor != owner && !anchor.onGround() && !anchor.isInWaterOrBubble()) return null;
        return outsideStartDistance(dragon, owner, anchor.position()) ? null : "owner-nearby";
    }

    @Override
    protected boolean canStart(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity owner = dragon.getOwner();
        return DragonOwnerFollowTarget.followRejection(dragon, owner) == null
                && outsideStartDistance(dragon, owner, DragonOwnerFollowTarget.groundTarget(dragon, owner));
    }

    private boolean outsideStartDistance(T dragon, LivingEntity owner, Vec3 followTarget) {
        Config config = configFor(dragon);
        return DragonOwnerFollowTarget.groundFollowDistanceToSqr(dragon, owner, followTarget)
                > DragonOwnerFollowTarget.groundStartDistanceSqr(dragon, owner, config.startDistance, config.stopDistance);
    }

    @Override
    protected boolean canContinue(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity owner = dragon.getOwner();
        Config config = configFor(dragon);
        if (DragonOwnerFollowTarget.followRejection(dragon, owner) != null) {
            return false;
        }
        Vec3 followTarget = DragonOwnerFollowTarget.groundTarget(dragon, owner);
        double stopDistance = DragonOwnerFollowTarget.groundStopDistance(
                dragon,
                owner,
                config.stopDistance
        );
        return dragon.getAIMovement().hasTravelCrossing()
                || DragonOwnerFollowTarget.groundFollowDistanceToSqr(dragon, owner, followTarget)
                > stopDistance * stopDistance;
    }

    @Override
    protected void start(DragonBrainContext<T> context) {
        resetTracking();
        waterHandoff.activate(context.dragon());
    }

    @Override
    protected void tick(DragonBrainContext<T> context) {
        T dragon = context.dragon();
        LivingEntity owner = dragon.getOwner();
        if (owner == null) return;
        waterHandoff.activate(dragon);

        Config config = configFor(dragon);
        Vec3 followTarget = DragonOwnerFollowTarget.groundTarget(dragon, owner);
        double distance = Math.sqrt(
                DragonOwnerFollowTarget.groundFollowDistanceToSqr(dragon, owner, followTarget)
        );
        double stopDistance = DragonOwnerFollowTarget.groundStopDistance(
                dragon,
                owner,
                config.stopDistance
        );
        lastFollowTarget = followTarget;
        mountedOwner = DragonOwnerFollowTarget.isMounted(owner);
        boolean fast = DragonFollowGait.running(distance, config.fastDistance, stopDistance, running);
        running = fast;
        dragon.setAccelerating(fast);
        if (distance > config.teleportDistance
                && dragon.isGroundedForTeleport()
                && DragonOwnerTeleport.attempt(dragon, owner)) {
            dragon.getAIMovement().stop();
            resetTracking();
            return;
        }

        Vec3 lookTarget = DragonOwnerFollowTarget.groundLookTarget(dragon, owner, followTarget);
        dragon.getLookControl().setLookAt(
                lookTarget.x,
                lookTarget.y,
                lookTarget.z,
                10.0F,
                dragon.getMaxHeadXRot()
        );
        if (distance <= stopDistance && !dragon.getAIMovement().hasTravelCrossing()) {
            dragon.getAIMovement().stop();
            running = false;
            dragon.setAccelerating(false);
            return;
        }
        dragon.getAIMovement().requestTravelMovement(DragonGroundRequest.travel(
                followTarget, fast, mountedOwner
                        ? DragonGroundRequest.Arrival.atPosition(1.0D)
                        : DragonGroundRequest.Arrival.within(stopDistance)));
    }

    @Override
    protected void stop(DragonBrainContext<T> context) {
        context.dragon().getAIMovement().stop();
        context.dragon().setAccelerating(false);
        waterHandoff.release();
        resetTracking();
    }

    private Config configFor(T dragon) {
        return dragon.isBaby() ? BABY_CONFIG : adultConfig;
    }

    private void resetTracking() {
        running = false;
        lastFollowTarget = null;
        mountedOwner = false;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return Map.of(
                "target", lastFollowTarget == null ? "none" : lastFollowTarget.toString(),
                "mounted_owner", Boolean.toString(mountedOwner),
                "water_handoff", Boolean.toString(waterHandoff.isActive())
        );
    }

    public record Config(double startDistance,
                         double stopDistance,
                         double teleportDistance,
                         double fastDistance) {
        public static Config standardAdult() {
            return new Config(
                    DragonAdultOwnerFollowTuning.START_DISTANCE,
                    DragonAdultOwnerFollowTuning.STOP_DISTANCE,
                    DragonAdultOwnerFollowTuning.TELEPORT_DISTANCE,
                    DragonAdultOwnerFollowTuning.RUN_DISTANCE
            );
        }
    }
}
