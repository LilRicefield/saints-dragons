package com.leon.saintsdragons.server.ai.dragonbrain.profiles;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourGroup;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonTargetLifecycle;
import com.leon.saintsdragons.server.ai.dragonbrain.GroundDragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AsyncWaterChaseTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonBreedBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonExploreBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFindFoodBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowParentBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundFollowOwnerBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundWanderBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonWaterEscapeBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.ReturnToRoostBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.SetWalkTargetToAttackTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma.HakugumaGroundCombatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.hakuguma.HakugumaTargetingBehaviour;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class HakugumaBrain extends GroundDragonBrain<Hakuguma> {
    @Override
    protected boolean selectPriorityActivity(Brain<Hakuguma> brain, Hakuguma dragon) {
        if (!dragon.hasRoostTerritory()) {
            return false;
        }
        LivingEntity target = brain.getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target != null && !withinAggroRange(dragon, target)) {
            DragonTargetLifecycle.clearCombatTarget(brain, dragon, true);
            target = null;
        }

        boolean wantsSleep = wantsRoostSleep(dragon);
        boolean keepsFighting = wantsSleep
                && (isRecentAttacker(dragon, target) || isRoostIntruder(dragon, target));
        if (target != null && wantsSleep && !keepsFighting) {
            DragonTargetLifecycle.clearCombatTarget(brain, dragon, true);
        }

        if (dragon.isOutsideRoostTerritory() || wantsSleep && !keepsFighting) {
            brain.useDefaultActivity();
            return true;
        }
        return false;
    }

    @Override
    protected List<DragonBehaviourGroup<Hakuguma>> createBehaviourGroups() {
        HakugumaTargetingBehaviour targeting = new HakugumaTargetingBehaviour();
        return List.of(
                huntingCoreGroup(HakugumaStatProfile.Brain.LOOK_TURN_SPEED, targeting),
                fightGroup(
                        new SetWalkTargetToAttackTargetBehaviour<>(HakugumaGroundCombatBehaviour::meleeStopRange,
                                (dragon, target) -> HakugumaGroundCombatBehaviour.isMovementCommitted(dragon)),
                        new AsyncWaterChaseTargetBehaviour<>(HakugumaStatProfile.Brain.WATER_CHASE_SPEED,
                                HakugumaStatProfile.Brain.WATER_CHASE_TURN_DEGREES),
                        new HakugumaGroundCombatBehaviour()),
                idleGroup(
                        new DragonFindFoodBehaviour<>(ModTags.EntityTypes.HAKUGUMA_HUNT_PREY, targeting::permitsFoodSearch,
                                Hakuguma::isWithinRoostWanderArea, false),
                        new DragonWaterEscapeBehaviour<>(HakugumaStatProfile.Brain.WATER_ESCAPE_TURN_DEGREES,
                                HakugumaStatProfile.Brain.WATER_ESCAPE_SPEED),
                        new DragonFollowParentBehaviour<>(Hakuguma.class),
                        new DragonBreedBehaviour<>(HakugumaStatProfile.Brain.BREED_SPEED, Hakuguma.class,
                                HakugumaStatProfile.Brain.BREED_PARTNER_RANGE, HakugumaStatProfile.Brain.BREED_DISTANCE_SQR),
                        new ReturnToRoostBehaviour<>(HakugumaStatProfile.Roost.PROFILE,
                                HakugumaStatProfile.Brain.ROOST_RETURN_SWIM_SPEED,
                                HakugumaStatProfile.Brain.ROOST_RETURN_SWIM_TURN_DEGREES),
                        new DragonGroundFollowOwnerBehaviour<>(DragonGroundFollowOwnerBehaviour.Config.standardAdult()),
                        new DragonExploreBehaviour<>(HakugumaStatProfile.Brain.EXPLORATION,
                                dragon -> !dragon.shouldSuspendRoostWandering(), Hakuguma::isWithinRoostWanderArea),
                        new DragonGroundWanderBehaviour<>(HakugumaStatProfile.Brain.WANDER_INTERVAL_TICKS, 10,
                                dragon -> !dragon.shouldSuspendRoostWandering(), Hakuguma::isWithinRoostWanderArea)));
    }

    @Override
    protected double seatReturnSwimSpeed() {
        return HakugumaStatProfile.Brain.ROOST_RETURN_SWIM_SPEED;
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
        if (dragon.hasRoostTerritory()) {
            return dragon.isWithinRoostTerritory(target.position());
        }
        double range = Math.max(HakugumaStatProfile.Brain.MIN_AGGRO_RANGE, dragon.getAttributeValue(Attributes.FOLLOW_RANGE));
        return dragon.distanceToSqr(target) <= range * range;
    }

    private static boolean wantsRoostSleep(Hakuguma dragon) {
        return dragon.wantsToSleep()
                && dragon.isAlive()
                && !dragon.isDying()
                && !dragon.isVehicle()
                && !dragon.isPassenger()
                && !dragon.isOrderedToSit()
                && !dragon.isSleeping()
                && !dragon.isSleepTransitioning();
    }

    private static boolean isRoostIntruder(Hakuguma dragon, @Nullable LivingEntity target) {
        return dragon.isWildAggressionEnabled()
                && target instanceof Player player
                && !player.isCreative()
                && !player.isSpectator()
                && dragon.isInsideRoostStructure(player.position());
    }

    private static boolean isRecentAttacker(Hakuguma dragon, @Nullable LivingEntity target) {
        if (!DragonTargetLifecycle.isValidTarget(dragon, target)) {
            return false;
        }
        int attackTick;
        if (dragon.getLastDamager() == target) {
            attackTick = dragon.getLastDamagerTimestamp();
        } else if (dragon.getLastHurtByMob() == target) {
            attackTick = dragon.getLastHurtByMobTimestamp();
        } else {
            return false;
        }
        int ticksSinceAttack = dragon.tickCount - attackTick;
        return attackTick > 0 && ticksSinceAttack >= 0
                && ticksSinceAttack < HakugumaStatProfile.Brain.RECENT_ATTACKER_PRIORITY_TICKS;
    }
}
