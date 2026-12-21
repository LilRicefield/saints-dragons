package com.leon.saintsdragons.server.world;

import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Habitat;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Option;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.common.world.DragonBiomeMatcher;
import com.leon.saintsdragons.common.world.DragonSpawnRegistry;
import com.leon.saintsdragons.common.world.DragonSpawnRegistry.DragonSpawnEntry;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class WildDragonSpawner {
    private static final double SPECIES_CAP_RADIUS = 128.0D;
    private static final double TOTAL_CAP_RADIUS = 192.0D;
    private static final int TOTAL_CAP = 10;
    private static final double VIEW_RANGE = 128.0D;
    private static final double VIEW_CONE_COS = Math.cos(Math.toRadians(70.0D));
    private static final int GROUP_SPREAD = 6;
    private static final int GROUP_ATTEMPTS = 8;
    private static final int GROUP_MAX_STEP = 4;
    private static final int CAVE_SEARCH_UP = 24;
    private static final int CAVE_SEARCH_DOWN = 32;

    private WildDragonSpawner() {
    }

    public static boolean handles(DragonSpawnEntry entry) {
        return entry.settings() != null;
    }

    private record Search(int attempts, int minDistance, int maxDistance, int homeRadius) {
        static Search forSpecies(BiomeSpawnConfig settings) {
            int min = settings.get(Option.MIN_DISTANCE);
            return new Search(settings.get(Option.ATTEMPTS), min,
                    Math.max(min, settings.get(Option.MAX_DISTANCE)), settings.get(Option.HOME_RADIUS));
        }
    }

    private record Weighted(DragonSpawnEntry entry, int weight) {}

    static boolean due(BiomeSpawnConfig settings, ServerLevel level) {
        return level.getGameTime() % (20L * settings.get(Option.INTERVAL)) == 0
                && settings.get(Option.SPAWN_CHANCE) > 0
                && DragonSpawnRules.canSpawnAtTime(settings, level);
    }

    public static void tick(ServerLevel level) {
        // Intervals are whole seconds. Skip registry and population work between passes.
        if (level.getGameTime() % 20 != 0 || level.players().isEmpty()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getServer().isSpawningAnimals()) {
            return;
        }

        List<DragonSpawnEntry> entries = new ArrayList<>();
        for (DragonSpawnEntry entry : DragonSpawnRegistry.getAll()) {
            if (handles(entry) && due(entry.settings(), level) && entry.weight().getAsInt() > 0) {
                entries.add(entry);
            }
        }
        if (entries.isEmpty()) return;

        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isAlive() && !player.isSpectator()) {
                spawnNear(level, player, entries);
            }
        }
    }

    private static void spawnNear(ServerLevel level, ServerPlayer player, List<DragonSpawnEntry> entries) {
        Vec3 center = player.position();
        List<DragonEntity> nearby = wildDragonsNear(level, center);
        int totalRoom = TOTAL_CAP - nearby.size();
        if (totalRoom <= 0) return;
        RandomSource random = level.random;
        for (DragonSpawnEntry entry : weightedOrder(entries, random)) {
            int room = Math.min(totalRoom,
                    entry.settings().get(Option.POPULATION_CAP) - countSpecies(nearby, entry, center));
            if (room <= 0) continue;
            totalRoom -= trySpecies(level, player, entry, room, random);
            if (totalRoom <= 0) return;
        }
    }

    private static int trySpecies(ServerLevel level, ServerPlayer player, DragonSpawnEntry entry, int room, RandomSource random) {
        Search search = Search.forSpecies(entry.settings());
        for (int attempt = 0; attempt < search.attempts(); attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = Mth.lerp(random.nextDouble(), search.minDistance(), search.maxDistance());
            BlockPos column = pickColumn(level, player, Math.cos(angle) * distance, Math.sin(angle) * distance);
            BlockPos site = column == null ? null
                    : findSite(level, entry, column, CAVE_SEARCH_UP, CAVE_SEARCH_DOWN);
            if (site != null) {
                int spawned = spawnGroup(level, entry, search, room, site, random);
                if (spawned > 0) return spawned;
            }
        }
        return 0;
    }

    private static List<DragonSpawnEntry> weightedOrder(List<DragonSpawnEntry> entries, RandomSource random) {
        List<Weighted> pool = new ArrayList<>(entries.size());
        int total = 0;
        for (DragonSpawnEntry entry : entries) {
            int weight = Math.max(1, entry.weight().getAsInt());
            pool.add(new Weighted(entry, weight));
            total += weight;
        }
        List<DragonSpawnEntry> order = new ArrayList<>(pool.size());
        while (!pool.isEmpty()) {
            int roll = random.nextInt(total);
            int index = 0;
            while (roll >= pool.get(index).weight()) {
                roll -= pool.get(index).weight();
                index++;
            }
            Weighted picked = pool.remove(index);
            total -= picked.weight();
            order.add(picked.entry());
        }
        return order;
    }

    private static BlockPos pickColumn(ServerLevel level, ServerPlayer player, double dx, double dz) {
        BlockPos column = BlockPos.containing(player.getX() + dx, player.getY(), player.getZ() + dz);
        if (!level.isNaturalSpawningAllowed(column) || !level.getWorldBorder().isWithinBounds(column)) return null;
        return column;
    }

    private static BlockPos findSite(ServerLevel level, DragonSpawnEntry entry, BlockPos anchor, int up, int down) {
        TagKey<Biome> biomes = biomeTag(entry);
        Habitat habitat = entry.settings().activeHabitat();
        if (habitat == Habitat.LUSH_CAVE) {
            int bottom = Math.max(level.getMinBuildHeight() + 1, anchor.getY() - down);
            int top = Math.min(level.getMaxBuildHeight() - 2, anchor.getY() + up);
            for (int y = top; y >= bottom; y--) {
                BlockPos pos = anchor.atY(y);
                if (DragonSpawnRules.hasCaveGroundSpawnSpace(level, pos)
                        && DragonBiomeMatcher.isAllowed(level.getBiome(pos), biomes)
                        && level.noCollision(entry.entityType().get().getAABB(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D))) {
                    return pos;
                }
            }
            return null;
        }
        BlockPos pos = habitat == Habitat.OCEAN
                ? anchor.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, anchor.getX(), anchor.getZ()))
                : spawnPosition(level, entry.entityType().get(), anchor.getX(), anchor.getZ());
        return DragonBiomeMatcher.isAllowed(level.getBiome(pos), biomes) ? pos : null;
    }

    private static TagKey<Biome> biomeTag(DragonSpawnEntry entry) {
        Habitat habitat = entry.settings().activeHabitat();
        if (habitat == Habitat.LUSH_CAVE) return ModTags.Biomes.HAS_STEGONAUT_CAVES;
        if (habitat == Habitat.OCEAN) return ModTags.Biomes.HAS_VOLITANS;
        return entry.biomeTag();
    }

    private static int spawnGroup(ServerLevel level, DragonSpawnEntry entry, Search search, int room,
                                  BlockPos origin, RandomSource random) {
        EntityType<?> type = entry.entityType().get();
        if (!canPlace(level, entry, type, origin, search)
                || !SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, origin, random)) {
            return 0;
        }

        Mob leader = prepare(level, entry, origin, random);
        if (leader == null) {
            return 0;
        }
        SpawnGroupData groupData = leader.finalizeSpawn(level, level.getCurrentDifficultyAt(origin), MobSpawnType.NATURAL, null, null);
        if (!level.noCollision(leader)) {
            return 0;
        }
        addWild(level, leader);
        int spawned = 1;

        int min = Math.max(1, entry.minGroupSize().getAsInt());
        int max = Math.max(min, entry.maxGroupSize().getAsInt());
        int count = Math.min(room, Mth.nextInt(random, min, max));
        for (int i = 1; i < count; i++) {
            BlockPos pos = findGroupPosition(level, entry, type, origin, random, search);
            Mob member = pos == null ? null : prepare(level, entry, pos, random);
            if (member == null) {
                continue;
            }
            groupData = member.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, groupData, null);
            if (level.noCollision(member)) {
                addWild(level, member);
                spawned++;
            }
        }
        return spawned;
    }

    private static void addWild(ServerLevel level, Mob mob) {
        if (mob instanceof DragonEntity dragon) {
            dragon.markWildSpawn();
        }
        level.addFreshEntityWithPassengers(mob);
    }

    private static Mob prepare(ServerLevel level, DragonSpawnEntry entry, BlockPos pos, RandomSource random) {
        Entity entity = entry.entityType().get().create(level);
        if (!(entity instanceof Mob mob)) {
            return null;
        }
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        boolean unobstructed = entry.settings().activeHabitat() == Habitat.OCEAN
                ? level.isUnobstructed(mob) : mob.checkSpawnObstruction(level);
        if (!unobstructed || !level.noCollision(mob)) {
            return null;
        }
        return mob;
    }

    private static BlockPos findGroupPosition(ServerLevel level,
                                              DragonSpawnEntry entry,
                                              EntityType<?> type,
                                              BlockPos origin,
                                              RandomSource random, Search search) {
        for (int attempt = 0; attempt < GROUP_ATTEMPTS; attempt++) {
            int x = origin.getX() + random.nextInt(GROUP_SPREAD * 2 + 1) - GROUP_SPREAD;
            int z = origin.getZ() + random.nextInt(GROUP_SPREAD * 2 + 1) - GROUP_SPREAD;
            BlockPos pos = new BlockPos(x, origin.getY(), z);
            if (!level.isNaturalSpawningAllowed(pos)) {
                continue;
            }
            pos = findSite(level, entry, pos, GROUP_MAX_STEP, GROUP_MAX_STEP);
            if (pos != null
                    && Math.abs(pos.getY() - origin.getY()) <= GROUP_MAX_STEP
                    && DragonSpawnRules.hasWildSpawnSpace(entry.settings(), type, level, pos)
                    && canPlace(level, entry, type, pos, search)) {
                return pos;
            }
        }
        return null;
    }

    private static BlockPos spawnPosition(ServerLevel level, EntityType<?> type, int x, int z) {
        return new BlockPos(x, level.getHeight(SpawnPlacements.getHeightmapType(type), x, z), z);
    }

    private static boolean canPlace(ServerLevel level, DragonSpawnEntry entry, EntityType<?> type, BlockPos pos, Search search) {
        SpawnPlacements.Type placement = entry.settings().activeHabitat() == Habitat.OCEAN
                ? SpawnPlacements.Type.IN_WATER : SpawnPlacements.getPlacementType(type);
        return level.getWorldBorder().isWithinBounds(pos)
                && !level.hasNearbyAlivePlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, search.minDistance())
                && NaturalSpawner.isSpawnPositionOk(placement, level, pos, type)
                && (search.homeRadius() == 0 || DragonSpawnRules.isFarFromPlayerHomes(level, MobSpawnType.NATURAL, pos, search.homeRadius()))
                && !isWatched(level, type, pos);
    }

    private static boolean isWatched(ServerLevel level, EntityType<?> type, BlockPos pos) {
        Vec3 target = new Vec3(pos.getX() + 0.5D, pos.getY() + type.getHeight() * 0.5D, pos.getZ() + 0.5D);
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 toTarget = target.subtract(eye);
            double distance = toTarget.length();
            if (distance > VIEW_RANGE || distance < 1.0E-6D) {
                continue;
            }
            if (player.getViewVector(1.0F).dot(toTarget.scale(1.0D / distance)) < VIEW_CONE_COS) {
                continue;
            }
            ClipContext clip = new ClipContext(eye, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player);
            if (level.clip(clip).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private static List<DragonEntity> wildDragonsNear(ServerLevel level, Vec3 center) {
        double radius = TOTAL_CAP_RADIUS;
        double radiusSqr = radius * radius;
        AABB bounds = new AABB(center.x - radius, level.getMinBuildHeight(), center.z - radius,
                center.x + radius, level.getMaxBuildHeight(), center.z + radius);
        return level.getEntitiesOfClass(DragonEntity.class, bounds,
                dragon -> dragon.isAlive() && !dragon.isTame() && horizontalDistanceSqr(dragon.position(), center) <= radiusSqr);
    }

    static int countSpecies(List<DragonEntity> nearby, DragonSpawnEntry entry, Vec3 center) {
        EntityType<?> type = entry.entityType().get();
        double radiusSqr = SPECIES_CAP_RADIUS * SPECIES_CAP_RADIUS;
        int count = 0;
        for (DragonEntity dragon : nearby) {
            if (dragon.getType() != type) continue;
            if (entry.settings() == BiomeSpawnConfig.HAKUGUMA && dragon.isFemale()) continue;
            if (horizontalDistanceSqr(dragon.position(), center) <= radiusSqr) {
                count++;
            }
        }
        return count;
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }
}
