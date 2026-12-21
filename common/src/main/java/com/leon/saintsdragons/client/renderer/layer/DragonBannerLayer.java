package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtils;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class DragonBannerLayer<T extends RideableDragonBase & DragonBannerCarrier> extends GeoRenderLayer<T> {
    private final ModelPart pole;
    private final ModelPart bar;
    private final ModelPart flag;
    private final Matrix4f pose = new Matrix4f();
    private final Matrix3f normal = new Matrix3f();
    // Synced stacks are replaced on equipment changes. Do not retain old stacks or their entities
    private final Map<ItemStack, List<Pair<Holder<BannerPattern>, DyeColor>>> patterns = new WeakHashMap<>();
    private boolean awaitingBone;
    private boolean captured;

    public DragonBannerLayer(GeoRenderer<T> renderer, EntityRendererProvider.Context context) {
        super(renderer);
        ModelPart model = context.bakeLayer(ModelLayers.BANNER);
        pole = model.getChild("pole");
        bar = model.getChild("bar");
        flag = model.getChild("flag");
        flag.y = -32.0F;
    }

    @Override
    public void preRender(PoseStack poses, T dragon, BakedGeoModel model, RenderType renderType,
                          MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        captured = false;
        awaitingBone = dragon.getDragonBanner().getItem() instanceof BannerItem;
    }

    @Override
    public void renderForBone(PoseStack poses, T dragon, GeoBone bone, RenderType renderType,
                              MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!awaitingBone || !"bannerBone".equals(bone.getName()) || bone.isHidden()) return;
        awaitingBone = false;
        // The main pass already applied the bone's rotation and translated back from its pivot
        poses.pushPose();
        RenderUtils.translateToPivotPoint(poses, bone);
        // Keep the scaled mount point, but draw the banner at its normal size.
        float modelScale = dragon.getModelScale();
        if (modelScale != 1.0F && modelScale > 0.0F) {
            float inverse = 1.0F / modelScale;
            poses.scale(inverse, inverse, inverse);
        }
        pose.set(poses.last().pose());
        normal.set(poses.last().normal());
        poses.popPose();
        captured = true;
    }

    @Override
    public void render(PoseStack poses, T dragon, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!captured) return;
        captured = false;
        ItemStack stack = dragon.getDragonBanner();
        if (!(stack.getItem() instanceof BannerItem banner)) return;
        poses.pushPose();
        try {
            poses.last().pose().set(pose);
            poses.last().normal().set(normal);
            poses.mulPose(Axis.YP.rotationDegrees(180.0F));
            // Vanilla standing banner geometry extends 12 model pixels below its origin
            poses.scale(2.0F / 3.0F, -2.0F / 3.0F, -2.0F / 3.0F);
            poses.translate(0.0F, -12.0F / 16.0F, 0.0F);
            VertexConsumer wood = ModelBakery.BANNER_BASE.buffer(buffers, RenderType::entitySolid);
            pole.render(poses, wood, light, overlay);
            bar.render(poses, wood, light, overlay);

            // Vanilla's 100-tick sway, phased by entity so moving across blocks never resets it.
            float phase = (Math.floorMod(dragon.level().getGameTime() + dragon.getId(), 100) + partialTick) / 100.0F;
            flag.xRot = (-0.0125F + 0.01F * Mth.cos(Mth.TWO_PI * phase)) * Mth.PI;
            BannerRenderer.renderPatterns(poses, buffers, light, overlay, flag, ModelBakery.BANNER_BASE, true,
                    patterns.computeIfAbsent(stack, item -> BannerBlockEntity.createPatterns(
                            banner.getColor(), BannerBlockEntity.getItemPatterns(item))));
        } finally {
            poses.popPose();
            if (renderType != null) buffers.getBuffer(renderType);
        }
    }
}
