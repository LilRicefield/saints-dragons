package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.PaintedFaces;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

// Shared layer render class to prevent any future bullshit like doubling in rendering
public abstract class DragonRepaintLayer<T extends DragonEntity> extends GeoRenderLayer<T> {
    private final Map<BakedGeoModel, Map<ResourceLocation, PaintedFaces>> paintedFaces = new IdentityHashMap<>();

    protected DragonRepaintLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    protected boolean drawsBone(String bone) {
        return true;
    }

    protected final PaintedFaces paintedFaces(BakedGeoModel model, ResourceLocation texture) {
        return paintedFaces.computeIfAbsent(model, ignored -> new HashMap<>())
                .computeIfAbsent(texture, ignored -> PaintedFaces.of(model, this::drawsBone,
                        Minecraft.getInstance().getResourceManager(), texture));
    }

    protected final void repaint(PaintedFaces faces, RenderType type, PoseStack poses, T dragon, BakedGeoModel model,
                                 MultiBufferSource buffers, float partialTick, int light, int rgb, float alpha) {
        if (faces.isEmpty()) {
            return;
        }
        Runnable draw = () -> getRenderer().reRender(model, poses, buffers, dragon, type, buffers.getBuffer(type),
                partialTick, light, OverlayTexture.NO_OVERLAY, ((rgb >> 16) & 0xff) / 255.0F,
                ((rgb >> 8) & 0xff) / 255.0F, (rgb & 0xff) / 255.0F, alpha);
        if (getRenderer() instanceof DragonGeoEntityRenderer<?> renderer) {
            renderer.renderPainted(faces, draw);
        } else {
            draw.run();
        }
    }
}
