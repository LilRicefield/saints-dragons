package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Wild;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrainContext;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMemories;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonMovementIntent;
import com.leon.saintsdragons.server.ai.navigation.DragonGroundRequest;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class SylvestriaBerryForaging {
    private static final DragonGroundRequest.Arrival EAT_ARRIVAL =
            DragonGroundRequest.Arrival.atPosition(Wild.BERRY_EAT_RANGE);
    private static final DragonGroundRequest.Arrival APPROACH_ARRIVAL =
            DragonGroundRequest.Arrival.atPosition(Wild.BERRY_EAT_RANGE - 0.5D);

    private final Sylvestria dragon;
    private final Map<BlockPos, Long> rejected = new HashMap<>();
    private @Nullable BlockPos bush;
    private long nextScanAt;
    private long nextMoveAt;
    private long giveUpAt;
    private boolean walking;
    private boolean followUpScanPending;
    private String decision = "idle";

    SylvestriaBerryForaging(Sylvestria dragon) {
        this.dragon = dragon;
    }

    public boolean forage(DragonBrainContext<Sylvestria> context) {
        ServerLevel level = context.level();
        long now = context.gameTime();
        var movement = dragon.getAIMovement();
        if (bush == null) {
            if (dragon.isTakeoff() || dragon.isLanding() || movement.hasActiveLandingTransition()) return false;
            bush = findRipeBush(level);
            if (bush == null) return followUpScanPending;
            giveUpAt = now + Wild.BERRY_TRIP_MAX_TICKS;
            nextMoveAt = 0;
            walking = false;
            movement.stopAndClearAllMovement();
            movement.clearGroundPathFailureRetry();
            context.memories().setOwned(DragonMemories.LOOK_TARGET, new BlockPosTracker(bush));
            decision = "found-ripe-berries";
            return true;
        }
        Vec3 target = Vec3.atBottomCenterOf(bush);
        if (!isAvailable(level, bush)) {
            finish(context, "berries-unavailable");
        } else if (dragon.isGroundedForAi() && EAT_ARRIVAL.reached(dragon.position(), target) && canSee(level, bush)) {
            if (harvest(level, bush)) {
                finish(context, "ate-ripe-berries");
            } else {
                reject(level, bush);
                finish(context, "berry-harvest-denied");
            }
        } else if (now >= giveUpAt || walking && movement.hasFailed()) {
            reject(level, bush);
            finish(context, "berry-route-failed");
        } else if (now >= nextMoveAt) {
            nextMoveAt = now + Wild.RETREAT_REPATH_TICKS;
            walking = !dragon.isAerial();
            DragonGroundRequest request = DragonGroundRequest.travel(target, false, APPROACH_ARRIVAL);
            context.memories().set(DragonMemories.MOVEMENT_INTENT, dragon.isAerial()
                    ? DragonMovementIntent.transitionToGround(target, SylvestriaStatProfile.Landing.APPROACH_SPEED)
                    : dragon.isInWaterOrBubble() ? DragonMovementIntent.travel(request)
                    : DragonMovementIntent.ground(request));
            decision = "approaching-ripe-berries";
        }
        return true;
    }

    private void finish(DragonBrainContext<Sylvestria> context, String reason) {
        bush = null;
        followUpScanPending = true;
        decision = reason;
        context.memories().set(DragonMemories.MOVEMENT_INTENT, DragonMovementIntent.stop(reason));
    }

    public void stop() {
        bush = null;
        followUpScanPending = false;
        decision = "idle";
    }

    public String debugSummary() {
        return bush == null ? decision : decision + "@" + bush.toShortString();
    }

    private @Nullable BlockPos findRipeBush(ServerLevel level) {
        long now = level.getGameTime();
        if (now < nextScanAt) return null;
        followUpScanPending = false;
        nextScanAt = now + Wild.BERRY_SCAN_INTERVAL_TICKS;
        rejected.values().removeIf(expiry -> expiry <= now);
        if (!harvestingEnabled(level)) return null;

        BlockPos origin = dragon.blockPosition();
        int radius = Wild.BERRY_SCAN_RADIUS;
        int depth = dragon.isAerial() ? Wild.BERRY_SCAN_DEPTH_FROM_AIR : Wild.BERRY_SCAN_HEIGHT;
        BlockPos min = origin.offset(-radius, -depth, -radius);
        BlockPos max = origin.offset(radius, Wild.BERRY_SCAN_HEIGHT, radius);
        int minSectionY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(min.getY()));
        int maxSectionY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(max.getY()));
        BlockPos nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (int cx = SectionPos.blockToSectionCoord(min.getX()); cx <= SectionPos.blockToSectionCoord(max.getX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(min.getZ()); cz <= SectionPos.blockToSectionCoord(max.getZ()); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int cy = minSectionY; cy <= maxSectionY; cy++) {
                    LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(cy));
                    if (!section.maybeHas(SylvestriaBerryForaging::isRipe)) continue;

                    for (BlockPos pos : BlockPos.betweenClosed(
                            Math.max(min.getX(), SectionPos.sectionToBlockCoord(cx)),
                            Math.max(min.getY(), SectionPos.sectionToBlockCoord(cy)),
                            Math.max(min.getZ(), SectionPos.sectionToBlockCoord(cz)),
                            Math.min(max.getX(), SectionPos.sectionToBlockCoord(cx, 15)),
                            Math.min(max.getY(), SectionPos.sectionToBlockCoord(cy, 15)),
                            Math.min(max.getZ(), SectionPos.sectionToBlockCoord(cz, 15)))) {
                        if (!isRipe(section.getBlockState(SectionPos.sectionRelative(pos.getX()),
                                SectionPos.sectionRelative(pos.getY()), SectionPos.sectionRelative(pos.getZ())))) continue;
                        Vec3 center = Vec3.atBottomCenterOf(pos);
                        Vec3 offset = center.subtract(dragon.position());
                        double distance = offset.lengthSqr();
                        if (distance >= nearestDistance || offset.horizontalDistanceSqr() > radius * radius
                                || rejected.containsKey(pos) || !canSee(level, pos)) continue;
                        nearest = pos.immutable();
                        nearestDistance = distance;
                    }
                }
            }
        }
        return nearest;
    }

    private boolean isAvailable(ServerLevel level, BlockPos pos) {
        return harvestingEnabled(level) && level.hasChunkAt(pos) && isRipe(level.getBlockState(pos));
    }

    private boolean canSee(ServerLevel level, BlockPos pos) {
        return level.clip(new ClipContext(dragon.getEyePosition(), Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon)).getType() == HitResult.Type.MISS;
    }

    private void reject(ServerLevel level, BlockPos pos) {
        rejected.put(pos, level.getGameTime() + Wild.BERRY_RETRY_TICKS);
    }

    private boolean harvest(ServerLevel level, BlockPos pos) {
        if (!isAvailable(level, pos)) return false;
        BlockState ripe = level.getBlockState(pos);
        BlockState picked = ripe.setValue(SweetBerryBushBlock.AGE, 1);
        if (!Services.PLATFORM.canDragonBreakBlock(level, dragon, pos, ripe)
                || !level.setBlock(pos, picked, Block.UPDATE_CLIENTS)) return false;
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F,
                0.8F + level.random.nextFloat() * 0.4F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(dragon, picked));
        dragon.applyFeedingHunger(false);
        dragon.playEatingFeedback();
        nextScanAt = Math.max(nextScanAt, level.getGameTime() + SylvestriaStatProfile.Entity.EAT_ANIMATION_TICKS);
        return true;
    }

    private boolean harvestingEnabled(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && dragon.isFood(new ItemStack(Items.SWEET_BERRIES));
    }

    private static boolean isRipe(BlockState state) {
        return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) == 3;
    }
}
