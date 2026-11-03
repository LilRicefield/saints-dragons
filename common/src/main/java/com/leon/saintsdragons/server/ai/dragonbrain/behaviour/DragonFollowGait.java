package com.leon.saintsdragons.server.ai.dragonbrain.behaviour;

final class DragonFollowGait {
    private DragonFollowGait() {
    }

    static boolean running(double distance, double runDistance, double stopDistance, boolean wasRunning) {
        double enterDistance = Math.max(runDistance, stopDistance + 2.0D);
        double exitDistance = Math.max(stopDistance + 1.0D, enterDistance - 2.0D);
        return distance > (wasRunning ? exitDistance : enterDistance);
    }
}
