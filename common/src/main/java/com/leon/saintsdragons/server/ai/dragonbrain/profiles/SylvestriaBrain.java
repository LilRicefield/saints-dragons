package com.leon.saintsdragons.server.ai.dragonbrain.profiles;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourGroup;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.FlyingDragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonBreedBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonExploreBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundWanderBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowOwnerBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonWaterEscapeBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.SetWalkTargetToAttackTargetBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria.SylvestriaCombatBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria.SylvestriaTargetingBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria.SylvestriaWildBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonBasicHuntingStrategy;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFindFoodBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria.SylvestriaHuntingStrategy;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria.SylvestriaPerchBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressionKeeper;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class SylvestriaBrain extends FlyingDragonBrain<Sylvestria> {
    @Override
    public boolean usesDragonScent() {
        return false;
    }

    @Override
    public List<Activity> getDragonBrainActivityPriority() {
        return List.of(Activity.AVOID, Activity.FIGHT, Activity.IDLE);
    }

    @Override
    protected List<DragonBehaviourGroup<Sylvestria>> createBehaviourGroups() {
        SylvestriaCombatBehaviour combat = new SylvestriaCombatBehaviour();
        SylvestriaTargetingBehaviour targeting = new SylvestriaTargetingBehaviour(combat);
        DragonBasicHuntingStrategy<Sylvestria> tamedHunting = new DragonBasicHuntingStrategy<>(
                ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY, targeting::permitsFoodSearch) {
            @Override
            public String rejection(DragonBrainContext<Sylvestria> context) {
                if (!context.dragon().isTame()) return "wild";
                return context.dragon().isAerial() ? "airborne" : super.rejection(context);
            }
        };
        return List.of(
                huntingCoreGroup(30.0F, targeting,
                        new DragonWaterEscapeBehaviour<>(SylvestriaStatProfile.Brain.WATER_ESCAPE_TURN_DEGREES,
                                SylvestriaStatProfile.Brain.WATER_ESCAPE_SPEED)),
                DragonBehaviourGroup.<Sylvestria>activity(Activity.AVOID)
                        .behaviours(new SylvestriaWildBehaviour())
                        .clearMovementWhenStopped()
                        .build(),
                fightGroup(new SetWalkTargetToAttackTargetBehaviour<>(combat::approachRange, combat::isMovementLocked),
                        combat),
                idleGroup(new DragonFindFoodBehaviour<>(new SylvestriaHuntingStrategy()),
                        new DragonFindFoodBehaviour<>(tamedHunting),
                        new DragonBreedBehaviour<>(SylvestriaStatProfile.Brain.BREED_SPEED, Sylvestria.class,
                                SylvestriaStatProfile.Brain.BREED_PARTNER_RANGE, SylvestriaStatProfile.Brain.BREED_DISTANCE_SQR),
                        new SylvestriaPerchBehaviour(),
                        new DragonFollowOwnerBehaviour<>(SylvestriaStatProfile.Brain.OWNER_FOLLOW,
                                dragon -> dragon.startTakeoffSequence(0.12D,
                                        SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS)),
                        new DragonExploreBehaviour<>(SylvestriaStatProfile.Brain.EXPLORATION,
                                dragon -> dragon.isTame() || DragonImpressionKeeper.watched(dragon) == null,
                                (dragon, position) -> true),
                        new DragonGroundWanderBehaviour<>(SylvestriaStatProfile.Brain.WILD_GROUND_WANDER_INTERVAL,
                                SylvestriaStatProfile.Brain.WILD_GROUND_WANDER_ATTEMPTS,
                                dragon -> !dragon.isTame() && DragonImpressionKeeper.watched(dragon) == null,
                                (dragon, position) -> true),
                        new DragonGroundWanderBehaviour<>(SylvestriaStatProfile.Brain.GROUND_WANDER_INTERVAL,
                                1, Sylvestria::isTame, (dragon, position) -> true))
        );
    }

    @Override
    protected boolean selectPriorityActivity(Brain<Sylvestria> brain, Sylvestria dragon) {
        dragon.getWildHandler().observe();
        if (!dragon.getWildHandler().hasPriorityTask()) return false;
        brain.setActiveActivityIfPossible(Activity.AVOID);
        return true;
    }

    @Override
    protected boolean canFight(Sylvestria dragon, @Nullable LivingEntity target) {
        return (dragon.isTame() || dragon.hasAssignedCombatTarget()) && super.canFight(dragon, target) && dragon.canTarget(target)
                && !dragon.isSleepLocked() && !dragon.isInLove() && !dragon.getWildHandler().hasPriorityTask();
    }
}
