package com.leon.saintsdragons.common.codex;

import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class DragonCodexRegistry {
    private static final Map<ResourceLocation, Definition> ENTRIES = new ConcurrentHashMap<>();

    static {
        register(Ids.of("saintsdragons", "ignivorus"), new Definition(
                Ids.of("saintsdragons", "ecology/ignivorus.txt"),
                "saintsdragons.gui.draconic_codex.ecology.ignivorus.page1",
                ModTags.Items.IGNIVORUS_FOODS, List.of(
                    Ids.of("saintsdragons", "ignivorus_scale"),
                    Ids.of("saintsdragons", "ignivorus_tooth"),
                    Ids.of("saintsdragons", "ignivorus_heart"),
                    Ids.of("saintsdragons", "ignivorus_egg"),
                    Ids.of("saintsdragons", "ignivorus_wing_hide"),
                    Ids.of("saintsdragons", "raw_ignivorus_meat")
                ),
                new Care(true, true, true), () -> ModSounds.IGNIVORUS_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "atroxiia"), new Definition(
                Ids.of("saintsdragons", "ecology/atroxiia.txt"),
                "saintsdragons.gui.draconic_codex.ecology.atroxiia.page1",
                ModTags.Items.ATROXIIA_FOODS, List.of(
                    Ids.of("saintsdragons", "atroxiia_scale"),
                    Ids.of("saintsdragons", "atroxiia_egg"),
                    Ids.of("saintsdragons", "raw_atroxiia_flesh")
                ),
                new Care(true, true, true), () -> ModSounds.ATROXIIA_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "raevyx"), new Definition(
                Ids.of("saintsdragons", "ecology/raevyx.txt"),
                "saintsdragons.gui.draconic_codex.ecology.raevyx.page1",
                ModTags.Items.RAEVYX_FOODS, List.of(
                    Ids.of("saintsdragons", "raevyx_scale"),
                    Ids.of("saintsdragons", "raevyx_egg"),
                    Ids.of("saintsdragons", "raevyx_wing_hide"),
                    Ids.of("saintsdragons", "raevyx_wingtalon"),
                    Ids.of("saintsdragons", "raw_raevyx_meat")
                ),
                new Care(true, true, true), () -> ModSounds.RAEVYX_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "varasuchus"), new Definition(
                Ids.of("saintsdragons", "ecology/varasuchus.txt"),
                "saintsdragons.gui.draconic_codex.ecology.varasuchus.page1",
                ModTags.Items.VARASUCHUS_FOODS, List.of(
                    Ids.of("saintsdragons", "varasuchus_scale"),
                    Ids.of("saintsdragons", "varasuchus_egg"),
                    Ids.of("saintsdragons", "raw_varasuchus_ribs")
                ),
                new Care(true, true, true), () -> ModSounds.VARASUCHUS_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "cindervane"), new Definition(
                Ids.of("saintsdragons", "ecology/cindervane.txt"),
                "saintsdragons.gui.draconic_codex.ecology.cindervane.page1",
                ModTags.Items.CINDERVANE_FOODS, List.of(
                    Ids.of("saintsdragons", "cindervane_scale"),
                    Ids.of("saintsdragons", "cindervane_egg"),
                    Ids.of("saintsdragons", "raw_cindervane_meat")
                ),
                new Care(true, true, true), () -> ModSounds.CINDERVANE_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "stegonaut"), new Definition(
                Ids.of("saintsdragons", "ecology/stegonaut.txt"),
                "saintsdragons.gui.draconic_codex.ecology.stegonaut.page1",
                ModTags.Items.STEGONAUT_FOODS, List.of(
                    Ids.of("saintsdragons", "stegonaut_scale"),
                    Ids.of("saintsdragons", "stegonaut_egg"),
                    Ids.of("saintsdragons", "raw_stegonaut_meat")
                ),
                new Care(true, true, true), () -> ModSounds.STEGONAUT_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "volitans"), new Definition(
                Ids.of("saintsdragons", "ecology/volitans.txt"),
                "saintsdragons.gui.draconic_codex.ecology.volitans.page1",
                ModTags.Items.VOLITANS_FOODS, List.of(
                    Ids.of("saintsdragons", "volitans_scale"),
                    Ids.of("saintsdragons", "volitans_spine"),
                    Ids.of("saintsdragons", "volitans_egg"),
                    Ids.of("saintsdragons", "raw_volitans_meat"),
                    Ids.of("minecraft", "salmon"),
                    Ids.of("minecraft", "cod"),
                    Ids.of("minecraft", "tropical_fish"),
                    Ids.of("minecraft", "pufferfish")
                ),
                new Care(true, true, true), () -> ModSounds.VOLITANS_GRUMBLE_3.get()));
        register(Ids.of("saintsdragons", "sylvestria"), new Definition(
                Ids.of("saintsdragons", "ecology/sylvestria.txt"),
                "saintsdragons.gui.draconic_codex.ecology.sylvestria.page1",
                ModTags.Items.SYLVESTRIA_FOODS, List.of(
                    Ids.of("saintsdragons", "sylvestria_horn"),
                    Ids.of("saintsdragons", "sylvestria_moss"),
                    Ids.of("saintsdragons", "sylvestria_egg"),
                    Ids.of("saintsdragons", "raw_sylvestria_meat")
                ),
                new Care(true, true, false), () -> ModSounds.SYLVESTRIA_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "hakuguma"), new Definition(
                Ids.of("saintsdragons", "ecology/hakuguma.txt"),
                "saintsdragons.gui.draconic_codex.ecology.hakuguma.page1",
                ModTags.Items.HAKUGUMA_FOODS, List.of(
                    Ids.of("saintsdragons", "hakuguma_scale"),
                    Ids.of("saintsdragons", "hakuguma_tuft"),
                    Ids.of("saintsdragons", "hakuguma_egg"),
                    Ids.of("saintsdragons", "raw_hakuguma_meat")
                ),
                new Care(true, true, true), () -> ModSounds.HAKUGUMA_GRUMBLE_1.get()));
        register(Ids.of("saintsdragons", "nulljaw"), new Definition(
                Ids.of("saintsdragons", "ecology/nulljaw.txt"),
                "saintsdragons.gui.draconic_codex.ecology.nulljaw.page1",
                null, List.of(
                    Ids.of("saintsdragons", "raw_nulljaw_meat")
                ),
                new Care(true, true, false), () -> ModSounds.NULLJAW_GRUMBLE_1.get()));
    }

    private DragonCodexRegistry() {
    }

    public static void register(ResourceLocation entityTypeId, Definition definition) {
        Objects.requireNonNull(entityTypeId, "entityTypeId");
        Objects.requireNonNull(definition, "definition");
        if (ENTRIES.putIfAbsent(entityTypeId, definition) != null) {
            throw new IllegalArgumentException("Duplicate Codex species: " + entityTypeId);
        }
    }

    public static ResourceLocation speciesId(String savedType) {
        ResourceLocation id = savedType == null ? null : ResourceLocation.tryParse(
                savedType.contains(":") ? savedType : "saintsdragons:" + savedType);
        return id == null ? Ids.of("saintsdragons", "unknown") : id;
    }

    public static String speciesKey(DragonEntity dragon) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType());
        return id.getNamespace().equals("saintsdragons") ? id.getPath() : id.toString();
    }

    public static List<ResourceLocation> speciesIds() {
        return List.copyOf(ENTRIES.keySet());
    }

    @Nullable
    public static Definition get(String savedType) {
        return ENTRIES.get(speciesId(savedType));
    }

    public record Care(boolean hunger, boolean happiness, boolean brushing) {
        public static final Care NONE = new Care(false, false, false);
    }

    public record Definition(ResourceLocation ecologyText, String ecologyTranslationKey,
                             @Nullable TagKey<Item> favoriteFoods, List<ResourceLocation> drops,
                             Care care, @Nullable Supplier<SoundEvent> selectionSound) {
        public Definition {
            Objects.requireNonNull(ecologyText, "ecologyText");
            Objects.requireNonNull(ecologyTranslationKey, "ecologyTranslationKey");
            drops = List.copyOf(drops);
            Objects.requireNonNull(care, "care");
        }
    }
}
