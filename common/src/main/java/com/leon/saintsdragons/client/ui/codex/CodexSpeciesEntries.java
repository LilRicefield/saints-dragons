package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.server.entity.base.DragonGender;
import com.leon.saintsdragons.server.entity.variant.SaintsDragonVariantRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Render thing
public final class CodexSpeciesEntries {
    private CodexSpeciesEntries() {
    }

    public static List<CodexDragonEntry> create() {
        List<CodexDragonEntry> entries = new ArrayList<>();
        for (ResourceLocation species : DragonCodexRegistry.speciesIds()) {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(species);
            if (type.isEmpty()) {
                continue;
            }
            String key = species.getNamespace().equals("saintsdragons") ? species.getPath() : species.toString();
            UUID id = UUID.nameUUIDFromBytes(("saintsdragons:codex_species/" + species).getBytes(StandardCharsets.UTF_8));
            entries.add(new CodexDragonEntry(id, type.get().getDescription().getString(),
                    0, 0, 0, 0, 0, 0, SaintsDragonVariantRegistry.DEFAULT_VARIANT_ID.toString(),
                    DragonGender.MALE.getId(), false, key, false, false, 0, 100, 100,
                    0, 0, 0, "", List.of()));
        }
        entries.sort(Comparator.comparing(entry -> entry.displayName().toLowerCase(Locale.ROOT)));
        return entries;
    }
}
