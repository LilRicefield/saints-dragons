package com.leon.saintsdragons.forge.data;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.ConventionalTags;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class SaintsDragonBiomeTagsProvider extends BiomeTagsProvider {
    private static final ResourceLocation[] CINDERVANE_COMPAT_BIOMES = {
            rl("natures_spirit", "dusty_slopes"),
            rl("natures_spirit", "lively_dunes"),
            rl("natures_spirit", "blooming_dunes"),
            rl("natures_spirit", "stratified_desert"),
            rl("natures_spirit", "woody_highlands"),
            rl("regions_unexplored", "arid_mountains"),
            rl("terralith", "white_mesa"),
            rl("terralith", "warped_mesa"),
            rl("terralith", "painted_mountains"),
            rl("terralith", "bryce_canyon"),
            rl("biomeswevegone", "rugged_badlands"),
            rl("biomeswevegone", "red_rock_valley"),
            rl("biomeswevegone", "red_rock_peaks"),
            rl("natures_spirit", "scorched_dunes"),
            rl("natures_spirit", "drylands"),
            rl("regions_unexplored", "saguaro_desert"),
            rl("regions_unexplored", "joshua_desert"),
            rl("terralith", "ancient_sands"),
            rl("terralith", "lush_desert"),
            rl("terralith", "desert_canyon"),
            rl("biomeswevegone", "windswept_desert"),
            rl("biomeswevegone", "mojave_desert"),
            rl("biomesoplenty", "lush_desert")
    };

    private static final ResourceLocation[] RAEVYX_HOME_COMPAT_BIOMES = {
            rl("natures_spirit", "windswept_sugi_forest"),
            rl("natures_spirit", "sugi_forest"),
            rl("regions_unexplored", "pine_slopes"),
            rl("terralith", "yosemite_lowlands"),
            rl("terralith", "highlands"),
            rl("terralith", "amethyst_canyon"),
            rl("biomesoplenty", "moor"),
            rl("biomesoplenty", "highland")
    };

    private static final ResourceLocation[] RAEVYX_ADDITIONAL_COMPAT_BIOMES = {
            rl("terralith", "gravel_desert"),
            rl("terralith", "volcanic_crater"),
            rl("terralith", "caldera"),
            rl("terralith", "ashen_savanna"),
            rl("biomesoplenty", "wasteland_steppe"),
            rl("biomesoplenty", "wasteland"),
            rl("biomesoplenty", "volcanic_plains"),
            rl("biomesoplenty", "dead_forest")
    };

    private static final ResourceLocation[] IGNIVORUS_ROOST_COMPAT_BIOMES = {
            rl("regions_unexplored", "ashen_woodland"),
            rl("terralith", "volcanic_crater"),
            rl("terralith", "caldera"),
            rl("terralith", "ashen_savanna"),
            rl("biomesoplenty", "wasteland_steppe"),
            rl("biomesoplenty", "wasteland"),
            rl("biomesoplenty", "volcano"),
            rl("biomesoplenty", "volcanic_plains"),
            rl("biomesoplenty", "dead_forest"),
    };

    private static final ResourceLocation[] VARASUCHUS_ROOST_COMPAT_BIOMES = {
            rl("natures_spirit", "bamboo_wetlands"),
            rl("natures_spirit", "wisteria_forest"),
            rl("natures_spirit", "marsh"),
            rl("natures_spirit", "tropical_basin"),
            rl("regions_unexplored", "bayou"),
            rl("regions_unexplored", "fen"),
            rl("regions_unexplored", "fungal_fen"),
            rl("regions_unexplored", "marsh"),
            rl("regions_unexplored", "old_growth_bayou"),
            rl("terralith", "orchid_swamp"),
            rl("terralith", "ice_marsh"),
            rl("biomeswevegone", "white_mangrove_marshes"),
            rl("biomeswevegone", "cypress_wetlands"),
            rl("biomeswevegone", "cypress_swamplands"),
            rl("biomeswevegone", "bayou"),
            rl("biomesoplenty", "wetland"),
            rl("biomesoplenty", "marsh"),
            rl("biomesoplenty", "floodplain"),
            rl("biomesoplenty", "bayou"),
            rl("biomesoplenty", "bog")
    };

    public SaintsDragonBiomeTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper
    ) {
        super(output, lookupProvider, SaintsDragonsCommon.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(@NotNull HolderLookup.Provider provider) {
        tag(ModTags.Biomes.HAS_SYLVESTRIA)
                .addTag(BiomeTags.IS_FOREST)
                .addOptionalTag(rl("c", "forest"))
                .addOptionalTag(rl("c", "is_forest"))
                .addOptionalTag(rl("forge", "is_forest"));
        tag(ModTags.Biomes.SYLVESTRIA_COLD_BIOMES)
                .addOptionalTag(rl("c", "cold"))
                .addOptionalTag(rl("c", "is_cold"))
                .addOptionalTag(rl("c", "is_cold/overworld"))
                .addOptionalTag(rl("forge", "is_cold"))
                .addOptionalTag(rl("forge", "is_cold/overworld"))
                .add(Biomes.SNOWY_TAIGA)
                .add(Biomes.GROVE);
        tag(ModTags.Biomes.HAS_ATROXIIA)
                .addOptionalTag(rl("c", "is_cold/overworld"))
                .addOptionalTag(rl("forge", "is_cold/overworld"))
                .add(Biomes.SNOWY_PLAINS)
                .add(Biomes.ICE_SPIKES)
                .add(Biomes.TAIGA)
                .add(Biomes.OLD_GROWTH_PINE_TAIGA)
                .add(Biomes.SNOWY_TAIGA)
                .add(Biomes.SNOWY_BEACH)
                .add(Biomes.SNOWY_SLOPES)
                .add(Biomes.GROVE)
                .add(Biomes.FROZEN_PEAKS);
        tag(ModTags.Biomes.ATROXIIA_EXCLUDED_BIOMES) // Fucking is_cold/cold or whatever the fuck includes oceans. Noisy
                .addTag(BiomeTags.IS_OCEAN)
                .addTag(BiomeTags.IS_DEEP_OCEAN)
                .addTag(BiomeTags.IS_RIVER)
                .addOptionalTag(rl("c", "ocean"))
                .addOptionalTag(rl("c", "is_ocean"))
                .addOptionalTag(rl("forge", "is_ocean"))
                .addOptionalTag(rl("c", "river"))
                .addOptionalTag(rl("c", "is_river"))
                .addOptionalTag(rl("forge", "is_river"))
                .add(Biomes.JAGGED_PEAKS);
        tag(ModTags.Biomes.COLD_DRAGON_SPAWN_BIOMES)
                .addOptionalTag(rl("c", "cold"))
                .addOptionalTag(rl("c", "is_cold"))
                .addOptionalTag(rl("c", "is_cold/overworld"))
                .addOptionalTag(rl("forge", "is_cold"))
                .addOptionalTag(rl("forge", "is_cold/overworld"));

        tag(ModTags.Biomes.COLD_DRAGON_BREEDING_BIOMES)
                .addTag(ModTags.Biomes.COLD_DRAGON_SPAWN_BIOMES)
                .addOptionalTag(rl("c", "climate_cold"))
                .add(Biomes.SNOWY_SLOPES)
                .add(Biomes.SNOWY_BEACH);

        var cindervaneBiomes = tag(ModTags.Biomes.HAS_CINDERVANE)
                .addTag(BiomeTags.IS_MOUNTAIN)
                .addTag(BiomeTags.IS_HILL)
                .addTag(BiomeTags.IS_BADLANDS)
                .addOptionalTag(rl("c", "mountain"))
                .addOptionalTag(rl("c", "mountain_peak"))
                .addOptionalTag(rl("c", "mountain_slope"))
                .addOptionalTag(rl("c", "is_mountain"))
                .addOptionalTag(rl("c", "is_mountain/peak"))
                .addOptionalTag(rl("c", "is_mountain/slope"))
                .addOptionalTag(rl("c", "is_hill"))
                .addOptionalTag(rl("c", "is_windswept"))
                .addOptionalTag(rl("c", "badlands"))
                .addOptionalTag(rl("c", "is_badlands"))
                .addOptionalTag(rl("forge", "is_mountain"))
                .addOptionalTag(rl("forge", "is_peak"))
                .addOptionalTag(rl("forge", "is_slope"))
                .add(Biomes.STONY_PEAKS)
                .add(Biomes.CHERRY_GROVE)
                .add(Biomes.MEADOW);
        for (ResourceLocation biome : CINDERVANE_COMPAT_BIOMES) {
            cindervaneBiomes.addOptional(biome);
        }
        tag(ModTags.Biomes.CINDERVANE_COLD_BIOMES)
                .addOptionalTag(rl("c", "climate_cold"))
                .addOptionalTag(rl("c", "icy"))
                .addOptionalTag(rl("c", "snowy"))
                .addOptionalTag(rl("c", "is_cold/overworld"))
                .addOptionalTag(rl("c", "is_snowy"))
                .addOptionalTag(rl("c", "is_icy"))
                .addOptionalTag(rl("forge", "is_cold/overworld"))
                .addOptionalTag(rl("forge", "is_snowy"))
                .add(Biomes.FROZEN_PEAKS)
                .add(Biomes.JAGGED_PEAKS)
                .add(Biomes.SNOWY_SLOPES)
                .add(Biomes.GROVE);

        tag(ModTags.Biomes.HAS_IVY_HOUSE)
                .addOptionalTag(rl("c", "forest"))
                .addOptionalTag(rl("c", "is_forest"))
                .addOptionalTag(rl("forge", "is_forest"))
                .add(Biomes.FOREST)
                .add(Biomes.BIRCH_FOREST)
                .add(Biomes.OLD_GROWTH_BIRCH_FOREST)
                .add(Biomes.DARK_FOREST)
                .add(Biomes.FLOWER_FOREST)
                .add(Biomes.TAIGA)
                .add(Biomes.OLD_GROWTH_PINE_TAIGA)
                .add(Biomes.OLD_GROWTH_SPRUCE_TAIGA)
                .add(Biomes.SNOWY_TAIGA);

        // Nullscape replaces End Barrens in its biome source. Keep both habitats independently configurable.
        for (var habitat : List.of(ModTags.Biomes.HAS_NULLJAW, ModTags.Biomes.HAS_DRACONIAN_NUCLEUS)) {
            tag(habitat).add(Biomes.END_BARRENS)
                    .addOptionalTag(rl("nullscape", "all_nullscape_biomes"));
        }

        var raevyxHomeBiomes = tag(ModTags.Biomes.HAS_RAEVYX)
                .add(Biomes.MEADOW)
                .add(Biomes.WINDSWEPT_HILLS)
                .add(Biomes.CHERRY_GROVE)
                .add(Biomes.WINDSWEPT_FOREST)
                .add(Biomes.GROVE)
                .add(Biomes.SNOWY_PLAINS)
                .add(Biomes.SAVANNA_PLATEAU);
        for (ResourceLocation biome : RAEVYX_HOME_COMPAT_BIOMES) {
            raevyxHomeBiomes.addOptional(biome);
        }
        for (ResourceLocation biome : RAEVYX_ADDITIONAL_COMPAT_BIOMES) {
            raevyxHomeBiomes.addOptional(biome);
        }

        tag(ModTags.Biomes.HAS_STEGONAUT)
                .addTag(BiomeTags.IS_JUNGLE)
                .addOptionalTag(rl("c", "jungle"))
                .addOptionalTag(rl("c", "is_jungle"))
                .addOptionalTag(rl("forge", "is_jungle"))
                .addOptionalTag(rl("c", "plains"))
                .addOptionalTag(rl("c", "is_plains"))
                .addOptionalTag(rl("forge", "is_plains"))
                .add(Biomes.PLAINS)
                .add(Biomes.SUNFLOWER_PLAINS)
                .add(Biomes.JUNGLE)
                .add(Biomes.SPARSE_JUNGLE)
                .add(Biomes.FLOWER_FOREST);

        tag(ModTags.Biomes.HAS_STEGONAUT_CAVES)
                .add(Biomes.LUSH_CAVES);

        tag(ModTags.Biomes.HAS_VOLITANS)
                .addOptionalTag(rl("c", "ocean"))
                .addOptionalTag(rl("c", "is_ocean"))
                .addOptionalTag(rl("forge", "is_ocean"))
                .add(Biomes.OCEAN)
                .add(Biomes.DEEP_OCEAN)
                .add(Biomes.COLD_OCEAN)
                .add(Biomes.DEEP_COLD_OCEAN)
                .add(Biomes.FROZEN_OCEAN)
                .add(Biomes.DEEP_FROZEN_OCEAN)
                .add(Biomes.LUKEWARM_OCEAN)
                .add(Biomes.DEEP_LUKEWARM_OCEAN)
                .add(Biomes.WARM_OCEAN);

        tag(ModTags.Biomes.HAS_VOLITANS_FALLBACK)
                .addOptionalTag(rl("c", "beach"))
                .addOptionalTag(rl("forge", "is_swamp"))
                .addOptionalTag(rl("forge", "is_plains"))
                .addOptionalTag(rl("c", "plains"))
                .add(Biomes.BEACH)
                .add(Biomes.STONY_SHORE);

        tag(ModTags.Biomes.HAS_MOOP)
                .addOptionalTag(rl("c", "river"))
                .addOptionalTag(rl("c", "is_river"))
                .addOptionalTag(rl("c", "ocean"))
                .addOptionalTag(rl("c", "is_ocean"))
                .addOptionalTag(rl("forge", "is_river"))
                .addOptionalTag(rl("forge", "is_ocean"))
                .add(Biomes.RIVER)
                .add(Biomes.FROZEN_RIVER)
                .add(Biomes.OCEAN)
                .add(Biomes.DEEP_OCEAN)
                .add(Biomes.COLD_OCEAN)
                .add(Biomes.DEEP_COLD_OCEAN)
                .add(Biomes.FROZEN_OCEAN)
                .add(Biomes.DEEP_FROZEN_OCEAN)
                .add(Biomes.LUKEWARM_OCEAN)
                .add(Biomes.DEEP_LUKEWARM_OCEAN)
                .add(Biomes.WARM_OCEAN)
                .add(Biomes.SWAMP)
                .add(Biomes.MANGROVE_SWAMP);

        tag(ModTags.Biomes.BARBED_PAGIF_WARM)
                .add(Biomes.LUKEWARM_OCEAN)
                .add(Biomes.DEEP_LUKEWARM_OCEAN)
                .add(Biomes.WARM_OCEAN)
                .addOptional(rl("minecraft", "deep_warm_ocean"));

        tag(ModTags.Biomes.HAS_BARBED_PAGIF)
                .add(Biomes.OCEAN)
                .add(Biomes.DEEP_OCEAN)
                .addTag(ModTags.Biomes.BARBED_PAGIF_WARM);

        tag(ModTags.Biomes.HAS_MOSSBACK)
                .addOptionalTag(rl("c", "jungle"))
                .addOptionalTag(rl("c", "is_jungle"))
                .addOptionalTag(rl("forge", "is_jungle"))
                .add(Biomes.JUNGLE)
                .add(Biomes.SPARSE_JUNGLE)
                .add(Biomes.BAMBOO_JUNGLE);

        var ignivorusRoostBiomes = tag(ModTags.Biomes.HAS_IGNIVORUS_ROOST)
                .addOptionalTag(rl("c", "wasteland"))
                .addOptionalTag(rl("c", "is_wasteland"))
                .addOptionalTag(rl("forge", "is_wasteland"))
                .add(Biomes.PLAINS)
                .add(Biomes.SAVANNA)
                .add(Biomes.DESERT);
        for (ResourceLocation biome : IGNIVORUS_ROOST_COMPAT_BIOMES) {
            ignivorusRoostBiomes.addOptional(biome);
        }

        var varasuchusRoostBiomes = tag(ModTags.Biomes.HAS_VARASUCHUS_ROOST)
                .addTag(BiomeTags.IS_BEACH)
                .addOptionalTag(rl("c", "beach"))
                .addOptionalTag(rl("c", "is_beach"))
                .addOptionalTag(rl("c", "swamp"))
                .addOptionalTag(rl("c", "is_swamp"))
                .addOptionalTag(rl("forge", "is_beach"))
                .addOptionalTag(rl("forge", "is_swamp"))
                .add(Biomes.BEACH)
                .add(Biomes.STONY_SHORE)
                .add(Biomes.SWAMP)
                .add(Biomes.MANGROVE_SWAMP)
                .addOptional(rl("terralith", "gravel_beach"));
        for (ResourceLocation biome : VARASUCHUS_ROOST_COMPAT_BIOMES) {
            varasuchusRoostBiomes.addOptional(biome);
        }

        tag(ModTags.Biomes.HAS_HAKUGUMA)
                .add(Biomes.SNOWY_PLAINS)
                .add(Biomes.ICE_SPIKES);

        tag(ModTags.Biomes.HAS_HAKUGUMA_ROOST)
                .add(Biomes.SNOWY_PLAINS)
                .add(Biomes.ICE_SPIKES)
                .add(Biomes.SNOWY_TAIGA)
                .add(Biomes.GROVE)
                .add(Biomes.SNOWY_SLOPES);

        tag(ModTags.Biomes.HAS_DRAGONHEART_ORE)
                .add(Biomes.END_BARRENS)
                .add(Biomes.END_MIDLANDS)
                .add(Biomes.END_HIGHLANDS);

        tag(ConventionalTags.Biomes.JUNGLE)
                .add(Biomes.JUNGLE)
                .add(Biomes.SPARSE_JUNGLE)
                .add(Biomes.BAMBOO_JUNGLE);
        tag(ConventionalTags.Biomes.IS_JUNGLE)
                .addTag(ConventionalTags.Biomes.JUNGLE);
    }

    private static ResourceLocation rl(String namespace, String path) {
        return Ids.of(namespace, path);
    }
}
