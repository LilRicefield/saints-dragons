package com.leon.saintsdragons.client.renderer.raevyx;

import com.leon.saintsdragons.client.model.raevyx.RaevyxModel;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorLayer;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorPalette;
import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.renderer.membrane.MembraneGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.vfx.DragonDiveTrailRenderer;
import com.leon.saintsdragons.client.renderer.vfx.DragonEffectBones;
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
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import java.util.Set;

public class RaevyxRenderer extends MembraneGeoEntityRenderer<Raevyx> {
    private static final ResourceLocation MEMBRANE = SaintsDragonsCommon.rl("membranes/entity/raevyx.json");
    private static final Set<String> SADDLE_BONES = Set.of("saddle", "neck1Saddle", "neck2Saddle", "neck3Saddle");
    private static final double BEAM_CULL_PADDING = 2.0D;
    private static final double BEAM_RENDER_DISTANCE = 256.0D;
    private static final String BEAM_BONE = "beamBone";
    private static final Set<String> ARMOR_BONES = Set.of("upperbodyArmor", "neck1Armor", "neck2Armor2",
            "neck3Armor", "headArmor", "leftwingArmor", "rightwingArmor", "hipArmor",
            "leftlegArmor", "rightlegArmor", "tail1Armor", "tail2Armor", "tail3Armor");
    private final DragonArmorLayer<Raevyx> equipment = new DragonArmorLayer<>(this, "raevyx",
            DragonArmorPalette.RAEVYX, SADDLE_BONES, ARMOR_BONES);
    private final DragonEffectBones stormBones = new DragonEffectBones(
            "headController", "neck1Controller", "neck2Controller", "neck3Controller", "upperbody",
            "tail1", "tail2", "tail3", "tail4", "tail5",
            "leftwing", "leftwingarm", "rightwing", "rightwingarm",
            "leftleg", "leftankle", "leftfemur", "rightleg", "rightankle", "rightfemur",
            "leftouterphalanges", "justleft", "justleft2", "justleft3", "justleft4",
            "leftmostmiddlephalanges", "leftmiddlephalanges", "leftinnerphalanges",
            "rightouterphalanges", "justright", "justright2", "justright3", "justright4",
            "rightmostmiddlephalanges", "rightmiddlephalanges", "rightinnerphalanges",
            "thagomizer", "spine1", "spine2", "spine3", "spine4", "spine5", "spine6",
            "spine7", "spine8", "spine9", "spine10", "spine11",
            "leftwingwebbing", "leftwingarmwebbing", "leftinnerphalangeswebbing",
            "leftmiddlephalangeswebbing", "leftmostmiddlephalangeswebbing", "leftouterphalangeswebbing",
            "rightwingwebbing", "rightwingarmwebbing", "rightinnterphalangeswebbing",
            "rightmiddlephalangeswebbing", "rightmostmiddlephalangeswebbing", "rightouterphalangeswebbing");

    public RaevyxRenderer(EntityRendererProvider.Context context) {
        super(context, new RaevyxModel());
        addRenderLayer(equipment);
        this.addRenderLayer(new RaevyxNightEmissiveLayer(this));
        this.addRenderLayer(new RaevyxGlowLayer(this));
        this.addRenderLayer(new RaevyxLightningBeamLayer());
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    public void renderCubesOfBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, int packedLight,
                                  int packedOverlay, float red, float green, float blue, float alpha) {
        if (equipment.drawsBone(bone.getName())) {
            super.renderCubesOfBone(poses, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }

    @Override
    protected ResourceLocation getMembraneResource(Raevyx entity) {
        return entity.isBaby() ? null : MEMBRANE;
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
    protected DragonEffectBones effectBones(Raevyx entity) {
        return entity.isStormAuraActive() ? stormBones : null;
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
        RaevyxStormAuraParticles.emit(entity, stormBones, partialTick);
        RaevyxStormLightningRenderer.render(entity, stormBones, poseStack, bufferSource, partialTick);
        RaevyxLightningBeamLayer.renderFlashes(entity, poseStack, bufferSource, partialTick);
        DragonDiveTrailRenderer.render(entity,
                getBoneWorldPosition(DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE),
                bufferSource,
                poseStack.last());
    }
}
