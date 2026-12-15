package com.leon.saintsdragons.client.model.hakuguma;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.part.HakugumaPoseOffsets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class HakugumaModel extends DragonGeoModel<Hakuguma> {
    public HakugumaModel() {
        super("hakuguma");
    }

    @Override
    protected ResourceLocation getBabyTexture(Hakuguma dragon) {
        return babyMaleTexture;
    }

    @Override
    public void setCustomAnimations(Hakuguma dragon, long instanceId, AnimationState<Hakuguma> state) {
        super.setCustomAnimations(dragon, instanceId, state);
        if (DraconicCodexScreen.RENDERING_IN_GUI.get() || !dragon.isAlive() || dragon.isDeadOrDying()) {
            return;
        }

        EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (look == null) return;
        HakugumaPoseOffsets.apply(dragon, state.getPartialTick(), look.headPitch(), look.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
