package com.leon.saintsdragons.server.ai.dragonbrain;

import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonRestPlaces;
import net.minecraft.util.Mth;

public final class DragonRestNeeds {
    public static final float THRESHOLD = 0.3F;
    public static final float EXHAUSTED = 0.9F;
    public static final float MAX_DESIRE = 0.8F;
    public static final float RESTING_DESIRE = 0.35F;
    public static final float LINGER_DESIRE = 0.8F;
    public static final float PEACEFUL_BONUS = 0.1F;
    public static final float DROWSY_WEIGHT = 0.7F;
    public static final float ANNOYING_PEACE = 0.25F;
    public static final int WAKE_VOCAL_MIN_TICKS = 20;
    public static final int WAKE_VOCAL_MAX_TICKS = 60;
    public static final int FIRST_VOCAL_MIN_TICKS = 100;
    public static final int FIRST_VOCAL_MAX_TICKS = 300;
    public static final int VOCAL_GAP_MIN_TICKS = 400;
    public static final int VOCAL_GAP_MAX_TICKS = 900;
    public static final float WAKE_YAWN_CHANCE = 0.85F;
    public static final float MAX_YAWN_CHANCE = 0.9F;
    private static final float DROWSY_FROM = 15.0F;
    private static final float DROWSY_SPAN = 50.0F;
    private static final float TICKS_PER_MINUTE = 1200.0F;

    private DragonRestNeeds() {
    }

    public enum Activity {
        SLEEPING, RESTING, IDLE, WALKING, RUNNING, FLYING
    }

    public static float tire(float tiredness, Activity activity, boolean fighting, DragonRestTuning tuning) {
        float change = switch (activity) {
            case SLEEPING -> -perTick(tuning.sleepRecoverMinutes());
            case RESTING -> -perTick(tuning.restRecoverMinutes());
            case IDLE -> -perTick(tuning.idleRecoverMinutes());
            case WALKING -> perTick(tuning.walkMinutes());
            case RUNNING -> perTick(tuning.runMinutes());
            case FLYING -> perTick(tuning.flyMinutes());
        };
        if (fighting && activity != Activity.SLEEPING) change = Math.max(change, 0.0F) + perTick(tuning.fightMinutes());
        float next = (Float.isFinite(tiredness) ? tiredness : 0.0F) + change;
        return Mth.clamp(next, 0.0F, 1.0F);
    }

    public static float drowsiness(float sleepPressure) {
        return Float.isFinite(sleepPressure) ? Mth.clamp((sleepPressure - DROWSY_FROM) / DROWSY_SPAN, 0.0F, 1.0F) : 0.0F;
    }

    public static float need(float tiredness, float sleepPressure) {
        return Math.max(Mth.clamp(tiredness, 0.0F, 1.0F), DROWSY_WEIGHT * drowsiness(sleepPressure));
    }

    public static float desire(float need, boolean safe, boolean peaceful) {
        if (need < THRESHOLD) return 0.0F;
        if (!safe) return need >= EXHAUSTED ? THRESHOLD : 0.0F;
        float desire = THRESHOLD + 0.5F * (need - THRESHOLD) / (1.0F - THRESHOLD);
        if (peaceful) desire += PEACEFUL_BONUS;
        return Math.min(MAX_DESIRE, desire);
    }

    public static int plannedTicks(float need, boolean safe, boolean peaceful, float roll, DragonRestTuning tuning) {
        float weight = Mth.clamp((need - THRESHOLD) / (1.0F - THRESHOLD), 0.0F, 1.0F);
        float ticks = Mth.lerp(weight, tuning.restMinTicks(), tuning.restMaxTicks());
        if (peaceful) ticks *= 1.25F;
        if (!safe) ticks *= 0.5F;
        ticks *= 0.8F + 0.4F * Mth.clamp(roll, 0.0F, 1.0F);
        return Math.max(20, Math.round(ticks));
    }

    public static int lingerTicks(float roll, DragonRestTuning tuning) {
        return Math.round(Mth.lerp(Mth.clamp(roll, 0.0F, 1.0F), tuning.wakeLingerMinTicks(), tuning.wakeLingerMaxTicks()));
    }

    public static boolean mayDoze(boolean safe, float peace, float sleepPressure, float roll) {
        if (!safe || peace < ANNOYING_PEACE) return false;
        float settled = Mth.clamp((peace - DragonRestPlaces.NEUTRAL) / (1.0F - DragonRestPlaces.NEUTRAL), 0.0F, 1.0F);
        float chance = Mth.clamp(0.25F + 0.6F * settled + sleepPressure / 200.0F, 0.0F, 0.9F);
        return roll < chance;
    }

    public static boolean lingersAfterWake(boolean startled, boolean wakesSeated, float roll, float chance) {
        return !startled && wakesSeated && roll < chance;
    }

    public static int vocalDelay(boolean afterWake, boolean first, float roll) {
        float t = Mth.clamp(roll, 0.0F, 1.0F);
        if (!first) return Math.round(Mth.lerp(t, VOCAL_GAP_MIN_TICKS, VOCAL_GAP_MAX_TICKS));
        if (afterWake) return Math.round(Mth.lerp(t, WAKE_VOCAL_MIN_TICKS, WAKE_VOCAL_MAX_TICKS));
        return Math.round(Mth.lerp(t, FIRST_VOCAL_MIN_TICKS, FIRST_VOCAL_MAX_TICKS));
    }

    public static float yawnChance(boolean afterWake, boolean mayDoze, float sleepPressure) {
        if (afterWake) return WAKE_YAWN_CHANCE;
        return Math.min(MAX_YAWN_CHANCE, 0.35F + 0.4F * drowsiness(sleepPressure) + (mayDoze ? 0.15F : 0.0F));
    }

    private static float perTick(float minutes) {
        return minutes <= 0.0F ? 0.0F : 1.0F / (minutes * TICKS_PER_MINUTE);
    }
}
