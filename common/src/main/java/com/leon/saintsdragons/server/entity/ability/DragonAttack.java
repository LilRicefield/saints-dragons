package com.leon.saintsdragons.server.entity.ability;

import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Ferocity;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Sanguine;
import com.leon.saintsdragons.common.registry.ModDamageTypes;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonUtilities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Team;

import java.util.UUID;

/** One critical result and one healing budget for an entire direct attack. */
public final class DragonAttack {
    public static final DragonAttack NONE = new DragonAttack(false, 0.0D, 0.0D, null);
    private static final ThreadLocal<HealthDamage> TRACKED_HIT = new ThreadLocal<>();

    private final boolean critical;
    private final double lifesteal;
    private final UUID responsiblePlayer;
    private double healingRemaining;
    private Runnable onBudgetChanged;

    private DragonAttack(boolean critical, double lifesteal, double healingRemaining, UUID responsiblePlayer) {
        this.critical = critical;
        this.lifesteal = lifesteal;
        this.healingRemaining = healingRemaining;
        this.responsiblePlayer = responsiblePlayer;
    }

    public static DragonAttack begin(DragonEntity dragon) {
        if (dragon.level().isClientSide) return NONE;
        DragonStatModifiers modifiers = dragon.getStatModifiers();
        double chance = modifiers.criticalHitChance();
        boolean critical = chance > 0.0D && dragon.getRandom().nextDouble() < chance;
        double lifesteal = modifiers.lifesteal();
        if (!critical && lifesteal <= 0.0D) return NONE;
        ServerPlayer player = DragonUtilities.resolveResponsiblePlayer(dragon);
        UUID playerId = player == null ? dragon.getOwnerUUID() : player.getUUID();
        return new DragonAttack(critical, lifesteal, dragon.getMaxHealth() * Sanguine.MAX_HEALTH_PER_ATTACK, playerId);
    }

    public boolean hurtPhysical(DragonEntity dragon, LivingEntity target, DamageSource source, float damage) {
        return hurt(dragon, target, source, dragon.scalePhysicalHitDamage(target, damage));
    }

    public boolean hurt(DragonEntity dragon, LivingEntity target, DamageSource source, float damage) {
        return hurt(dragon, target, source, damage, Float.POSITIVE_INFINITY);
    }

    public boolean hurt(DragonEntity dragon, LivingEntity target, DamageSource source, float damage, float damageLimit) {
        source = ModDamageTypes.against(target, dragon, source);
        if (damage <= 0.0F || (!critical && healingRemaining <= 0.0D) || !canApplyTraits(dragon, target)) {
            return target.hurt(source, Math.min(damage, damageLimit));
        }
        float outgoing = Math.min(critical ? damage * Ferocity.CRITICAL_DAMAGE_MULTIPLIER : damage, damageLimit);
        if (lifesteal <= 0.0D || healingRemaining <= 0.0D) {
            return target.hurt(source, outgoing);
        }

        HealthDamage previous = TRACKED_HIT.get();
        HealthDamage hit = new HealthDamage(target, source);
        TRACKED_HIT.set(hit);
        boolean damaged;
        try {
            damaged = target.hurt(source, outgoing);
        } finally {
            if (previous == null) TRACKED_HIT.remove();
            else TRACKED_HIT.set(previous);
        }
        if (damaged && dragon.isAlive() && !dragon.isDying()) {
            double actualDamage = hit.observed ? hit.damage : hit.initialHealth - target.getHealth();
            double available = Math.min(healingRemaining, dragon.getMaxHealth() - dragon.getHealth());
            double healing = Math.min(available, actualDamage * lifesteal);
            if (healing > 0.0D) {
                healingRemaining -= healing;
                if (onBudgetChanged != null) onBudgetChanged.run();
                dragon.heal((float) healing);
            }
        }
        return damaged;
    }

    private boolean canApplyTraits(DragonEntity dragon, LivingEntity target) {
        if (!(dragon.level() instanceof ServerLevel level) || !dragon.isAlive() || dragon.isDying()
                || target == dragon || dragon.isAlly(target)) return false;
        if (target instanceof ServerPlayer player && responsiblePlayer != null) {
            if (!level.getServer().isPvpAllowed() || responsiblePlayer.equals(player.getUUID())) return false;
            ServerPlayer attacker = level.getServer().getPlayerList().getPlayer(responsiblePlayer);
            if (attacker != null) return attacker.canHarmPlayer(player);
            Team targetTeam = player.getTeam();
            if (targetTeam == null || targetTeam.isAllowFriendlyFire()) return true;
            return level.getServer().getProfileCache().get(responsiblePlayer).map(profile -> {
                Team attackerTeam = level.getScoreboard().getPlayersTeam(profile.getName());
                return attackerTeam == null || !attackerTeam.isAlliedTo(targetTeam);
            }).orElse(false);
        }
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Critical", critical);
        tag.putDouble("Lifesteal", lifesteal);
        tag.putDouble("HealingRemaining", healingRemaining);
        if (responsiblePlayer != null) tag.putUUID("ResponsiblePlayer", responsiblePlayer);
        return tag;
    }

    void onBudgetChanged(Runnable listener) {
        onBudgetChanged = listener;
    }

    public static DragonAttack load(CompoundTag tag) {
        UUID player = tag.hasUUID("ResponsiblePlayer") ? tag.getUUID("ResponsiblePlayer") : null;
        return new DragonAttack(tag.getBoolean("Critical"), tag.getDouble("Lifesteal"), tag.getDouble("HealingRemaining"), player);
    }

    public static void beforeHealthDamage(LivingEntity target, DamageSource source) {
        HealthDamage hit = TRACKED_HIT.get();
        if (hit != null && hit.target == target && hit.source == source && hit.depth++ == 0) {
            hit.beforeHealth = target.getHealth();
        }
    }

    public static void afterHealthDamage(LivingEntity target, DamageSource source) {
        HealthDamage hit = TRACKED_HIT.get();
        if (hit != null && hit.target == target && hit.source == source && hit.depth > 0 && --hit.depth == 0) {
            hit.observed = true;
            hit.damage += Math.max(0.0F, hit.beforeHealth - target.getHealth());
        }
    }

    private static final class HealthDamage {
        private final LivingEntity target;
        private final DamageSource source;
        private final float initialHealth;
        private int depth;
        private float beforeHealth;
        private double damage;
        private boolean observed;

        private HealthDamage(LivingEntity target, DamageSource source) {
            this.target = target;
            this.source = source;
            this.initialHealth = target.getHealth();
        }
    }
}
