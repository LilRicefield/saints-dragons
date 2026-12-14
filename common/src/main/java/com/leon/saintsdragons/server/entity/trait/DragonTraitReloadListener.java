package com.leon.saintsdragons.server.entity.trait;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DragonTraitReloadListener extends SimpleJsonResourceReloadListener {
    private static final DragonTraitReloadListener INSTANCE = new DragonTraitReloadListener();

    private DragonTraitReloadListener() {
        super(new Gson(), "dragon_traits");
    }

    public static DragonTraitReloadListener getInstance() {
        return INSTANCE;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap,
                         @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profiler) {
        Map<ResourceLocation, DragonTraitDefinition> parsed = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsonMap.entrySet()) {
            try {
                JsonObject root = GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey().toString());
                DragonTraitDefinition.Roll roll = null;
                if (root.has("roll")) {
                    JsonObject settings = GsonHelper.getAsJsonObject(root, "roll");
                    roll = new DragonTraitDefinition.Roll(
                            Ids.parse(GsonHelper.getAsString(settings, "family")),
                            GsonHelper.getAsInt(settings, "weight"),
                            GsonHelper.getAsBoolean(settings, "stackable", false));
                }
                parsed.put(entry.getKey(), new DragonTraitDefinition(entry.getKey(), DragonStatModifiers.parse(root), roll));
            } catch (Exception exception) {
                SaintsDragonsCommon.LOGGER.error("Failed to parse dragon trait file {}", entry.getKey(), exception);
            }
        }
        DragonTraitRegistry.replaceDatapackTraits(parsed);
    }
}
