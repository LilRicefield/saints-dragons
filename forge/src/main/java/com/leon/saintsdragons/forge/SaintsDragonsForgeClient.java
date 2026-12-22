package com.leon.saintsdragons.forge;

import com.leon.saintsdragons.client.init.CommonClientModEvents;
import com.leon.saintsdragons.client.particle.DragonParticleShaders;
import com.leon.saintsdragons.client.renderer.vfx.HeatHazeRenderer;
import com.leon.saintsdragons.client.compat.RealCameraCompatibility;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.ModBlocks;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModRecipes;
import com.leon.saintsdragons.forge.compat.EpicFightRenderCompatibility;
import com.leon.saintsdragons.client.model.block.DraconianNucleusModel;
import com.leon.saintsdragons.client.renderer.block.DraconianNucleusRenderer;
import com.leon.saintsdragons.client.model.block.DraconicCrucibleEntity;
import com.leon.saintsdragons.client.renderer.block.DraconicCrucibleRenderer;
import com.leon.saintsdragons.client.renderer.block.DragonFeedingBowlRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.RecipeBookCategories;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import com.leon.saintsdragons.client.renderer.DragonAttachmentReloadListener;
import com.leon.saintsdragons.client.renderer.membrane.MembraneResources;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = SaintsDragonsCommon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SaintsDragonsForgeClient {

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new DragonAttachmentReloadListener());
        event.registerReloadListener(new MembraneResources());
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                            DragonParticleShaders.IMPACT_GLOW, DefaultVertexFormat.PARTICLE),
                    DragonParticleShaders::setImpactGlowShader);
        } catch (IOException exception) {
            SaintsDragonsCommon.LOGGER.error("Could not register the impact glow particle shader", exception);
        }
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    HeatHazeRenderer.SHADER, DefaultVertexFormat.POSITION_TEX_COLOR), HeatHazeRenderer::setShader);
        } catch (IOException exception) {
            HeatHazeRenderer.setShader(null);
            SaintsDragonsCommon.LOGGER.warn("Could not register the breath heat shader", exception);
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        CommonClientModEvents.registerEntityRenderers(event::registerEntityRenderer);
        event.registerBlockEntityRenderer(ModBlockEntities.DRACONIAN_NUCLEUS.get(), DraconianNucleusRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DRACONIC_CRUCIBLE.get(), DraconicCrucibleRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DRAGON_FEEDING_BOWL.get(), DragonFeedingBowlRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(DragonFeedingBowlRenderer.FOOD_MODEL);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(CommonClientModEvents::raevyxArmorItemColor, ModItems.RAEVYX_ARMOR_SET.get());
        event.register(CommonClientModEvents::varasuchusArmorItemColor, ModItems.VARASUCHUS_ARMOR_SET.get());
        event.register(CommonClientModEvents::volitansArmorItemColor, ModItems.VOLITANS_ARMOR_SET.get());
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DraconianNucleusModel.LAYER_LOCATION, DraconianNucleusModel::createBodyLayer);
        event.registerLayerDefinition(DraconicCrucibleEntity.LAYER_LOCATION, DraconicCrucibleEntity::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
        event.registerRecipeCategoryFinder(
                ModRecipes.DRACONIC_CRUCIBLE_SHAPED_TYPE.get(),
                recipe -> RecipeBookCategories.UNKNOWN);
        event.registerRecipeCategoryFinder(
                ModRecipes.DRACONIC_CRUCIBLE_SMELTING_TYPE.get(),
                recipe -> RecipeBookCategories.UNKNOWN);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            EpicFightRenderCompatibility.register();
            RealCameraCompatibility.register();
            CommonClientModEvents.registerMenuScreens();
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DRACONIAN_PELLUCIDA.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DRACONIAN_NUCLEUS.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DRAGONBLOOM.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DRAGONBLOOM_UNBLOOMED.get(), RenderType.cutout());
        });
    }
}
