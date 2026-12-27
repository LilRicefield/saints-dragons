package com.leon.saintsdragons.server.ai.dragonbrain.tactical;

import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DragonWaterBreach {
    private static final double SURFACE_CLEARANCE = 0.75D;
    private static final double SURFACE_REACH = 1.25D;
    private static final double AIR_LIFT = 3.0D;
    private static final double LIFT_SPEED = 0.28D;
    private static final int EXTRA_LIFT_TICKS = 10;

    private DragonWaterBreach() {}

    public static @Nullable Vec3 findExit(RideableFlyingDragon dragon) {
        double surface = DragonSurfaceAttackFlight.surfaceHeight(dragon.level(), dragon.blockPosition());
        if (!Double.isFinite(surface)) return null;
        Vec3 exit = new Vec3(dragon.getX(), surface + SURFACE_CLEARANCE, dragon.getZ());
        return dragon.getAIMovement().flightSpace().fits(exit) && headroomClear(dragon, exit) ? exit : null;
    }

    public static boolean canLaunch(RideableFlyingDragon dragon, @Nullable Vec3 exit) {
        return exit != null && dragon.canStartAiWaterBreachTakeoffSequence()
                && dragon.getBoundingBox().maxY >= exit.y - SURFACE_REACH;
    }

    public static boolean headroomClear(RideableFlyingDragon dragon, Vec3 exit) {
        return dragon.getAIMovement().flightSpace().takeoffHeadroomClear(lift(dragon, exit));
    }

    public static void launch(RideableFlyingDragon dragon, Vec3 exit) {
        dragon.getAiSwimController().stop();
        dragon.getAIMovement().stop();
        int animationTicks = dragon instanceof DragonAirCombatSettingsProvider settings
                ? settings.getAiAirCombatSettings().takeoffAnimationTicks() : 0;
        dragon.startAiWaterBreachTakeoffSequence(LIFT_SPEED,
                Math.max(animationTicks, Mth.ceil(lift(dragon, exit) / LIFT_SPEED) + EXTRA_LIFT_TICKS));
    }

    private static double lift(RideableFlyingDragon dragon, Vec3 exit) {
        return Math.max(AIR_LIFT, exit.y - dragon.getY() + AIR_LIFT);
    }
}
