package com.leon.saintsdragons.client.model.sylvestria;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper.WeightedBoneChain;
import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class SylvestriaModel extends DragonGeoModel<Sylvestria> {
    private static final WeightedBoneChain NECK = WeightedBoneChain.of(
            new String[] {"neck1Controller", "headController"}, 0.35F, 0.65F);
    private static final WeightedBoneChain TAIL = WeightedBoneChain.of(
            new String[] {"tail1", "tail2", "tail3"}, 0.35F, 0.65F, 0.95F);
    private static final float LOOK_YAW_LIMIT_DEGREES = 60.0F;
    private static final float LOOK_PITCH_LIMIT_DEGREES = 40.0F;
    private static final float NECK_TURN_LIMIT_DEGREES = 25.0F;
    private static final float TAIL_DRAG_LIMIT_DEGREES = 30.0F;

    public SylvestriaModel() {
        super("sylvestria", false);
    }

    @Override
    protected ResourceLocation getAdultTexture(Sylvestria entity) {
        return maleTexture;
    }

    @Override
    protected ResourceLocation getBabyTexture(Sylvestria entity) {
        return maleTexture;
    }

    @Override
    public void setCustomAnimations(Sylvestria entity, long instanceId, AnimationState<Sylvestria> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (entity.isDeadOrDying() || entity.isDying() || EntityPreviewRenderContext.isRendering()) {
            return;
        }
        float partialTick = state.getPartialTick();
        EntityModelData modelData = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData != null && !entity.isVehicle() && !entity.isInWaterOrBubble()) {
            float yaw = Mth.clamp(modelData.netHeadYaw(), -LOOK_YAW_LIMIT_DEGREES, LOOK_YAW_LIMIT_DEGREES);
            float pitch = Mth.clamp(modelData.headPitch(), -LOOK_PITCH_LIMIT_DEGREES, LOOK_PITCH_LIMIT_DEGREES);
            if (entity.isAerial()) {
                pitch *= 0.5F;
            }
            DragonModelPoseHelper.applyWeightedNeckFollow(this, entity, NECK,
                    pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD);
        }
        if (!entity.isStayOrSitMuted()) {
            if (!entity.isAerial()) {
                DragonModelPoseHelper.applyGroundNeckTurn(this, entity, partialTick, NECK, NECK_TURN_LIMIT_DEGREES);
            } else if (entity.isVehicle()) {
                float lean = Mth.clamp(-entity.getBankAngleDegrees(partialTick) / 45.0F, -1.0F, 1.0F);
                DragonModelPoseHelper.applyWeightedRotationY(this, NECK, lean * NECK_TURN_LIMIT_DEGREES * Mth.DEG_TO_RAD);
            }
        }
        DragonModelPoseHelper.applyTailDrag(this, entity, partialTick, TAIL, TAIL_DRAG_LIMIT_DEGREES);
        if (!entity.isAerial()) {
            return;
        }
        getBone("root").ifPresent(bone -> bone.setRotX(bone.getRotX()
                + Mth.clamp(entity.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI)));
        getBone("body").ifPresent(bone -> bone.setRotZ(bone.getRotZ()
                - entity.getBankAngleDegrees(partialTick) * Mth.DEG_TO_RAD + entity.getSmoothedRoll(partialTick)));
    }
}
