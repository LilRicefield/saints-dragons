package com.leon.saintsdragons.client.model.sylvestria;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper.WeightedBoneChain;
import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class SylvestriaModel extends DragonGeoModel<Sylvestria> {
    private static final WeightedBoneChain NECK = WeightedBoneChain.of(
            new String[] {"neck1Controller", "headController"}, 0.65F, 0.65F);
    private static final WeightedBoneChain BABY_NECK = WeightedBoneChain.of(
            new String[] {"headController"}, 1.0F);
    private static final WeightedBoneChain TAIL = WeightedBoneChain.of(
            new String[] {"tail1", "tail2", "tail3"}, 0.35F, 0.65F, 0.95F);
    private static final String[] MALE_HORNS = {"left_male_horn", "right_male_horn"};
    private static final String[] FEMALE_HORNS = {"lefthorn", "righthorn"};
    private static final String[] BABY_MALE_HORNS = {"male_horn_left", "male_horn_right"};
    private static final String[] BABY_FEMALE_HORNS = {"female_horn_left", "female_horn_right"};
    private static final ResourceLocation[] MALE_HARVEST_TEXTURES = {
            null,
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_horn_male.png"),
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_moss_male.png"),
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_moss_no_horn_male.png")
    };
    private static final ResourceLocation[] FEMALE_HARVEST_TEXTURES = {
            null,
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_horn_female.png"),
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_moss_female.png"),
            SaintsDragonsCommon.rl("textures/entity/sylvestria/sylvestria_no_moss_no_horn_female.png")
    };
    private static final float LOOK_YAW_LIMIT_DEGREES = 60.0F;
    private static final float LOOK_PITCH_LIMIT_DEGREES = 40.0F;
    private static final float NECK_TURN_LIMIT_DEGREES = 25.0F;
    private static final float TAIL_DRAG_LIMIT_DEGREES = 30.0F;

    public SylvestriaModel() {
        super("sylvestria");
    }

    public static @Nullable ResourceLocation harvestTexture(boolean female, boolean horns, boolean moss) {
        int state = (horns ? 0 : 1) | (moss ? 0 : 2);
        return (female ? FEMALE_HARVEST_TEXTURES : MALE_HARVEST_TEXTURES)[state];
    }

    @Override
    protected ResourceLocation getAdultTexture(Sylvestria entity) {
        ResourceLocation harvested = harvestTexture(entity.isFemale(), entity.hasHorns(), entity.hasMoss());
        return harvested != null ? harvested : super.getAdultTexture(entity);
    }

    @Override
    public void setCustomAnimations(Sylvestria entity, long instanceId, AnimationState<Sylvestria> state) {
        super.setCustomAnimations(entity, instanceId, state);
        boolean female = entity.isFemale();
        String[] maleHorns = entity.isBaby() ? BABY_MALE_HORNS : MALE_HORNS;
        String[] femaleHorns = entity.isBaby() ? BABY_FEMALE_HORNS : FEMALE_HORNS;
        for (String horn : maleHorns) {
            getBone(horn).ifPresent(bone -> bone.setHidden(female || !entity.hasHorns()));
        }
        for (String horn : femaleHorns) {
            getBone(horn).ifPresent(bone -> bone.setHidden(!female || !entity.hasHorns()));
        }
        if (entity.isDeadOrDying() || entity.isDying() || EntityPreviewRenderContext.isRendering()) {
            return;
        }
        float partialTick = state.getPartialTick();
        WeightedBoneChain neck = entity.isBaby() ? BABY_NECK : NECK;
        EntityModelData modelData = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData != null && !entity.isVehicle() && !entity.isInWaterOrBubble()) {
            float yaw = Mth.clamp(modelData.netHeadYaw(), -LOOK_YAW_LIMIT_DEGREES, LOOK_YAW_LIMIT_DEGREES);
            float pitch = Mth.clamp(modelData.headPitch(), -LOOK_PITCH_LIMIT_DEGREES, LOOK_PITCH_LIMIT_DEGREES);
            if (entity.isAerial()) {
                pitch *= 0.5F;
            }
            DragonModelPoseHelper.applyWeightedNeckFollow(this, entity, partialTick, neck,
                    pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD);
        }
        if (!entity.isStayOrSitMuted()) {
            if (!entity.isAerial()) {
                DragonModelPoseHelper.applyGroundNeckTurn(this, entity, partialTick, neck, NECK_TURN_LIMIT_DEGREES);
            } else if (entity.isVehicle()) {
                float lean = Mth.clamp(-entity.getBankAngleDegrees(partialTick) / 45.0F, -1.0F, 1.0F);
                DragonModelPoseHelper.applyWeightedRotationY(this, neck, lean * NECK_TURN_LIMIT_DEGREES * Mth.DEG_TO_RAD);
            }
        }
        if (!entity.isBaby()) {
            DragonModelPoseHelper.applyTailDrag(this, entity, partialTick, TAIL, TAIL_DRAG_LIMIT_DEGREES);
        }
        if (entity.isBaby() || !entity.isAerial()) {
            return;
        }
        getBone("root").ifPresent(bone -> bone.setRotX(bone.getRotX()
                + Mth.clamp(entity.getFlightPitchRadians(partialTick), -Mth.HALF_PI, Mth.HALF_PI)));
        getBone("body").ifPresent(bone -> bone.setRotZ(bone.getRotZ()
                - entity.getBankAngleDegrees(partialTick) * Mth.DEG_TO_RAD + entity.getSmoothedRoll(partialTick)));
    }
}
