package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.registry.ModStructures;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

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
            Codec.BOOL.optionalFieldOf("avoid_cold_biomes", false).forGetter(structure -> structure.avoidColdBiomes)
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
                                 boolean avoidColdBiomes) {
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
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int startY = startHeight.sample(context.random(),
                new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
        int baseX = context.chunkPos().getMinBlockX();
        int baseZ = context.chunkPos().getMinBlockZ();
        if (!surveyTerrain) {
            return placeWithoutSurvey(context, new BlockPos(baseX, startY, baseZ));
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
                Site site = survey(context, stub.get(), best == null ? Integer.MAX_VALUE : best.spread());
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

    private Optional<GenerationStub> placeWithoutSurvey(GenerationContext context, BlockPos origin) {
        Optional<GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                origin, false, projectStartToHeightmap, maxDistanceFromCenter);
        if (stub.isEmpty()) {
            return Optional.empty();
        }
        StructurePiecesBuilder builder = stub.get().getPiecesBuilder();
        if (builder.isEmpty()) {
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

    private Site survey(GenerationContext context, GenerationStub stub, int spreadToBeat) {
        StructurePiecesBuilder builder = stub.getPiecesBuilder();
        if (builder.isEmpty()) {
            return null;
        }
        BoundingBox box = builder.getBoundingBox();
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
