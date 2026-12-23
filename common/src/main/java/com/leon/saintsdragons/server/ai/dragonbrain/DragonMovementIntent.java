package com.leon.saintsdragons.server.ai.dragonbrain;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightRequest;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public sealed interface DragonMovementIntent permits DragonMovementIntent.None,
        DragonMovementIntent.Stop,
        DragonMovementIntent.HoldPosition,
        DragonMovementIntent.AutoPosition,
        DragonMovementIntent.StrictAirPosition,
        DragonMovementIntent.Flight,
        DragonMovementIntent.AutoTarget,
        DragonMovementIntent.Ground,
        DragonMovementIntent.Travel,
        DragonMovementIntent.GroundTransitionPosition,
        DragonMovementIntent.GroundTransitionTarget {

    void apply(RideableDragonBase dragon);

    static DragonMovementIntent none() {
        return None.INSTANCE;
    }

    static DragonMovementIntent stop() {
        return stop("unspecified");
    }

    static DragonMovementIntent stop(String reason) {
        return new Stop(reason);
    }

    static DragonMovementIntent holdPosition() {
        return HoldPosition.INSTANCE;
    }

    static DragonMovementIntent auto(Vec3 target, double speed) {
        return new AutoPosition(target, speed);
    }

    static DragonMovementIntent strictAir(Vec3 target, double speed) {
        return new StrictAirPosition(target, speed);
    }

    static DragonMovementIntent flight(DragonFlightRequest request) {
        return new Flight(request);
    }

    static DragonMovementIntent auto(LivingEntity target, double speed) {
        return new AutoTarget(target, speed);
    }

    static DragonMovementIntent ground(DragonGroundRequest request) {
        return new Ground(request);
    }

    static DragonMovementIntent travel(DragonGroundRequest request) {
        return new Travel(request);
    }

    static DragonMovementIntent transitionToGround(Vec3 target, double speed) {
        return new GroundTransitionPosition(target, speed);
    }

    static DragonMovementIntent transitionToGround(LivingEntity target, double speed) {
        return new GroundTransitionTarget(target, speed);
    }

    static DragonMovementIntent transitionToGround(double speed) {
        return new GroundTransitionTarget(null, speed);
    }

    enum None implements DragonMovementIntent {
        INSTANCE;

        @Override
        public void apply(RideableDragonBase dragon) {
        }
    }

    record Stop(String reason) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().stop();
        }
    }

    enum HoldPosition implements DragonMovementIntent {
        INSTANCE;

        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().stopAndClearAllMovement();
        }
    }

    record AutoPosition(Vec3 target, double speed) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().setWaypoint(target, speed);
        }
    }

    record StrictAirPosition(Vec3 target, double speed) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().setAsyncAirWaypoint(target, speed);
        }
    }

    record Flight(DragonFlightRequest request) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().requestFlight(request);
        }
    }

    record AutoTarget(LivingEntity target, double speed) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().setWaypoint(target, speed);
        }
    }

    record Ground(DragonGroundRequest request) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().requestGroundMovement(request);
        }
    }

    record Travel(DragonGroundRequest request) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().requestTravelMovement(request);
        }
    }

    record GroundTransitionPosition(Vec3 target, double speed) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().requestGroundTransition(target, speed);
        }
    }

    record GroundTransitionTarget(LivingEntity target, double speed) implements DragonMovementIntent {
        @Override
        public void apply(RideableDragonBase dragon) {
            dragon.getAIMovement().requestGroundTransition(target, speed);
        }
    }
}
