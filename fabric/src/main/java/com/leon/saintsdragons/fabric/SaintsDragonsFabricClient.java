package com.leon.saintsdragons.fabric;

import com.leon.saintsdragons.client.init.CommonClientModEvents;
import com.leon.saintsdragons.client.compat.RealCameraCompatibility;
import com.leon.saintsdragons.client.renderer.vfx.HeatHazeRenderer;
import com.leon.saintsdragons.common.registry.ModBlocks;
import com.leon.saintsdragons.common.registry.ModBlockEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.client.model.block.DraconianNucleusModel;
import com.leon.saintsdragons.client.renderer.block.DraconianNucleusRenderer;
import com.leon.saintsdragons.client.model.block.DraconicCrucibleEntity;
import com.leon.saintsdragons.client.renderer.block.DraconicCrucibleRenderer;
import com.leon.saintsdragons.client.renderer.block.DragonFeedingBowlRenderer;
import com.leon.saintsdragons.fabric.client.FabricDragonRideKeybinds;
import com.leon.saintsdragons.fabric.client.FabricDragonUI;
import com.leon.saintsdragons.fabric.client.event.FabricClientEventHandler;
import com.leon.saintsdragons.fabric.client.particle.FabricParticleRegistry;
import com.leon.saintsdragons.fabric.client.renderer.FabricDraconianArmorRenderer;
import com.leon.saintsdragons.fabric.client.renderer.FabricDragonPartRenderer;
import com.leon.saintsdragons.fabric.entity.part.FabricPartEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import com.leon.saintsdragons.client.renderer.DragonAttachmentReloadListener;
import com.leon.saintsdragons.client.renderer.membrane.MembraneResources;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.variant.DragonVariantReloadListener;

import java.io.IOException;

public final class SaintsDragonsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return SaintsDragonsCommon.rl("rider_attachments");
                    }

                    @Override
                    public void onResourceManagerReload(ResourceManager resourceManager) {
                        new DragonAttachmentReloadListener().onResourceManagerReload(resourceManager);
                    }
                });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return SaintsDragonsCommon.rl("membranes");
                    }

                    @Override
                    public void onResourceManagerReload(ResourceManager resourceManager) {
                        new MembraneResources().onResourceManagerReload(resourceManager);
                    }
                });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return SaintsDragonsCommon.rl("resource_pack_variants");
                    }

                    @Override
                    public void onResourceManagerReload(ResourceManager resourceManager) {
                        DragonVariantReloadListener.getInstance().loadResourcePacks(resourceManager);
                    }
                });
        CoreShaderRegistrationCallback.EVENT.register(context -> {
            try {
                context.register(HeatHazeRenderer.SHADER, DefaultVertexFormat.POSITION_TEX_COLOR, HeatHazeRenderer::setShader);
            } catch (IOException exception) {
                HeatHazeRenderer.setShader(null);
                SaintsDragonsCommon.LOGGER.warn("Could not register the breath heat shader", exception);
            }
        });
        RealCameraCompatibility.register();
        CommonClientModEvents.registerEntityRenderers(EntityRendererRegistry::register);
        CommonClientModEvents.registerMenuScreens();
        ColorProviderRegistry.ITEM.register(CommonClientModEvents::raevyxArmorItemColor, ModItems.RAEVYX_ARMOR_SET.get());
        ColorProviderRegistry.ITEM.register(CommonClientModEvents::varasuchusArmorItemColor, ModItems.VARASUCHUS_ARMOR_SET.get());
        ColorProviderRegistry.ITEM.register(CommonClientModEvents::volitansArmorItemColor, ModItems.VOLITANS_ARMOR_SET.get());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRACONIAN_NUCLEUS.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRAGONBLOOM.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRAGONBLOOM_UNBLOOMED.get(), RenderType.cutout());
        EntityModelLayerRegistry.registerModelLayer(
                DraconianNucleusModel.LAYER_LOCATION,
                DraconianNucleusModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(
                DraconicCrucibleEntity.LAYER_LOCATION,
                DraconicCrucibleEntity::createBodyLayer);
        BlockEntityRendererRegistry.register(
                ModBlockEntities.DRACONIAN_NUCLEUS.get(),
                DraconianNucleusRenderer::new);
        BlockEntityRendererRegistry.register(
                ModBlockEntities.DRACONIC_CRUCIBLE.get(),
                DraconicCrucibleRenderer::new);
        ModelLoadingPlugin.register(context -> context.addModels(DragonFeedingBowlRenderer.FOOD_MODEL));
        BlockEntityRendererRegistry.register(
                ModBlockEntities.DRAGON_FEEDING_BOWL.get(),
                DragonFeedingBowlRenderer::new);
        EntityRendererRegistry.register(FabricPartEntities.DRAGON_PART, FabricDragonPartRenderer::new);
        FabricDraconianArmorRenderer.register();
        FabricParticleRegistry.registerParticleFactories();
        FabricDragonRideKeybinds.init();
        FabricDragonUI.init();
        FabricClientEventHandler.init();
    }
}
