package com.leon.saintsdragons.client.model.sylvestria;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.part.SylvestriaPoseOffsets;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class SylvestriaModel extends DragonGeoModel<Sylvestria> {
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
        EntityModelData modelData = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;
        SylvestriaPoseOffsets.apply(entity, state.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
