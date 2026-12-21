package com.leon.saintsdragons.server.world;

import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Option;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.data.RaevyxStormSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

public final class DragonSpawnRules {
    private static final double SAME_SPECIES_RADIUS = 96.0D;
    private static final double ANY_DRAGON_RADIUS = 160.0D;
    private static final int MAX_NEARBY_SAME_SPECIES = 0;
    private static final int MAX_NEARBY_TOTAL_DRAGONS = 2;
    private static final int MIN_WATER_DEPTH = 3;
    private static final int SHORE_SAMPLE_STEP = 16;
    private static final int SHORE_SAMPLE_REACH = 32;
    private static final long DAY_LENGTH_TICKS = 24000L;
    private static final long DAYLIGHT_TICKS = 12000L;

    private DragonSpawnRules() {
    }

    public static boolean canSpawnAtTime(BiomeSpawnConfig settings, LevelAccessor level) {
        return settings.spawningEnabled().get() && (settings.allowNightSpawning().get() || isDaytime(level))
                && (settings.activeHabitat() != BiomeSpawnConfig.Habitat.STORM || hasWildRaevyxStorm(level));
    }

    public static boolean canSpawnHere(BiomeSpawnConfig settings, EntityType<?> type, LevelAccessor level,
                                       MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.CHUNK_GENERATION) return false;
        if (reason != MobSpawnType.NATURAL) {
            return settings == BiomeSpawnConfig.SYLVESTRIA || hasDryGroundSpawnSpace(level, pos);
        }
        return canSpawnAtTime(settings, level)
                && hasWildSpawnSpace(settings, type, level, pos)
                && passesNaturalSpawnChance(reason, random, settings.get(Option.SPAWN_CHANCE));
    }

    // Companions must fit their habitat without rolling a second encounter chance.
    static boolean hasWildSpawnSpace(BiomeSpawnConfig settings, EntityType<?> type, LevelAccessor level, BlockPos pos) {
        return switch (settings) {
            case CINDERVANE -> Cindervane.hasWildSpawnSpace(level, pos);
            case SYLVESTRIA -> Sylvestria.hasWildSpawnSpace(type, level, pos);
            case HAKUGUMA, ATROXIIA -> hasDryGroundSpawnSpace(level, pos);
            case RAEVYX -> hasOpenSky(level, pos) && hasDryGroundSpawnSpace(level, pos);
            case STEGONAUT -> settings.activeHabitat() != null
                    ? hasCaveGroundSpawnSpace(level, pos) : hasFallbackGroundSpawnSpace(level, pos);
            case VOLITANS -> settings.activeHabitat() != null
                    ? hasUnderwaterSpawnSpace(level, pos) : hasFallbackGroundSpawnSpace(level, pos);
        };
    }

    public static boolean hasDryGroundSpawnSpace(LevelAccessor level, BlockPos pos) {
        BlockPos below = pos.below();
        if (!level.getFluidState(pos).isEmpty()) {
            return false;
        }
        if (!level.getFluidState(below).isEmpty()) {
            return false;
        }

        boolean solidGround = level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
        boolean feetFree = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        boolean headFree = level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
        return solidGround && feetFree && headFree;
    }

    private static boolean hasFallbackGroundSpawnSpace(LevelAccessor level, BlockPos pos) {
        return hasDryGroundSpawnSpace(level, pos) && !level.getBiome(pos).is(Biomes.MEADOW)
                && hasTemperateHabitat(level::getBiome, pos, false);
    }

    public static boolean hasCaveGroundSpawnSpace(LevelAccessor level, BlockPos pos) {
        return hasDryGroundSpawnSpace(level, pos) && !level.canSeeSky(pos);
    }

    public static boolean hasUnderwaterSpawnSpace(LevelAccessor level, BlockPos pos) {
        for (int dy = 0; dy < MIN_WATER_DEPTH; dy++) {
            BlockPos check = pos.above(dy);
            if (!level.getFluidState(check).is(FluidTags.WATER)
                    || !level.getBlockState(check).getCollisionShape(level, check).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static boolean passesTemperateSpawnCheck(LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
                                                     boolean avoidColdShore) {
        return !isNaturalWildSpawn(spawnType) || hasTemperateHabitat(level::getBiome, pos, avoidColdShore);
    }

    public static boolean blocksColdRoostResident(LevelAccessor level, EntityType<?> type, BlockPos pos) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        return needsTemperateRoost(id) && !hasTemperateHabitat(level::getBiome, pos, id.equals("saintsdragons:varasuchus"));
    }

    public static boolean isColdRoostSite(Function<BlockPos, Holder<Biome>> biomes, BlockPos pos) {
        return !hasTemperateHabitat(biomes, pos, true);
    }

    private static boolean needsTemperateRoost(String id) {
        return id.equals("saintsdragons:varasuchus") || id.equals("saintsdragons:ignivorus");
    }

    private static boolean hasTemperateHabitat(Function<BlockPos, Holder<Biome>> biomes, BlockPos pos,
                                               boolean avoidColdShore) {
        Holder<Biome> biome = biomes.apply(pos);
        if (isCold(biome, pos)) return false;
        if (!avoidColdShore || !biome.is(Biomes.STONY_SHORE)) return true;

        // Sample nearby biome patches while keeping ordinary temperate stony shores eligible.
        for (int x = -SHORE_SAMPLE_REACH; x <= SHORE_SAMPLE_REACH; x += SHORE_SAMPLE_STEP) {
            for (int z = -SHORE_SAMPLE_REACH; z <= SHORE_SAMPLE_REACH; z += SHORE_SAMPLE_STEP) {
                if (x == 0 && z == 0) continue;
                BlockPos sample = pos.offset(x, 0, z);
                if (isCold(biomes.apply(sample), sample)) return false;
            }
        }
        return true;
    }

    private static boolean isCold(Holder<Biome> biome, BlockPos pos) {
        return biome.is(ModTags.Biomes.COLD_DRAGON_SPAWN_BIOMES) || biome.value().coldEnoughToSnow(pos);
    }

    public static boolean passesNearbyDragonDensityCheck(LevelAccessor level,
                                                         MobSpawnType spawnType,
                                                         BlockPos pos,
                                                         Class<? extends DragonEntity> dragonClass) {
        if (!(level instanceof ServerLevelAccessor serverLevelAccessor)) {
            return true;
        }

        if (!isNaturalWildSpawn(spawnType)) {
            return true;
        }

        var serverLevel = serverLevelAccessor.getLevel();
        if (!serverLevel.getServer().isSameThread()) {
            // C2ME may evaluate chunk-generation spawn rules in parallel. Live entity
            // density queries are server-thread-only, so defer the advisory limit here.
            return true;
        }

        AABB sameSpeciesBounds = AABB.ofSize(
                Vec3.atCenterOf(pos),
                SAME_SPECIES_RADIUS * 2.0D,
                SAME_SPECIES_RADIUS * 2.0D,
                SAME_SPECIES_RADIUS * 2.0D
        );
        int nearbySameSpecies = serverLevel.getEntitiesOfClass(dragonClass, sameSpeciesBounds, DragonEntity::isAlive).size();
        if (nearbySameSpecies > MAX_NEARBY_SAME_SPECIES) {
            return false;
        }

        AABB anyDragonBounds = AABB.ofSize(
                Vec3.atCenterOf(pos),
                ANY_DRAGON_RADIUS * 2.0D,
                ANY_DRAGON_RADIUS * 2.0D,
                ANY_DRAGON_RADIUS * 2.0D
        );
        int nearbyDragons = serverLevel.getEntitiesOfClass(DragonEntity.class, anyDragonBounds, dragon -> dragon.isAlive() && !dragon.isTame()).size();
        return nearbyDragons <= MAX_NEARBY_TOTAL_DRAGONS;
    }

    public static boolean isNaturalWildSpawn(MobSpawnType spawnType) {
        return spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
    }

    public static boolean hasOpenSky(LevelAccessor level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    public static boolean isDaytime(LevelAccessor level) {
        return Math.floorMod(level.dayTime(), DAY_LENGTH_TICKS) < DAYLIGHT_TICKS;
    }

    public static boolean isFarFromPlayerHomes(LevelAccessor level, MobSpawnType spawnType, BlockPos pos, double radius) {
        if (!isNaturalWildSpawn(spawnType) || !(level instanceof ServerLevelAccessor serverLevelAccessor)) {
            return true;
        }
        ServerLevel serverLevel = serverLevelAccessor.getLevel();
        if (!serverLevel.getServer().isSameThread()) {
            return true;
        }
        double radiusSqr = radius * radius;
        for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
            BlockPos home = player.getRespawnPosition();
            if (home == null || !player.getRespawnDimension().equals(serverLevel.dimension())) continue;
            double dx = home.getX() - pos.getX();
            double dz = home.getZ() - pos.getZ();
            if (dx * dx + dz * dz < radiusSqr) return false;
        }
        return true;
    }

    public static boolean passesNaturalSpawnChance(MobSpawnType spawnType, RandomSource random, int percent) {
        return !isNaturalWildSpawn(spawnType) || percent >= 100 || percent > 0 && random.nextInt(100) < percent;
    }

    public static boolean hasWildRaevyxStorm(LevelAccessor level) {
        if (!(level instanceof ServerLevelAccessor serverLevelAccessor)) {
            return false;
        }
        return RaevyxStormSavedData.allowsWildSpawns(serverLevelAccessor.getLevel());
    }
}
