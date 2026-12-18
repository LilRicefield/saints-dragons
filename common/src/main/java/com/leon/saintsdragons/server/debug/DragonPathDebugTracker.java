package com.leon.saintsdragons.server.debug;

import net.minecraft.world.item.Items;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.network.MessageDragonBrainDebug;
import com.leon.saintsdragons.common.network.MessageDragonCombatDebug;
import com.leon.saintsdragons.common.network.MessageDragonPathDebug;
import com.leon.saintsdragons.common.network.MessageDragonVisionDebug;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonOwnerFollowTarget;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.*;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.ignivorus.IgnivorusAutonomousFlightBehaviour;
import com.leon.saintsdragons.server.ai.dragonbrain.debug.DragonBrainDebugDetails;
import com.leon.saintsdragons.server.ai.dragonbrain.debug.DragonBrainDiagnostics;
import com.leon.saintsdragons.server.ai.dragonbrain.debug.DragonDecisionHistory;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearner;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonPerception;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonSensoryObservation;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatDecisionSupport;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatFlightState;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonTacticalCommitment;
import com.leon.saintsdragons.server.ai.navigation.DragonAIMovementController;
import com.leon.saintsdragons.server.ai.navigation.PathNavigateGround;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncFlightController;
import com.leon.saintsdragons.server.ai.navigation.async.AsyncSwimController;
import com.leon.saintsdragons.server.ai.navigation.async.DragonPathPerformance;
import com.leon.saintsdragons.server.ai.pathfinding.DragonPathSearchDebug;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.nulljaw.Nulljaw;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class DragonPathDebugTracker {
    private static final int SNAPSHOT_INTERVAL_TICKS = 4;
    private static final int MAX_SYNC_NODES = 512;
    private static final int HISTORY_NODES = 32;

    private static final Map<UUID, TrackingEntry> TRACKED_DRAGONS = new HashMap<>();

    public enum Mode { GENERAL, COMBAT }

    private static final Map<UUID, Mode> MODES = new HashMap<>();
    private static final Map<UUID, DragonDecisionHistory> GENERAL_HISTORY = new HashMap<>();

    public static @Nullable DragonDecisionHistory decisionHistory(DragonEntity dragon) {
        return GENERAL_HISTORY.get(dragon.getUUID());
    }

    private DragonPathDebugTracker() {
    }

    public static boolean observingBrain(DragonEntity dragon) {
        return !GENERAL_HISTORY.isEmpty() && GENERAL_HISTORY.containsKey(dragon.getUUID());
    }

    public static boolean observingDecisions(DragonEntity dragon) {
        return observingBrain(dragon) || (!TRACKED_DRAGONS.isEmpty() && DragonCombatDebug.get(dragon) != null);
    }

    public static @Nullable UUID selectedDragon(ServerPlayer player) {
        TrackingEntry entry = TRACKED_DRAGONS.get(player.getUUID());
        return entry == null ? null : entry.dragonId;
    }

    public static void toggleFromStick(ServerPlayer player, DragonEntity dragon) {
        if (!DragonDebugAccess.canUse(player) || !player.isHolding(Items.DEBUG_STICK)
                || dragon.level() != player.serverLevel() || !dragon.isAlive() || dragon.isRemoved()) {
            return;
        }

        TrackingEntry current = TRACKED_DRAGONS.get(player.getUUID());
        if (current != null && current.dragonId.equals(dragon.getUUID())) {
            stop(player);
            player.displayClientMessage(Component.literal("Dragon debug: OFF"), true);
            SaintsDragonsCommon.LOGGER.info(
                    "[Dragon {} Debug] event=unselected player={} id={} uuid={}",
                    current.mode == Mode.COMBAT ? "Combat" : "Path", player.getGameProfile().getName(),
                    dragon.getId(),
                    dragon.getUUID()
            );
            return;
        }

        if (current != null) clearDisplay(player, current.mode);
        Mode mode = player.isCreative() ? MODES.getOrDefault(player.getUUID(), Mode.GENERAL) : Mode.COMBAT;
        TRACKED_DRAGONS.put(player.getUUID(), new TrackingEntry(dragon.getUUID(), mode));
        refreshActiveSearchDebug();
        player.displayClientMessage(
                Component.literal("Dragon debug: ").append(dragon.getDisplayName()),
                true
        );
        SaintsDragonsCommon.LOGGER.info(
                "[Dragon {} Debug] event=selected player={} id={} uuid={} type={} pos={}",
                mode == Mode.COMBAT ? "Combat" : "Path", player.getGameProfile().getName(),
                dragon.getId(),
                dragon.getUUID(),
                dragon.getType(),
                dragon.blockPosition()
        );
        sendSnapshot(player, dragon, TRACKED_DRAGONS.get(player.getUUID()), true);
    }

    public static void tick(MinecraftServer server) {
        DragonPathPerformance.tick(server, !GENERAL_HISTORY.isEmpty());
        if (TRACKED_DRAGONS.isEmpty() || server.getTickCount() % SNAPSHOT_INTERVAL_TICKS != 0) {
            return;
        }

        boolean trackingChanged = false;
        Iterator<Map.Entry<UUID, TrackingEntry>> iterator = TRACKED_DRAGONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, TrackingEntry> tracked = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(tracked.getKey());
            if (player == null || !DragonDebugAccess.canUse(player)
                    || (tracked.getValue().mode == Mode.GENERAL && !player.isCreative())) {
                if (player != null) clearDisplay(player, tracked.getValue().mode);
                iterator.remove();
                trackingChanged = true;
                continue;
            }

            Entity entity = player.serverLevel().getEntity(tracked.getValue().dragonId);
            if (!(entity instanceof DragonEntity dragon) || dragon.isRemoved() || !dragon.isAlive()) {
                clearDisplay(player, tracked.getValue().mode);
                player.displayClientMessage(Component.literal("Dragon debug: target unavailable"), true);
                iterator.remove();
                trackingChanged = true;
                continue;
            }

            sendSnapshot(player, dragon, tracked.getValue(), false);
        }
        if (trackingChanged) {
            refreshActiveSearchDebug();
        }
    }

    public static boolean setMode(ServerPlayer player, Mode mode) {
        if (!DragonDebugAccess.canUse(player)) return false;
        if (mode == Mode.GENERAL && !player.isCreative()) {
            player.sendSystemMessage(Component.literal("General debug requires Creative mode. Combat debug is available in Survival."));
            return false;
        }
        MODES.put(player.getUUID(), mode);
        TrackingEntry entry = TRACKED_DRAGONS.get(player.getUUID());
        if (entry != null && entry.mode != mode) {
            clearDisplay(player, entry.mode);
            entry.mode = mode;
            entry.lastLogState = null;
            entry.lastCombat = null;
            refreshActiveSearchDebug();
            if (player.serverLevel().getEntity(entry.dragonId) instanceof DragonEntity dragon) {
                sendSnapshot(player, dragon, entry, true);
            }
        }
        player.displayClientMessage(Component.literal("Dragon debug mode: " + mode.name().toLowerCase(Locale.ROOT)), true);
        return true;
    }

    private static void clearDisplay(ServerPlayer player, Mode mode) {
        DragonAbilityDebug.unsubscribe(player);
        if (mode == Mode.COMBAT) {
            NetworkHandler.sendToPlayer(player, MessageDragonCombatDebug.clear());
        } else {
            NetworkHandler.sendToPlayer(player, MessageDragonPathDebug.clear());
            NetworkHandler.sendToPlayer(player, MessageDragonBrainDebug.clear());
            NetworkHandler.sendToPlayer(player, MessageDragonVisionDebug.clear());
        }
    }

    public static void stop(ServerPlayer player) {
        TrackingEntry old = TRACKED_DRAGONS.remove(player.getUUID());
        if (old != null) {
            clearDisplay(player, old.mode);
            refreshActiveSearchDebug();
        }
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            MODES.remove(player.getUUID());
            DragonAbilityDebug.unsubscribe(player);
            TRACKED_DRAGONS.remove(player.getUUID());
            refreshActiveSearchDebug();
        }
    }

    public static boolean setVisionLayer(ServerPlayer player, int layer, boolean enabled) {
        TrackingEntry tracking = TRACKED_DRAGONS.get(player.getUUID());
        if (!player.isCreative() || !DragonDebugAccess.canUse(player) || tracking == null || tracking.mode != Mode.GENERAL) return false;
        tracking.visionLayers = enabled ? tracking.visionLayers | layer : tracking.visionLayers & ~layer;
        Entity entity = player.serverLevel().getEntity(tracking.dragonId);
        if (entity instanceof DragonEntity dragon) {
            NetworkHandler.sendToPlayer(player, MessageDragonVisionDebug.capture(dragon, tracking.visionLayers));
        }
        return true;
    }

    public static void clearAll() {
        TRACKED_DRAGONS.clear();
        MODES.clear();
        DragonAbilityDebug.clear();
        refreshActiveSearchDebug();
    }

    private static void sendSnapshot(ServerPlayer player,
                                     DragonEntity dragon,
                                     TrackingEntry tracking,
                                     boolean forceLog) {
        if (tracking.mode == Mode.COMBAT) {
            MessageDragonCombatDebug combat = DragonCombatDebug.snapshot(dragon);
            if (forceLog || !combat.equals(tracking.lastCombat) || dragon.level() != tracking.lastLevel) {
                NetworkHandler.sendToPlayer(player, combat);
                tracking.lastCombat = combat;
                tracking.lastLevel = dragon.level();
            }
            return;
        }
        MessageDragonPathDebug snapshot = capture(dragon);
        NetworkHandler.sendToPlayer(player, snapshot);
        NetworkHandler.sendToPlayer(player, DragonBrainDebugTracker.capture(dragon));
        NetworkHandler.sendToPlayer(player, MessageDragonVisionDebug.capture(dragon, tracking.visionLayers));

        LogState logState = LogState.capture(dragon, snapshot, player);
        if (!forceLog && logState.equals(tracking.lastLogState)) {
            return;
        }
        tracking.lastLogState = logState;

        SaintsDragonsCommon.LOGGER.info(
                "[Dragon Path Debug] event=state player={} id={} pos={} locomotion={} movement={} "
                        + "navigation={}/{} shown={} swim={}/{} shown={} calculating={} moving={} "
                        + "stuckTicks={} retries={} movementTarget={} swimTarget={} swimEndpoint={} "
                        + "rejectedTarget={} combatTarget={} combatAnchor={} combatFocus={} hunger={}/{} hungerDecayEnabled={} huntFood={} food={} sleep={} roost={} rescue={} ownerFollow={} wildAggressive={} "
                        + "onGround={} horizontalCollision={} verticalCollision={} fallDistance={} velocity={} groundNav={} groundPath={} "
                        + "navigationDone={} navigationStuck={} "
                        + "search={}#{} reached={} closed={} open={} candidates={} searchMicros={} "
                        + "perception={} tactical={} pursuit={} flightExecution={} coordination={} wild={} activity={} behaviours={} swimSearch={} decisions={}",
                player.getGameProfile().getName(),
                dragon.getId(),
                dragon.blockPosition(),
                snapshot.locomotionMode(),
                snapshot.movementMode(),
                snapshot.navigationNextIndex(),
                snapshot.navigationNodeCount(),
                snapshot.navigationNodes().size(),
                snapshot.swimNextIndex(),
                snapshot.swimNodeCount(),
                snapshot.swimNodes().size(),
                snapshot.swimCalculating(),
                snapshot.swimMoving(),
                snapshot.swimStuckTicks(),
                snapshot.swimRetries(),
                blockPosition(snapshot.movementTarget()),
                blockPosition(snapshot.swimTarget()),
                blockPosition(snapshot.swimEndpoint()),
                blockPosition(snapshot.rejectedTarget()),
                blockPosition(snapshot.combatTarget()),
                combatAnchor(dragon),
                combatFocus(dragon),
                dragon.getHunger(),
                DragonEntity.HUNGER_MAX,
                logState.hungerDecayEnabled,
                dragon.isHuntFoodPursuitActive(),
                logState.food,
                logState.sleep,
                logState.roost,
                logState.rescue,
                logState.ownerFollow,
                dragon.isWildAggressionEnabled(),
                dragon.onGround(),
                dragon.horizontalCollision,
                dragon.verticalCollision,
                dragon.fallDistance,
                dragon.getDeltaMovement(),
                groundNavigationSummary(dragon),
                dragon instanceof RideableDragonBase rideable
                        ? rideable.getAIMovement().getDebugGroundPathDetails()
                        : "unsupported",
                dragon.getNavigation().isDone(),
                dragon.getNavigation().isStuck(),
                snapshot.searchType(),
                snapshot.searchId(),
                snapshot.searchReached(),
                snapshot.searchClosedNodeCount(),
                snapshot.searchOpenNodeCount(),
                snapshot.searchCandidateNodeCount(),
                snapshot.searchDurationMicros(),
                logState.perception,
                logState.tactical,
                logState.pursuit,
                logState.flightExecution,
                logState.coordination,
                logState.wild,
                logState.activity,
                logState.behaviours,
                dragon.getAiSwimController().getLastSearch(),
                dragon.combatManager.getAiDecisionHistory()
        );
    }

    private static @Nullable BlockPos combatAnchor(DragonEntity dragon) {
        LivingEntity target = dragon.getTarget();
        if (target == null) {
            return null;
        }
        return DragonTargetingHelper.movementAnchor(target).blockPosition();
    }

    private static String combatFocus(DragonEntity dragon) {
        LivingEntity target = dragon.getTarget();
        LivingEntity source = dragon.getCombatTargetSource();
        return target == null ? "none" : target.getType().getDescriptionId() + "#" + target.getId()
                + (source != null && source != target ? ",rider=" + source.getId() : "");
    }

    private static MessageDragonPathDebug capture(DragonEntity dragon) {
        Path navigationPath = dragon.getNavigation().getPath();
        PathSlice navigation = sliceNavigationPath(dragon, navigationPath);

        @Nullable AsyncFlightController.DebugSnapshot flight = null;
        if (dragon instanceof RideableFlyingDragon flyingDragon) {
            flight = flyingDragon.getAiFlightDebugSnapshot();
            if (!flight.pathNodes().isEmpty()) {
                navigation = slicePositions(flight.pathNodes(), flight.pathIndex());
            }
        }

        AsyncSwimController.DebugSnapshot swim = dragon.getAiSwimController().getDebugSnapshot();
        PathSlice swimPath = slicePositions(swim.pathNodes(), swim.pathIndex());
        @Nullable DragonPathSearchDebug.Snapshot search = DragonPathSearchDebug.getSnapshot(dragon.getUUID());

        String movementMode = "NONE";
        @Nullable Vec3 movementTarget = null;
        if (dragon instanceof RideableDragonBase rideable) {
            DragonAIMovementController movement = rideable.getAIMovement();
            movementMode = movement.getDebugMovementMode() + "/" + movement.getDebugGroundPathState();
            movementTarget = movement.getDebugMovementTarget();
        }
        if (flight != null) {
            movementMode = movementMode + "/AIR_" + flight.state().name();
            if (movementTarget == null) {
                movementTarget = flight.waypoint();
            }
        }
        if (movementTarget == null && navigationPath != null && navigationPath.getTarget() != null) {
            movementTarget = Vec3.atCenterOf(navigationPath.getTarget());
        }

        LivingEntity combatTarget = dragon.getTarget();
        return new MessageDragonPathDebug(
                true,
                dragon.getId(),
                dragon.getLocomotionMode().name(),
                movementMode,
                navigation.nodes,
                navigation.firstIndex,
                navigation.nextIndex,
                navigation.totalNodes,
                swimPath.nodes,
                swimPath.firstIndex,
                swimPath.nextIndex,
                swimPath.totalNodes,
                search == null ? "NONE" : search.type().name(),
                search == null ? 0L : search.searchId(),
                search == null ? List.of() : search.closedNodes(),
                search == null ? 0 : search.closedNodeCount(),
                search == null ? List.of() : search.openNodes(),
                search == null ? 0 : search.openNodeCount(),
                search == null ? List.of() : search.candidateNodes(),
                search == null ? 0 : search.candidateNodeCount(),
                search == null ? null : search.start(),
                search == null ? null : search.target(),
                search != null && search.reached(),
                search == null ? 0L : search.durationMicros(),
                movementTarget,
                swim.target(),
                swim.endpoint(),
                swim.rejectedTarget(),
                combatTarget == null ? null : combatTarget.getBoundingBox().getCenter(),
                swim.calculating(),
                swim.moving(),
                swim.stuckTicks(),
                swim.retries()
        );
    }

    private static PathSlice sliceNavigationPath(DragonEntity dragon, @Nullable Path path) {
        if (path == null || path.getNodeCount() == 0) {
            return PathSlice.EMPTY;
        }

        int total = path.getNodeCount();
        int next = Mth.clamp(path.getNextNodeIndex(), 0, total);
        int first = Math.max(0, next - HISTORY_NODES);
        int end = Math.min(total, first + MAX_SYNC_NODES);
        List<Vec3> positions = new ArrayList<>(end - first);
        for (int i = first; i < end; i++) {
            positions.add(path.getEntityPosAtNode(dragon, i));
        }
        return new PathSlice(positions, first, next, total);
    }

    private static PathSlice slicePositions(List<Vec3> positions, int requestedNextIndex) {
        if (positions.isEmpty()) {
            return PathSlice.EMPTY;
        }

        int total = positions.size();
        int next = Mth.clamp(requestedNextIndex, 0, total);
        int first = Math.max(0, next - HISTORY_NODES);
        int end = Math.min(total, first + MAX_SYNC_NODES);
        return new PathSlice(List.copyOf(positions.subList(first, end)), first, next, total);
    }

    private static @Nullable BlockPos blockPosition(@Nullable Vec3 position) {
        return position == null ? null : BlockPos.containing(position);
    }

    private static String groundNavigationSummary(DragonEntity dragon) {
        Path path = dragon.getNavigation().getPath();
        String nodeSummary = "none";
        if (path != null && path.getNextNodeIndex() < path.getNodeCount()) {
            int index = path.getNextNodeIndex();
            var node = path.getNode(index);
            Vec3 waypoint = path.getEntityPosAtNode(dragon, index);
            Vec3 delta = waypoint.subtract(dragon.position());
            nodeSummary = index + "@" + node.x + "," + node.y + "," + node.z
                    + " waypoint=" + vectorSummary(waypoint)
                    + " delta=" + vectorSummary(delta);
        }

        String navigationState = "gate=unknown,skipped=0,stall=0,issued=unknown";
        if (dragon.getNavigation() instanceof PathNavigateGround groundNavigation) {
            PathNavigateGround.DebugSnapshot debug = groundNavigation.getDebugSnapshot();
            String issued = debug.moveCommandIssued()
                    ? vectorSummary(debug.moveTarget()) + "@" + decimalSummary(debug.moveSpeed())
                    : "none";
            String finalTolerance = Float.isFinite(debug.finalWaypointTolerance())
                    ? decimalSummary(debug.finalWaypointTolerance())
                    : "default";
            String ascentAssist = debug.blockedAscentJumpCount() > 0
                    ? debug.blockedAscentJumpCount() + "@" + debug.lastBlockedAscentNode()
                            + "/cd" + debug.blockedAscentJumpCooldown()
                    : "none";
            navigationState = "active=" + debug.pathActive()
                    + ",gate=" + (debug.canUpdatePath() ? "open" : "blocked")
                    + ",skipped=" + debug.skippedFollowTicks()
                    + ",stall=" + debug.nodeStallTicks()
                    + ",issued=" + issued
                    + ",finalTol=" + finalTolerance
                    + ",ascentAssist=" + ascentAssist
                    + ",route=" + (debug.lostRoute() != null ? "lost:" + debug.lostRoute()
                            : debug.routeStallTicks() + "/" + debug.belowRouteTicks());
        }

        AABB bounds = dragon.getBoundingBox();
        double inset = Math.min(0.05D, Math.max(0.0D, dragon.getBbWidth() * 0.1D));
        AABB supportProbe = new AABB(
                bounds.minX + inset,
                bounds.minY - 0.08D,
                bounds.minZ + inset,
                bounds.maxX - inset,
                bounds.minY + 0.01D,
                bounds.maxZ - inset
        );
        boolean hasSupport = !dragon.level().noCollision(dragon, supportProbe);
        boolean bodyClear = dragon.level().noCollision(dragon, bounds.deflate(0.01D));
        return navigationState
                + ",node=" + nodeSummary
                + ",support=" + hasSupport
                + ",bodyClear=" + bodyClear
                + ",noPhysics=" + dragon.noPhysics;
    }

    private static String vectorSummary(@Nullable Vec3 vector) {
        if (vector == null) {
            return "none";
        }
        return String.format(Locale.ROOT, "(%.2f,%.2f,%.2f)", vector.x, vector.y, vector.z);
    }

    private static String decimalSummary(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static List<String> runningBehaviours(DragonEntity dragon) {
        List<String> names = new ArrayList<>();
        for (BehaviorControl<?> behaviour : dragon.getBrain().getRunningBehaviors()) {
            names.add(behaviour.getClass().getSimpleName());
            if (behaviour instanceof FirstApplicableDragonBehaviour<?> firstApplicable
                    && firstApplicable.runningBehaviour() != null) {
                names.add(firstApplicable.runningBehaviour().getClass().getSimpleName());
            }
        }
        names.sort(String::compareTo);
        return List.copyOf(names);
    }

    private static String rescueSummary(DragonEntity dragon) {
        if (!(dragon instanceof RideableFlyingDragon flyingDragon)) {
            return "disabled";
        }
        for (DragonBrainDiagnostics.RegisteredBehaviour registered
                : DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof DragonRescueFallingOwnerBehaviour<?> rescue) {
                return rescue.getRescueDebugSummary(flyingDragon);
            }
        }
        return "disabled";
    }

    private static String perceptionSummary(DragonEntity dragon, ServerPlayer observer) {
        if (!dragon.getBrain().checkMemory(DragonMemories.TARGET_VISIBLE, MemoryStatus.REGISTERED)) {
            return "disabled";
        }
        String visible = dragon.getBrain().getMemory(DragonMemories.TARGET_VISIBLE)
                .map(Object::toString)
                .orElse("none");
        String lastSeen = dragon.getBrain().getMemory(DragonMemories.LAST_SEEN_TARGET)
                .map(observation -> observationSummary(dragon, observation))
                .orElse("none");
        String investigation = dragon.getBrain().getMemory(DragonMemories.INVESTIGATION_TARGET)
                .map(observation -> observationSummary(dragon, observation))
                .orElse("none");
        String heard = dragon.getBrain().getMemory(DragonMemories.HEARD_STIMULUS)
                .map(observation -> observationSummary(dragon, observation))
                .orElse("none");
        String heardTarget = dragon.getBrain().getMemory(DragonMemories.HEARD_TARGET)
                .map(observation -> observationSummary(dragon, observation))
                .orElse("none");
        String wakeTarget = dragon.getBrain().getMemory(DragonMemories.WAKE_TARGET)
                .map(target -> target.getId() + "@" + target.blockPosition().toShortString())
                .orElse("none");
        String sensed = dragon.getBrain().getMemory(DragonMemories.ATTACK_TARGET)
                .map(target -> dragon.getVision().canSee(target) ? "seen"
                        : Objects.requireNonNullElse(DragonPerception.closeSense(dragon, target,
                        dragon.level().getGameTime()), "lost"))
                .orElse("none");
        return "visible=" + visible + ",sensed=" + sensed
                + ",sightGrace=" + dragon.getBrain().getMemory(DragonMemories.RECENT_TARGET_SIGHT).orElse(false)
                + ",last=" + lastSeen + ",investigate=" + investigation
                + ",heard=" + heard + ",targetHeard=" + heardTarget
                + ",wakeTarget=" + wakeTarget + ",investigationState=" + investigationSummary(dragon)
                + ",vision={" + dragon.getVision().debugSummary() + "}"
                + ",observerRecognized=" + dragon.getVision().recognizes(observer)
                + ",observerRemembered=" + dragon.remembersAttacker(observer)
                + ",recentAttackers=" + dragon.getEncounters().recent(dragon.level().getGameTime()).size()
                + ",impressions={" + dragon.getImpressions().debugSummary() + "}";
    }

    private static String investigationSummary(DragonEntity dragon) {
        for (DragonBrainDiagnostics.RegisteredBehaviour registered
                : DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof DragonInvestigateTargetBehaviour<?> investigation) {
                return investigationSummary(investigation);
            }
            if (registered.behaviour() instanceof FirstApplicableDragonBehaviour<?> firstApplicable) {
                for (var child : firstApplicable.childBehaviours()) {
                    if (child instanceof DragonInvestigateTargetBehaviour<?> investigation) {
                        return investigationSummary(investigation);
                    }
                }
            }
        }
        return "disabled";
    }

    private static String investigationSummary(DragonInvestigateTargetBehaviour<?> investigation) {
        Map<String, String> details = investigation.getDragonBrainDebugDetails();
        return details.get("phase") + ":" + details.get("outcome")
                + ",air=" + details.get("airborne_search")
                + ",combatPursuit=" + details.get("combat_pursuit")
                + ",movementFailures=" + details.get("movement_failures")
                + ",heading=" + details.get("search_heading")
                + ",groundSearchAttempts=" + details.get("ground_search_attempts")
                + ",searchTicks=" + details.get("search_ticks")
                + ",reaims=" + details.get("reaims");
    }

    private static String observationSummary(DragonEntity dragon,
                                             DragonSensoryObservation observation) {
        return observation.kind().name()
                + "@" + BlockPos.containing(observation.position()).toShortString()
                + "(" + String.format(Locale.ROOT, "%.2f", observation.confidence())
                + ",age=" + Math.max(0L, dragon.level().getGameTime() - observation.observedAt())
                + "t)";
    }

    private static void refreshActiveSearchDebug() {
        HashSet<UUID> dragonIds = new HashSet<>();
        HashSet<UUID> combatIds = new HashSet<>();
        for (TrackingEntry entry : TRACKED_DRAGONS.values()) {
            (entry.mode == Mode.GENERAL ? dragonIds : combatIds).add(entry.dragonId);
        }
        if (TRACKED_DRAGONS.isEmpty()) DragonAbilityDebug.clear();
        GENERAL_HISTORY.keySet().retainAll(dragonIds);
        for (UUID id : dragonIds) GENERAL_HISTORY.computeIfAbsent(id, ignored -> new DragonDecisionHistory());
        DragonPathSearchDebug.setActiveDragons(dragonIds);
        DragonCombatDebug.watch(combatIds);
    }

    private static final class TrackingEntry {
        private final UUID dragonId;
        private @Nullable LogState lastLogState;
        private int visionLayers = MessageDragonVisionDebug.ALL;

        private Mode mode;
        private MessageDragonCombatDebug lastCombat;
        private Level lastLevel;

        private TrackingEntry(UUID dragonId, Mode mode) {
            this.dragonId = dragonId;
            this.mode = mode;
        }
    }

    private record PathSlice(List<Vec3> nodes, int firstIndex, int nextIndex, int totalNodes) {
        private static final PathSlice EMPTY = new PathSlice(List.of(), 0, 0, 0);
    }

    private record LogState(String locomotionMode,
                            String movementMode,
                            int navigationNextIndex,
                            int navigationNodeCount,
                            int navigationHash,
                            int swimNextIndex,
                            int swimNodeCount,
                            int swimHash,
                            long searchId,
                            boolean swimCalculating,
                            boolean swimMoving,
                            int swimStuckTicks,
                            int swimRetries,
                            @Nullable BlockPos movementTarget,
                            @Nullable BlockPos swimTarget,
                            @Nullable BlockPos swimEndpoint,
                            @Nullable BlockPos rejectedTarget,
                            int combatTargetId,
                            int hunger,
                            boolean hungerDecayEnabled,
                            boolean huntFoodPursuit,
                            String food,
                            boolean onGround,
                            boolean horizontalCollision,
                            boolean verticalCollision,
                            boolean navigationDone,
                            boolean navigationStuck,
                            String sleep,
                            String roost,
                            String rescue,
                            String ownerFollow,
                            String perception,
                            String tactical,
                            String pursuit,
                            String flightExecution,
                            String coordination,
                            String wild,
                            String activity,
                            List<String> behaviours) {
        private static LogState capture(DragonEntity dragon, MessageDragonPathDebug snapshot, ServerPlayer observer) {
            LivingEntity combatTarget = dragon.getTarget();
            String activity = dragon.getBrain().getActiveNonCoreActivity()
                    .map(Object::toString)
                    .orElse("none");
            String coordination = dragon instanceof Nulljaw nulljaw
                    ? nulljaw.getCombatFormationDebugSummary()
                    : "none";
            return new LogState(
                    snapshot.locomotionMode(),
                    snapshot.movementMode(),
                    snapshot.navigationNextIndex(),
                    snapshot.navigationNodeCount(),
                    snapshot.navigationNodes().hashCode(),
                    snapshot.swimNextIndex(),
                    snapshot.swimNodeCount(),
                    snapshot.swimNodes().hashCode(),
                    snapshot.searchId(),
                    snapshot.swimCalculating(),
                    snapshot.swimMoving(),
                    snapshot.swimStuckTicks(),
                    snapshot.swimRetries(),
                    blockPosition(snapshot.movementTarget()),
                    blockPosition(snapshot.swimTarget()),
                    blockPosition(snapshot.swimEndpoint()),
                    blockPosition(snapshot.rejectedTarget()),
                    combatTarget == null ? -1 : combatTarget.getId(),
                    dragon.getHunger(),
                    dragon.isHungerEnabled(),
                    dragon.isHuntFoodPursuitActive(),
                    foodSummary(dragon),
                    dragon.onGround(),
                    dragon.horizontalCollision,
                    dragon.verticalCollision,
                    dragon.getNavigation().isDone(),
                    dragon.getNavigation().isStuck(),
                    sleepSummary(dragon),
                    roostSummary(dragon),
                    rescueSummary(dragon),
                    ownerFollowSummary(dragon),
                    perceptionSummary(dragon, observer),
                    tacticalSummary(dragon),
                    pursuitSummary(dragon),
                    flightExecutionSummary(dragon),
                    coordination,
                    dragon instanceof Sylvestria sylvestria ? sylvestria.getWildHandler().debugDetails().toString() : "none",
                    activity,
                    runningBehaviours(dragon)
            );
        }
    }

    private static String ownerFollowSummary(DragonEntity dragon) {
        if (!(dragon instanceof RideableDragonBase rideable)) {
            return "unsupported";
        }
        LivingEntity owner = rideable.getOwner();
        Entity ownerAnchor = owner == null ? null : DragonOwnerFollowTarget.anchor(owner);
        String ownerSummary = owner == null
                ? "none"
                : owner.getName().getString() + "@"
                + String.format(
                        Locale.ROOT,
                        "%.2f",
                        Math.sqrt(DragonOwnerFollowTarget.anchorDistanceToSqr(rideable, owner))
                );
        LivingEntity target = rideable.getTarget();
        boolean ownerPriority = rideable.isTame()
                && rideable.getCommand() == 0
                && owner != null
                && owner.isAlive()
                && owner.level() == rideable.level()
                && (target == null || !target.isAlive());
        String reservation = "none";
        if (rideable.isSleeping()) {
            reservation = "sleeping";
        } else if (rideable.isSleepTransitioning()) {
            reservation = "sleep-transition";
        } else if (rideable.isOrderedToSit()) {
            reservation = "ordered-sit";
        } else if (rideable.isInSittingPose()) {
            reservation = "sitting-pose";
        } else if (rideable.isInSitTransition()) {
            reservation = "sit-transition";
        } else if (rideable.isHuntFoodPursuitActive()) {
            reservation = "hunt-food";
        } else if (rideable.getBrain().hasMemoryValue(DragonMemories.SCENT_CANDIDATE)) {
            reservation = "scent";
        } else if (rideable.getBrain().hasMemoryValue(DragonMemories.INVESTIGATION_TARGET)
                && !ownerPriority
                && !rideable.getBrain().getMemory(DragonMemories.TARGET_VISIBLE).orElse(false)) {
            reservation = "unseen-investigation";
        }
        return "baby=" + rideable.isBaby()
                + ",tame=" + rideable.isTame()
                + ",owner=" + ownerSummary
                + ",mount=" + (ownerAnchor == null || ownerAnchor == owner
                ? "none"
                : ownerAnchor.getType().getDescriptionId() + "@" + ownerAnchor.blockPosition())
                + ",command=" + rideable.getCommand()
                + ",priority=" + ownerPriority
                + ",reserved=" + reservation
                + ",sitDown=" + rideable.isSittingDownAnimation()
                + ",love=" + rideable.isInLove()
                + ",vehicle=" + rideable.isVehicle()
                + ",passenger=" + rideable.isPassenger()
                + ",water=" + rideable.isInWaterOrBubble()
                + ",target=" + (target == null ? "none" : target.getName().getString() + "/" + target.isAlive());
    }

    private static String sleepSummary(DragonEntity dragon) {
        if (!dragon.getBrain().checkMemory(DragonMemories.SLEEP_PRESSURE, MemoryStatus.REGISTERED)) {
            return "legacy";
        }
        int pressure = Math.round(dragon.getBrain().getMemory(DragonMemories.SLEEP_PRESSURE).orElse(0.0F));
        boolean intent = dragon.getBrain().getMemory(DragonMemories.SLEEP_INTENT).orElse(false);
        int disturbance = Math.round(dragon.getSleepDisturbance());
        int wakeDisturbance = Math.round(dragon.getSleepDisturbanceThreshold());
        String summary = pressure + "/100,intent=" + intent
                + ",disturbance=" + disturbance + "/" + wakeDisturbance
                + ",cause=" + dragon.getSleepDisturbanceCause()
                + ",decision=" + dragon.getSleepDecision();
        if (dragon.supportsNaps()) {
            summary += ",napQuietTicks=" + dragon.getNapQuietTicks()
                    + ",napRemainingTicks=" + dragon.getNapTicksRemaining()
                    + ",napCooldownTicks=" + dragon.getNapCooldownTicks();
        }
        return summary;
    }

    private static String roostSummary(DragonEntity dragon) {
        ReturnToRoostBehaviour<?> roost = null;
        for (DragonBrainDiagnostics.RegisteredBehaviour registered
                : DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof ReturnToRoostBehaviour<?> returnToRoost) {
                roost = returnToRoost;
                break;
            }
            if (registered.behaviour() instanceof FirstApplicableDragonBehaviour<?> firstApplicable) {
                for (var child : firstApplicable.childBehaviours()) {
                    if (child instanceof ReturnToRoostBehaviour<?> returnToRoost) {
                        roost = returnToRoost;
                        break;
                    }
                }
            }
            if (roost != null) {
                break;
            }
        }
        if (roost == null) {
            return "disabled";
        }

        Map<String, String> details = roost.getDragonBrainDebugDetails();
        boolean ready = roost.cooldownRemaining(dragon.level().getGameTime()) == 0L;
        GlobalPos home = dragon.getBrain().getMemory(DragonMemories.HOME).orElse(null);
        GlobalPos sleepSite = dragon.getBrain().getMemory(DragonMemories.ROOST_SLEEP_POSITION).orElse(null);
        return "phase=" + details.getOrDefault("phase", "unknown")
                + ",reason=" + details.getOrDefault("reason", "unknown")
                + ",retry=" + details.getOrDefault("route_retry", "false")
                + ",failures=" + details.getOrDefault("ground_failures", "0")
                + ",site=" + (sleepSite == null ? "none" : sleepSite.pos().toShortString())
                + ",siteSource=" + (sleepSite == null
                ? "none"
                : sleepSite.equals(home) ? "home-fallback" : "dedicated")
                + ",cooldown=" + (ready ? "ready" : "waiting");
    }

    private static String tacticalSummary(DragonEntity dragon) {
        if (!dragon.getBrain().checkMemory(DragonMemories.TACTICAL_COMMITMENT, MemoryStatus.REGISTERED)) {
            return "disabled";
        }
        DragonTacticalCommitment commitment = dragon.getBrain()
                .getMemory(DragonMemories.TACTICAL_COMMITMENT)
                .orElse(null);
        String summary = commitment == null ? "none" : commitment.summary();
        var learning = DragonCombatLearner.get(dragon);
        if (learning != null) summary += ",combat_learning={" + learning.debugSummary() + '}';
        var decisions = DragonCombatDecisionSupport.get(dragon);
        return decisions == null ? summary : summary + ",combat_execution={" + decisions.summary() + '}';
    }

    private static String foodSummary(DragonEntity dragon) {
        StringBuilder summary = new StringBuilder();
        for (DragonBrainDiagnostics.RegisteredBehaviour registered :
                DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof DragonHuntAndEatBehaviour<?> hunt) {
                summary.append("hunt=").append(hunt.getDragonBrainDebugDetails());
            }
            if (registered.behaviour() instanceof FirstApplicableDragonBehaviour<?> idle) {
                for (var child : idle.childBehaviours()) {
                    if (child instanceof DragonFindFoodBehaviour<?> food) {
                        summary.append(",search=").append(food.getDragonBrainDebugDetails());
                        summary.append(",selection=").append(idle.getDragonBrainDebugDetails());
                    }
                }
            }
        }
        return summary.isEmpty() ? "disabled" : summary.toString();
    }

    private static String pursuitSummary(DragonEntity dragon) {
        for (DragonBrainDiagnostics.RegisteredBehaviour registered :
                DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof DragonTargetingBehaviour<?> targeting) {
                return targeting.getPursuitDebugSummary();
            }
        }
        return "disabled";
    }

    private static String flightExecutionSummary(DragonEntity dragon) {
        if (!(dragon instanceof RideableFlyingDragon flying)) return "disabled";
        var movement = flying.getAIMovement();
        StringBuilder summary = new StringBuilder(movement.brainMovement().summary(
                movement.getMovementCommandGeneration(), dragon.level().getGameTime()));
        summary.append(",landingRecovery=").append(flying.isAiLandingRecoveryActive());
        summary.append(",steering={").append(flying.getFlightSteeringDebugSummary()).append('}');
        summary.append(",aim={").append(flying.getCombatAim().debugSummary()).append('}');
        summary.append(",space={").append(movement.flightSpace().debugSummary()).append('}');
        summary.append(",landingPlan={").append(movement.getLandingPlanDebugSummary()).append('}');
        summary.append(",landing=").append(dragon.getBrain()
                .getMemory(DragonMemories.TACTICAL_LANDING_POSITION).map(Object::toString).orElse("none"));
        DragonCombatFlightState combatFlight = DragonCombatFlightState.get(dragon);
        if (combatFlight != null) summary.append(",combatFlight={").append(combatFlight.summary()).append('}');
        if (dragon instanceof Raevyx raevyx) {
            summary.append(",beam={status=").append(raevyx.getAiBeamStatus())
                    .append(",energy=").append(Mth.floor(raevyx.getBeamEnergy() * 100.0F))
                    .append(",cooldown=").append(raevyx.getAiBeamCooldownTicks()).append('}');
        }
        if (dragon instanceof Ignivorus ignivorus) {
            summary.append(",ignivorus={phase=").append(ignivorus.getAiPhaseDecision())
                    .append(",breath=").append(ignivorus.getAiFireBreathDecision())
                    .append(",fireball=").append(ignivorus.getAiFireballDecision())
                    .append(",charge={").append(ignivorus.getCataclysmicCharge().debugSummary()).append('}')
                    .append(",energy=").append(Mth.floor(ignivorus.getFireBreathEnergy() * 100.0F))
                    .append(",breathReady=").append(ignivorus.isAiAirBreathReady()).append('}');
        }
        for (DragonBrainDiagnostics.RegisteredBehaviour registered :
                DragonBrainDiagnostics.getBehaviours(dragon.getBrain())) {
            if (registered.behaviour() instanceof FirstApplicableDragonBehaviour<?> idle
                    && idle.runningBehaviour() instanceof IgnivorusAutonomousFlightBehaviour) {
                summary.append(",idle_decision=").append(idle.getDragonBrainDebugDetails().get("decision"));
            }
            var activeBehaviour = registered.behaviour() instanceof FirstApplicableDragonBehaviour<?> idle
                    ? idle.runningBehaviour() : registered.behaviour();
            if (activeBehaviour instanceof DragonPackFollowBehaviour<?> packFollow) {
                String formation = packFollow.getDragonBrainDebugDetails().get("formation");
                if (formation != null) summary.append(",pack={").append(formation).append('}');
            }
            if (activeBehaviour instanceof DragonWaterEscapeBehaviour<?> waterEscape) {
                summary.append(",water_exit=").append(waterEscape.getDragonBrainDebugDetails());
            }
            if (registered.behaviour() instanceof AirCombatMovementBehaviour<?>
                    || registered.behaviour() instanceof AirToGroundTransitionBehaviour<?>
                    || registered.behaviour() instanceof DragonFlightMovementRecoveryBehaviour<?>
                    || registered.behaviour() instanceof IgnivorusAutonomousFlightBehaviour) {
                var details = ((DragonBrainDebugDetails)
                        registered.behaviour()).getDragonBrainDebugDetails();
                for (String key : List.of("flight_block", "handoff", "flight_execution", "missing_ticks", "recoveries",
                        "air_phase", "air_decision", "air_attack_height", "air_route_y", "air_phase_ticks", "surface_combat",
                        "air_beam_availability", "air_beam_cooldown", "air_beam_alignment_ticks", "air_roar_cooldown",
                        "phase2_landing_recovery", "phase2_landing_attempts", "phase2_reposition_attempts")) {
                    if (details.containsKey(key)) summary.append(',').append(key).append('=').append(details.get(key));
                }
            }
        }
        return summary.toString();
    }
}
