package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBehaviourEligibility.Blocker;
import com.leon.saintsdragons.server.debug.DragonPathDebugTracker;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

public final class DragonForagingComponent {
    public static final int START_HUNGER = 40;
    public static final int FULL_HUNGER = 70;
    public static final double RANGE = 64.0D;
    public static final double CHASE_RANGE = 96.0D;
    public static final int SEARCH_EDGE_MARGIN = 32;
    public static final int TURN_BACK_EDGE_MARGIN = 16;
    public static final int SETTLE_TICKS = 20 * 30;
    public static final int RETRY_TICKS = 20 * 60 * 3;
    public static final int RISE_LIMIT_TICKS = 20 * 6;
    public static final int SEARCH_LIMIT_TICKS = 20 * 60 * 5;
    public static final int RETURN_LIMIT_TICKS = 20 * 60 * 2;
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final int FOLLOW_COMMAND = 0;
    private static final int SIT_COMMAND = 1;
    private static final int WANDER_COMMAND = 2;
    private static final double LOST_SEAT_RANGE = 192.0D;
    private static final double LAND_SEAT_HEIGHT = 1.5D;
    private static final double WATER_SEAT_HEIGHT = 6.0D;
    private static final String TAG = "Foraging";
    private static final DragonBehaviourEligibility.Policy START_POLICY = DragonBehaviourEligibility.Policy.of(
            Blocker.RIDDEN, Blocker.SLEEPING, Blocker.BREEDING, Blocker.COMBAT, Blocker.ABILITY);

    private final DragonEntity dragon;
    private Phase phase = Phase.NONE;
    private @Nullable BlockPos seat;
    private String seatDimension = "";
    private int ticksLeft;
    private int waitTicks = SETTLE_TICKS;
    private boolean fed;

    public DragonForagingComponent(DragonEntity dragon) {
        this.dragon = dragon;
    }

    public Phase phase() {
        return phase;
    }

    public @Nullable BlockPos seat() {
        return seat;
    }

    public double seatRadius() {
        return Math.max(1.5D, dragon.getBbWidth() * 0.5D + 0.5D);
    }

    public boolean isAtSeat() {
        if (seat == null) return true;
        double height = dragon.isInWaterOrBubble() ? WATER_SEAT_HEIGHT : LAND_SEAT_HEIGHT;
        return horizontalDistanceSqr(dragon.position()) <= seatRadius() * seatRadius()
                && Math.abs(dragon.getY() - seat.getY()) <= height;
    }

    public boolean isDrivenByHunger() {
        if (!dragon.supportsForaging() || dragon.isBaby() || !dragon.isHungerEnabled()
                || dragon.getHunger() > START_HUNGER) return false;
        if (phase != Phase.NONE || !dragon.isTame() || dragon.getCommandBeforeSleep() != SIT_COMMAND) return true;
        return waitTicks <= 0 && !dragon.isLeashed() && !isNearUnloaded(dragon.blockPosition(), SEARCH_EDGE_MARGIN);
    }

    public String describe() {
        if (phase != Phase.NONE) return phase.name().toLowerCase(Locale.ROOT) + ":" + ticksLeft;
        if (!dragon.isTame() || dragon.getCommandBeforeSleep() != SIT_COMMAND) return "not-told-to-sit";
        if (dragon.isOwnerOffline()) return "owner-offline";
        if (waitTicks > 0) return "waiting:" + waitTicks;
        if (!isDrivenByHunger()) return dragon.isLeashed() ? "leashed"
                : dragon.getHunger() > START_HUNGER ? "not-hungry" : "unavailable-or-chunk-edge";
        String rejection = DragonBehaviourEligibility.rejection(dragon, START_POLICY);
        return rejection == null ? "ready" : "blocked:" + rejection;
    }

    public boolean isBeyondRange(Vec3 position) {
        if (phase != Phase.FORAGING || seat == null) return false;
        if (isNearUnloaded(BlockPos.containing(position), SEARCH_EDGE_MARGIN)) return true;
        double distance = horizontalDistanceSqr(position);
        return distance > RANGE * RANGE && distance >= horizontalDistanceSqr(dragon.position());
    }

    public void tick() {
        if (dragon.level().isClientSide) return;
        if (phase == Phase.NONE) {
            tickSeated();
            return;
        }
        if (dragon.isSleepLocked()) return;
        if (dragon.hasPassenger(passenger -> passenger instanceof Player) || dragon.isLeashed()) {
            cancel();
            dragon.setCommand(FOLLOW_COMMAND);
            return;
        }
        if (dragon.getCommand() != WANDER_COMMAND || !dragon.isTame() || dragon.isBaby()) {
            cancel();
            return;
        }
        keepSeatReachable();
        if (ticksLeft > 0 && (phase != Phase.RETURNING || !isNearUnloaded(seat, 0))) ticksLeft--;
        switch (phase) {
            case RISING -> tickRising();
            case FORAGING -> tickForaging();
            case RETURNING -> tickReturning();
            default -> {
            }
        }
    }

    private void tickSeated() {
        if (dragon.getCommandBeforeSleep() != SIT_COMMAND || dragon.isOwnerOffline()) {
            waitTicks = SETTLE_TICKS;
            return;
        }
        if (waitTicks > 0) waitTicks--;
        if (waitTicks > 0 || dragon.tickCount % CHECK_INTERVAL_TICKS != 0 || !shouldLeave()) return;
        fed = false;
        placeSeat();
        enter(Phase.RISING, RISE_LIMIT_TICKS);
        dragon.setCommand(WANDER_COMMAND);
        tellOwner();
    }

    private boolean shouldLeave() {
        return isDrivenByHunger() && dragon.isTame() && dragon.isOrderedToSit() && dragon.canMaintainRestingPose()
                && DragonBehaviourEligibility.rejection(dragon, START_POLICY) == null;
    }

    private void tickRising() {
        if (dragon.isInRestState()) {
            if (ticksLeft > 0) return;
            dragon.releaseSitState();
        }
        enter(Phase.FORAGING, SEARCH_LIMIT_TICKS);
    }

    private void tickForaging() {
        boolean turnBack = dragon.isOwnerOffline()
                || horizontalDistanceSqr(dragon.position()) > CHASE_RANGE * CHASE_RANGE
                || isNearUnloaded(dragon.blockPosition(), TURN_BACK_EDGE_MARGIN);
        if (!turnBack && (dragon.isHuntFoodPursuitActive() || dragon.isPassiveHuntTarget(dragon.getTarget()))) return;
        fed = !dragon.isHungerEnabled() || dragon.getHunger() >= FULL_HUNGER;
        if (turnBack || fed || ticksLeft <= 0) enter(Phase.RETURNING, RETURN_LIMIT_TICKS);
    }

    private void tickReturning() {
        LivingEntity target = dragon.getTarget();
        if (!isAtSeat() && ticksLeft > 0 || !dragon.canAcceptSitCommand() || dragon.isAerial() || dragon.isInLove()
                || dragon.isAggressive() || target != null && target.isAlive()
                || DragonBehaviourEligibility.hasCommittedAction(dragon)) {
            return;
        }
        enter(Phase.NONE, 0);
        waitTicks = fed ? SETTLE_TICKS : RETRY_TICKS;
        seat = null;
        dragon.setCommand(SIT_COMMAND);
    }

    private void cancel() {
        enter(Phase.NONE, 0);
        waitTicks = SETTLE_TICKS;
        seat = null;
    }

    private void enter(Phase next, int ticks) {
        phase = next;
        ticksLeft = ticks;
        if (DragonPathDebugTracker.observingDecisions(dragon)) {
            dragon.combatManager.recordAiDecision("foraging", next.name().toLowerCase(Locale.ROOT)
                    + ":hunger=" + dragon.getHunger());
        }
    }

    private void placeSeat() {
        seat = dragon.blockPosition();
        seatDimension = dimension();
    }

    private void keepSeatReachable() {
        if (seat == null || !dimension().equals(seatDimension)
                || horizontalDistanceSqr(dragon.position()) > LOST_SEAT_RANGE * LOST_SEAT_RANGE) {
            placeSeat();
        }
    }

    private boolean isNearUnloaded(BlockPos position, int margin) {
        if (!(dragon.level() instanceof ServerLevel level)) return false;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (!level.isPositionEntityTicking(position.relative(direction, margin))) return true;
        }
        return false;
    }

    private double horizontalDistanceSqr(Vec3 position) {
        double dx = position.x - (seat.getX() + 0.5D);
        double dz = position.z - (seat.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    private String dimension() {
        return dragon.level().dimension().location().toString();
    }

    private void tellOwner() {
        MinecraftServer server = dragon.level().getServer();
        UUID owner = dragon.getOwnerUUID();
        ServerPlayer player = server == null || owner == null ? null : server.getPlayerList().getPlayer(owner);
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable("entity.saintsdragons.all.went_foraging", dragon.getName()), true);
        }
    }

    public void save(CompoundTag tag) {
        CompoundTag data = new CompoundTag();
        data.putInt("Wait", waitTicks);
        if (phase != Phase.NONE && seat != null) {
            data.putString("Phase", phase.name());
            data.putInt("TicksLeft", ticksLeft);
            data.putBoolean("Fed", fed);
            data.putLong("Seat", seat.asLong());
            data.putString("Dimension", seatDimension);
        }
        tag.put(TAG, data);
    }

    public void load(CompoundTag tag) {
        CompoundTag data = tag.getCompound(TAG);
        waitTicks = data.contains("Wait") ? Math.max(0, Math.min(RETRY_TICKS, data.getInt("Wait"))) : SETTLE_TICKS;
        phase = Phase.byName(data.getString("Phase"));
        ticksLeft = Math.max(0, Math.min(SEARCH_LIMIT_TICKS, data.getInt("TicksLeft")));
        fed = data.getBoolean("Fed");
        seat = phase == Phase.NONE ? null : BlockPos.of(data.getLong("Seat"));
        seatDimension = data.getString("Dimension");
    }

    public enum Phase {
        NONE, RISING, FORAGING, RETURNING;

        private static Phase byName(String name) {
            for (Phase phase : values()) {
                if (phase.name().equals(name)) return phase;
            }
            return NONE;
        }
    }
}
