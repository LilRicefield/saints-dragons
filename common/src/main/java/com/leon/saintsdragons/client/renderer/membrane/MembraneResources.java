package com.leon.saintsdragons.client.renderer.membrane;

import com.google.gson.JsonParser;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

public final class MembraneResources implements ResourceManagerReloadListener {
    private static volatile Map<ResourceLocation, MembraneDefinition> definitions = Map.of();

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        Map<ResourceLocation, MembraneDefinition> loaded = new HashMap<>();
        resourceManager.listResources("membranes", path -> path.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                loaded.put(id, MembraneDefinition.read(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception exception) {
                SaintsDragonsCommon.LOGGER.warn("Unable to load membrane {}; using original model planes", id, exception);
            }
        });
        definitions = Map.copyOf(loaded);
    }

    static MembraneDefinition get(ResourceLocation id) {
        return definitions.get(id);
    }
}
