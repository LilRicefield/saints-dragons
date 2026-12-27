package com.leon.saintsdragons.server.ai.dragonbrain.tactical;

import com.leon.saintsdragons.server.ai.DragonAirCombatHelper;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.GroundPursuitFlightSettings;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonFlightEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerception;
import com.leon.saintsdragons.server.ai.navigation.async.DragonFlightSpace;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class DragonCombatFlightState {
    private static final int FLYING_TARGET_TICKS = 20 * 5;
    private final RideableFlyingDragon dragon;
    private final Supplier<DragonCombatFlightProfile> profileProvider;
    private DragonCombatFlightProfile observedProfile;
    private final BooleanSupplier rangedReady;
    private final BooleanSupplier actionCommitted;
    private final GroundPursuitFlightSettings landing = GroundPursuitFlightSettings.standard();
    private UUID targetId;
    private long nextObservation;
    private long airborneSince = -1;
    private long groundedSince = -1;
    private long mediumSince;
    private long maneuverUntil;
    private long rangedFlightDeferredUntil;
    private long nextSpaceCheck;
    private long nextLandingSearch;
    private long landingRetryAt;
    private long landingProgressAt;
    private Vec3 landingProgressPosition;
    private long nextLandingValidation;
    private long nextVariation;
    private int airPreference;
    private long revision;
    private long handoffRevision;
    private boolean wasAerial;
    private boolean targetNeedsFlight;
    private boolean targetSettled;
    private boolean openingAvailable;
    private Vec3 landingPosition;
    private boolean waterLanding;
    private boolean courseLanding;
    private int rangedHits;
    private long airCombatStarted = -1;
    private long groundRestUntil;
    private boolean endingSortie;
    private Vec3 observedTargetPosition;
    private Vec3 observedTargetVelocity = Vec3.ZERO;
    private long observedTargetTick;
    private String handoff = "idle";
    private String lastLandingFailure = "none";

    public DragonCombatFlightState(RideableFlyingDragon dragon, DragonCombatFlightProfile profile,
                                   BooleanSupplier rangedReady, BooleanSupplier actionCommitted) {
        this(dragon, () -> profile, rangedReady, actionCommitted);
    }

    public DragonCombatFlightState(RideableFlyingDragon dragon, Supplier<DragonCombatFlightProfile> profileProvider,
                                   BooleanSupplier rangedReady, BooleanSupplier actionCommitted) {
        this.dragon = dragon;
        this.profileProvider = profileProvider;
        this.rangedReady = rangedReady;
        this.actionCommitted = actionCommitted;
    }

    public static @Nullable DragonCombatFlightState get(DragonEntity dragon) {
        return dragon instanceof DragonAirCombatSettingsProvider provider ? provider.getCombatFlightState() : null;
    }

    public void observe() {
        long now = dragon.level().getGameTime();
        DragonCombatFlightProfile profile = profileProvider.get();
        if (!profile.equals(observedProfile)) {
            observedProfile = profile;
            nextSpaceCheck = 0;
            revision++;
        }
        LivingEntity target = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        UUID currentId = target == null ? null : target.getUUID();
        if (!Objects.equals(targetId, currentId)) {
            targetId = currentId;
            airborneSince = groundedSince = -1;
            targetNeedsFlight = targetSettled = false;
            landingPosition = null;
            waterLanding = false;
            courseLanding = false;
            observedTargetPosition = null;
            observedTargetVelocity = Vec3.ZERO;
            nextObservation = nextLandingSearch = nextSpaceCheck = 0;
            nextLandingValidation = 0;
            lastLandingFailure = "none";
            mediumSince = now;
            maneuverUntil = 0;
            rangedFlightDeferredUntil = 0;
            landingProgressPosition = null;
            revision++;
            handoffRevision++;
        }
        if (wasAerial != dragon.isAerial()) {
            wasAerial = dragon.isAerial();
            mediumSince = now;
            if (wasAerial) {
                airCombatStarted = target == null ? -1 : now;
                rangedHits = 0;
                endingSortie = false;
            }
            if (!wasAerial) {
                if (endingSortie) groundRestUntil = now + profile.groundCommitmentTicks();
                airCombatStarted = -1;
                endingSortie = false;
                landingProgressPosition = null;
                landingPosition = null;
                waterLanding = false;
                courseLanding = false;
                dragon.getBrain().eraseMemory(DragonMemories.TACTICAL_LANDING_POSITION);
                dragon.getBrain().eraseMemory(DragonMemories.GROUND_ROUTE_ABANDONED);
                handoff = dragon.isInWaterOrBubble() ? "water:combat-plan" : "grounded:combat-plan";
            }
            revision++;
        }
        if (dragon.isAerial() && target != null && airCombatStarted < 0) airCombatStarted = now;
        if (target == null || !dragon.getBrain().getMemory(DragonMemories.TARGET_VISIBLE).orElse(false)) {
            if (!DragonPerception.isSightInterruption(dragon.getBrain())) airborneSince = groundedSince = -1;
            observedTargetPosition = null;
            observedTargetVelocity = Vec3.ZERO;
            finishOverdueSortie(target, profile, now);
            return;
        }
        if (now < nextObservation) return;
        nextObservation = now + 4;
        Entity anchor = DragonTargetingHelper.movementAnchor(target);
        if (observedTargetPosition != null && now > observedTargetTick) {
            observedTargetVelocity = anchor.position().subtract(observedTargetPosition).scale(1.0D / (now - observedTargetTick));
        }
        observedTargetPosition = anchor.position();
        observedTargetTick = now;
        boolean supported = anchor.onGround() || anchor.isInWaterOrBubble();
        double height = supported ? 0.0D : DragonFlightSpace.heightAboveLocalFloor(anchor, 12.0D);
        boolean separated = !supported && (height > 2.5D || anchor.getY() - pursuitHeight() > 4.5D);
        if (separated) {
            if (airborneSince < 0) airborneSince = now;
            groundedSince = -1;
        } else {
            airborneSince = -1;
            // Jumping close to a floor still leaves a ground approach available.
            if (groundedSince < 0) groundedSince = now;
        }
        boolean needsFlight = separated && now - airborneSince >= profile.airborneConfirmationTicks();
        boolean settled = !separated && (targetSettled
                || groundedSince >= 0 && now - groundedSince >= profile.groundedConfirmationTicks());
        // A brief touchdown does not cancel an established aerial pursuit.
        if (targetNeedsFlight && !settled) needsFlight = true;
        if (needsFlight != targetNeedsFlight || settled != targetSettled) revision++;
        targetNeedsFlight = needsFlight;
        targetSettled = settled;
        if (endingSortie && targetKeepsFlying(now)) {
            endingSortie = false;
            rangedHits = 0;
            revision++;
        } else {
            finishOverdueSortie(target, profile, now);
        }
    }

    private boolean targetKeepsFlying(long now) {
        return targetNeedsFlight && airborneSince >= 0 && now - airborneSince >= FLYING_TARGET_TICKS;
    }

    private void finishOverdueSortie(@Nullable LivingEntity target, DragonCombatFlightProfile profile, long now) {
        if (target == null || !dragon.isAerial() || targetNeedsFlight || airborneSince >= 0) return;
        if (profile.maximumAirCombatTicks() > 0 && airCombatStarted >= 0
                && now - airCombatStarted >= profile.maximumAirCombatTicks()) finishSortie();
    }

    public long revision() {
        return revision;
    }

    public long handoffRevision() {
        return handoffRevision;
    }

    public boolean targetNeedsFlight() {
        return targetNeedsFlight;
    }

    public Vec3 targetVelocity() {
        return observedTargetVelocity;
    }

    public void deferRangedFlightFor(int ticks) {
        rangedFlightDeferredUntil = Math.max(rangedFlightDeferredUntil, dragon.level().getGameTime() + ticks);
        maneuverUntil = Math.min(maneuverUntil, dragon.level().getGameTime() + 20);
        revision++;
    }

    public boolean wantsFlight() {
        return tactic() == DragonTactic.AERIAL_PURSUIT;
    }

    public boolean wantsLanding() {
        return tactic() == DragonTactic.LANDING_APPROACH;
    }

    private DragonTactic tactic() {
        LivingEntity target = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null) return DragonTactic.NONE;
        return dragon.getBrain().getMemory(DragonMemories.TACTICAL_COMMITMENT)
                .filter(plan -> target.getUUID().equals(plan.targetUuid()))
                .map(DragonTacticalCommitment::tactic).orElse(DragonTactic.NONE);
    }

    public void holdFlightFor(int ticks) {
        long now = dragon.level().getGameTime();
        maneuverUntil = Math.max(maneuverUntil, now + (now < rangedFlightDeferredUntil ? Math.min(ticks, 20) : ticks));
    }

    public void recordRangedHit(UUID target) {
        DragonCombatFlightProfile profile = profileProvider.get();
        if (!dragon.isAerial() || !Objects.equals(targetId, target) || targetNeedsFlight
                || profile.rangedHitsBeforeLanding() <= 0) return;
        rangedHits++;
        if (rangedHits >= profile.rangedHitsBeforeLanding()) finishSortie();
    }

    private void finishSortie() {
        if (endingSortie) return;
        endingSortie = true;
        maneuverUntil = 0;
        if (!hasLandingReservation()) {
            landingPosition = null;
            courseLanding = false;
        }
        nextLandingSearch = 0;
        revision++;
    }

    public boolean isEndingSortie() {
        return endingSortie && dragon.isAerial();
    }

    public boolean hasCommittedManeuver() {
        return dragon.isAerial() && (endingSortie || wantsFlight() && dragon.level().getGameTime() < maneuverUntil
                || wantsLanding() && hasLandingReservation());
    }

    public List<Option> options(LivingEntity target, Vec3 focus) {
        observe();
        DragonCombatFlightProfile profile = observedProfile;
        long now = dragon.level().getGameTime();
        List<Option> options = new ArrayList<>();
        if (endingSortie && dragon.isAerial() && profile.landAlongCourse()) {
            if (!actionCommitted.getAsBoolean() && !dragon.isTakeoff()
                    && DragonFlightEligibility.movementBlockReason(dragon) == null && now >= landingRetryAt) {
                findCourseLanding(target, focus, now);
                if (landingPosition != null) {
                    options.add(new Option(DragonTactic.LANDING_APPROACH, 220, landingPosition, "sortie-complete:land-ahead"));
                    return options;
                }
            }
            options.add(new Option(DragonTactic.AERIAL_PURSUIT, 140, focus, "sortie-complete:finish-pass-or-find-ground"));
            return options;
        }
        double distance = dragon.distanceTo(DragonTargetingHelper.movementAnchor(target));
        boolean locked = actionCommitted.getAsBoolean();
        boolean canUseRanged = now >= rangedFlightDeferredUntil && rangedReady.getAsBoolean();
        boolean aerial = dragon.isAerial();
        boolean flightAllowed = DragonFlightEligibility.movementBlockReason(dragon) == null;
        boolean canLaunch = (now >= groundRestUntil || targetKeepsFlying(now)) && !locked && flightAllowed && dragon.canTakeoff()
                && DragonAirCombatHelper.canTriggerAiFlight(dragon);
        boolean routeFailed = dragon.getAIMovement().hasRepeatedGroundPathFailures()
                || dragon.getBrain().getMemory(DragonMemories.CANT_REACH_WALK_TARGET_SINCE)
                .map(since -> now - since >= landing.stallTicks()).orElse(false);
        Vec3 anchorPosition = DragonTargetingHelper.movementAnchor(target).position();
        Vec3 separation = anchorPosition.subtract(dragon.position());
        boolean highGround = anchorPosition.y - pursuitHeight() >= landing.highGroundMinVerticalSeparation()
                && separation.horizontalDistance() <= landing.highGroundMaxHorizontalDistance();
        boolean needsPursuit = targetNeedsFlight || routeFailed || highGround;
        if (dragon.canSwim() && !aerial && !DragonWaterCombatProfile.avoidsSwimming(dragon)
                && (dragon.isInWaterOrBubble() || DragonTargetingHelper.isMovementAnchorInWater(target))) {
            options.add((targetNeedsFlight || highGround) && canLeaveWater(target, now)
                    ? new Option(DragonTactic.AERIAL_PURSUIT, 140, focus,
                            targetNeedsFlight ? "target-left-water" : "target-above-water")
                    : new Option(DragonTactic.WATER_PURSUIT, 110, focus, "water-contact"));
            return options;
        }
        if (!aerial && DragonWaterCombatProfile.avoidsSwimming(dragon) && dragon.isInWaterOrBubble()) {
            options.add(new Option(DragonTactic.NONE, 110, focus, "water-exit"));
            return options;
        }
        if (!aerial && DragonWaterCombatProfile.prefersFlight(dragon, target)) {
            boolean opening = canLaunch && hasFlightOpening(target, now);
            options.add(new Option(opening ? DragonTactic.AERIAL_PURSUIT : DragonTactic.NONE,
                    140, focus, opening ? "surface-attack" : "surface-awaiting-flight-opening"));
            return options;
        }
        if (aerial && DragonWaterCombatProfile.prefersSwimming(dragon, target)
                && DragonLandingSites.canLandOnWater(dragon)
                && flightAllowed && !locked && !dragon.isTakeoff() && now >= landingRetryAt) {
            if (now >= nextLandingSearch && !hasLandingReservation()) {
                nextLandingSearch = now + landing.landingSearchIntervalTicks();
                if (!waterLanding || !validLanding(target)) {
                    Entity anchor = DragonTargetingHelper.movementAnchor(target);
                    double separationFromTarget = Math.max(5.0D, (dragon.getBbWidth() + anchor.getBbWidth()) * 0.5D + 2.0D);
                    landingPosition = DragonLandingSites.findWaterNear(dragon, anchor.position(),
                            landing.landingSearchRadius(), separationFromTarget);
                    waterLanding = landingPosition != null;
                }
            }
            if (waterLanding && landingPosition != null) {
                options.add(new Option(DragonTactic.LANDING_APPROACH, 140, landingPosition, "enter-water-for-combat"));
                return options;
            }
            // Remain airborne and retry the bounded search if the water is too shallow or covered.
        }
        Vec3 escapeDirection = targetNeedsFlight ? separation : separation.multiply(1, 0, 1);
        boolean escaping = escapeDirection.length() >= 18.0D
                && observedTargetVelocity.dot(escapeDirection.normalize()) > 0.10D;
        if (now >= nextVariation) {
            airPreference = dragon.getRandom().nextInt(17) - 8;
            nextVariation = now + 80;
        }

        if (!aerial) {
            if (!canLaunch || !needsPursuit) {
                options.add(new Option(DragonTactic.GROUND_PURSUIT,
                        75 + profile.groundPreference() + (distance <= 14.0D ? 15 : 0), focus,
                        locked ? "committed-ground-action" : "ground-pressure"));
            }
            if (!canLaunch) return options;
            if (needsPursuit) {
                options.add(new Option(DragonTactic.AERIAL_PURSUIT, 140, focus,
                        targetNeedsFlight ? "target-left-ground" : "ground-route-unreachable"));
            } else if (now - mediumSince >= profile.groundCommitmentTicks()
                    && !DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                    && !DragonTargetingHelper.isMovementAnchorInWater(target)
                    && distance >= 12.0D && distance <= profile.firingRange()
                    && hasFlightOpening(target, now)) {
                int score = 62 + airPreference + (canUseRanged ? 35 : 0)
                        + (distance >= 24.0D ? 12 : 0) + (escaping ? 25 : 0);
                options.add(new Option(DragonTactic.AERIAL_PURSUIT, score, focus,
                        escaping ? "close-escaping-target" : "gain-firing-angle"));
            }
            return options;
        }

        int airScore = needsPursuit ? 140 : 80 + (canUseRanged ? 25 : 0) + (escaping ? 25 : 0);
        options.add(new Option(DragonTactic.AERIAL_PURSUIT, airScore, focus,
                needsPursuit ? "intercept-target" : locked ? "committed-air-action" : "air-attack-position"));
        if (!flightAllowed || locked || dragon.isTakeoff()
                || !endingSortie && (targetNeedsFlight || !targetSettled || now < maneuverUntil
                || now - mediumSince < profile.airCommitmentTicks()) || now < landingRetryAt
                || DragonTargetingHelper.isMovementAnchorInWater(target)
                && !DragonWaterCombatProfile.isFishing(dragon, target)) return options;

        if (now >= nextLandingSearch && !hasLandingReservation()) {
            nextLandingSearch = now + landing.landingSearchIntervalTicks();
            if (landingPosition == null || !validLanding(target) || profile.landAlongCourse()) {
                waterLanding = false;
                courseLanding = profile.landAlongCourse();
                landingPosition = courseLanding ? DragonLandingSites.findAlongCourse(dragon,
                        dragon.getAIMovement().getDebugMovementTarget(), focus,
                        Math.max(24, (dragon.getBbWidth() + target.getBbWidth()) * 0.5D + 12))
                        : dragon.getAIMovement().findTacticalGroundTransitionTarget(
                        DragonTargetingHelper.livingMovementAnchor(target), landing.landingSearchRadius(),
                        landing.landingMaxVerticalDelta());
            }
        }
        if (landingPosition != null) {
            int score = endingSortie ? 220 : 82 + profile.groundPreference() - airPreference + (canUseRanged ? 0 : 25)
                    + (distance < 18.0D ? 12 : 0)
                    + (now - mediumSince > profile.airCommitmentTicks() * 3L ? 30 : 0);
            if (endingSortie) options.removeIf(option -> option.tactic() == DragonTactic.AERIAL_PURSUIT);
            options.add(new Option(DragonTactic.LANDING_APPROACH, score, landingPosition,
                    endingSortie ? "sortie-complete:land-ahead" : courseLanding ? "land-along-course" : "land-for-ground-pressure"));
        }
        return options;
    }

    private double pursuitHeight() {
        if (dragon.isAerial() || !DragonWaterCombatProfile.isSwimming(dragon)) return dragon.getY();
        double surface = DragonSurfaceAttackFlight.surfaceHeight(dragon.level(), dragon.blockPosition());
        return Double.isFinite(surface) ? surface : dragon.getY();
    }

    private boolean canLeaveWater(LivingEntity target, long now) {
        return !dragon.isAerial() && DragonWaterCombatProfile.isSwimming(dragon)
                && !DragonTargetingHelper.isMovementAnchorInWater(target)
                && (now >= groundRestUntil || targetKeepsFlying(now))
                && !dragon.isExecutingCombatAction()
                && DragonFlightEligibility.takeoffBlockReason(dragon) == null;
    }

    private boolean hasFlightOpening(LivingEntity target, long now) {
        DragonCombatFlightProfile profile = observedProfile;
        if (now < nextSpaceCheck) return openingAvailable;
        nextSpaceCheck = now + 20;
        openingAvailable = false;
        Vec3 radial = dragon.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (radial.lengthSqr() < 0.01D) radial = new Vec3(1, 0, 0);
        Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
        Vec3 lift = dragon.position().add(0, profile.approachHeight(), 0);
        var space = dragon.getAIMovement().flightSpace();
        if (!space.canTakeoff(profile.approachHeight())) return false;
        Vec3 approachBase = target.position();
        if (DragonWaterCombatProfile.prefersFlight(dragon, target)) {
            Entity anchor = DragonTargetingHelper.movementAnchor(target);
            double surface = DragonSurfaceAttackFlight.surfaceHeight(dragon.level(), anchor.blockPosition());
            approachBase = new Vec3(anchor.getX(), Double.isFinite(surface) ? surface : dragon.getY(), anchor.getZ());
        }
        for (int side : new int[]{1, -1}) {
            Vec3 candidate = approachBase.add(radial.scale(profile.approachRadius() * 0.7D))
                    .add(tangent.scale(side * profile.approachRadius() * 0.7D))
                    .add(0, profile.approachHeight(), 0);
            Vec3 fitted = space.fitDestination(candidate);
            if (fitted != null && space.corridorClear(lift, fitted)) {
                openingAvailable = true;
                break;
            }
        }
        return openingAvailable;
    }

    private void findCourseLanding(LivingEntity target, Vec3 focus, long now) {
        if (hasLandingReservation() || now < nextLandingSearch) return;
        nextLandingSearch = now + landing.landingSearchIntervalTicks();
        courseLanding = true;
        waterLanding = false;
        landingPosition = DragonLandingSites.findAlongCourse(dragon,
                dragon.getAIMovement().getDebugMovementTarget(), focus,
                Math.max(24, (dragon.getBbWidth() + target.getBbWidth()) * 0.5D + 12));
    }

    public void applyPlan() {
        boolean visible = dragon.getBrain().getMemory(DragonMemories.TARGET_VISIBLE).orElse(false);
        if (!dragon.getBrain().getActiveActivities().contains(Activity.FIGHT)
                || !visible && !(DragonPerception.isSightInterruption(dragon.getBrain())
                && wantsLanding() && (hasLandingReservation() || endingSortie && courseLanding && landingPosition != null))) return;
        LivingEntity target = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET).orElse(null);
        if (target == null || !DragonAirCombatHelper.isValidCombatTarget(dragon, target)) return;
        long now = dragon.level().getGameTime();
        if (wantsFlight() && canLeaveWater(target, now)) {
            clearMovement();
            dragon.getAIMovement().clearGroundPathFailureHistory();
            DragonWaterBreach.launch(dragon, DragonWaterBreach.findExit(dragon));
            handoff = "takeoff:water-breach";
            return;
        }
        if (actionCommitted.getAsBoolean() || DragonFlightEligibility.movementBlockReason(dragon) != null) return;
        if (wantsFlight()) {
            if (dragon.isLanding() || dragon.getAIMovement().hasActiveLandingTransition()
                    || dragon.getBrain().hasMemoryValue(DragonMemories.TACTICAL_LANDING_POSITION)) {
                clearMovement();
                dragon.setLanding(false);
                if (!dragon.onGround()) dragon.beginAiFlight();
                handoff = "landing-cancelled:resume-pursuit";
            }
            if (!dragon.isAerial() && (now >= groundRestUntil || targetKeepsFlying(now))
                    && dragon.canTakeoff() && DragonAirCombatHelper.canTriggerAiFlight(dragon)) {
                clearMovement();
                dragon.getAIMovement().clearGroundPathFailureHistory();
                DragonAirCombatHelper.startOrResumeFlight(dragon,
                        ((DragonAirCombatSettingsProvider) dragon).getAiAirCombatSettings().takeoffAnimationTicks());
                handoff = "takeoff:combat-plan";
            }
        } else if (wantsLanding() && dragon.isAerial() && !dragon.isTakeoff()) {
            if ((targetNeedsFlight && !waterLanding && !courseLanding) || landingPosition == null) {
                rejectLanding(now, targetNeedsFlight ? "target-airborne" : "missing-site");
                return;
            }
            if (visible && now >= nextLandingValidation && !validLanding(target)) {
                rejectLanding(now, "site-or-target-moved");
                return;
            }
            if (visible && now >= nextLandingValidation) nextLandingValidation = now + 10;
            // APPROACH is already an accepted landing route, before the landing animation starts.
            if (dragon.getAIMovement().hasActiveLandingTransition() || dragon.isLanding()
                    || dragon.getBrain().hasMemoryValue(DragonMemories.TACTICAL_LANDING_POSITION)) {
                Vec3 reserved = dragon.getBrain().getMemory(DragonMemories.TACTICAL_LANDING_POSITION).orElse(null);
                if (reserved != null && reserved.distanceToSqr(landingPosition) > 1.0D) {
                    rejectLanding(now, "reservation-changed");
                    return;
                }
                if (landingProgressPosition == null
                        || dragon.position().distanceToSqr(landingProgressPosition) >= 0.25D) {
                    landingProgressPosition = dragon.position();
                    landingProgressAt = now;
                }
                if (dragon.getAIMovement().hasFailed()) rejectLanding(now, "route-failed");
                else if (now - landingProgressAt > landing.landingFailureTimeoutTicks()) rejectLanding(now, "approach-stalled");
                return;
            }
            clearMovementIntent();
            if (dragon.getAIMovement().requestGroundTransition(landingPosition,
                    ((DragonAirCombatSettingsProvider) dragon).getAiAirCombatSettings().landingSpeed())) {
                Vec3 accepted = dragon.getAIMovement().getActiveLandingTarget();
                if (accepted == null) {
                    // The transition may complete immediately if contact occurred this tick.
                    if (!dragon.isAerial() && (dragon.onGround() || dragon.isInWaterOrBubble())) {
                        landingProgressPosition = null;
                        handoff = dragon.isInWaterOrBubble() ? "water:combat-plan" : "grounded:combat-plan";
                    } else {
                        rejectLanding(now, "route-failed-on-start");
                    }
                    return;
                }
                landingPosition = accepted;
                dragon.getBrain().setMemory(DragonMemories.TACTICAL_LANDING_POSITION, landingPosition);
                nextLandingValidation = now + 10;
                landingProgressAt = now;
                landingProgressPosition = dragon.position();
                handoff = waterLanding ? "water-entry:combat-plan" : "landing:combat-plan";
            } else {
                rejectLanding(now, "no-approach-route");
            }
        } else if (!dragon.isAerial() && dragon.onGround()) {
            dragon.getBrain().eraseMemory(DragonMemories.TACTICAL_LANDING_POSITION);
            dragon.getBrain().eraseMemory(DragonMemories.GROUND_ROUTE_ABANDONED);
        }
    }

    private boolean validLanding(LivingEntity target) {
        if (courseLanding) {
            return landingPosition != null && DragonLandingSites.isValid(dragon, landingPosition)
                    && !DragonLandingSites.isWaterSurface(dragon, landingPosition);
        }
        double retainedRadius = landing.landingSearchRadius() * (hasLandingReservation() ? 1.5D : 1.0D);
        if (waterLanding) {
            // A submerged opponent's depth is unrelated to the height of its water surface.
            return landingPosition != null && DragonWaterCombatProfile.prefersSwimming(dragon, target)
                    && landingPosition.subtract(DragonTargetingHelper.movementAnchor(target).position())
                            .horizontalDistanceSqr() <= retainedRadius * retainedRadius
                    && DragonLandingSites.isWaterSurface(dragon, landingPosition)
                    && DragonLandingSites.isValid(dragon, landingPosition);
        }
        return landingPosition != null && dragon.getAIMovement().isTacticalGroundTransitionTargetValid(
                landingPosition, DragonTargetingHelper.livingMovementAnchor(target),
                retainedRadius, landing.landingMaxVerticalDelta());
    }

    private boolean hasLandingReservation() {
        return dragon.getBrain().hasMemoryValue(DragonMemories.TACTICAL_LANDING_POSITION)
                || dragon.getAIMovement().hasActiveLandingTransition() || dragon.isLanding();
    }

    private void rejectLanding(long now, String reason) {
        clearMovement();
        dragon.setLanding(false);
        if (!dragon.onGround()) dragon.beginAiFlight();
        landingPosition = null;
        waterLanding = false;
        courseLanding = false;
        lastLandingFailure = reason;
        nextLandingValidation = 0;
        landingRetryAt = now + 80;
        dragon.getBrain().eraseMemory(DragonMemories.TACTICAL_COMMITMENT);
        revision++;
        handoff = "landing-unavailable:reposition";
    }

    private void clearMovement() {
        clearMovementIntent();
        dragon.getAIMovement().clearAllWaypoints();
    }

    private void clearMovementIntent() {
        handoffRevision++;
        landingProgressPosition = null;
        dragon.getBrain().eraseMemory(DragonMemories.WALK_TARGET);
        dragon.getBrain().eraseMemory(DragonMemories.PATH);
        dragon.getBrain().eraseMemory(DragonMemories.CANT_REACH_WALK_TARGET_SINCE);
        dragon.getBrain().eraseMemory(DragonMemories.TACTICAL_LANDING_POSITION);
        dragon.getBrain().eraseMemory(DragonMemories.GROUND_ROUTE_ABANDONED);
        dragon.getBrain().eraseMemory(DragonMemories.MOVEMENT_INTENT);
        dragon.getAIMovement().brainMovement().discardPending();
        dragon.setAccelerating(false);
    }

    public String summary() {
        return handoff + ",targetAir=" + targetNeedsFlight + ",targetSettled=" + targetSettled
                + ",actionCommitted=" + actionCommitted.getAsBoolean()
                + ",rangedReady=" + rangedReady.getAsBoolean()
                + ",rangedDeferred=" + Math.max(0, rangedFlightDeferredUntil - dragon.level().getGameTime())
                + ",maneuverRemaining=" + Math.max(0, maneuverUntil - dragon.level().getGameTime())
                + ",rangedHits=" + rangedHits + ",endingSortie=" + endingSortie
                + ",landingAlongCourse=" + courseLanding
                + ",groundRest=" + Math.max(0, groundRestUntil - dragon.level().getGameTime())
                + ",mediumAge=" + (dragon.level().getGameTime() - mediumSince)
                + ",lastLandingFailure=" + lastLandingFailure
                + ",landingNoProgress=" + (landingProgressPosition == null ? 0 : dragon.level().getGameTime() - landingProgressAt);
    }

    public record Option(DragonTactic tactic, int score, Vec3 focus, String reason) {}
}
