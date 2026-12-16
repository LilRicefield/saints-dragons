package com.leon.saintsdragons.server.world;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.data.RaevyxStormSavedData;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DragonSpawnRules {
    private static final double SAME_SPECIES_RADIUS = 96.0D;
    private static final double ANY_DRAGON_RADIUS = 160.0D;
    private static final int MAX_NEARBY_SAME_SPECIES = 0;
    private static final int MAX_NEARBY_TOTAL_DRAGONS = 2;
    private static final int MIN_COMPETING_CREATURE_WEIGHT = 5;
    private static final double CINDERVANE_SAME_SPECIES_RADIUS = 64.0D;
    private static final double CINDERVANE_ANY_DRAGON_RADIUS = 128.0D;
    private static final int CINDERVANE_SAME_SPECIES_LIMIT = 2;
    private static final int CINDERVANE_TOTAL_DRAGON_LIMIT = 4;
    private static final int SHORE_SAMPLE_STEP = 16;
    private static final int SHORE_SAMPLE_REACH = 32;
    private static final long DAY_LENGTH_TICKS = 24000L;
    private static final long DAYLIGHT_TICKS = 12000L;

    private DragonSpawnRules() {
    }

    public static boolean hasEstablishedCreaturePool(LevelAccessor level, MobSpawnType spawnType, BlockPos pos) {
        if (!isNaturalWildSpawn(spawnType)) return true;

        // Read the final biome pool here so Forge/Fabric biome modification order cannot
        // change eligibility. Our own spawns must not make an otherwise sparse pool qualify.
        long competingWeight = 0;
        for (var entry : level.getBiome(pos).value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            int weight = entry.getWeight().asInt();
            if (weight <= 0 || entry.maxCount <= 0
                    || BuiltInRegistries.ENTITY_TYPE.getKey(entry.type).getNamespace().equals("saintsdragons")) continue;
            competingWeight += weight;
            if (competingWeight >= MIN_COMPETING_CREATURE_WEIGHT) return true;
        }
        return false;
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

    public static boolean hasCaveGroundSpawnSpace(LevelAccessor level, BlockPos pos) {
        return hasDryGroundSpawnSpace(level, pos) && !level.canSeeSky(pos);
    }

    public static boolean passesTemperateSpawnCheck(LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
                                                     boolean avoidColdShore) {
        return !isNaturalWildSpawn(spawnType) || hasTemperateHabitat(level, pos, avoidColdShore);
    }

    public static boolean blocksColdStructureSpawn(LevelAccessor level, CompoundTag entityTag) {
        String id = entityTag.getString("id");
        if (!needsTemperateRoost(id)) return false;

        // StructureTemplate writes the transformed world position before creating the resident.
        var coordinates = entityTag.getList("Pos", Tag.TAG_DOUBLE);
        if (coordinates.size() != 3) return false;
        BlockPos pos = BlockPos.containing(coordinates.getDouble(0), coordinates.getDouble(1), coordinates.getDouble(2));
        return !hasTemperateHabitat(level, pos, id.equals("saintsdragons:varasuchus"));
    }

    public static boolean blocksColdRoostResident(LevelAccessor level, EntityType<?> type, BlockPos pos) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        return needsTemperateRoost(id) && !hasTemperateHabitat(level, pos, id.equals("saintsdragons:varasuchus"));
    }

    private static boolean needsTemperateRoost(String id) {
        return id.equals("saintsdragons:varasuchus") || id.equals("saintsdragons:ignivorus");
    }

    private static boolean hasTemperateHabitat(LevelAccessor level, BlockPos pos, boolean avoidColdShore) {
        Holder<Biome> biome = level.getBiome(pos);
        if (isCold(biome, pos)) return false;
        if (!avoidColdShore || !biome.is(Biomes.STONY_SHORE)) return true;

        // Sample nearby biome patches while keeping ordinary temperate stony shores eligible.
        for (int x = -SHORE_SAMPLE_REACH; x <= SHORE_SAMPLE_REACH; x += SHORE_SAMPLE_STEP) {
            for (int z = -SHORE_SAMPLE_REACH; z <= SHORE_SAMPLE_REACH; z += SHORE_SAMPLE_STEP) {
                if (x == 0 && z == 0) continue;
                BlockPos sample = pos.offset(x, 0, z);
                if (isCold(level.getBiome(sample), sample)) return false;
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

        boolean cindervane = dragonClass == Cindervane.class;
        double sameSpeciesRadius = cindervane ? CINDERVANE_SAME_SPECIES_RADIUS : SAME_SPECIES_RADIUS;
        double anyDragonRadius = cindervane ? CINDERVANE_ANY_DRAGON_RADIUS : ANY_DRAGON_RADIUS;
        int sameSpeciesLimit = cindervane ? CINDERVANE_SAME_SPECIES_LIMIT : MAX_NEARBY_SAME_SPECIES + 1;
        int totalDragonLimit = cindervane ? CINDERVANE_TOTAL_DRAGON_LIMIT : MAX_NEARBY_TOTAL_DRAGONS + 1;
        AABB sameSpeciesBounds = AABB.ofSize(
                Vec3.atCenterOf(pos),
                sameSpeciesRadius * 2.0D,
                sameSpeciesRadius * 2.0D,
                sameSpeciesRadius * 2.0D
        );
        int nearbySameSpecies = serverLevel.getEntitiesOfClass(dragonClass, sameSpeciesBounds,
                dragon -> dragon.isAlive() && (!cindervane || !dragon.isTame())).size();
        if (nearbySameSpecies >= sameSpeciesLimit) {
            return false;
        }

        AABB anyDragonBounds = AABB.ofSize(
                Vec3.atCenterOf(pos),
                anyDragonRadius * 2.0D,
                anyDragonRadius * 2.0D,
                anyDragonRadius * 2.0D
        );
        int nearbyDragons = serverLevel.getEntitiesOfClass(DragonEntity.class, anyDragonBounds, dragon -> dragon.isAlive() && !dragon.isTame()).size();
        return nearbyDragons < totalDragonLimit;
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
