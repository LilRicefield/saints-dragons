package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.registry.ModStructures;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class DragonRoostStructure extends Structure {
    public static final Codec<DragonRoostStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            ResourceLocation.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(structure -> structure.startJigsawName),
            Codec.intRange(0, 7).fieldOf("size").forGetter(structure -> structure.maxDepth),
            HeightProvider.CODEC.fieldOf("start_height").forGetter(structure -> structure.startHeight),
            Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(structure -> structure.projectStartToHeightmap),
            Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(structure -> structure.maxDistanceFromCenter),
            Codec.intRange(0, 64).optionalFieldOf("max_height_spread", 12).forGetter(structure -> structure.maxHeightSpread),
            Codec.intRange(0, 48).optionalFieldOf("site_search_offset", 24).forGetter(structure -> structure.siteSearchOffset),
            Codec.BOOL.optionalFieldOf("survey_terrain", true).forGetter(structure -> structure.surveyTerrain),
            Codec.BOOL.optionalFieldOf("avoid_cold_biomes", false).forGetter(structure -> structure.avoidColdBiomes),
            Codec.intRange(0, 256).optionalFieldOf("village_distance", 0).forGetter(structure -> structure.villageDistance)
    ).apply(instance, DragonRoostStructure::new));

    private static final int SAMPLES_PER_SIDE = 5;
    private static final int[][] SAMPLE_ORDER = sampleOrder();
    private static final int[][] SEARCH_OFFSETS = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int NO_GROUND = Integer.MIN_VALUE;

    private final Holder<StructureTemplatePool> startPool;
    private final Optional<ResourceLocation> startJigsawName;
    private final int maxDepth;
    private final HeightProvider startHeight;
    private final Optional<Heightmap.Types> projectStartToHeightmap;
    private final int maxDistanceFromCenter;
    private final int maxHeightSpread;
    private final int siteSearchOffset;
    private final boolean surveyTerrain;
    private final boolean avoidColdBiomes;
    private final int villageDistance;

    private DragonRoostStructure(StructureSettings settings,
                                 Holder<StructureTemplatePool> startPool,
                                 Optional<ResourceLocation> startJigsawName,
                                 int maxDepth,
                                 HeightProvider startHeight,
                                 Optional<Heightmap.Types> projectStartToHeightmap,
                                 int maxDistanceFromCenter,
                                 int maxHeightSpread,
                                 int siteSearchOffset,
                                 boolean surveyTerrain,
                                 boolean avoidColdBiomes,
                                 int villageDistance) {
        super(settings);
        this.startPool = startPool;
        this.startJigsawName = startJigsawName;
        this.maxDepth = maxDepth;
        this.startHeight = startHeight;
        this.projectStartToHeightmap = projectStartToHeightmap;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.maxHeightSpread = maxHeightSpread;
        this.siteSearchOffset = siteSearchOffset;
        this.surveyTerrain = surveyTerrain;
        this.avoidColdBiomes = avoidColdBiomes;
        this.villageDistance = villageDistance;
    }

    @Override
    public StructureStart generate(RegistryAccess registries, ChunkGenerator generator, BiomeSource biomeSource,
                                   RandomState randomState, StructureTemplateManager templates, long seed,
                                   ChunkPos chunkPos, int references, LevelHeightAccessor level,
                                   Predicate<Holder<Biome>> validBiome) {
        StructureStart start = super.generate(registries, generator, biomeSource, randomState, templates, seed,
                chunkPos, references, level, validBiome);
        return isWhole(start.getPieces()) ? start : StructureStart.INVALID_START;
    }

    private static boolean isWhole(List<StructurePiece> pieces) {
        for (StructurePiece piece : pieces) {
            if (!(piece instanceof PoolElementStructurePiece element)) {
                continue;
            }
            for (JigsawJunction junction : element.getJunctions()) {
                if (pieces.stream().noneMatch(other -> other != piece && other.getBoundingBox().intersects(
                        junction.getSourceX(), junction.getSourceZ(), junction.getSourceX(), junction.getSourceZ()))) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int startY = startHeight.sample(context.random(),
                new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
        int baseX = context.chunkPos().getMinBlockX();
        int baseZ = context.chunkPos().getMinBlockZ();
        List<BlockPos> villages = nearbyVillages(context);
        if (!surveyTerrain) {
            return placeWithoutSurvey(context, new BlockPos(baseX, startY, baseZ), villages);
        }
        Site best = null;
        for (int[] offset : SEARCH_OFFSETS) {
            if (best != null && best.spread() == 0) {
                break;
            }
            BlockPos origin = new BlockPos(baseX + offset[0] * siteSearchOffset, startY, baseZ + offset[1] * siteSearchOffset);
            Optional<GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                    origin, false, projectStartToHeightmap, maxDistanceFromCenter);
            if (stub.isPresent()) {
                Site site = survey(context, stub.get(), villages, best == null ? Integer.MAX_VALUE : best.spread());
                if (site != null && (best == null || site.spread() < best.spread())) {
                    best = site;
                }
            }
            if (siteSearchOffset == 0) {
                break;
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        best.builder().offsetPiecesVertically(best.lift());
        return Optional.of(new GenerationStub(best.position().offset(0, best.lift(), 0), Either.right(best.builder())));
    }

    private Optional<GenerationStub> placeWithoutSurvey(GenerationContext context, BlockPos origin, List<BlockPos> villages) {
        Optional<GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                origin, false, projectStartToHeightmap, maxDistanceFromCenter);
        if (stub.isEmpty()) {
            return Optional.empty();
        }
        StructurePiecesBuilder builder = stub.get().getPiecesBuilder();
        if (builder.isEmpty() || isTooCloseTo(villages, builder.getBoundingBox())) {
            return Optional.empty();
        }
        BlockPos position = stub.get().position();
        if (avoidColdBiomes) {
            BoundingBox box = builder.getBoundingBox();
            for (int i = 0; i <= 2; i++) {
                for (int j = 0; j <= 2; j++) {
                    BlockPos spot = new BlockPos(Mth.lerpInt(i / 2.0F, box.minX(), box.maxX()), position.getY(),
                            Mth.lerpInt(j / 2.0F, box.minZ(), box.maxZ()));
                    if (isColdSite(context, spot)) {
                        return Optional.empty();
                    }
                }
            }
        }
        return Optional.of(new GenerationStub(position, Either.right(builder)));
    }

    private Site survey(GenerationContext context, GenerationStub stub, List<BlockPos> villages, int spreadToBeat) {
        StructurePiecesBuilder builder = stub.getPiecesBuilder();
        if (builder.isEmpty()) {
            return null;
        }
        BoundingBox box = builder.getBoundingBox();
        if (isTooCloseTo(villages, box)) {
            return null;
        }
        int limit = Math.min(maxHeightSpread, spreadToBeat - 1);
        int[] heights = new int[SAMPLE_ORDER.length];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int index = 0; index < SAMPLE_ORDER.length; index++) {
            int x = Mth.lerpInt(SAMPLE_ORDER[index][0] / (float) (SAMPLES_PER_SIDE - 1), box.minX(), box.maxX());
            int z = Mth.lerpInt(SAMPLE_ORDER[index][1] / (float) (SAMPLES_PER_SIDE - 1), box.minZ(), box.maxZ());
            int ground = groundHeight(context, x, z);
            if (ground == NO_GROUND) {
                return null;
            }
            if (avoidColdBiomes && isColdSite(context, new BlockPos(x, ground, z))) {
                return null;
            }
            lowest = Math.min(lowest, ground);
            highest = Math.max(highest, ground);
            if (highest - lowest > limit) {
                return null;
            }
            heights[index] = ground;
        }
        Arrays.sort(heights);
        int median = heights[heights.length / 2];
        return new Site(builder, stub.position(), highest - lowest, median - box.minY());
    }

    private List<BlockPos> nearbyVillages(GenerationContext context) {
        if (villageDistance == 0) {
            return List.of();
        }
        ChunkPos home = context.chunkPos();
        int reach = SectionPos.blockToSectionCoord(villageDistance + siteSearchOffset + maxDistanceFromCenter) + 2;
        List<BlockPos> villages = new ArrayList<>();
        for (StructureSet set : context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)) {
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) {
                continue;
            }
            List<Structure> kinds = set.structures().stream()
                    .map(StructureSet.StructureSelectionEntry::structure)
                    .filter(kind -> kind.is(StructureTags.VILLAGE))
                    .map(Holder::value)
                    .toList();
            if (kinds.isEmpty()) {
                continue;
            }
            int spacing = placement.spacing();
            for (int cellX = Math.floorDiv(home.x - reach, spacing); cellX <= Math.floorDiv(home.x + reach, spacing); cellX++) {
                for (int cellZ = Math.floorDiv(home.z - reach, spacing); cellZ <= Math.floorDiv(home.z + reach, spacing); cellZ++) {
                    ChunkPos chunk = placement.getPotentialStructureChunk(context.seed(), cellX * spacing, cellZ * spacing);
                    if (chunk.getChessboardDistance(home) <= reach && suitsVillage(context, kinds, chunk.getWorldPosition())) {
                        villages.add(chunk.getWorldPosition());
                    }
                }
            }
        }
        return villages;
    }

    private static boolean suitsVillage(GenerationContext context, List<Structure> kinds, BlockPos pos) {
        int ground = context.chunkGenerator().getFirstFreeHeight(pos.getX(), pos.getZ(),
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        Holder<Biome> biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()),
                QuartPos.fromBlock(ground), QuartPos.fromBlock(pos.getZ()), context.randomState().sampler());
        return kinds.stream().anyMatch(kind -> kind.biomes().contains(biome));
    }

    private boolean isTooCloseTo(List<BlockPos> villages, BoundingBox box) {
        for (BlockPos village : villages) {
            double x = village.getX() - Mth.clamp(village.getX(), box.minX(), box.maxX());
            double z = village.getZ() - Mth.clamp(village.getZ(), box.minZ(), box.maxZ());
            if (x * x + z * z < (double) villageDistance * villageDistance) {
                return true;
            }
        }
        return false;
    }

    private static int[][] sampleOrder() {
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i < SAMPLES_PER_SIDE; i++) {
            for (int j = 0; j < SAMPLES_PER_SIDE; j++) {
                cells.add(new int[]{i, j});
            }
        }
        cells.sort(Comparator.comparingInt(cell -> Math.max(coarseness(cell[0]), coarseness(cell[1]))));
        return cells.toArray(int[][]::new);
    }

    private static int coarseness(int index) {
        int level = 0;
        for (int step = SAMPLES_PER_SIDE - 1; step > 0 && index % step != 0; step /= 2) {
            level++;
        }
        return level;
    }

    private static boolean isColdSite(GenerationContext context, BlockPos pos) {
        return DragonSpawnRules.isColdRoostSite(spot -> context.biomeSource().getNoiseBiome(QuartPos.fromBlock(spot.getX()),
                QuartPos.fromBlock(spot.getY()), QuartPos.fromBlock(spot.getZ()), context.randomState().sampler()), pos);
    }

    private static int groundHeight(GenerationContext context, int x, int z) {
        LevelHeightAccessor level = context.heightAccessor();
        NoiseColumn column = context.chunkGenerator().getBaseColumn(x, z, level, context.randomState());
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
            BlockState state = column.getBlock(y);
            if (state.isAir()) {
                continue;
            }
            return state.getFluidState().isEmpty() ? y : NO_GROUND;
        }
        return NO_GROUND;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.DRAGON_ROOST_STRUCTURE.get();
    }

    private record Site(StructurePiecesBuilder builder, BlockPos position, int spread, int lift) {
    }
}
