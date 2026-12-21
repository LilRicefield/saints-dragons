package com.leon.saintsdragons.client.renderer.volitans;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;
import com.leon.saintsdragons.client.model.volitans.VolitansModel;
import com.leon.saintsdragons.client.renderer.RenderPassContext;
import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorLayer;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorPalette;
import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.renderer.layer.volitans.VolitansNightEmissiveLayer;
import com.leon.saintsdragons.client.renderer.membrane.MembraneGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.vfx.DragonDiveTrailRenderer;
import com.leon.saintsdragons.client.renderer.vfx.VolitansBreathIntroRenderer;
import com.leon.saintsdragons.client.renderer.vfx.VolitansWaterRingRenderer;
import com.leon.saintsdragons.client.renderer.vfx.VolitansPoisonBallChargeRenderer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.network.MessageDragonBonePositions;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.common.particle.VolitansBreathMotion;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.joml.Vector3f;

public class VolitansRenderer extends MembraneGeoEntityRenderer<Volitans> {
    private static final ResourceLocation MEMBRANE = SaintsDragonsCommon.rl("membranes/entity/volitans.json");
    private Vec3 renderedMouthOffset;
    private static final String BREATH_BONE = "breathBone";
    private static final int SYNC_INTERVAL_TICKS = 2;
    private final Map<Volitans, Integer> lastBreathSnapshotHashes = new WeakHashMap<>();

    private final DragonArmorLayer<Volitans> equipment = new DragonArmorLayer<>(this, "volitans",
            DragonArmorPalette.VOLITANS, Set.of("neck1ControllerSaddle", "neck2ControllerSaddle"),
            Set.of("heightControllerArmor", "leftwingArmor", "rightwingArmor", "neck1ControllerArmor",
                    "neck2ControllerArmor", "headControllerArmor", "leftbacklegArmor", "rightbacklegArmor",
                    "tail1Armor", "tail2Armor", "thirdbodyArmor", "rightouterlegArmor", "rightfrontkneeArmor",
                    "leftouterlegArmor", "leftfrontkneeArmor"),
            Set.of("heightController", "secondbody", "thirdbody", "smalllefttoe", "smallrighttoe",
                    "neck1ControllerSaddle"));

    public VolitansRenderer(EntityRendererProvider.Context context) {
        super(context, new VolitansModel());
        addRenderLayer(equipment);
        addRenderLayer(new VolitansNightEmissiveLayer(this));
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
    protected ResourceLocation getMembraneResource(Volitans entity) {
        return entity.isBaby() ? null : MEMBRANE;
    }

    @Override
    protected boolean drawsMembraneInLayers() {
        return false;
    }

    @Override
    public void render(Volitans entity, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int packedLight) {
        renderedMouthOffset = null;
        try {
            super.render(entity, yaw, partialTick, poses, buffers, packedLight);
        } finally {
            renderedMouthOffset = null;
        }
    }

    @Override
    public void renderRecursively(PoseStack poses, Volitans entity, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
                                  float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderRecursively(poses, entity, bone, type, buffers, buffer, isReRender,
                partialTick, light, overlay, red, green, blue, alpha);
        if (isReRender || !BREATH_BONE.equals(bone.getName())
                || !RenderPassContext.isExtractionAllowed(entity.getId())) return;
        poses.pushPose();
        try {
            RenderUtils.translateMatrixToBone(poses, bone);
            RenderUtils.translateToPivotPoint(poses, bone);
            RenderUtils.rotateMatrixAroundBone(poses, bone);
            RenderUtils.scaleMatrixForBone(poses, bone);
            var matrix = RenderUtils.invertAndMultiplyMatrices(poses.last().pose(), this.entityRenderTranslations);
            var point = matrix.transformPosition(new Vector3f());
            renderedMouthOffset = new Vec3(point.x, point.y, point.z);
        } finally {
            poses.popPose();
        }
    }

    @Override
    protected float getBabyShadowRadius(Volitans entity) {
        return 1.1f;
    }

    @Override
    protected float getAdultShadowRadius(Volitans entity) {
        return 2.4f;
    }

    @Override
    protected String[] trackedBoneNames() {
        return new String[] {BREATH_BONE, DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE,
                DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE, DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE};
    }

    @Override
    protected LocatorSpec[] locatorSpecs(Volitans entity) {
        return new LocatorSpec[] {
                new LocatorSpec(BREATH_BONE, 0.0f, 0.0f, 0.0f, "breathBoneOrigin")
        };
    }

    @Override
    protected void afterDragonRender(Volitans entity, PoseStack poseStack,
                                     MultiBufferSource bufferSource, float partialTick) {
        if (ShaderPassCompatibility.isIrisShadowPass()) return;
        if (renderedMouthOffset != null) {
            entity.setClientLocatorPosition("breathVisualOrigin",
                    entity.getPosition(partialTick).add(renderedMouthOffset));
        }
        sendBreathLocatorToServer(entity);
        VolitansWaterRingRenderer.render(entity, poseStack, bufferSource, partialTick);
        VolitansBreathIntroRenderer.render(entity, poseStack, bufferSource, partialTick);
        VolitansPoisonBallChargeRenderer.render(entity, renderedMouthOffset, poseStack, bufferSource, partialTick);
        DragonDiveTrailRenderer.render(entity,
                getBoneWorldPosition(DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE),
                getBoneWorldPosition(DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE),
                bufferSource,
                poseStack.last());
    }

    @Override
    public boolean shouldRender(Volitans entity, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ)) return true;
        return entity.isBreathing() && entity.distanceToSqr(camX, camY, camZ) <= 256.0D * 256.0D
                && frustum.isVisible(entity.getBoundingBox().inflate(VolitansBreathMotion.RANGE + 24.0D));
    }

    private void sendBreathLocatorToServer(Volitans entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !entity.isAlive()) {
            return;
        }
        if (minecraft.player.distanceToSqr(entity) > 96.0D * 96.0D) {
            return;
        }
        if ((entity.tickCount + entity.getId()) % SYNC_INTERVAL_TICKS != 0) {
            return;
        }

        Map<String, Vec3> positions = new HashMap<>(1);
        Vec3 breath = entity.getClientLocatorPosition("breathBoneOrigin");
        if (breath != null) {
            positions.put("breathBoneOrigin", breath);
        }

        if (positions.isEmpty()) {
            return;
        }

        int snapshotHash = computeSnapshotHash(positions);
        Integer previousHash = lastBreathSnapshotHashes.put(entity, snapshotHash);
        if (previousHash != null && previousHash == snapshotHash) {
            return;
        }

        NetworkHandler.sendToServer(new MessageDragonBonePositions(entity.getId(), positions));
    }

    private static int computeSnapshotHash(Map<String, Vec3> positions) {
        int hash = 1;
        for (String boneName : new String[] {"breathBoneOrigin"}) {
            Vec3 pos = positions.get(boneName);
            if (pos == null) {
                continue;
            }
            hash = 31 * hash + boneName.hashCode();
            hash = 31 * hash + quantize(pos.x);
            hash = 31 * hash + quantize(pos.y);
            hash = 31 * hash + quantize(pos.z);
        }
        return hash;
    }

    private static int quantize(double value) {
        return (int) Math.round(value * 1000.0D);
    }
}
