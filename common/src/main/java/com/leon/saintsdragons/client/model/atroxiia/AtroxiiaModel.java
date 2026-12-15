package com.leon.saintsdragons.client.model.atroxiia;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.part.AtroxiiaPoseOffsets;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public class AtroxiiaModel extends DragonGeoModel<Atroxiia> {

    public AtroxiiaModel() {
        super("atroxiia");
    }

    @Override
    public void setCustomAnimations(Atroxiia entity, long instanceId, AnimationState<Atroxiia> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        if (DraconicCodexScreen.RENDERING_IN_GUI.get()) {
            return;
        }
        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) {
            return;
        }
        AtroxiiaPoseOffsets.apply(entity, animationState.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
