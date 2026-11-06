package com.leon.saintsdragons.server.ai.dragonbrain;

public record DragonIdleFocus(float desire, String source, boolean allowsNapping) {
    public DragonIdleFocus(float desire, String source) {
        this(desire, source, false);
    }
}
