package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Renewal;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class DragonRecoveryComponent {
    private static final float RECOVERY_AMOUNT = 1.0F;
    private final DragonEntity dragon;
    private int recoveryTickCounter;
    private int combatDelayTicks;

    public DragonRecoveryComponent(DragonEntity dragon) {
        this.dragon = dragon;
    }

    public void markCombat() {
        combatDelayTicks = Renewal.COMBAT_DELAY_TICKS;
        recoveryTickCounter = 0;
    }

    public void tick() {
        if (dragon.getTarget() != null && dragon.isTargetValid(dragon.getTarget())
                || dragon.getActiveAbility() != null) {
            markCombat();
            return;
        }
        if (combatDelayTicks > 0) {
            combatDelayTicks--;
            if (combatDelayTicks > 0) {
                recoveryTickCounter = 0;
                return;
            }
            recoveryTickCounter = Renewal.HEAL_INTERVAL_TICKS - 1;
        }
        if (!canRecoverNow()) {
            recoveryTickCounter = 0;
            return;
        }
        double renewalAmount = dragon.getMaxHealth() * dragon.getStatModifiers().regenerationPerSecond();
        double naturalAmount = !dragon.isTame() && !dragon.isVehicle() && !dragon.isPassenger()
                ? RECOVERY_AMOUNT : 0.0D;
        double amount = naturalAmount + renewalAmount;
        if (amount <= 0.0D) {
            recoveryTickCounter = 0;
            return;
        }
        recoveryTickCounter++;
        if (recoveryTickCounter >= Renewal.HEAL_INTERVAL_TICKS) {
            recoveryTickCounter = 0;
            float remaining = dragon.getMaxHealth() - dragon.getHealth();
            dragon.heal((float) Math.min(remaining, amount));
        }
    }

    public void save(CompoundTag tag) {
        tag.putInt("RecoveryCombatDelay", combatDelayTicks);
    }

    public void load(CompoundTag tag) {
        combatDelayTicks = Mth.clamp(tag.getInt("RecoveryCombatDelay"), 0, Renewal.COMBAT_DELAY_TICKS);
        recoveryTickCounter = 0;
    }

    private boolean canRecoverNow() {
        if (!dragon.isAlive() || dragon.isRemoved() || dragon.isDying() || dragon.isBoundInBinder()) {
            return false;
        }
        if (dragon.isOnFire() || dragon.getRemainingFireTicks() > 0 || dragon.isInLava()) {
            return false;
        }
        if (dragon.getHealth() >= dragon.getMaxHealth()) {
            return false;
        }
        int recentCombatTick = Math.max(dragon.getLastHurtMobTimestamp(),
                Math.max(dragon.getLastDamagerTimestamp(), dragon.getLastHurtByMobTimestamp()));
        int ticksSinceCombat = dragon.tickCount - recentCombatTick;
        return recentCombatTick <= 0
                || ticksSinceCombat < 0
                || ticksSinceCombat >= Renewal.COMBAT_DELAY_TICKS;
    }
}
