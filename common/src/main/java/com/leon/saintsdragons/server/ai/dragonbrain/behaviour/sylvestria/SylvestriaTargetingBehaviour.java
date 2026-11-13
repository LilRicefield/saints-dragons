package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonTargetingBehaviour;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

public final class SylvestriaTargetingBehaviour extends DragonTargetingBehaviour<Sylvestria> {
    private final SylvestriaCombatBehaviour combat;

    public SylvestriaTargetingBehaviour(SylvestriaCombatBehaviour combat) {
        this.combat = combat;
    }

    @Override
    protected boolean isTargetingEnabled(Sylvestria dragon) {
        return dragon.isTame() || dragon.hasAssignedCombatTarget();
    }

    @Override
    protected boolean canAcquireTargets(Sylvestria dragon) {
        return (dragon.isTame() || dragon.hasAssignedCombatTarget()) && !dragon.isBaby() && dragon.isAlive() && !dragon.isDying()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isOrderedToSit()
                && !dragon.isSleepLocked() && !dragon.isInLove() && !dragon.getWildHandler().hasPriorityTask();
    }

    @Override
    protected @Nullable TargetChoice findPriorityTarget(DragonBrainContext<Sylvestria> context) {
        TargetChoice ownerDefense = pollOwnerDefense(context.dragon(), 0, 1);
        return ownerDefense != null ? ownerDefense : pollRetaliation(context.dragon(), 2);
    }

    @Override
    protected boolean isUsableTarget(Sylvestria dragon, @Nullable LivingEntity target) {
        return super.isUsableTarget(dragon, target)
                && !target.getType().is(ModTags.EntityTypes.SYLVESTRIA_THREATS);
    }

    @Override
    protected boolean canRetainTarget(Sylvestria dragon, LivingEntity target, String source) {
        double range = Math.max(16.0D, dragon.getAttributeValue(Attributes.FOLLOW_RANGE)) * 1.5D;
        return canAcquireTargets(dragon) && isUsableTarget(dragon, target)
                && dragon.distanceToSqr(target) <= range * range;
    }

    @Override
    protected void targetChanged(Sylvestria dragon, @Nullable LivingEntity oldTarget,
                                 LivingEntity newTarget, String oldSource, String newSource) {
        combat.beginEngagement(newTarget);
    }

    @Override
    protected void targetCleared(Sylvestria dragon, @Nullable LivingEntity oldTarget, String oldSource) {
        combat.endEngagement();
    }
}
