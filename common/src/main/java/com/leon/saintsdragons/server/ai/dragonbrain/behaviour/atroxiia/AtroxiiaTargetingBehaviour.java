package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.atroxiia;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFindFoodBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonHuntAndEatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonTargetingBehaviour;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public final class AtroxiiaTargetingBehaviour extends DragonTargetingBehaviour<Atroxiia> {
    private static final String HUNT_SOURCE = "hunt";
    private static final int HUNT_PRIORITY = 7;
    private static final int HUNT_POLL_INTERVAL_TICKS = 10;

    private int playerPollCooldown;
    private int huntPollCooldown;

    @Nullable
    @Override
    protected TargetChoice findPriorityTarget(DragonBrainContext<Atroxiia> context) {
        Atroxiia dragon = context.dragon();
        TargetChoice ownerDefense = pollOwnerDefense(dragon, 0, 1);
        if (ownerDefense != null) {
            return ownerDefense;
        }

        TargetChoice retaliation = pollRetaliation(dragon, 2);
        if (retaliation != null) {
            return retaliation;
        }

        if (playerPollCooldown-- <= 0) {
            playerPollCooldown = 10;
            if (dragon.isWildAggressionEnabled()) {
                Player player = nearest(
                        context.level(),
                        dragon,
                        Player.class,
                        candidate -> !candidate.isCreative() && !candidate.isSpectator()
                );
                if (player != null) {
                    return targetChoice(player, "aggressive_wild", 3);
                }
            }
        }

        if (huntPollCooldown-- <= 0) {
            huntPollCooldown = HUNT_POLL_INTERVAL_TICKS;
            if (DragonHuntAndEatBehaviour.shouldAcquirePrey(dragon)) {
                LivingEntity prey = DragonFindFoodBehaviour.huntCandidate(dragon, ModTags.EntityTypes.ATROXIIA_HUNT_PREY);
                if (prey != null) {
                    return targetChoice(prey, HUNT_SOURCE, HUNT_PRIORITY);
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canAcquireTargets(Atroxiia dragon) {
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
    protected boolean canRetainTarget(Atroxiia dragon, LivingEntity target, String source) {
        if (HUNT_SOURCE.equals(source)
                && !DragonHuntAndEatBehaviour.shouldRetainHuntTarget(dragon)) {
            return false;
        }
        double range = Math.max(32.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        return dragon.distanceToSqr(target) <= range * range;
    }

    @Override
    protected void targetChanged(Atroxiia dragon,
                                 @Nullable LivingEntity oldTarget,
                                 LivingEntity newTarget,
                                 String oldSource,
                                 String newSource) {
        if (HUNT_SOURCE.equals(newSource)) {
            dragon.markPassiveHuntTarget(newTarget);
        } else if (HUNT_SOURCE.equals(oldSource)) {
            dragon.clearPassiveHuntTarget();
        }
    }

    @Override
    protected void targetCleared(Atroxiia dragon, @Nullable LivingEntity oldTarget, String oldSource) {
        if (HUNT_SOURCE.equals(oldSource)) {
            dragon.clearPassiveHuntTarget();
        }
    }

    @Nullable
    private <E extends LivingEntity> E nearest(ServerLevel level,
                                                Atroxiia dragon,
                                                Class<E> type,
                                                Predicate<E> predicate) {
        return dragon.getVision().nearest(type, predicate);
    }
}
