package com.leon.saintsdragons.client.renderer.sylvestria;

import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.renderer.layer.DragonEquipmentLayer;
import com.leon.saintsdragons.client.renderer.layer.NightEmissiveLayer;
import com.leon.saintsdragons.client.model.sylvestria.SylvestriaModel;
import com.leon.saintsdragons.client.renderer.RenderPassContext;
import com.leon.saintsdragons.client.renderer.membrane.MembraneGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.vfx.DragonDiveTrailRenderer;
import com.leon.saintsdragons.client.renderer.vfx.SylvestriaFeatherFlareRenderer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareVisuals;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

import java.util.Arrays;

@Environment(EnvType.CLIENT)
public final class SylvestriaRenderer extends MembraneGeoEntityRenderer<Sylvestria> {
    private static final ResourceLocation MEMBRANE = SaintsDragonsCommon.rl("membranes/entity/sylvestria.json");
    private static final String[] EYESPOTS = {
            "leftOuterEyespot", "leftInnerEyespot", "rightOuterEyespot", "rightInnerEyespot"
    };
    private static final String[] TRAIL_BONES = {
            DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE,
            DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE,
            DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE
    };
    private final GeoBone[] eyespotBones = new GeoBone[EYESPOTS.length];
    private final Vec3[] eyespotPositions = new Vec3[EYESPOTS.length];
    private final Matrix4f inverseRenderPose = new Matrix4f();
    private BakedGeoModel eyespotModel;

    public SylvestriaRenderer(EntityRendererProvider.Context context) {
        super(context, new SylvestriaModel());
        addRenderLayer(new NightEmissiveLayer<>(this));
        addRenderLayer(new DragonEquipmentLayer<>(this, Sylvestria::hasSaddle,
                SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_saddle_layer.png")));
        addRenderLayer(new DragonEquipmentLayer<>(this, Sylvestria::hasAttachedChest,
                SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_chest_layer.png")));
        shadowRadius = 1.5F;
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    protected ResourceLocation getMembraneResource(Sylvestria entity) {
        return entity.isBaby() ? null : MEMBRANE;
    }

    @Override
    protected boolean drawsMembraneInLayers() {
        return false;
    }

    @Override
    protected float getBabyShadowRadius(Sylvestria entity) {
        return 0.4F * entity.getModelScale();
    }

    @Override
    protected float getAdultShadowRadius(Sylvestria entity) {
        return 1.5F * entity.getModelScale();
    }

    @Override
    protected String[] trackedBoneNames() {
        return TRAIL_BONES;
    }

    @Override
    protected void enableTrackingForBones(BakedGeoModel model) {
        super.enableTrackingForBones(model);
        if (eyespotModel != model) {
            eyespotModel = model;
            for (int i = 0; i < EYESPOTS.length; i++) {
                eyespotBones[i] = model == null ? null : model.getBone(EYESPOTS[i]).orElse(null);
            }
        }
    }

    @Override
    public void render(Sylvestria entity, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        Arrays.fill(eyespotPositions, null);
        inverseRenderPose.set(poses.last().pose()).invert();
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    @Override
    public void renderRecursively(PoseStack poses, Sylvestria entity, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer vertices, boolean reRender,
                                  float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderRecursively(poses, entity, bone, type, buffers, vertices, reRender,
                partialTick, light, overlay, red, green, blue, alpha);
        if (reRender || bone.isHidden() || !RenderPassContext.isExtractionAllowed(entity.getId())) return;
        for (int i = 0; i < eyespotBones.length; i++) {
            if (eyespotBones[i] == bone) {
                poses.pushPose();
                try {
                    RenderUtils.translateMatrixToBone(poses, bone);
                    RenderUtils.translateToPivotPoint(poses, bone);
                    Vector3f pivot = new Matrix4f(inverseRenderPose).mul(poses.last().pose())
                            .transformPosition(new Vector3f());
                    eyespotPositions[i] = new Vec3(pivot);
                } finally {
                    poses.popPose();
                }
                break;
            }
        }
    }

    @Override
    protected void afterDragonRender(Sylvestria entity, PoseStack poses, MultiBufferSource buffers, float partialTick) {
        DragonDiveTrailRenderer.render(entity,
                getTrailPosition(entity, DragonDiveTrailRenderer.LEFT_WING_TRAIL_BONE, partialTick),
                getTrailPosition(entity, DragonDiveTrailRenderer.RIGHT_WING_TRAIL_BONE, partialTick),
                getTrailPosition(entity, DragonDiveTrailRenderer.TIP_WING_TRAIL_BONE, partialTick),
                buffers, poses.last());
        float age = entity.getFeatherFlareVisualAge(partialTick);
        if (!entity.isAlive() || entity.isInvisible() || age < 0
                || age >= FeatherFlareVisuals.STAR_FADE_IN_TICKS + FeatherFlareVisuals.STAR_FADE_OUT_TICKS) return;
        for (int i = 0; i < eyespotBones.length; i++) {
            Vec3 position = eyespotPositions[i];
            if (position == null || !Double.isFinite(position.x) || !Double.isFinite(position.y)
                    || !Double.isFinite(position.z)) continue;
            SylvestriaFeatherFlareRenderer.renderEyespot(entity, position, i, poses, buffers, partialTick);
        }
    }

    private Vec3 getTrailPosition(Sylvestria entity, String bone, float partialTick) {
        Vec3 position = getBoneWorldPosition(bone);
        return position == null ? null : entity.getPosition(partialTick)
                .add(position.subtract(entity.position()).scale(getRenderScale(entity)));
    }
}
