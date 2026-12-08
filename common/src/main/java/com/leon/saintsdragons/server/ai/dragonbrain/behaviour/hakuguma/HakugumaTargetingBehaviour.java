package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonTargetingBehaviour;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class HakugumaTargetingBehaviour extends DragonTargetingBehaviour<Hakuguma> {
    private int playerPollCooldown;

    @Nullable
    @Override
    protected TargetChoice findPriorityTarget(DragonBrainContext<Hakuguma> context) {
        Hakuguma dragon = context.dragon();
        TargetChoice ownerDefense = pollOwnerDefense(dragon, 0, 1);
        if (ownerDefense != null) {
            return ownerDefense;
        }

        TargetChoice retaliation = pollRetaliation(dragon, 2);
        if (retaliation != null) {
            return retaliation;
        }

        if (playerPollCooldown-- <= 0) {
            playerPollCooldown = HakugumaStatProfile.Brain.PLAYER_POLL_INTERVAL_TICKS;
            if (dragon.isWildAggressionEnabled()) {
                Player player = dragon.getVision().nearest(Player.class,
                        candidate -> !candidate.isCreative() && !candidate.isSpectator());
                if (player != null) {
                    return targetChoice(player, "aggressive_wild", 3);
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canAcquireTargets(Hakuguma dragon) {
        return dragon.isAlive()
                && !dragon.isDying()
                && !dragon.isBaby()
                && !dragon.isTamingStunned()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked();
    }

    @Override
    protected boolean canRetainTarget(Hakuguma dragon, LivingEntity target, String source) {
        double range = Math.max(HakugumaStatProfile.Brain.MIN_RETAIN_RANGE, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        return dragon.distanceToSqr(target) <= range * range;
    }
}
