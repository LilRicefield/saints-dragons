package com.leon.saintsdragons.server.ai.dragonbrain;

public record DragonRestTuning(
        int restMinTicks,
        int restMaxTicks,
        int restCooldownMinTicks,
        int restCooldownMaxTicks,
        int wakeLingerMinTicks,
        int wakeLingerMaxTicks,
        float wakeLingerChance,
        int napQuietTicks,
        float walkMinutes,
        float runMinutes,
        float flyMinutes,
        float fightMinutes,
        float restRecoverMinutes,
        float sleepRecoverMinutes,
        float idleRecoverMinutes
) {
    public static final DragonRestTuning SHARED = new DragonRestTuning(
            20 * 20,
            20 * 60,
            20 * 60,
            20 * 120,
            20 * 10,
            20 * 30,
            0.5F,
            20 * 15,
            10.0F,
            3.0F,
            4.0F,
            2.0F,
            1.5F,
            0.5F,
            20.0F
    );
}
