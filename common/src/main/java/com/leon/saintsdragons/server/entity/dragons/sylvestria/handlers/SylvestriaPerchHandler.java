package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Perching;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.ai.navigation.async.DragonLandingSites;
import com.leon.saintsdragons.server.ai.navigation.async.DragonPerchSites;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

public final class SylvestriaPerchHandler {
    private final Sylvestria dragon;
    private State state = State.IDLE;
    private @Nullable DragonPerchSites.Search search;
    private @Nullable Vec3 target;
    private @Nullable Vec3 remembered;
    private @Nullable Vec3 groundTarget;
    private long nextSearchAt;
    private long deadline;
    private long nextSampleAt;
    private long nextValidationAt;
    private long nextDepartureAt;
    private long scoutEndsAt;
    private int calmTicks;
    private int calmThreshold;
    private int footingGapTicks;
    private boolean movementIssued;
    private boolean launched;
    private boolean restoreResting;
    private boolean wasSleeping;
    private boolean relocating;
    private boolean scoutTargetIssued;
    private double scoutAngle;
    private int scoutDirection;
    private @Nullable Vec3 scoutTarget;
    private String decision = "idle";
    private String gate = "unobserved";
    private String lastCalmReset = "none";
    private String lastSearch = "none";

    public SylvestriaPerchHandler(Sylvestria dragon) {
        this.dragon = dragon;
    }

    public boolean isActive() {
        return state != State.IDLE;
    }

    public boolean isResting() {
        return state == State.RESTING;
    }

    public boolean wantsFlight() {
        return state == State.FLYING || state == State.SCOUTING;
    }

    public boolean isScouting() {
        return state == State.SCOUTING;
    }

    public @Nullable Vec3 nextFlightTarget() {
        if (state == State.SCOUTING) {
            if (!scoutTargetIssued && scoutTarget != null) {
                scoutTargetIssued = true;
                return scoutTarget;
            }
            scoutTarget = findScoutTarget();
            if (scoutTarget != null) return scoutTarget;
            returnToPerch("scout-space-unavailable");
        }
        return target == null ? null : DragonLandingSites.approachPosition(target);
    }

    public @Nullable Vec3 target() {
        return target;
    }

    public boolean restoreResting() {
        if (!restoreResting || remembered == null) return false;
        if (!dragon.level().hasChunkAt(BlockPos.containing(remembered))) return false;
        restoreResting = false;
        if (dragon.position().distanceToSqr(remembered) <= 4.0D && DragonLandingSites.isValid(dragon, remembered)) {
            beginRest(remembered, "restored-perch", false);
            return true;
        }
        if (dragon.isSleepLocked()) dragon.wakeUpImmediately();
        return false;
    }

    public void observe(@Nullable String blocker, int elapsedTicks) {
        if (isActive()) return;
        if (blocker != null) {
            gate = blocker;
            if (blocker.equals("not-on-ground") && !dragon.isAerial() && dragon.fallDistance < 1.0F
                    && Math.abs(dragon.getDeltaMovement().y) <= 0.5D) {
                footingGapTicks += elapsedTicks;
                if (footingGapTicks <= Perching.FOOTING_GRACE_TICKS) return;
            } else {
                footingGapTicks = 0;
            }
            if (calmTicks > 0) lastCalmReset = blocker + "@" + calmTicks + "t";
            calmTicks = 0;
            calmThreshold = 0;
            return;
        }
        footingGapTicks = 0;
        if (remembered != null && dragon.position().distanceToSqr(remembered) <= 4.0D
                && DragonLandingSites.isValid(dragon, remembered)) {
            gate = "known-perch";
            return;
        }
        if (now() < nextSearchAt) {
            gate = "retry-cooldown";
            calmTicks = calmThreshold = 0;
            return;
        }
        gate = "building-calm";
        if (calmThreshold == 0) {
            calmThreshold = Perching.CALM_MIN_TICKS
                    + dragon.getRandom().nextInt(Perching.CALM_MAX_TICKS - Perching.CALM_MIN_TICKS + 1);
        }
        calmTicks = Math.min(calmThreshold, calmTicks + elapsedTicks);
        if (calmTicks >= calmThreshold) gate = "ready";
    }

    public @Nullable String startRejection() {
        return isActive() || gate.equals("known-perch") || gate.equals("ready") ? null : gate;
    }

    public boolean consider(@Nullable String blocker, int elapsedTicks) {
        observe(blocker, elapsedTicks);
        if (isActive()) return true;
        if (blocker != null || startRejection() != null) return false;
        if (restoreResting()) return true;
        if (remembered != null && dragon.position().distanceToSqr(remembered) <= 4.0D
                && DragonLandingSites.isValid(dragon, remembered)) {
            beginRest(remembered, "resting-at-known-perch", false);
            return true;
        }
        calmTicks = calmThreshold = 0;
        if (DragonPerchSites.isElevated(dragon, dragon.position(), Perching.MIN_ELEVATION)
                && DragonPerchSites.hasClearDeparture(dragon, dragon.position())) {
            beginRest(new Vec3(dragon.getBlockX() + 0.5D, dragon.getY(), dragon.getBlockZ() + 0.5D),
                    "already-elevated", true);
        } else if (canReuseRemembered()) {
            beginTravel(remembered);
        } else {
            search = new DragonPerchSites.Search(dragon, Perching.SEARCH_RADIUS, Perching.RING_STEP,
                    Perching.SAMPLES_PER_RING, Perching.MAX_RISE, Perching.MIN_RISE, Perching.MIN_ELEVATION);
            state = State.SEARCHING;
            deadline = now() + Perching.SEARCH_MAX_TICKS;
            nextSampleAt = 0;
            decision = "searching-for-perch";
        }
        return true;
    }

    private boolean canReuseRemembered() {
        return remembered != null && remembered.y >= dragon.getY() + Perching.MIN_RISE
                && remembered.y <= dragon.getY() + Perching.MAX_RISE
                && remembered.subtract(dragon.position()).horizontalDistanceSqr()
                <= Perching.SEARCH_RADIUS * Perching.SEARCH_RADIUS
                && DragonPerchSites.isElevated(dragon, remembered, Perching.MIN_ELEVATION)
                && DragonPerchSites.hasClearDeparture(dragon, remembered);
    }

    public void act(DragonBrainContext<Sylvestria> context) {
        if (state == State.SEARCHING) {
            stop(context, "perch-search");
            if (search == null || now() >= deadline) {
                if (relocating) startScouting(context, "relocation-search-expired");
                else fail("perch-search-expired");
            } else if (now() >= nextSampleAt) {
                search.advance(Perching.SAMPLES_PER_TICK);
                nextSampleAt = now() + Wild.OBSERVATION_INTERVAL_TICKS;
                if (search.isDone()) {
                    Vec3 found = search.best();
                    if (found == null) {
                        if (relocating) startScouting(context, "no-alternate-perch");
                        else fail("no-suitable-perch");
                    } else {
                        boolean relocation = relocating;
                        beginTravel(found);
                        if (relocation) prepareFlight(context);
                    }
                }
            }
            return;
        }
        if (target == null || now() >= nextValidationAt && !DragonLandingSites.isValid(dragon, target)) {
            if (dragon.isSleepLocked()) dragon.wakeUpImmediately();
            remembered = null;
            fail("perch-invalidated");
            return;
        }
        if (now() >= nextValidationAt) nextValidationAt = now() + Perching.VALIDATION_INTERVAL_TICKS;
        if (state == State.RESTING) {
            if (!dragon.isGroundedForAi() || dragon.position().distanceToSqr(target) > 4.0D) {
                if (dragon.isSleepLocked()) dragon.wakeUpImmediately();
                fail("left-perch");
                return;
            }
            tickRest(context);
            return;
        }
        if (state == State.SCOUTING) {
            if (dragon.isAerial()) {
                if (!launched) {
                    launched = true;
                    scoutEndsAt = now() + randomTicks(Perching.SCOUT_MIN_TICKS, Perching.SCOUT_MAX_TICKS);
                }
                if (now() >= scoutEndsAt || dragon.isFlightControllerFailed()) {
                    returnToPerch("returning-from-scout");
                }
            } else if (launched) {
                if (arrived()) beginRest(target, "scout-landed-at-perch", true);
                else fail("scout-landed-away");
                return;
            } else if (now() >= deadline) {
                postponeDeparture(context, "scout-takeoff-expired");
                return;
            }
            if (state == State.SCOUTING) return;
        }
        if (now() >= deadline) {
            stopGround(context);
            fail("perch-travel-expired");
            return;
        }
        if (arrived()) {
            beginRest(target, "scouting-from-perch", true);
            nextSearchAt = now() + Perching.RETRY_TICKS;
            stop(context, "perch-arrived");
            return;
        }
        if (state == State.FLYING) {
            if (dragon.isAerial()) launched = true;
            else if (launched) fail("landed-short-of-perch");
            return;
        }
        if (movementIssued && dragon.getAIMovement().hasFailed()) {
            if (state == State.LAUNCHING) {
                fail("launch-route-failed");
                return;
            }
            prepareFlight(context);
            return;
        }
        if (state == State.LAUNCHING && groundTarget != null && dragon.isGroundedForAi()
                && DragonGroundRequest.Arrival.atPosition(Perching.ARRIVAL_RADIUS)
                .reached(dragon.position(), groundTarget)) {
            if (dragon.hasStandardTakeoffClearance(3)) {
                state = State.FLYING;
                decision = "launching-to-perch";
            } else {
                fail("launch-space-blocked");
            }
            return;
        }
        if (!movementIssued && groundTarget != null) {
            context.memories().set(DragonMemories.MOVEMENT_INTENT,
                    DragonMovementIntent.ground(DragonGroundRequest.complete(groundTarget, false,
                            DragonGroundRequest.Arrival.atPosition(Perching.ARRIVAL_RADIUS))));
            movementIssued = true;
        }
    }

    private void prepareFlight(DragonBrainContext<Sylvestria> context) {
        stop(context, "perch-needs-flight");
        if (dragon.hasStandardTakeoffClearance(3)) {
            state = State.FLYING;
            decision = "flying-to-perch";
            return;
        }
        for (int i = 0; i < Perching.LAUNCH_ATTEMPTS; i++) {
            Vec3 candidate = DefaultRandomPos.getPosTowards(dragon, Perching.LAUNCH_RANGE, 4, target, Math.PI / 2.0D);
            if (candidate != null && DragonLandingSites.isValid(dragon, candidate)
                    && dragon.getAIMovement().flightSpace().corridorClear(candidate, candidate.add(0.0D, 3.0D, 0.0D))) {
                state = State.LAUNCHING;
                groundTarget = candidate;
                movementIssued = false;
                decision = "walking-to-launch-space";
                return;
            }
        }
        fail("no-perch-launch-space");
    }

    private boolean arrived() {
        return target != null && dragon.isGroundedForAi()
                && DragonGroundRequest.Arrival.atPosition(Perching.ARRIVAL_RADIUS).reached(dragon.position(), target);
    }

    private void beginTravel(Vec3 position) {
        target = groundTarget = position;
        if (search != null && DragonPathDebugTracker.observingBrain(dragon)) lastSearch = search.debugSummary();
        search = null;
        relocating = false;
        state = State.WALKING;
        movementIssued = launched = false;
        nextValidationAt = 0;
        deadline = now() + Perching.TRAVEL_MAX_TICKS;
        decision = "walking-to-perch";
    }

    private void beginRest(Vec3 position, String reason, boolean resetDeparture) {
        target = remembered = position;
        state = State.RESTING;
        if (search != null && DragonPathDebugTracker.observingBrain(dragon)) lastSearch = search.debugSummary();
        search = null;
        groundTarget = scoutTarget = null;
        relocating = false;
        scoutEndsAt = 0;
        wasSleeping = dragon.isSleepLocked();
        if (resetDeparture || nextDepartureAt <= 0) {
            boolean napAvailable = dragon.getNapCooldownTicks() == 0 && dragon.getHunger() >= Perching.NAP_MIN_HUNGER;
            nextDepartureAt = now() + randomTicks(
                    napAvailable ? Perching.NAP_REST_MIN_TICKS : Perching.REST_MIN_TICKS,
                    napAvailable ? Perching.NAP_REST_MAX_TICKS : Perching.REST_MAX_TICKS);
        }
        decision = reason;
    }

    private void tickRest(DragonBrainContext<Sylvestria> context) {
        if (dragon.isSleepLocked() || dragon.isSleepTransitioning()) {
            wasSleeping = true;
            return;
        }
        if (wasSleeping) {
            wasSleeping = false;
            nextDepartureAt = now() + randomTicks(Perching.POST_NAP_MIN_TICKS, Perching.POST_NAP_MAX_TICKS);
            decision = "scouting-after-nap";
        }
        if (now() < nextDepartureAt || dragon.isSleepSuppressed() || dragon.isDancing() || dragon.isInLove()
                || dragon.getActiveAbility() != null || dragon.areRiderControlsLocked()
                || dragon.isHuntFoodPursuitActive() || dragon.getTarget() != null) return;
        if (dragon.getRandom().nextFloat() < Perching.RELOCATE_CHANCE) {
            search = new DragonPerchSites.Search(dragon, Perching.SEARCH_RADIUS, Perching.RING_STEP,
                    Perching.SAMPLES_PER_RING, Perching.RELOCATE_MAX_RISE, Perching.RELOCATE_MIN_RISE,
                    Perching.MIN_ELEVATION, Perching.RELOCATE_MIN_DISTANCE);
            relocating = true;
            state = State.SEARCHING;
            deadline = now() + Perching.SEARCH_MAX_TICKS;
            nextSampleAt = 0;
            decision = "searching-for-new-perch";
        } else {
            startScouting(context, "scouting-near-perch");
        }
    }

    private void startScouting(DragonBrainContext<Sylvestria> context, String reason) {
        if (search != null && DragonPathDebugTracker.observingBrain(dragon)) lastSearch = search.debugSummary();
        search = null;
        relocating = false;
        if (!dragon.hasStandardTakeoffClearance(10)) {
            postponeDeparture(context, "scout-launch-blocked");
            return;
        }
        scoutAngle = dragon.getRandom().nextDouble() * Math.PI * 2.0D;
        scoutDirection = dragon.getRandom().nextBoolean() ? 1 : -1;
        scoutTarget = findScoutTarget();
        if (scoutTarget == null) {
            postponeDeparture(context, "no-scout-space");
            return;
        }
        state = State.SCOUTING;
        launched = scoutTargetIssued = false;
        scoutEndsAt = 0;
        deadline = now() + Perching.TRAVEL_MAX_TICKS;
        decision = reason;
    }

    private @Nullable Vec3 findScoutTarget() {
        if (target == null) return null;
        for (int attempt = 0; attempt < Perching.SCOUT_TARGET_ATTEMPTS; attempt++) {
            scoutAngle += scoutDirection * (Math.PI / 3.0D + dragon.getRandom().nextDouble() * Math.PI / 6.0D);
            double radius = Perching.SCOUT_MIN_RADIUS + dragon.getRandom().nextDouble()
                    * (Perching.SCOUT_MAX_RADIUS - Perching.SCOUT_MIN_RADIUS);
            double x = target.x + Math.cos(scoutAngle) * radius;
            double z = target.z + Math.sin(scoutAngle) * radius;
            BlockPos column = BlockPos.containing(x, target.y, z);
            if (!dragon.level().hasChunkAt(column)) continue;
            double y = Math.max(target.y + Perching.SCOUT_MIN_HEIGHT + dragon.getRandom().nextDouble()
                    * (Perching.SCOUT_MAX_HEIGHT - Perching.SCOUT_MIN_HEIGHT),
                    dragon.level().getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) + 3.0D);
            Vec3 candidate = new Vec3(x, y, z);
            if (y <= target.y + Perching.SCOUT_MAX_RISE && dragon.getAIMovement().flightSpace().fits(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private void returnToPerch(String reason) {
        state = State.FLYING;
        scoutTarget = null;
        scoutEndsAt = 0;
        deadline = now() + Perching.TRAVEL_MAX_TICKS;
        decision = reason;
    }

    private void postponeDeparture(DragonBrainContext<Sylvestria> context, String reason) {
        state = State.RESTING;
        nextDepartureAt = now() + Perching.RETRY_TICKS;
        scoutTarget = null;
        scoutEndsAt = 0;
        decision = reason;
        stop(context, reason);
    }

    private int randomTicks(int minimum, int maximum) {
        return minimum + dragon.getRandom().nextInt(maximum - minimum + 1);
    }

    public void interrupt() {
        if (isActive()) nextSearchAt = now() + Perching.RETRY_TICKS;
        if (search != null && DragonPathDebugTracker.observingBrain(dragon)) lastSearch = search.debugSummary();
        state = State.IDLE;
        search = null;
        target = groundTarget = null;
        calmTicks = calmThreshold = 0;
        restoreResting = false;
        footingGapTicks = 0;
        nextDepartureAt = scoutEndsAt = 0;
        wasSleeping = relocating = false;
        scoutTarget = null;
    }

    public void pauseForHunt() {
        long departure = nextDepartureAt;
        interrupt();
        nextDepartureAt = departure;
    }

    private void fail(String reason) {
        interrupt();
        nextSearchAt = now() + Perching.RETRY_TICKS;
        decision = reason;
    }

    private void stopGround(DragonBrainContext<Sylvestria> context) {
        if (!dragon.isAerial()) stop(context, "perch-abandoned");
    }

    private void stop(DragonBrainContext<Sylvestria> context, String reason) {
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.stop(reason));
    }

    public void save(CompoundTag tag) {
        if (remembered != null) tag.put("SylvestriaPerch", NbtUtils.writeBlockPos(BlockPos.containing(remembered)));
        tag.putBoolean("SylvestriaPerchResting", isResting());
        tag.putLong("SylvestriaNextPerchAt", nextSearchAt);
        tag.putInt("SylvestriaPerchCalmTicks", calmTicks);
        tag.putInt("SylvestriaPerchCalmThreshold", calmThreshold);
        tag.putLong("SylvestriaPerchNextDepartureAt", nextDepartureAt);
    }

    public void load(CompoundTag tag) {
        state = State.IDLE;
        target = groundTarget = null;
        search = null;
        scoutTarget = null;
        wasSleeping = relocating = false;
        scoutEndsAt = 0;
        nextDepartureAt = Math.min(tag.getLong("SylvestriaPerchNextDepartureAt"),
                now() + Math.max(Perching.REST_MAX_TICKS, Perching.NAP_REST_MAX_TICKS));
        remembered = tag.contains("SylvestriaPerch")
                ? Vec3.atBottomCenterOf(NbtUtils.readBlockPos(tag.getCompound("SylvestriaPerch"))) : null;
        restoreResting = remembered != null && tag.getBoolean("SylvestriaPerchResting");
        nextSearchAt = Math.min(tag.getLong("SylvestriaNextPerchAt"), now() + Perching.RETRY_TICKS);
        calmTicks = Mth.clamp(tag.getInt("SylvestriaPerchCalmTicks"), 0, Perching.CALM_MAX_TICKS);
        calmThreshold = tag.contains("SylvestriaPerchCalmThreshold") && tag.getInt("SylvestriaPerchCalmThreshold") > 0
                ? Mth.clamp(tag.getInt("SylvestriaPerchCalmThreshold"), Perching.CALM_MIN_TICKS, Perching.CALM_MAX_TICKS) : 0;
    }

    public void addDebugDetails(Map<String, String> details) {
        details.put("perchState", state.name().toLowerCase(Locale.ROOT));
        details.put("perchDecision", decision);
        details.put("perchGate", isActive() ? "active" : gate);
        details.put("perchLastCalmReset", lastCalmReset);
        details.put("perchCalm", calmTicks + "/" + calmThreshold);
        details.put("perchFootingGapTicks", Integer.toString(footingGapTicks));
        details.put("perchTarget", target == null ? "none" : target.toString());
        details.put("perchSearchSamples", Integer.toString(search == null ? 0 : search.samplesChecked()));
        details.put("perchSearch", search == null ? lastSearch : search.debugSummary());
        details.put("perchRetryTicks", Long.toString(Math.max(0, nextSearchAt - now())));
        details.put("perchDepartureTicks", Long.toString(Math.max(0, nextDepartureAt - now())));
        details.put("perchScoutTicks", Long.toString(Math.max(0, scoutEndsAt - now())));
        details.put("perchScoutTarget", scoutTarget == null ? "none" : scoutTarget.toString());
        details.put("perchRelocating", Boolean.toString(relocating));
    }

    private long now() {
        return dragon.level().getGameTime();
    }

    private enum State {
        IDLE, SEARCHING, WALKING, LAUNCHING, FLYING, SCOUTING, RESTING
    }
}
