package com.leon.saintsdragons.server.ai.navigation.async;

import java.util.Locale;

public enum DragonPathOutcome {
    REACHED,
    SEARCH_BOUNDARY,
    NODE_LIMIT,
    BLOCKED,
    INVALID_START,
    INVALID_TARGET,
    INVALID_REQUEST,
    REJECTED,
    CANCELLED,
    ERROR;

    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public boolean searchLimited() {
        return this == SEARCH_BOUNDARY || this == NODE_LIMIT;
    }
}
