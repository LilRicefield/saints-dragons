package com.leon.saintsdragons.server.entity.variant;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.DragonSpeciesRegistry;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class DragonVariantReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String FOLDER = "dragon_variants";
    private static final FileToIdConverter FILES = FileToIdConverter.json(FOLDER);
    private static final DragonVariantReloadListener INSTANCE = new DragonVariantReloadListener();

    private List<VariantFile> modFiles = List.of();
    private List<VariantFile> resourcePackFiles = List.of();
    private List<VariantFile> datapackFiles = List.of();

    private DragonVariantReloadListener() {
        super(GSON, FOLDER);
    }

    public static DragonVariantReloadListener getInstance() {
        return INSTANCE;
    }

    @Override
    protected synchronized void apply(Map<ResourceLocation, JsonElement> jsonMap,
                                      @NotNull ResourceManager resourceManager,
                                      @NotNull ProfilerFiller profiler) {
        List<VariantFile> fromMod = new ArrayList<>();
        List<VariantFile> fromDatapacks = new ArrayList<>();
        for (ResourceLocation id : inPackOrder(jsonMap.keySet(), resourceManager)) {
            if (id.getNamespace().equals(SaintsDragonsCommon.MOD_ID)) {
                List<Resource> versions = resourceManager.getResourceStack(FILES.idToFile(id));
                if (!versions.isEmpty()) {
                    readFile(FILES.idToFile(id), versions.get(0)::open, fromMod);
                }
            }
            VariantFile file = new VariantFile(id, jsonMap.get(id));
            if (!fromMod.contains(file)) {
                fromDatapacks.add(file);
            }
        }
        modFiles = fromMod;
        datapackFiles = fromDatapacks;
        rebuild();
    }

    public synchronized void loadResourcePacks(ResourceManager resourceManager) {
        List<VariantFile> files = new ArrayList<>();
        resourceManager.listPacks()
                .filter(pack -> pack instanceof FilePackResources || pack instanceof PathPackResources)
                .forEach(pack -> {
                    for (String namespace : pack.getNamespaces(PackType.SERVER_DATA)) {
                        pack.listResources(PackType.SERVER_DATA, namespace, FOLDER, (file, contents) -> {
                            if (file.getPath().endsWith(".json")) {
                                readFile(file, contents, files);
                            }
                        });
                    }
                });
        resourcePackFiles = files;
        rebuild();
    }

    private static List<ResourceLocation> inPackOrder(Set<ResourceLocation> ids, ResourceManager resourceManager) {
        List<PackResources> packs = resourceManager.listPacks().toList();
        Map<ResourceLocation, Integer> positions = new HashMap<>();
        for (ResourceLocation id : ids) {
            positions.put(id, resourceManager.getResource(FILES.idToFile(id))
                    .map(file -> packs.indexOf(file.source()))
                    .orElse(-1));
        }
        return ids.stream()
                .sorted(Comparator.<ResourceLocation>comparingInt(positions::get).thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    private static void readFile(ResourceLocation file, IoSupplier<InputStream> contents, List<VariantFile> files) {
        try (Reader reader = new InputStreamReader(contents.get(), StandardCharsets.UTF_8)) {
            files.add(new VariantFile(FILES.fileToId(file), GsonHelper.fromJson(GSON, reader, JsonElement.class)));
        } catch (IOException | RuntimeException exception) {
            SaintsDragonsCommon.LOGGER.error("Failed to read dragon variant file {}", file, exception);
        }
    }

    private void rebuild() {
        Map<ResourceLocation, Map<ResourceLocation, DragonVariantDefinition>> variantsByDragon = new LinkedHashMap<>();
        Stream.of(modFiles, resourcePackFiles, datapackFiles)
                .flatMap(List::stream)
                .forEach(file -> parseFile(file, variantsByDragon));
        Map<ResourceLocation, List<DragonVariantDefinition>> parsed = new LinkedHashMap<>();
        variantsByDragon.forEach((dragonId, variants) -> parsed.put(dragonId, List.copyOf(variants.values())));
        SaintsDragonVariantRegistry.replaceDatapackVariants(parsed);
    }

    private static void parseFile(VariantFile file,
                                  Map<ResourceLocation, Map<ResourceLocation, DragonVariantDefinition>> variantsByDragon) {
        try {
            JsonObject root = GsonHelper.convertToJsonObject(file.json(), file.id().toString());
            ResourceLocation dragonId = resolveDragonId(file.id(), root);
            JsonArray entries = GsonHelper.getAsJsonArray(root, "variants");
            Map<ResourceLocation, DragonVariantDefinition> variants =
                    variantsByDragon.computeIfAbsent(dragonId, DragonVariantReloadListener::builtInVariants);
            for (JsonElement entry : entries) {
                parseEntry(file.id(), dragonId, entry, variants);
            }
        } catch (Exception exception) {
            SaintsDragonsCommon.LOGGER.error("Failed to parse dragon variant file {}", file.id(), exception);
        }
    }

    private static Map<ResourceLocation, DragonVariantDefinition> builtInVariants(ResourceLocation dragonId) {
        Map<ResourceLocation, DragonVariantDefinition> variants = new LinkedHashMap<>();
        for (DragonVariantDefinition variant : SaintsDragonVariantRegistry.getDefaults(dragonId)) {
            variants.put(variant.id(), variant);
        }
        return variants;
    }

    private static void parseEntry(ResourceLocation fileId, ResourceLocation dragonId, JsonElement entry,
                                   Map<ResourceLocation, DragonVariantDefinition> variants) {
        try {
            JsonObject input = GsonHelper.convertToJsonObject(entry, fileId + " variant");
            ResourceLocation variantId = input.has("id")
                    ? Ids.parse(GsonHelper.getAsString(input, "id"))
                    : parseVariantId(fileId.getNamespace(), GsonHelper.getAsString(input, "name"));
            DragonVariantDefinition existing = variants.get(variantId);
            variants.put(variantId, parseVariant(input, existing != null ? existing : newVariant(variantId, dragonId, input)));
        } catch (Exception exception) {
            SaintsDragonsCommon.LOGGER.error("Skipped {} in dragon variant file {}", entry, fileId, exception);
        }
    }

    private static ResourceLocation resolveDragonId(ResourceLocation fileId, JsonObject root) {
        if (root.has("dragon")) {
            return parseVariantId(fileId.getNamespace(), GsonHelper.getAsString(root, "dragon"));
        }
        if (SaintsDragonVariantRegistry.hasDefaults(fileId)
                || DragonSpeciesRegistry.get(fileId) != null) {
            return fileId;
        }
        ResourceLocation legacyId = SaintsDragonsCommon.rl(fileId.getPath());
        return SaintsDragonVariantRegistry.hasDefaults(legacyId)
                || DragonSpeciesRegistry.get(legacyId) != null ? legacyId : fileId;
    }

    private static DragonVariantDefinition newVariant(ResourceLocation variantId, ResourceLocation dragonId, JsonObject input) {
        return new DragonVariantDefinition(
                variantId,
                dragonId,
                GsonHelper.getAsString(input, "name"),
                GsonHelper.getAsInt(input, "weight"),
                DragonVariantDefinition.NO_LEGACY_ID,
                null,
                null,
                DragonVariantDefinition.AltitudeRestriction.ANY
        );
    }

    private static DragonVariantDefinition parseVariant(JsonObject input, DragonVariantDefinition existing) {
        return new DragonVariantDefinition(
                existing.id(),
                existing.dragon(),
                GsonHelper.getAsString(input, "name", existing.name()),
                GsonHelper.getAsInt(input, "weight", existing.weight()),
                existing.legacyId(),
                parseBiomes(input, "allowed_biomes", existing.allowedBiomes()),
                parseBiomes(input, "banned_biomes", existing.bannedBiomes()),
                parseAltitude(input, existing.altitudeRestriction()),
                parseMultipliers(input, existing.multipliers()),
                GsonHelper.getAsBoolean(input, "breedable", existing.breedable()),
                parseStructureSpawn(input, existing.structureSpawn()),
                input.has("armor") ? Double.valueOf(GsonHelper.getAsDouble(input, "armor")) : existing.armor(),
                GsonHelper.getAsDouble(input, "breeding_chance", existing.breedingChance()),
                input.has("traits") ? parseResourceList(input, "traits") : existing.traits(),
                parseVfxColor(input, existing.vfxColor())
        );
    }

    private static int parseVfxColor(JsonObject input, int existing) {
        if (!input.has("vfx_color")) return existing;
        String hex = GsonHelper.getAsString(input, "vfx_color");
        if (!hex.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Expected vfx_color in #RRGGBB format, got " + hex);
        }
        return Integer.parseInt(hex.substring(1), 16);
    }

    private static ResourceLocation parseVariantId(String namespace, String name) {
        if (name.indexOf(':') >= 0) {
            return Ids.parse(name);
        }
        return Ids.of(namespace, name);
    }

    private static DragonVariantDefinition.StatMultipliers parseMultipliers(JsonObject input,
                                                                            DragonVariantDefinition.StatMultipliers existing) {
        if (!input.has("multipliers")) {
            return existing;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, "multipliers");
        Map<String, Double> abilities = new LinkedHashMap<>();
        if (object.has("ability_damage")) {
            GsonHelper.getAsJsonObject(object, "ability_damage").entrySet()
                    .forEach(entry -> abilities.put(entry.getKey(), entry.getValue().getAsDouble()));
        }
        return new DragonVariantDefinition.StatMultipliers(
                GsonHelper.getAsDouble(object, "max_health", 1.0D),
                GsonHelper.getAsDouble(object, "attack_damage", 1.0D), abilities);
    }

    @Nullable
    private static DragonVariantDefinition.StructureSpawn parseStructureSpawn(
            JsonObject input, @Nullable DragonVariantDefinition.StructureSpawn existing) {
        if (!input.has("structure_spawn")) {
            return existing;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, "structure_spawn");
        return new DragonVariantDefinition.StructureSpawn(
                Ids.parse(GsonHelper.getAsString(object, "structure")),
                GsonHelper.getAsDouble(object, "chance"));
    }

    @Nullable
    private static DragonVariantDefinition.BiomeRestrictions parseBiomes(
            JsonObject input, String key, @Nullable DragonVariantDefinition.BiomeRestrictions existing) {
        if (!input.has(key)) {
            return existing;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, key);
        List<ResourceLocation> biomes = parseResourceList(object, "biome");
        List<ResourceLocation> tags = parseResourceList(object, "tag");
        return new DragonVariantDefinition.BiomeRestrictions(biomes, tags);
    }

    private static List<ResourceLocation> parseResourceList(JsonObject object, String key) {
        List<ResourceLocation> result = new ArrayList<>();
        if (!object.has(key)) {
            return result;
        }
        JsonArray array = GsonHelper.getAsJsonArray(object, key);
        for (JsonElement element : array) {
            result.add(Ids.parse(element.getAsString()));
        }
        return result;
    }

    private static DragonVariantDefinition.AltitudeRestriction parseAltitude(
            JsonObject input, DragonVariantDefinition.AltitudeRestriction existing) {
        if (!input.has("altitude")) {
            return existing;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, "altitude");
        int min = object.has("min") ? GsonHelper.getAsInt(object, "min") : Integer.MIN_VALUE;
        int max = object.has("max") ? GsonHelper.getAsInt(object, "max") : Integer.MAX_VALUE;
        return new DragonVariantDefinition.AltitudeRestriction(min, max);
    }

    private record VariantFile(ResourceLocation id, JsonElement json) {
    }
}
