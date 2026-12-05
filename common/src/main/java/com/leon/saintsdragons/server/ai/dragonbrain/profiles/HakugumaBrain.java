package com.leon.saintsdragons.server.ai.dragonbrain.profiles;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourGroup;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundFollowOwnerBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonGroundWanderBehaviour;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class HakugumaBrain extends DragonBrainProfile<Hakuguma> {
    @Override
    public List<Activity> getDragonBrainActivityPriority() {
        return List.of(Activity.IDLE);
    }

    @Override
    protected List<DragonBehaviourGroup<Hakuguma>> createBehaviourGroups() {
        return List.of(
                coreGroup(HakugumaStatProfile.Brain.LOOK_TURN_SPEED),
                idleGroup(
                        new DragonGroundFollowOwnerBehaviour<>(DragonGroundFollowOwnerBehaviour.Config.standardAdult()),
                        new DragonGroundWanderBehaviour<>(HakugumaStatProfile.Brain.WANDER_INTERVAL_TICKS)));
    }

    @Override
    protected boolean canFight(Hakuguma dragon, @Nullable LivingEntity target) {
        return false;
    }
}
