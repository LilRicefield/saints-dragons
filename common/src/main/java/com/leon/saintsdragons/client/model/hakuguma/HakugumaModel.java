package com.leon.saintsdragons.client.model.hakuguma;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper.WeightedBoneChain;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public final class HakugumaModel extends DragonGeoModel<Hakuguma> {
    private static final WeightedBoneChain NECK = WeightedBoneChain.of(
            new String[] {"neck1Controller", "neck2Controller", "headController"},
            0.20F, 0.30F, 0.50F);
    private static final WeightedBoneChain TAIL = WeightedBoneChain.of(
            new String[] {"tail1", "tail2", "tail3", "tail4", "tail5"},
            0.25F, 0.35F, 0.50F, 0.65F, 0.80F);

    private static final WeightedBoneChain BABY_NECK = WeightedBoneChain.of(
            new String[] {"neck1Controller", "headController"},
            0.35F, 0.65F);
    private static final WeightedBoneChain BABY_TAIL = WeightedBoneChain.of(
            new String[] {"tail1", "tail2", "tail4"},
            0.25F, 0.50F, 0.80F);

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

        WeightedBoneChain neck = dragon.isBaby() ? BABY_NECK : NECK;
        WeightedBoneChain tail = dragon.isBaby() ? BABY_TAIL : TAIL;
        if (!dragon.isVehicle() && !dragon.isInWaterOrBubble()) {
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (look != null) {
                DragonModelPoseHelper.applyWeightedNeckFollow(this, dragon, state.getPartialTick(), neck,
                        look.headPitch() * Mth.DEG_TO_RAD, look.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }

        float partialTick = state.getPartialTick();
        DragonModelPoseHelper.applyGroundNeckTurn(this, dragon, partialTick, neck, 25.0D);
        DragonModelPoseHelper.applyTailDrag(this, dragon, partialTick, tail, 30.0D);
    }
}
