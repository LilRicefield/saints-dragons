package com.leon.saintsdragons.server.ai.navigation.async;

import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record DragonPathResult<T>(@Nullable T path, DragonPathOutcome outcome, int visitedNodes) {
    public DragonPathResult {
        Objects.requireNonNull(outcome);
        if (visitedNodes < -1 || outcome == DragonPathOutcome.REACHED && path == null) {
            throw new IllegalArgumentException("Invalid path result");
        }
    }

    public static <T> DragonPathResult<T> empty(DragonPathOutcome outcome) {
        return new DragonPathResult<>(null, outcome, 0);
    }

    public static <T> DragonPathResult<T> fromLegacy(@Nullable T path) {
        DragonPathOutcome outcome = path == null ? DragonPathOutcome.BLOCKED : DragonPathOutcome.REACHED;
        if (path instanceof Path nodes && !nodes.canReach()) outcome = DragonPathOutcome.BLOCKED;
        if (path instanceof List<?> nodes && nodes.isEmpty()) outcome = DragonPathOutcome.BLOCKED;
        return new DragonPathResult<>(path, outcome, -1);
    }

    public int pathNodes() {
        if (path instanceof Path nodes) return nodes.getNodeCount();
        if (path instanceof List<?> nodes) return nodes.size();
        return 0;
    }

    public String historyReason() {
        return outcome.id() + (pathNodes() == 0 ? ":no-route"
                : outcome == DragonPathOutcome.REACHED ? ":complete" : ":partial");
    }

    public String describe() {
        return historyReason() + " nodes=" + pathNodes()
                + (visitedNodes >= 0 ? " visited=" + visitedNodes : "");
    }
}
