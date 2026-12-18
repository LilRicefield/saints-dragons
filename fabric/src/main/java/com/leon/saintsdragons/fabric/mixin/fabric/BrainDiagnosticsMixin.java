package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.ai.dragonbrain.debug.DragonBrainDiagnostics;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Map;
import java.util.Set;

@Mixin(Brain.class)
abstract class BrainDiagnosticsMixin implements DragonBrainDiagnostics.Access {
    @Shadow @Final private Map<Integer, Map<Activity, Set<BehaviorControl<?>>>> availableBehaviorsByPriority;

    @Override
    public Map<Integer, Map<Activity, Set<BehaviorControl<?>>>> saintsdragons$behaviours() {
        return availableBehaviorsByPriority;
    }
}
