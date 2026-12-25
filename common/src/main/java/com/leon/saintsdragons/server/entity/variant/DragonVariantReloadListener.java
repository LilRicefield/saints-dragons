package com.leon.saintsdragons.server.entity.variant;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.DragonSpeciesRegistry;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DragonVariantReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final DragonVariantReloadListener INSTANCE = new DragonVariantReloadListener();

    private DragonVariantReloadListener() {
        super(GSON, "dragon_variants");
    }

    public static DragonVariantReloadListener getInstance() {
        return INSTANCE;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap,
                         @NotNull ResourceManager resourceManager,
                         @NotNull ProfilerFiller profiler) {
        Map<ResourceLocation, List<DragonVariantDefinition>> parsed = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsonMap.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                JsonObject root = GsonHelper.convertToJsonObject(entry.getValue(), fileId.toString());
                ResourceLocation dragonId = resolveDragonId(fileId, root);
                JsonArray variants = GsonHelper.getAsJsonArray(root, "variants");
                for (JsonElement element : variants) {
                    DragonVariantDefinition definition = parseVariant(fileId, dragonId, GsonHelper.convertToJsonObject(element, fileId + " variant"));
                    parsed.computeIfAbsent(dragonId, id -> new ArrayList<>()).add(definition);
                }
            } catch (Exception exception) {
                SaintsDragonsCommon.LOGGER.error("Failed to parse dragon variant file {}", fileId, exception);
            }
        }
        SaintsDragonVariantRegistry.replaceDatapackVariants(parsed);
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

    private static DragonVariantDefinition parseVariant(ResourceLocation fileId,
                                                       ResourceLocation dragonId,
                                                       JsonObject input) {
        String name = GsonHelper.getAsString(input, "name");
        ResourceLocation variantId = input.has("id")
                ? Ids.parse(GsonHelper.getAsString(input, "id"))
                : parseVariantId(fileId.getNamespace(), name);
        int weight = GsonHelper.getAsInt(input, "weight");
        DragonVariantDefinition.BiomeRestrictions allowedBiomes = parseBiomes(input, "allowed_biomes");
        DragonVariantDefinition.BiomeRestrictions bannedBiomes = parseBiomes(input, "banned_biomes");
        DragonVariantDefinition.AltitudeRestriction altitude = parseAltitude(input);
        return new DragonVariantDefinition(
                variantId,
                dragonId,
                name,
                weight,
                DragonVariantDefinition.NO_LEGACY_ID,
                allowedBiomes,
                bannedBiomes,
                altitude,
                parseMultipliers(input),
                GsonHelper.getAsBoolean(input, "breedable", true),
                parseStructureSpawn(input),
                input.has("armor") ? GsonHelper.getAsDouble(input, "armor") : null,
                GsonHelper.getAsDouble(input, "breeding_chance", 0.0D),
                parseResourceList(input, "traits"),
                parseVfxColor(input)
        );
    }

    private static int parseVfxColor(JsonObject input) {
        if (!input.has("vfx_color")) return DragonVariantDefinition.NO_VFX_COLOR;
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

    private static DragonVariantDefinition.StatMultipliers parseMultipliers(JsonObject input) {
        if (!input.has("multipliers")) {
            return DragonVariantDefinition.StatMultipliers.DEFAULT;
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

    private static DragonVariantDefinition.StructureSpawn parseStructureSpawn(JsonObject input) {
        if (!input.has("structure_spawn")) {
            return null;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, "structure_spawn");
        return new DragonVariantDefinition.StructureSpawn(
                Ids.parse(GsonHelper.getAsString(object, "structure")),
                GsonHelper.getAsDouble(object, "chance"));
    }

    private static DragonVariantDefinition.BiomeRestrictions parseBiomes(JsonObject input, String key) {
        if (!input.has(key)) {
            return null;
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

    private static DragonVariantDefinition.AltitudeRestriction parseAltitude(JsonObject input) {
        if (!input.has("altitude")) {
            return DragonVariantDefinition.AltitudeRestriction.ANY;
        }
        JsonObject object = GsonHelper.getAsJsonObject(input, "altitude");
        int min = object.has("min") ? GsonHelper.getAsInt(object, "min") : Integer.MIN_VALUE;
        int max = object.has("max") ? GsonHelper.getAsInt(object, "max") : Integer.MAX_VALUE;
        return new DragonVariantDefinition.AltitudeRestriction(min, max);
    }
}
