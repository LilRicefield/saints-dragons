package com.leon.saintsdragons.server.ai.dragonbrain;

public record DragonIdleAssessment(float desire, String reason) {
    public static DragonIdleAssessment ready(float desire) {
        if (!Float.isFinite(desire)) return blocked("invalid-desire");
        return desire > 0.0F ? new DragonIdleAssessment(Math.min(1.0F, desire), "candidate")
                : blocked("no-desire");
    }

    public static DragonIdleAssessment blocked(String reason) {
        return new DragonIdleAssessment(0.0F, reason);
    }

    public boolean eligible() {
        return Float.isFinite(desire) && desire > 0.0F;
    }
}
