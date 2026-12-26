package com.leon.saintsdragons.server.entity.ability.abilities.stegonaut;

import com.leon.saintsdragons.common.config.dragon.profile.StegonautStatProfile;

import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.item.StegonautBinderItem;
import com.leon.saintsdragons.server.data.GlobalDragonAllySavedData;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.npc.IvyTheDragonMerchant;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class StegonautBuffAbility {
    private static final double BUFF_RANGE = StegonautStatProfile.BuffAbility.BUFF_RANGE;
    private static final int UPDATE_INTERVAL = StegonautStatProfile.BuffAbility.UPDATE_INTERVAL;
    private static final int BUFF_DURATION_TICKS = StegonautStatProfile.BuffAbility.BUFF_DURATION_TICKS;
    private static final int RESISTANCE_AMPLIFIER = StegonautStatProfile.BuffAbility.RESISTANCE_AMPLIFIER;
    private static final int ABSORPTION_AMPLIFIER = StegonautStatProfile.BuffAbility.ABSORPTION_AMPLIFIER;

    private final Stegonaut stegonaut;
    private final Level level;

    private int tickCounter = 0;

    public StegonautBuffAbility(Stegonaut stegonaut) {
        this.stegonaut = stegonaut;
        this.level = stegonaut.level();
    }

    public void tick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (!SaintsDragonsConfig.STEGONAUT_BUFFS_ENABLED.get() || !stegonaut.isTame()) {
            tickCounter = 0;
            return;
        }

        if (++tickCounter < UPDATE_INTERVAL) {
            return;
        }
        tickCounter = 0;

        applyStegonautAura(serverLevel);
    }

    public static void updateAllPortableBuffs(ServerLevel level) {
        if (!SaintsDragonsConfig.STEGONAUT_BUFFS_ENABLED.get()) {
            return;
        }

        for (Player player : level.players()) {
            if (player.isAlive() && hasBoundStegonautBinder(player)) {
                applyPortableAura(level, player);
            }
            for (IvyTheDragonMerchant ivy : level.getEntitiesOfClass(
                    IvyTheDragonMerchant.class,
                    player.getBoundingBox().inflate(BUFF_RANGE * 2.0D),
                    ivy -> ivy.isAlive()
                            && ivy.isTame()
                            && ivy.isOwnedBy(player)
                            && hasBoundStegonautBinder(ivy.getIvyInventory())
            )) {
                applyPortableAura(level, ivy);
            }
        }
    }

    private void applyStegonautAura(ServerLevel serverLevel) {
        if (!(stegonaut.getOwner() instanceof Player owner)) {
            return;
        }

        List<LivingEntity> nearbyEntities = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                stegonaut.getBoundingBox().inflate(BUFF_RANGE),
                entity -> entity != stegonaut && isOnSameSide(serverLevel, entity, owner)
        );

        for (LivingEntity entity : nearbyEntities) {
            applyBuffs(entity, true);
        }
    }

    private static void applyPortableAura(ServerLevel level, Player player) {
        applyBuffs(player, false);

        List<LivingEntity> nearbyEntities = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(BUFF_RANGE),
                entity -> entity != player && isOnSameSide(level, entity, player)
        );

        for (LivingEntity entity : nearbyEntities) {
            applyBuffs(entity, false);
        }
    }

    private static void applyPortableAura(ServerLevel level, IvyTheDragonMerchant ivy) {
        applyBuffs(ivy, false);

        LivingEntity owner = ivy.getOwner();
        if (!(owner instanceof Player ownerPlayer)) {
            return;
        }

        List<LivingEntity> nearbyEntities = level.getEntitiesOfClass(
                LivingEntity.class,
                ivy.getBoundingBox().inflate(BUFF_RANGE),
                entity -> entity != ivy && isOnSameSide(level, entity, ownerPlayer)
        );

        for (LivingEntity entity : nearbyEntities) {
            applyBuffs(entity, false);
        }
    }

    private static boolean isOnSameSide(ServerLevel level, LivingEntity entity, Player owner) {
        UUID id = entity instanceof OwnableEntity owned ? owned.getOwnerUUID()
                : entity instanceof Player ? entity.getUUID() : null;
        return entity.isAlive() && id != null && (id.equals(owner.getUUID())
                || GlobalDragonAllySavedData.get(level).isAlly(owner.getUUID(), id));
    }

    private static boolean hasBoundStegonautBinder(Player player) {
        return hasBoundStegonautBinder(player.getInventory().items)
                || hasBoundStegonautBinder(player.getInventory().offhand)
                || hasBoundStegonautBinder(player.getInventory().armor);
    }

    private static boolean hasBoundStegonautBinder(NonNullList<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()
                    && stack.getItem() instanceof StegonautBinderItem
                    && StegonautBinderItem.isBound(stack)
                    && StegonautBinderItem.getBoundStegonautUUID(stack) != null) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasBoundStegonautBinder(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()
                    && stack.getItem() instanceof StegonautBinderItem
                    && StegonautBinderItem.isBound(stack)
                    && StegonautBinderItem.getBoundStegonautUUID(stack) != null) {
                return true;
            }
        }
        return false;
    }

    private static void applyBuffs(LivingEntity entity, boolean showIcon) {
        applyBuff(entity, MobEffects.DAMAGE_RESISTANCE, RESISTANCE_AMPLIFIER, showIcon);
        applyBuff(entity, MobEffects.ABSORPTION, ABSORPTION_AMPLIFIER, showIcon);
    }

    private static void applyBuff(LivingEntity entity, MobEffect effect, int amplifier, boolean showIcon) {
        MobEffectInstance current = entity.getEffect(effect);
        if (current != null && (current.isInfiniteDuration() || current.getDuration() > BUFF_DURATION_TICKS)) {
            return;
        }
        entity.addEffect(new MobEffectInstance(effect, BUFF_DURATION_TICKS, amplifier, false, false, showIcon));
    }

    public static double getBuffRange() {
        return BUFF_RANGE;
    }

    public static int getResistanceAmplifier() {
        return RESISTANCE_AMPLIFIER;
    }

    public static int getAbsorptionAmplifier() {
        return ABSORPTION_AMPLIFIER;
    }
}
