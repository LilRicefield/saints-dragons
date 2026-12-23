package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFindFoodBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonHuntAndEatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonTargetingBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPreySearchMemory;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

public final class SylvestriaTargetingBehaviour extends DragonTargetingBehaviour<Sylvestria> {
    private static final String HUNT_SOURCE = "hunt";
    private static final int HUNT_PRIORITY = 7;
    private static final int HUNT_POLL_INTERVAL_TICKS = 10;

    private final SylvestriaCombatBehaviour combat;
    private int huntPollCooldown;

    public SylvestriaTargetingBehaviour(SylvestriaCombatBehaviour combat) {
        this.combat = combat;
    }

    @Override
    protected boolean canAcquireTargets(Sylvestria dragon) {
        return !dragon.isBaby() && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked() && !dragon.isInLove() && !dragon.getWildHandler().hasPriorityTask();
    }

    @Override
    protected @Nullable TargetChoice findPriorityTarget(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        if (standsItsGround(dragon)) {
            TargetChoice ownerDefense = pollOwnerDefense(dragon, 0, 1);
            if (ownerDefense != null) return ownerDefense;
            TargetChoice retaliation = pollRetaliation(dragon, 2);
            if (retaliation != null) return retaliation;
        }
        if (huntPollCooldown-- > 0) return null;
        huntPollCooldown = HUNT_POLL_INTERVAL_TICKS;
        if (!DragonHuntAndEatBehaviour.shouldAcquirePrey(dragon)) return null;
        LivingEntity prey = DragonFindFoodBehaviour.huntCandidate(dragon, ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY);
        return prey == null ? null : targetChoice(prey, HUNT_SOURCE, HUNT_PRIORITY);
    }

    private static boolean standsItsGround(Sylvestria dragon) {
        return dragon.isTame() || dragon.hasAssignedCombatTarget();
    }

    @Override
    protected boolean isUsableTarget(Sylvestria dragon, @Nullable LivingEntity target) {
        return super.isUsableTarget(dragon, target)
                && !target.getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS)
                && (standsItsGround(dragon)
                || DragonPreySearchMemory.isPrey(dragon, target, ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY));
    }

    @Override
    protected boolean canRetainTarget(Sylvestria dragon, LivingEntity target, String source) {
        if (HUNT_SOURCE.equals(source) ? !DragonHuntAndEatBehaviour.shouldRetainHuntTarget(dragon)
                : !standsItsGround(dragon)) return false;
        if (HUNT_SOURCE.equals(source) && !dragon.isTame() && combat.isStalking()
                && !SylvestriaHuntingStrategy.isLonePrey(dragon, target.getUUID(), target.position())) return false;
        double range = Math.max(16.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE)) * 1.5D;
        return canAcquireTargets(dragon) && isUsableTarget(dragon, target)
                && dragon.distanceToSqr(target) <= range * range;
    }

    @Override
    protected void targetChanged(Sylvestria dragon, @Nullable LivingEntity oldTarget,
                                 LivingEntity newTarget, String oldSource, String newSource) {
        if (HUNT_SOURCE.equals(newSource)) {
            dragon.markPassiveHuntTarget(newTarget);
        } else if (HUNT_SOURCE.equals(oldSource)) {
            dragon.clearPassiveHuntTarget();
        }
        combat.beginEngagement(newTarget);
    }

    @Override
    protected void targetCleared(Sylvestria dragon, @Nullable LivingEntity oldTarget, String oldSource) {
        if (HUNT_SOURCE.equals(oldSource)) dragon.clearPassiveHuntTarget();
        combat.endEngagement();
    }
}
