package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.registry.ModStructures;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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

import java.util.Arrays;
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
            Codec.intRange(0, 48).optionalFieldOf("site_search_offset", 24).forGetter(structure -> structure.siteSearchOffset)
    ).apply(instance, DragonRoostStructure::new));

    private static final int SAMPLES_PER_SIDE = 5;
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

    private DragonRoostStructure(StructureSettings settings,
                                 Holder<StructureTemplatePool> startPool,
                                 Optional<ResourceLocation> startJigsawName,
                                 int maxDepth,
                                 HeightProvider startHeight,
                                 Optional<Heightmap.Types> projectStartToHeightmap,
                                 int maxDistanceFromCenter,
                                 int maxHeightSpread,
                                 int siteSearchOffset) {
        super(settings);
        this.startPool = startPool;
        this.startJigsawName = startJigsawName;
        this.maxDepth = maxDepth;
        this.startHeight = startHeight;
        this.projectStartToHeightmap = projectStartToHeightmap;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.maxHeightSpread = maxHeightSpread;
        this.siteSearchOffset = siteSearchOffset;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int startY = startHeight.sample(context.random(),
                new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
        int baseX = context.chunkPos().getMinBlockX();
        int baseZ = context.chunkPos().getMinBlockZ();
        Site best = null;
        for (int[] offset : SEARCH_OFFSETS) {
            BlockPos origin = new BlockPos(baseX + offset[0] * siteSearchOffset, startY, baseZ + offset[1] * siteSearchOffset);
            Optional<GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth,
                    origin, false, projectStartToHeightmap, maxDistanceFromCenter);
            if (stub.isPresent()) {
                Site site = survey(context, stub.get());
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

    private Site survey(GenerationContext context, GenerationStub stub) {
        StructurePiecesBuilder builder = stub.getPiecesBuilder();
        if (builder.isEmpty()) {
            return null;
        }
        BoundingBox box = builder.getBoundingBox();
        int[] heights = new int[SAMPLES_PER_SIDE * SAMPLES_PER_SIDE];
        int index = 0;
        for (int i = 0; i < SAMPLES_PER_SIDE; i++) {
            int x = Mth.lerpInt(i / (float) (SAMPLES_PER_SIDE - 1), box.minX(), box.maxX());
            for (int j = 0; j < SAMPLES_PER_SIDE; j++) {
                int z = Mth.lerpInt(j / (float) (SAMPLES_PER_SIDE - 1), box.minZ(), box.maxZ());
                int ground = groundHeight(context, x, z);
                if (ground == NO_GROUND) {
                    return null;
                }
                heights[index++] = ground;
            }
        }
        Arrays.sort(heights);
        int spread = heights[heights.length - 1] - heights[0];
        if (spread > maxHeightSpread) {
            return null;
        }
        int median = heights[heights.length / 2];
        return new Site(builder, stub.position(), spread, median - box.minY());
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
