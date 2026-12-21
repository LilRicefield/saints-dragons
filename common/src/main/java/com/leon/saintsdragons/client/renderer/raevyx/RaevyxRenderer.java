package com.leon.saintsdragons.client.renderer.raevyx;

import com.leon.saintsdragons.client.model.raevyx.RaevyxModel;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorLayer;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorPalette;
import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.renderer.membrane.MembraneGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.vfx.DragonDiveTrailRenderer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.leon.saintsdragons.client.renderer.layer.raevyx.RaevyxLightningBeamLayer;
import com.leon.saintsdragons.client.renderer.layer.raevyx.RaevyxGlowLayer;
import com.leon.saintsdragons.client.renderer.layer.raevyx.RaevyxNightEmissiveLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import com.leon.saintsdragons.client.renderer.vfx.RaevyxStormAuraParticles;
import com.leon.saintsdragons.client.renderer.vfx.RaevyxStormLightningRenderer;
import com.leon.saintsdragons.client.renderer.vfx.RaevyxGroundRendLightningRenderer;
import com.leon.saintsdragons.client.renderer.vfx.RaevyxTempestAscendantRenderer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;
import org.joml.Matrix4f;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

public class RaevyxRenderer extends MembraneGeoEntityRenderer<Raevyx> {
    private static final ResourceLocation MEMBRANE = SaintsDragonsCommon.rl("membranes/entity/raevyx.json");
    private static final Set<String> SADDLE_BONES = Set.of("saddle", "neck1Saddle", "neck2Saddle", "neck3Saddle");
    private final Map<String, Matrix4f> stormTransforms = new HashMap<>();
    private static final double BEAM_CULL_PADDING = 2.0D;
    private static final double BEAM_RENDER_DISTANCE = 256.0D;
    private static final String BEAM_BONE = "beamBone";
    private static final Set<String> ARMOR_BONES = Set.of("upperbodyArmor", "neck1Armor", "neck2Armor2",
            "neck3Armor", "headArmor", "leftwingArmor", "rightwingArmor", "hipArmor",
            "leftlegArmor", "rightlegArmor", "tail1Armor", "tail2Armor", "tail3Armor");
    private final DragonArmorLayer<Raevyx> equipment = new DragonArmorLayer<>(this, "raevyx",
            DragonArmorPalette.RAEVYX, SADDLE_BONES, ARMOR_BONES);

    public RaevyxRenderer(EntityRendererProvider.Context context) {
        super(context, new RaevyxModel());
        addRenderLayer(equipment);
        this.addRenderLayer(new RaevyxNightEmissiveLayer(this));
        this.addRenderLayer(new RaevyxGlowLayer(this));
        this.addRenderLayer(new RaevyxLightningBeamLayer());
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    public void render(Raevyx entity, float entityYaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int packedLight) {
        stormTransforms.clear();
        try {
            super.render(entity, entityYaw, partialTick, poses, buffers, packedLight);
        } finally {
            stormTransforms.clear();
        }
    }

    @Override
    public void renderCubesOfBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, int packedLight,
                                  int packedOverlay, float red, float green, float blue, float alpha) {
        if (equipment.drawsBone(bone.getName())) {
            super.renderCubesOfBone(poses, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }

    @Override
    public void renderRecursively(PoseStack poses, Raevyx entity, GeoBone bone, RenderType renderType,
                                  MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
                                  float partialTick, int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        super.renderRecursively(poses, entity, bone, renderType, buffers, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (isReRender || !entity.isStormAuraActive()
                || !(RaevyxStormAuraParticles.samplesBone(bone.getName())
                || RaevyxStormLightningRenderer.samplesBone(bone.getName()))) return;
        poses.pushPose();
        try {
            RenderUtils.translateMatrixToBone(poses, bone);
            RenderUtils.translateToPivotPoint(poses, bone);
            RenderUtils.rotateMatrixAroundBone(poses, bone);
            RenderUtils.scaleMatrixForBone(poses, bone);
            RenderUtils.translateAwayFromPivotPoint(poses, bone);
            stormTransforms.put(bone.getName(), RenderUtils.invertAndMultiplyMatrices(
                    poses.last().pose(), this.entityRenderTranslations));
        } finally {
            poses.popPose();
        }
    }

    @Override
    protected ResourceLocation getMembraneResource(Raevyx entity) {
        return entity.isBaby() ? null : MEMBRANE;
    }

    @Override
    protected boolean drawsMembraneInLayers() {
        return false;
    }

    @Override
    protected float getBabyShadowRadius(Raevyx entity) {
        return 1.25F;
    }

    @Override
    protected float getAdultShadowRadius(Raevyx entity) {
        return 3.0f;
    }

    @Override
    protected String[] trackedBoneNames() {
        return new String[] {BEAM_BONE, "body", DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE,
                DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE, DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE};
    }

    @Override
    protected LocatorSpec[] locatorSpecs(Raevyx entity) {
        return new LocatorSpec[] {
                new LocatorSpec(BEAM_BONE, 0.0f, 0.0f, 0.0f, "beamBoneOrigin")
        };
    }

    @Override
    public boolean shouldRender(@NotNull Raevyx entity, @NotNull Frustum frustum,
                                double camX, double camY, double camZ) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ)) {
            return true;
        }
        float stormAge = entity.getStormCastAge(1.0F);
        if (entity.isGroundRending()
                && entity.distanceToSqr(camX, camY, camZ) <= BEAM_RENDER_DISTANCE * BEAM_RENDER_DISTANCE
                && frustum.isVisible(entity.getBoundingBox().inflate(10.0D, 12.0D, 10.0D))) return true;
        if (stormAge >= 0 && stormAge < RaevyxTempestAscendantRenderer.getTotalDurationTicks(entity)
                && entity.distanceToSqr(camX, camY, camZ) <= BEAM_RENDER_DISTANCE * BEAM_RENDER_DISTANCE
                && frustum.isVisible(entity.getBoundingBox().inflate(12.0D))) return true;
        if (!entity.isBeaming()) {
            return false;
        }

        double dx = entity.getX() - camX;
        double dy = entity.getY() - camY;
        double dz = entity.getZ() - camZ;
        if (dx * dx + dy * dy + dz * dz > BEAM_RENDER_DISTANCE * BEAM_RENDER_DISTANCE) {
            return false;
        }

        // A ridden beam is aimed and smoothed client-side. Its visual endpoint can
        // diverge substantially from the synchronized server endpoint used below,
        // so frustum-testing that stale line can hide a beam which is on screen.
        if (entity.getControllingPassenger() != null) {
            return true;
        }

        Vec3 end = entity.getClientBeamEndPosition(1.0F);
        if (end == null) {
            return false;
        }
        Vec3 start = entity.getBeamStartAnchor(1.0F);
        AABB beamBounds = new AABB(start, end).inflate(BEAM_CULL_PADDING);
        return frustum.isVisible(beamBounds);
    }

    @Override
    protected void afterDragonRender(Raevyx entity, PoseStack poseStack, MultiBufferSource bufferSource, float partialTick) {
        RaevyxGroundRendLightningRenderer.render(entity, poseStack, bufferSource, partialTick);
        RaevyxTempestAscendantRenderer.render(entity, getBoneWorldPosition("body"), poseStack, bufferSource, partialTick);
        RaevyxStormAuraParticles.emit(entity, this.lastBakedModel, stormTransforms, partialTick);
        RaevyxStormLightningRenderer.render(entity, this.lastBakedModel, stormTransforms, poseStack, bufferSource, partialTick);
        RaevyxLightningBeamLayer.renderFlashes(entity, poseStack, bufferSource, partialTick);
        DragonDiveTrailRenderer.render(entity,
                getBoneWorldPosition(DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE),
                bufferSource,
                poseStack.last());
    }
}
