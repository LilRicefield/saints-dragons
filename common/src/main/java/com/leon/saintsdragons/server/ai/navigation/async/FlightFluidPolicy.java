package com.leon.saintsdragons.server.ai.navigation.async;

import com.leon.saintsdragons.server.entity.interfaces.DragonMovementCapable;
import com.leon.saintsdragons.server.entity.interfaces.SemiAquaticDragon;
import java.util.function.Predicate;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.material.FluidState;

public final class FlightFluidPolicy {
    private static final Predicate<FluidState> NONE = fluid -> false;
    private static final Predicate<FluidState> LAVA = fluid -> fluid.is(FluidTags.LAVA);
    private static final Predicate<FluidState> WATER_AND_LAVA = fluid -> fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA);

    private FlightFluidPolicy() { }

    public static Predicate<FluidState> blockingFluids(Mob dragon) {
        return canSwim(dragon) ? LAVA : WATER_AND_LAVA;
    }

    static Predicate<FluidState> nodeBlockingFluids(Mob dragon) {
        boolean water = !dragon.isInWaterOrBubble() && !canSwim(dragon);
        boolean lava = !dragon.isInLava();
        if (!water && !lava) return NONE;
        return fluid -> !fluid.isEmpty()
                && (water && fluid.is(FluidTags.WATER) || lava && fluid.is(FluidTags.LAVA));
    }

    private static boolean canSwim(Mob dragon) {
        return dragon instanceof SemiAquaticDragon
                && dragon instanceof DragonMovementCapable movement && movement.canSwim();
    }
}
