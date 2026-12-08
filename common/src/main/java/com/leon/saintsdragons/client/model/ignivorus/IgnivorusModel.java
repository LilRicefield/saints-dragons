package com.leon.saintsdragons.client.model.ignivorus;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.part.IgnivorusPoseOffsets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public class IgnivorusModel extends DragonGeoModel<Ignivorus> {
    public IgnivorusModel() {
        super("ignivorus");
    }

    private static final ResourceLocation CRIMSON_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/crimson_ignivorus.png");
    private static final ResourceLocation CRIMSON_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/crimson_ignivorus_female.png");
    private static final ResourceLocation ZERO_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/zero_ignivorus.png");
    private static final ResourceLocation ZERO_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/zero_ignivorus_female.png");
    private static final ResourceLocation IVORY_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/ivory_ignivorus.png");
    private static final ResourceLocation IVORY_FEMALE_TEXTURE = SaintsDragonsCommon.rl("textures/entity/ignivorus/ivory_ignivorus_female.png");

    @Override
    protected ResourceLocation getAdultTexture(Ignivorus entity) {
        if (entity.hasCustomTextureVariant()) {
            return super.getAdultTexture(entity);
        }
        if (entity.getTextureVariant() == Ignivorus.VARIANT_CRIMSON) {
            return entity.isFemale() ? CRIMSON_FEMALE_TEXTURE : CRIMSON_TEXTURE;
        }
        if (entity.getTextureVariant() == Ignivorus.VARIANT_ZERO) {
            return entity.isFemale() ? ZERO_FEMALE_TEXTURE : ZERO_TEXTURE;
        }
        if (entity.getTextureVariant() == Ignivorus.VARIANT_IVORY) {
            return entity.isFemale() ? IVORY_FEMALE_TEXTURE : IVORY_TEXTURE;
        }
        return super.getAdultTexture(entity);
    }

    @Override
    public void setCustomAnimations(Ignivorus entity, long instanceId, AnimationState<Ignivorus> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        if (DraconicCodexScreen.RENDERING_IN_GUI.get()) {
            return;
        }
        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;

        float partialTick = animationState.getPartialTick();
        if (entity.getSkyfallElapsedTicks(partialTick) >= 0.0F) {
            return;
        }

        if (entity.isAlive()) {
            if (entity.isDeadOrDying()){
                return;
            }
            IgnivorusPoseOffsets.apply(entity, partialTick,
                    modelData.headPitch(), modelData.netHeadYaw(),
                    DragonModelPoseHelper.poseEditor(this));
        }
    }

}
