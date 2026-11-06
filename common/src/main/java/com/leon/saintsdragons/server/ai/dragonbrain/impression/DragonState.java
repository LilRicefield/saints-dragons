package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import java.util.Locale;

public enum DragonState {
    NEUTRAL,
    TRUSTING,
    WARY,
    AFRAID;

    private final String label = name().toLowerCase(Locale.ROOT);

    public String label() {
        return label;
    }
}
