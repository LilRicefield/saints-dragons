package com.leon.saintsdragons.server.world;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.item.IvyHouseMapItem;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.data.IvyHouseSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class IvyHouseGenerator {
    private static final TicketType<ChunkPos> TICKET = TicketType.create(
            "saintsdragons_ivy_house", Comparator.comparingLong(ChunkPos::toLong), 300);
    private static final Map<MinecraftServer, Map<UUID, Search>> SEARCHES = new HashMap<>();

    private IvyHouseGenerator() {
    }

    public static void request(ServerPlayer player, InteractionHand hand) {
        IvyHouseSavedData data = IvyHouseSavedData.get(player.serverLevel());
        data.rememberRecruitment(player);
        if (!data.canGenerate(player.getUUID())) return;
        MinecraftServer server = player.serverLevel().getServer();
        Map<UUID, Search> searches = SEARCHES.computeIfAbsent(server, ignored -> new LinkedHashMap<>());
        Search search = searches.computeIfAbsent(player.getUUID(),
                ignored -> new Search(server.overworld(), player.blockPosition(), player.getUUID(), hand));
        search.hand = hand;
        player.displayClientMessage(Component.translatable("message.saintsdragons.ivy_map.searching"), true);
    }

    public static void tick(MinecraftServer server) {
        Map<UUID, Search> searches = SEARCHES.get(server);
        if (searches == null || searches.isEmpty()) return;
        Search search = searches.values().iterator().next();
        boolean finished;
        try {
            finished = search.tick();
        } catch (Exception exception) {
            SaintsDragonsCommon.LOGGER.error("Failed to generate Ivy's house for {}", search.playerId, exception);
            finished = true;
        }
        if (!finished) return;
        search.release();
        searches.remove(search.playerId);
        if (searches.isEmpty()) SEARCHES.remove(server);
        ServerPlayer player = server.getPlayerList().getPlayer(search.playerId);
        if (player == null) return;
        IvyHouseSavedData data = IvyHouseSavedData.get(search.level);
        if (data.house(search.playerId) != null) {
            IvyHouseMapItem.deliverGeneratedMap(player, search.hand);
        } else {
            player.displayClientMessage(Component.translatable(data.hasRecruited(search.playerId)
                    ? "message.saintsdragons.ivy_map.already_recruited"
                    : "message.saintsdragons.ivy_map.no_site"), false);
        }
    }

    public static void stop(MinecraftServer server) {
        Map<UUID, Search> searches = SEARCHES.remove(server);
        if (searches != null) searches.values().forEach(Search::release);
    }

    private static final class Search {
        private final ServerLevel level;
        private final BlockPos origin;
        private final UUID playerId;
        private InteractionHand hand;
        private ChunkPos candidate;
        private int attempts;
        private int loadedAttempts;
        private int ticks;
        private int candidateTicks;

        private Search(ServerLevel level, BlockPos origin, UUID playerId, InteractionHand hand) {
            this.level = level;
            this.origin = origin.immutable();
            this.playerId = playerId;
            this.hand = hand;
        }

        private boolean tick() {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player == null || !player.isAlive()) return true;
            IvyHouseSavedData data = IvyHouseSavedData.get(level);
            data.rememberRecruitment(player);
            if (!data.canGenerate(playerId) || ++ticks > 2400) return true;
            if (candidate == null) {
                if (attempts >= 128 || loadedAttempts >= 24) return true;
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                int distance = 384 + level.random.nextInt(1665);
                candidate = new ChunkPos(BlockPos.containing(origin.getX() + Math.cos(angle) * distance,
                        64, origin.getZ() + Math.sin(angle) * distance));
                attempts++;
                if (!level.getWorldBorder().isWithinBounds(candidate.getWorldPosition())
                        || !level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(candidate.getMiddleBlockX()), QuartPos.fromBlock(64),
                        QuartPos.fromBlock(candidate.getMiddleBlockZ()), level.getChunkSource().randomState().sampler())
                        .is(ModTags.Biomes.HAS_IVY_HOUSE)) {
                    candidate = null;
                    return false;
                }
                loadedAttempts++;
                candidateTicks = 0;
            }
            level.getChunkSource().addRegionTicket(TICKET, candidate, 2, candidate);
            if (++candidateTicks > 400) {
                release();
                return false;
            }
            for (int x = candidate.x - 2; x <= candidate.x + 2; x++) {
                for (int z = candidate.z - 2; z <= candidate.z + 2; z++) {
                    if (level.getChunkSource().getChunkNow(x, z) == null) return false;
                }
            }
            Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .get(SaintsDragonsCommon.rl("ivy_house"));
            if (structure == null) return true;
            LevelChunk root = level.getChunkSource().getChunkNow(candidate.x, candidate.z);
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), candidate,
                    0, level, biome -> biome.is(ModTags.Biomes.HAS_IVY_HOUSE));
            if (!start.isValid()) {
                release();
                return false;
            }
            BoundingBox box = start.getPieces().get(0).getBoundingBox();
            for (StructurePiece piece : start.getPieces()) {
                BoundingBox other = piece.getBoundingBox();
                box = new BoundingBox(Math.min(box.minX(), other.minX()), Math.min(box.minY(), other.minY()),
                        Math.min(box.minZ(), other.minZ()), Math.max(box.maxX(), other.maxX()),
                        Math.max(box.maxY(), other.maxY()), Math.max(box.maxZ(), other.maxZ()));
            }
            BoundingBox references = start.getBoundingBox();
            if (!safeSite(box, references)) {
                release();
                return false;
            }
            for (int x = references.minX() >> 4; x <= references.maxX() >> 4; x++) {
                for (int z = references.minZ() >> 4; z <= references.maxZ() >> 4; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    start.placeInChunk(level, level.structureManager(), generator, level.random,
                            new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                                    chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ()), chunk);
                    LevelChunk placedChunk = level.getChunkSource().getChunkNow(x, z);
                    placedChunk.addReferenceForStructure(structure, candidate.toLong());
                    placedChunk.setUnsaved(true);
                }
            }
            root.setStartForStructure(structure, start);
            root.setUnsaved(true);
            IvyHouseSavedData.get(level).setHouse(playerId, box.getCenter());
            return true;
        }

        private boolean safeSite(BoundingBox box, BoundingBox references) {
            if (box.minY() <= level.getMinBuildHeight() + 2 || box.maxY() >= level.getMaxBuildHeight() - 1
                    || !level.getWorldBorder().isWithinBounds(new BlockPos(box.minX(), box.minY(), box.minZ()))
                    || !level.getWorldBorder().isWithinBounds(new BlockPos(box.maxX(), box.maxY(), box.maxZ()))
                    || !level.getEntitiesOfClass(Player.class, new AABB(box.minX(), box.minY(), box.minZ(),
                    box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1).inflate(16)).isEmpty()) return false;
            for (int x = references.minX() >> 4; x <= references.maxX() >> 4; x++) {
                for (int z = references.minZ() >> 4; z <= references.maxZ() >> 4; z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null || chunk.getInhabitedTime() > 0) return false;
                    for (StructureStart existing : chunk.getAllStarts().values()) {
                        if (existing.isValid() && existing.getBoundingBox().intersects(references)) return false;
                    }
                }
            }
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                    while (ground > box.minY() - 3) {
                        BlockState state = level.getBlockState(cursor.set(x, ground, z));
                        if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.canBeReplaced()) break;
                        ground--;
                    }
                    if (ground < box.minY() - 1 || ground > box.minY() + 1) return false;
                    for (int y = box.minY() - 1; y <= box.maxY(); y++) {
                        BlockState state = level.getBlockState(cursor.set(x, y, z));
                        if (!state.getFluidState().isEmpty() || state.hasBlockEntity() || !natural(state)) return false;
                    }
                }
            }
            return true;
        }

        private boolean natural(BlockState state) {
            return state.isAir() || state.canBeReplaced() || state.is(BlockTags.DIRT)
                    || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.SAND)
                    || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                    || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.SNOW_BLOCK)
                    || state.is(Blocks.MOSS_BLOCK);
        }

        private void release() {
            if (candidate != null) level.getChunkSource().removeRegionTicket(TICKET, candidate, 2, candidate);
            candidate = null;
        }
    }
}
