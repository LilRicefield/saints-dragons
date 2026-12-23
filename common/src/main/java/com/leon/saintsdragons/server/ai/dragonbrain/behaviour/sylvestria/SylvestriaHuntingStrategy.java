package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.DragonBasicHuntingStrategy;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public final class SylvestriaHuntingStrategy extends DragonBasicHuntingStrategy<Sylvestria> {
    private String berries = "idle";

    public SylvestriaHuntingStrategy(BooleanSupplier targetingAllowed) {
        super(ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY, targetingAllowed, (dragon, position) -> true, false,
                new SearchFlight());
    }

    public static boolean isLonePrey(Sylvestria dragon, UUID prey, Vec3 position) {
        return dragon.getVision().recentObservations().stream()
                .filter(other -> !other.uuid().equals(prey)
                        && other.type().is(ModTags.EntityTypes.SYLVESTRIA_HUNT_PREY)
                        && other.position().distanceToSqr(position) <= Wild.HUNT_COMPANION_RADIUS * Wild.HUNT_COMPANION_RADIUS)
                .count() < Wild.HUNT_MAX_GROUP_SIZE;
    }

    @Override
    protected boolean prefersPrey(Sylvestria dragon, UUID prey, Vec3 position) {
        return dragon.isTame() || isLonePrey(dragon, prey, position);
    }

    @Override
    public String rejection(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        String wild = dragon.getWildHandler().foodRejection();
        if (wild != null) return wild;
        if (dragon.isTame() && dragon.isAerial() && !dragon.isForaging()) return "airborne";
        return super.rejection(context);
    }

    @Override
    public void tick(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        var foraging = dragon.getWildHandler().getBerryForaging();
        boolean picking = !dragon.isTame() && !context.memories().has(DragonMemories.FOOD_SEARCH_PREY)
                && foraging.forage(context);
        berries = foraging.debugSummary();
        if (picking) {
            stopExploration(context);
            return;
        }
        super.tick(context);
    }

    @Override
    public void stop(DragonBrainContext<Sylvestria> context) {
        context.dragon().getWildHandler().getBerryForaging().stop();
        super.stop(context);
    }

    @Override
    public Map<String, String> debugDetails() {
        Map<String, String> details = new LinkedHashMap<>(super.debugDetails());
        details.put("berries", berries);
        return details;
    }

    private static final class SearchFlight extends SylvestriaFlightBehaviour {
        @Override
        protected boolean canUseAutonomousFlight(Sylvestria dragon) {
            return super.canUseAutonomousFlight(dragon) && !isGroundedByTaming(dragon);
        }

        @Override
        protected boolean canContinueAutonomousFlight(Sylvestria dragon) {
            return super.canContinueAutonomousFlight(dragon) && !isGroundedByTaming(dragon);
        }

        @Override
        protected boolean shouldLandWhenAutonomousFlightBlocked(Sylvestria dragon) {
            return isGroundedByTaming(dragon);
        }
    }
}
