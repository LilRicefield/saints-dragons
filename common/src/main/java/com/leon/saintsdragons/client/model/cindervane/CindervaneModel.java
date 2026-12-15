package com.leon.saintsdragons.client.model.cindervane;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.part.CindervanePoseOffsets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public class CindervaneModel extends DragonGeoModel<Cindervane> {
    private static final ResourceLocation ALBINO_TEXTURE = SaintsDragonsCommon.rl("textures/entity/cindervane/cindervane_albino.png");
    private static final ResourceLocation ALBINO_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/cindervane/cindervane_albino_female.png");
    private static final ResourceLocation PIEBALD_TEXTURE = SaintsDragonsCommon.rl("textures/entity/cindervane/cindervane_piebald.png");
    private static final ResourceLocation PIEBALD_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/cindervane/cindervane_piebald_female.png");

    public CindervaneModel() {
        super("cindervane");
    }

    @Override
    public void setCustomAnimations(Cindervane entity, long instanceId, AnimationState<Cindervane> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        if (DraconicCodexScreen.RENDERING_IN_GUI.get()) {
            return;
        }
        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;
        CindervanePoseOffsets.apply(entity, animationState.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }

    @Override
    protected ResourceLocation getAdultTexture(Cindervane entity) {
        if (entity.isPiebaldVariant()) {
            return entity.isFemale() ? PIEBALD_FEMALE_TEXTURE : PIEBALD_TEXTURE;
        }
        if (entity.hasCustomTextureVariant()) {
            return super.getAdultTexture(entity);
        }
        if (entity.getTextureVariant() == Cindervane.VARIANT_ALBINO) {
            return entity.isFemale() ? ALBINO_FEMALE_TEXTURE : ALBINO_TEXTURE;
        }
        return super.getAdultTexture(entity);
    }
}
