package com.leon.saintsdragons.client.model.volitans;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.part.VolitansPoseOffsets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public class VolitansModel extends DragonGeoModel<Volitans> {
    private static final ResourceLocation BLOODSHOT_TEXTURE = SaintsDragonsCommon.rl("textures/entity/volitans/volitans_bloodshot.png");
    private static final ResourceLocation BLOODSHOT_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/volitans/volitans_bloodshot_female.png");

    public VolitansModel() {
        super("volitans");
    }

    @Override
    protected ResourceLocation getAdultTexture(Volitans entity) {
        if (entity.hasCustomTextureVariant()) {
            return super.getAdultTexture(entity);
        }
        boolean bloodshot = entity.getTextureVariant() == Volitans.VARIANT_BLOODSHOT;
        if (entity.isFemale()) {
            return bloodshot ? BLOODSHOT_FEMALE_TEXTURE : femaleTexture;
        }
        return bloodshot ? BLOODSHOT_TEXTURE : maleTexture;
    }

    @Override
    public void setCustomAnimations(Volitans entity, long instanceId, AnimationState<Volitans> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        if (DraconicCodexScreen.RENDERING_IN_GUI.get()) {
            return;
        }

        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;
        VolitansPoseOffsets.apply(entity, animationState.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
