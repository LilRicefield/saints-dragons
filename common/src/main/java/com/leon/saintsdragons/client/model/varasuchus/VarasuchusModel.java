package com.leon.saintsdragons.client.model.varasuchus;

import com.leon.saintsdragons.client.model.DragonGeoModel;
import com.leon.saintsdragons.client.model.DragonModelPoseHelper;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.part.VarasuchusPoseOffsets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

public class VarasuchusModel extends DragonGeoModel<Varasuchus> {
    private static final ResourceLocation VOID_KISSED_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/varasuchus/varasuchus_void_kissed.png");
    private static final ResourceLocation VOID_KISSED_FEMALE_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/varasuchus/varasuchus_void_kissed_female.png");
    private static final ResourceLocation BABY_VOID_KISSED_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/varasuchus/baby_varasuchus_void_kissed.png");
    private static final ResourceLocation BABY_VOID_KISSED_FEMALE_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/varasuchus/baby_varasuchus_void_kissed_female.png");
    public VarasuchusModel() {
        super("varasuchus");
    }

    @Override
    protected ResourceLocation getAdultTexture(Varasuchus entity) {
        if (Varasuchus.VOID_KISSED_VARIANT_ID.equals(entity.getTextureVariantId())) {
            return entity.isFemale() ? VOID_KISSED_FEMALE_TEXTURE : VOID_KISSED_TEXTURE;
        }
        return super.getAdultTexture(entity);
    }

    @Override
    protected ResourceLocation getBabyTexture(Varasuchus entity) {
        if (Varasuchus.VOID_KISSED_VARIANT_ID.equals(entity.getCodexTextureVariantId())) {
            return entity.isFemale() ? BABY_VOID_KISSED_FEMALE_TEXTURE : BABY_VOID_KISSED_TEXTURE;
        }
        return super.getBabyTexture(entity);
    }

    @Override
    public void setCustomAnimations(Varasuchus entity, long instanceId, AnimationState<Varasuchus> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);
        if (DraconicCodexScreen.RENDERING_IN_GUI.get()) {
            return;
        }
        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;
        VarasuchusPoseOffsets.apply(entity, animationState.getPartialTick(), modelData.headPitch(), modelData.netHeadYaw(),
                DragonModelPoseHelper.poseEditor(this));
    }
}
