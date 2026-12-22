package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AutonomousFlightBehaviour;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public abstract class SylvestriaTaskBehaviour extends AutonomousFlightBehaviour<Sylvestria> {
    private Map<String, String> details = Map.of();
    private boolean autonomousFlightActive;
    private boolean wasSettling;
    private boolean wasPerching;

    protected SylvestriaTaskBehaviour() {
        super(SylvestriaStatProfile.AutonomousFlightBehaviour.PROFILE,
                SylvestriaStatProfile.AutonomousFlightBehaviour.CRUISE_SPEED,
                SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS);
    }

    @Override
    protected boolean canStart(DragonBrainContext<Sylvestria> context) {
        return taskActive(context.dragon());
    }

    @Override
    protected boolean canContinue(DragonBrainContext<Sylvestria> context) {
        return taskActive(context.dragon());
    }

    protected abstract boolean taskActive(Sylvestria dragon);

    protected boolean canYieldMovement(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        return !dragon.isTakeoff() && !dragon.isLanding() && !hasCommittedAction(dragon)
                && !dragon.getAIMovement().hasActiveLandingTransition();
    }

    @Override
    protected void start(DragonBrainContext<Sylvestria> context) {
        autonomousFlightActive = false;
        wasSettling = context.dragon().getWildHandler().wantsToLand();
        wasPerching = context.dragon().getWildHandler().isPerching();
        if (!context.dragon().isAerial()) context.dragon().getAIMovement().stopAndClearAllMovement();
    }

    @Override
    protected void tick(DragonBrainContext<Sylvestria> context) {
        Sylvestria dragon = context.dragon();
        var wild = dragon.getWildHandler();
        if (dragon.isHuntFoodPursuitActive()) autonomousFlightActive = false;
        if (autonomousFlightActive && !dragon.isAerial() && !dragon.getAIMovement().hasActiveLandingTransition()) {
            super.stop(context);
            autonomousFlightActive = false;
        }
        boolean wasExploringFood = wild.canExploreForFood();
        wild.act(context);
        if (autonomousFlightActive && wild.isAirHunting()) {
            super.stop(context);
            autonomousFlightActive = false;
        }
        if (autonomousFlightActive && wasExploringFood && !wild.canExploreForFood()
                && wild.wantsToLand() && dragon.isAerial() && !dragon.isTakeoff()) {
            beginLandingApproach(context);
        }
        if (!autonomousFlightActive && wasExploringFood && wild.canExploreForFood() && !hasCommittedAction(dragon)
                && canUseAutonomousFlight(dragon) && super.canStart(context)) {
            autonomousFlightActive = true;
            super.start(context);
        }
        if (autonomousFlightActive && (wasSettling && wild.wantsFlightRetreat()
                || wasPerching && !wild.isPerching())) {
            super.stop(context);
            autonomousFlightActive = false;
            if (wild.wantsFlightRetreat() && dragon.getAIMovement().hasActiveLandingTransition()) {
                dragon.getAIMovement().stopAndClearAllMovement();
            }
        }
        wasSettling = wild.wantsToLand();
        wasPerching = wild.isPerching();
        if (autonomousFlightActive && !super.canContinue(context)
                && (!dragon.isAerial() || !canContinueAutonomousFlight(dragon))) {
            super.stop(context);
            autonomousFlightActive = false;
        }
        if (wild.hasTask() && !dragon.isGroundFeatherFlareLocked() && !dragon.isHuntFoodPursuitActive()) {
            if (autonomousFlightActive) {
                super.tick(context);
            } else if (wild.wantsToLand() && dragon.isAerial() && !dragon.isTakeoff()) {
                autonomousFlightActive = true;
                beginLandingApproach(context);
            } else if ((wild.wantsFlightRetreat() || wild.wantsPerchFlight()) && !hasCommittedAction(dragon)) {
                if (dragon.getAIMovement().hasActiveLandingTransition()) {
                    dragon.getAIMovement().stopAndClearAllMovement();
                }
                if (canUseAutonomousFlight(dragon) && super.canStart(context)) {
                    autonomousFlightActive = true;
                    super.start(context);
                }
            }
        }
        Map<String, String> current = new LinkedHashMap<>(wild.debugDetails());
        current.put("flight", autonomousFlightActive ? "shared-autonomous" : "inactive");
        details = Map.copyOf(current);
    }

    @Override
    protected void stop(DragonBrainContext<Sylvestria> context) {
        super.stop(context);
        autonomousFlightActive = false;
        wasSettling = false;
        wasPerching = false;
        context.dragon().getAIMovement().stopAndClearAllMovement();
        context.memories().erase(DragonMemories.MOVEMENT_INTENT);
        context.memories().erase(DragonMemories.LOOK_TARGET);
    }

    @Override
    protected boolean canUseAutonomousFlight(Sylvestria dragon) {
        return super.canUseAutonomousFlight(dragon) && dragon.getWildHandler().hasTask()
                && !dragon.isInWaterOrBubble() && !dragon.isInLava()
                && (dragon.getWildHandler().wantsFlightRetreat() || dragon.getWildHandler().wantsPerchFlight()
                || dragon.getWildHandler().canExploreForFood());
    }

    @Override
    protected boolean canContinueAutonomousFlight(Sylvestria dragon) {
        return super.canContinueAutonomousFlight(dragon) && dragon.getWildHandler().hasTask()
                && (dragon.getWildHandler().wantsFlightRetreat() || dragon.getWildHandler().wantsToLand()
                || dragon.getWildHandler().wantsPerchFlight() || dragon.getWildHandler().canExploreForFood());
    }

    @Override
    protected boolean shouldTakeOff(Sylvestria dragon) {
        if (dragon.getWildHandler().canExploreForFood()) return super.shouldTakeOff(dragon);
        return dragon.getWildHandler().wantsFlightRetreat() || dragon.getWildHandler().wantsPerchFlight();
    }

    @Override
    protected boolean shouldKeepFlying(Sylvestria dragon) {
        if (dragon.getWildHandler().canExploreForFood()) return super.shouldKeepFlying(dragon);
        return dragon.getWildHandler().wantsFlightRetreat() || dragon.getWildHandler().wantsPerchFlight();
    }

    @Override
    protected boolean shouldLandNow(Sylvestria dragon) {
        if (dragon.getWildHandler().isPerchScouting()) return false;
        Vec3 perch = dragon.getWildHandler().getPerchTarget();
        if (dragon.getWildHandler().wantsPerchFlight() && perch != null) {
            return !dragon.isTakeoff() && dragon.getY() >= perch.y + 0.5D
                    && dragon.position().distanceToSqr(DragonLandingSites.approachPosition(perch)) <= 64.0D;
        }
        return super.shouldLandNow(dragon);
    }

    @Override
    protected boolean usesAmbientCourse(Sylvestria dragon) {
        return super.usesAmbientCourse(dragon) && dragon.getWildHandler().canExploreForFood()
                && !dragon.getWildHandler().wantsPerchFlight() && !dragon.getWildHandler().wantsFlightRetreat();
    }

    @Override
    protected @Nullable Vec3 findCruiseTarget(Sylvestria dragon) {
        var wild = dragon.getWildHandler();
        if (wild.wantsPerchFlight()) {
            Vec3 target = wild.nextPerchFlightTarget();
            return target != null && dragon.getAIMovement().flightSpace().fits(target) ? target : null;
        }
        if (wild.isScoutingHuntingGround()) {
            return findCruiseTarget(dragon, Wild.FOOD_SEARCH_RANGE / 2.0D, Wild.FOOD_SEARCH_RANGE);
        }
        return super.findCruiseTarget(dragon);
    }

    @Override
    protected @Nullable Vec3 getLandingTarget(Sylvestria dragon) {
        var wild = dragon.getWildHandler();
        return wild.isSeekingFood() ? wild.getFoodSearchTarget() : wild.getPerchTarget();
    }

    @Override
    protected int getLandingCooldownTicks(Sylvestria dragon) {
        return dragon.getWildHandler().wantsFlightRetreat() || dragon.getWildHandler().wantsPerchFlight()
                ? 0 : super.getLandingCooldownTicks(dragon);
    }

    @Override
    protected int getCruiseTargetAttempts(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.TARGET_ATTEMPTS;
    }

    @Override
    protected double getCruiseTurnDegrees(Sylvestria dragon) {
        var wild = dragon.getWildHandler();
        return wild.wantsFlightRetreat() || wild.isScoutingHuntingGround() ? 360.0D : super.getCruiseTurnDegrees(dragon);
    }

    @Override
    protected double getCruiseMinRange(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.MIN_RANGE;
    }

    @Override
    protected double getCruiseExtraRange(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.EXTRA_RANGE;
    }

    @Override
    protected double getMaxHeightAboveGround(Sylvestria dragon) {
        return dragon.getPreferredFlightAltitude();
    }

    @Override
    protected boolean isCruiseTargetAllowed(Sylvestria dragon, Vec3 target) {
        var wild = dragon.getWildHandler();
        if (wild.canExploreForFood() && !wild.isInHuntingGround(target)) return false;
        Vec3 threat = wild.getThreatPosition();
        if (threat == null) return true;
        Vec3 away = dragon.position().subtract(threat).multiply(1.0D, 0.0D, 1.0D);
        Vec3 travel = target.subtract(dragon.position()).multiply(1.0D, 0.0D, 1.0D);
        return travel.dot(away) >= 0.0D;
    }

    @Override
    protected boolean shouldUseAutonomousDiveTarget(Sylvestria dragon, Vec3 target) {
        return false;
    }

    @Override
    protected double getLandingSpeed(Sylvestria dragon) {
        return SylvestriaStatProfile.Landing.APPROACH_SPEED;
    }

    @Override
    public Map<String, String> getDragonBrainDebugDetails() {
        return details;
    }
}
