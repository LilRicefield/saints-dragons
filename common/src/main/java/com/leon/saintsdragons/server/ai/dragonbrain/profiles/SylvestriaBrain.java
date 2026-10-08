package com.leon.saintsdragons.server.ai.dragonbrain.profiles;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourGroup;
import com.leon.saintsdragons.server.ai.dragonbrain.FlyingDragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundWanderBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonFollowOwnerBehaviour;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.entity.LivingEntity;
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
        return List.of(Activity.IDLE);
    }

    @Override
    protected List<DragonBehaviourGroup<Sylvestria>> createBehaviourGroups() {
        return List.of(
                coreGroup(30.0F),
                idleGroup(new DragonFollowOwnerBehaviour<>(SylvestriaStatProfile.Brain.OWNER_FOLLOW,
                                dragon -> dragon.startTakeoffSequence(0.12D,
                                        SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS)),
                        new DragonGroundWanderBehaviour<>(
                        SylvestriaStatProfile.Brain.GROUND_WANDER_SPEED,
                        SylvestriaStatProfile.Brain.GROUND_WANDER_INTERVAL))
        );
    }

    @Override
    protected boolean canFight(Sylvestria dragon, @Nullable LivingEntity target) {
        return false;
    }
}
