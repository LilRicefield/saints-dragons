package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.version.Modifiers;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class DragonHappinessComponent {
    private static final double MODIFIER_EPSILON = 1.0E-6;
    public static final int HAPPINESS_MAX = 100;
    // 20 ticks = 1 second, so 9600 ticks = 8 minutes for one decay cycle.
    private static final int HAPPINESS_DECAY_INTERVAL_TICKS = 9600;
    private static final int HAPPINESS_DECAY_AMOUNT = 2;
    private static final int HAPPINESS_DECAY_LOW_HUNGER_TICK_MULT = 2;
    private static final int HAPPINESS_DECAY_CRITICAL_HUNGER_TICK_MULT = 4;
    private static final int HAPPINESS_FEED_AMOUNT = 4;
    private static final int HAPPINESS_FEED_AMOUNT_HEARTY = 8;
    private static final int HAPPINESS_HIT_PENALTY = 2;
    private static final int HAPPINESS_ANGRY_THRESHOLD = 60;
    private static final int HAPPINESS_SLOW_THRESHOLD = 60;
    private static final int HAPPINESS_SPEED_MIN_THRESHOLD = 30;
    private static final float HAPPINESS_SPEED_MIN_MULTIPLIER = 0.5f;
    private static final Modifiers.Key HAPPINESS_SLOW_GROUND_KEY = Modifiers.key("happiness_slow_ground", UUID.fromString("e4a2e52c-f311-4c35-9cf2-7dd0b6c0c4a8"));
    private static final Modifiers.Key HAPPINESS_SLOW_FLY_KEY = Modifiers.key("happiness_slow_fly", UUID.fromString("b51a7bd2-8c8a-4ea9-9a6f-7f40e1b7b7af"));

    private final DragonEntity dragon;
    private final EntityDataAccessor<Integer> dataAccessor;

    private int happiness = HAPPINESS_MAX;
    private int happinessDecayTicks = 0;

    public DragonHappinessComponent(DragonEntity dragon, EntityDataAccessor<Integer> dataAccessor) {
        this.dragon = dragon;
        this.dataAccessor = dataAccessor;
    }

    public int getHappiness() {
        return dragon.level() != null && dragon.level().isClientSide
                ? dragon.getEntityData().get(dataAccessor)
                : happiness;
    }

    public int getMaxHappiness() {
        return HAPPINESS_MAX;
    }

    public void setHappiness(int value) {
        if (!SaintsDragonsConfig.HAPPINESS_DECAY_ENABLED.get()) {
            return;
        }
        int clamped = Mth.clamp(value, 0, HAPPINESS_MAX);
        if (this.happiness == clamped) {
            return;
        }
        this.happiness = clamped;
        dragon.getEntityData().set(dataAccessor, clamped);
        if (!dragon.level().isClientSide && dragon.isTame() && dragon.getOwnerUUID() != null) {
            ServerLevel serverLevel = (ServerLevel) dragon.level();
            DragonCodexSavedData.get(serverLevel).updateDragonStats(dragon.getOwnerUUID(), dragon);
        }
    }

    public void applyFeeding(boolean heartyMeal) {
        if (!SaintsDragonsConfig.HAPPINESS_DECAY_ENABLED.get()) {
            return;
        }
        if (!dragon.isTame()) {
            return;
        }
        int amount = heartyMeal ? HAPPINESS_FEED_AMOUNT_HEARTY : HAPPINESS_FEED_AMOUNT;
        setHappiness(this.happiness + amount);
    }

    public float getSpeedMultiplier() {
        int value = getHappiness();
        if (value > HAPPINESS_SLOW_THRESHOLD) {
            return 1.0f;
        }
        if (value <= HAPPINESS_SPEED_MIN_THRESHOLD) {
            return HAPPINESS_SPEED_MIN_MULTIPLIER;
        }
        float ratio = (value - HAPPINESS_SPEED_MIN_THRESHOLD)
                / (float) (HAPPINESS_SLOW_THRESHOLD - HAPPINESS_SPEED_MIN_THRESHOLD);
        return HAPPINESS_SPEED_MIN_MULTIPLIER + ((1.0f - HAPPINESS_SPEED_MIN_MULTIPLIER) * ratio);
    }

    public void tick(int hunger) {
        if (!dragon.isTame()) {
            return;
        }
        if (!SaintsDragonsConfig.HAPPINESS_DECAY_ENABLED.get()) {
            happinessDecayTicks = 0;
            return;
        }
        if (dragon.isOwnerOffline()) {
            return;
        }

        happinessDecayTicks += getDecayStep(hunger);
        while (happinessDecayTicks >= HAPPINESS_DECAY_INTERVAL_TICKS && happiness > 0) {
            happinessDecayTicks -= HAPPINESS_DECAY_INTERVAL_TICKS;
            setHappiness(happiness - HAPPINESS_DECAY_AMOUNT);
        }
    }

    private int getDecayStep(int hunger) {
        if (hunger <= 30) {
            return HAPPINESS_DECAY_CRITICAL_HUNGER_TICK_MULT;
        }
        if (hunger <= 60) {
            return HAPPINESS_DECAY_LOW_HUNGER_TICK_MULT;
        }
        return 1;
    }

    public void applyHitPenalty(ServerLevel serverLevel) {
        if (!SaintsDragonsConfig.HAPPINESS_DECAY_ENABLED.get()) {
            return;
        }
        setHappiness(this.happiness - HAPPINESS_HIT_PENALTY);
        if (this.happiness <= HAPPINESS_ANGRY_THRESHOLD) {
            serverLevel.sendParticles(
                    ParticleTypes.ANGRY_VILLAGER,
                    dragon.getX(),
                    dragon.getY() + dragon.getBbHeight() + 0.3,
                    dragon.getZ(),
                    6,
                    0.3,
                    0.2,
                    0.3,
                    0.0
            );
        }
    }

    public void updateSpeedModifiers() {
        if (dragon.level().isClientSide) {
            return;
        }
        if (!dragon.isTame()) {
            clearSpeedModifiers();
            return;
        }
        float mult = getSpeedMultiplier();
        AttributeInstance move = dragon.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null) {
            AttributeModifier existing = Modifiers.get(move, HAPPINESS_SLOW_GROUND_KEY);
            if (mult >= 0.999f) {
                if (existing != null) {
                    Modifiers.remove(move, HAPPINESS_SLOW_GROUND_KEY);
                }
            } else {
                double amount = mult - 1.0;
                if (existing == null || Math.abs(Modifiers.amount(existing) - amount) > MODIFIER_EPSILON) {
                    if (existing != null) {
                        Modifiers.remove(move, HAPPINESS_SLOW_GROUND_KEY);
                    }
                    move.addPermanentModifier(Modifiers.create(HAPPINESS_SLOW_GROUND_KEY, amount, Modifiers.MULTIPLY_TOTAL));
                }
            }
        }

        AttributeInstance fly = dragon.getAttribute(Attributes.FLYING_SPEED);
        if (fly != null) {
            AttributeModifier existing = Modifiers.get(fly, HAPPINESS_SLOW_FLY_KEY);
            if (mult >= 0.999f) {
                if (existing != null) {
                    Modifiers.remove(fly, HAPPINESS_SLOW_FLY_KEY);
                }
            } else {
                double amount = mult - 1.0;
                if (existing == null || Math.abs(Modifiers.amount(existing) - amount) > MODIFIER_EPSILON) {
                    if (existing != null) {
                        Modifiers.remove(fly, HAPPINESS_SLOW_FLY_KEY);
                    }
                    fly.addPermanentModifier(Modifiers.create(HAPPINESS_SLOW_FLY_KEY, amount, Modifiers.MULTIPLY_TOTAL));
                }
            }
        }
    }

    public void clearSpeedModifiers() {
        AttributeInstance move = dragon.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null && Modifiers.get(move, HAPPINESS_SLOW_GROUND_KEY) != null) {
            Modifiers.remove(move, HAPPINESS_SLOW_GROUND_KEY);
        }
        AttributeInstance fly = dragon.getAttribute(Attributes.FLYING_SPEED);
        if (fly != null && Modifiers.get(fly, HAPPINESS_SLOW_FLY_KEY) != null) {
            Modifiers.remove(fly, HAPPINESS_SLOW_FLY_KEY);
        }
    }

    public void saveToNBT(CompoundTag tag) {
        tag.putInt("Happiness", this.happiness);
        tag.putInt("HappinessDecayTicks", this.happinessDecayTicks);
    }

    public void loadFromNBT(CompoundTag tag) {
        this.happiness = tag.contains("Happiness") ? Mth.clamp(tag.getInt("Happiness"), 0, HAPPINESS_MAX) : HAPPINESS_MAX;
        this.happinessDecayTicks = tag.contains("HappinessDecayTicks") ? Math.max(0, tag.getInt("HappinessDecayTicks")) : 0;
        dragon.getEntityData().set(dataAccessor, this.happiness);
    }
}
