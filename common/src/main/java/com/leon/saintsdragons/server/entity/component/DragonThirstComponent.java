package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class DragonThirstComponent {
    public static final float THIRST_MAX = 100.0F;
    public static final float THIRSTY = 60.0F;
    public static final float PARCHED = 90.0F;
    private static final int UPDATE_INTERVAL_TICKS = 20;
    private static final float HOT_BIOME_TEMPERATURE = 1.0F;

    private final DragonEntity dragon;
    private float thirst;
    private int updateTicks;

    public DragonThirstComponent(DragonEntity dragon) {
        this.dragon = dragon;
        this.thirst = dragon.getRandom().nextFloat() * 40.0F;
    }

    public float getThirst() {
        return thirst;
    }

    public boolean isThirsty() {
        return thirst >= THIRSTY;
    }

    public boolean isParched() {
        return thirst >= PARCHED;
    }

    public void quench(float amount) {
        if (amount > 0.0F) thirst = Math.max(0.0F, thirst - amount);
    }

    public void tick() {
        if (dragon.level().isClientSide || !dragon.isAlive() || !dragon.hasThirst()) {
            updateTicks = 0;
            return;
        }
        if (++updateTicks < UPDATE_INTERVAL_TICKS) return;
        updateTicks = 0;
        thirst = Math.min(THIRST_MAX, thirst + rate() * UPDATE_INTERVAL_TICKS);
    }

    private float rate() {
        if (dragon.isInWaterOrBubble()) return 0.0F;
        float rate = THIRST_MAX / Math.max(1, dragon.getThirstFillTicks());
        if (dragon.isSleeping()) return rate * 0.25F;
        if (dragon.isFlying()) rate *= 1.5F;
        if (dragon.level().getBiome(dragon.blockPosition()).value().getBaseTemperature() > HOT_BIOME_TEMPERATURE) {
            rate *= 1.5F;
        }
        return rate;
    }

    public void saveToNBT(CompoundTag tag) {
        tag.putFloat("Thirst", thirst);
    }

    public void loadFromNBT(CompoundTag tag) {
        if (tag.contains("Thirst")) thirst = Mth.clamp(tag.getFloat("Thirst"), 0.0F, THIRST_MAX);
    }
}
