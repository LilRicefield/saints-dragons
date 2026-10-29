package com.leon.saintsdragons.server.ai.dragonbrain;

import java.util.Comparator;
import java.util.List;

public final class DragonIdleArbitration {
    public static final int EVALUATION_INTERVAL_TICKS = 10;
    public static final int DEFAULT_COMMITMENT_TICKS = 40;
    public static final float SWITCH_MARGIN = 0.1F;

    private DragonIdleArbitration() {
    }

    public record Candidate<B>(B behaviour, DragonIdleAssessment assessment) {
    }

    public record Result<B>(B replacement, boolean stoppedPrevious, String reason) {
    }

    public interface Handoff<B> {
        boolean prepare(B candidate);

        void stopCurrent();

        boolean start(B candidate);
    }

    public static <B> List<Candidate<B>> rank(List<Candidate<B>> candidates) {
        return candidates.stream().filter(candidate -> candidate.assessment().eligible())
                .sorted(Comparator.comparingDouble((Candidate<B> candidate) -> candidate.assessment().desire()).reversed())
                .toList();
    }

    public static <B> Result<B> reconsider(B current, float currentDesire, long now, long committedUntil,
                                         boolean canYield, List<Candidate<B>> candidates, Handoff<B> handoff) {
        if (now < committedUntil) return new Result<>(null, false, "committed");
        if (!canYield) return new Result<>(null, false, "action-protected");
        float incumbent = DragonIdleAssessment.ready(currentDesire).desire();
        boolean unavailable = false;
        for (Candidate<B> candidate : rank(candidates)) {
            if (candidate.behaviour() == current || candidate.assessment().desire() <= incumbent + SWITCH_MARGIN) {
                continue;
            }
            if (!handoff.prepare(candidate.behaviour())) {
                unavailable = true;
                continue;
            }
            handoff.stopCurrent();
            return handoff.start(candidate.behaviour())
                    ? new Result<>(candidate.behaviour(), true, "higher-desire")
                    : new Result<>(null, true, "replacement-unavailable");
        }
        return new Result<>(null, false, unavailable ? "candidate-unavailable" : "within-margin");
    }
}
