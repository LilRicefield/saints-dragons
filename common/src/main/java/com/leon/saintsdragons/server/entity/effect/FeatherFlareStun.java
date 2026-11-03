package com.leon.saintsdragons.server.entity.effect;

import com.leon.saintsdragons.common.network.MessageFeatherFlareStun;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.WeakHashMap;

public final class FeatherFlareStun {
    private static final Map<Mob, Long> STUN_ENDS = new WeakHashMap<>();

    private FeatherFlareStun() {
    }

    public static void apply(Mob mob, int ticks) {
        if (mob.level().isClientSide || !mob.isAlive() || ticks <= 0) return;
        long end = STUN_ENDS.merge(mob, mob.level().getGameTime() + ticks, Math::max);
        NetworkHandler.sendToTracking(mob,
                new MessageFeatherFlareStun(mob.getUUID(), mob.level().dimension().location(), end));
        var motion = mob.getDeltaMovement();
        mob.stopUsingItem();
        if (mob instanceof DragonEntity dragon) {
            dragon.refreshIncapacitatedState();
            dragon.forceEndActiveAbility();
        }
        restrictMovement(mob);
        mob.setDeltaMovement(0.0D, motion.y, 0.0D);
    }

    public static boolean isStunned(LivingEntity entity) {
        if (entity.level().isClientSide || !(entity instanceof Mob mob)) return false;
        Long end = STUN_ENDS.get(mob);
        if (end == null) return false;
        if (!mob.isAlive() || mob.isRemoved() || mob.level().getGameTime() >= end) {
            STUN_ENDS.remove(mob);
            return false;
        }
        return true;
    }

    public static void syncToTrackingPlayer(Entity entity, ServerPlayer player) {
        if (entity instanceof Mob mob && isStunned(mob)) {
            NetworkHandler.sendToPlayer(player, new MessageFeatherFlareStun(mob.getUUID(),
                    mob.level().dimension().location(), STUN_ENDS.get(mob)));
        }
    }

    public static void restrictMovement(Mob mob) {
        if (mob instanceof DragonEntity dragon) dragon.restrictMovementInput();
        mob.getNavigation().stop();
        mob.setXxa(0.0F);
        mob.setYya(0.0F);
        mob.setZza(0.0F);
        mob.setJumping(false);
        mob.setDeltaMovement(0.0D, mob.getDeltaMovement().y, 0.0D);
        mob.hasImpulse = true;
    }
}
