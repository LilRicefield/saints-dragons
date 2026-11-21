package com.leon.saintsdragons.server.ai.dragonbrain.impression;

import java.util.Locale;

public enum DragonEvidence {
    DREAD, //lmao dread
    APPROACHED,
    CROWDED,
    STARTLED,
    CALM,
    FED,
    HURT,
    HURT_PACKMATE;

    private final String label = name().toLowerCase(Locale.ROOT);

    public String label() {
        return label;
    }
}
