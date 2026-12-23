package com.leon.saintsdragons.client.model.sylvestria;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.part.SylvestriaPoseOffsets;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class SylvestriaModel extends DragonGeoModel<Sylvestria> {
    private static final String[] MALE_HORNS = {"left_male_horn", "right_male_horn"};
    private static final String[] FEMALE_HORNS = {"lefthorn", "righthorn"};
    private static final String[] BABY_MALE_HORNS = {"male_horn_left", "male_horn_right"};
    private static final String[] BABY_FEMALE_HORNS = {"female_horn_left", "female_horn_right"};
    private static final String FOLIAGE = "foliage_layer";
    private CoreGeoBone[] foliageBones = new CoreGeoBone[0];
    private BakedGeoModel foliageModel;

    public SylvestriaModel() {
        super("sylvestria");
    }

    private void setFoliageHidden(boolean hidden) {
        BakedGeoModel baked = getBakedModel(model);
        if (foliageModel != baked) {
            foliageModel = baked;
            foliageBones = getAnimationProcessor().getRegisteredBones().stream()
                    .filter(bone -> bone.getName().contains(FOLIAGE))
                    .toArray(CoreGeoBone[]::new);
        }
        for (CoreGeoBone bone : foliageBones) {
            bone.setHidden(hidden);
        }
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
        if (!entity.isBaby()) {
            setFoliageHidden(!entity.hasMoss());
        }
        if (entity.isDeadOrDying() || entity.isDying() || EntityPreviewRenderContext.isRendering()) {
            return;
        }
        EntityModelData modelData = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;
        SylvestriaPoseOffsets.apply(entity, state.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
