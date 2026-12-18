package com.leon.saintsdragons.server.ai.dragonbrain.debug;

import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read the installed behaviours only when a selected dragon is inspected. */
public final class DragonBrainDiagnostics {
    private DragonBrainDiagnostics() {}

    public interface Access {
        Map<Integer, Map<Activity, Set<BehaviorControl<?>>>> saintsdragons$behaviours();
    }

    public static List<RegisteredBehaviour> getBehaviours(Brain<?> brain) {
        if (!(brain instanceof Access access)) return List.of();
        List<RegisteredBehaviour> result = new ArrayList<>();
        access.saintsdragons$behaviours().forEach((priority, activities) ->
                activities.forEach((activity, controls) -> controls.forEach(control ->
                        result.add(new RegisteredBehaviour(activity, priority, control)))));
        return result;
    }

    public record RegisteredBehaviour(Activity activity,
                                      int priority,
                                      BehaviorControl<?> behaviour) {
    }
}
