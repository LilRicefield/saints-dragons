package com.leon.saintsdragons.server.ai.dragonbrain.profiles;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourGroup;
import com.leon.saintsdragons.server.ai.dragonbrain.GroundDragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AsyncWaterChaseTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonBreedBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonExploreBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowParentBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundFollowOwnerBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundWanderBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonWaterEscapeBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.SetWalkTargetToAttackTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma.HakugumaGroundCombatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma.HakugumaTargetingBehaviour;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class HakugumaBrain extends GroundDragonBrain<Hakuguma> {
    @Override
    protected List<DragonBehaviourGroup<Hakuguma>> createBehaviourGroups() {
        return List.of(
                coreGroup(HakugumaStatProfile.Brain.LOOK_TURN_SPEED, new HakugumaTargetingBehaviour()),
                fightGroup(
                        new SetWalkTargetToAttackTargetBehaviour<>(HakugumaGroundCombatBehaviour::meleeStopRange,
                                (dragon, target) -> HakugumaGroundCombatBehaviour.isMovementCommitted(dragon)),
                        new AsyncWaterChaseTargetBehaviour<>(HakugumaStatProfile.Brain.WATER_CHASE_SPEED,
                                HakugumaStatProfile.Brain.WATER_CHASE_TURN_DEGREES),
                        new HakugumaGroundCombatBehaviour()),
                idleGroup(
                        new DragonWaterEscapeBehaviour<>(HakugumaStatProfile.Brain.WATER_ESCAPE_TURN_DEGREES,
                                HakugumaStatProfile.Brain.WATER_ESCAPE_SPEED),
                        new DragonFollowParentBehaviour<>(Hakuguma.class),
                        new DragonBreedBehaviour<>(HakugumaStatProfile.Brain.BREED_SPEED, Hakuguma.class,
                                HakugumaStatProfile.Brain.BREED_PARTNER_RANGE, HakugumaStatProfile.Brain.BREED_DISTANCE_SQR),
                        new DragonGroundFollowOwnerBehaviour<>(DragonGroundFollowOwnerBehaviour.Config.standardAdult()),
                        new DragonExploreBehaviour<>(HakugumaStatProfile.Brain.EXPLORATION),
                        new DragonGroundWanderBehaviour<>(HakugumaStatProfile.Brain.WANDER_INTERVAL_TICKS)));
    }

    @Override
    protected boolean canFight(Hakuguma dragon, @Nullable LivingEntity target) {
        return super.canFight(dragon, target)
                && dragon.canTarget(target)
                && !dragon.isBaby()
                && !dragon.isTamingStunned()
                && !dragon.isPassenger()
                && (dragon.isGroundedForAction() || dragon.isInWaterOrBubble());
    }

    @Override
    protected boolean withinAggroRange(Hakuguma dragon, LivingEntity target) {
        double range = Math.max(HakugumaStatProfile.Brain.MIN_AGGRO_RANGE, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        return dragon.distanceToSqr(target) <= range * range;
    }
}
