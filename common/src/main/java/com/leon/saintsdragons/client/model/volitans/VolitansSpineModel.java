package com.leon.saintsdragons.client.model.volitans;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;

public class VolitansSpineModel<T extends GeoEntity> extends GeoModel<T> {
    private static final ResourceLocation MODEL =
            SaintsDragonsCommon.rl("geo/objects/volitans/volitans_spine.geo.json");
    private static final ResourceLocation TEXTURE =
            SaintsDragonsCommon.rl("textures/objects/volitans/volitans_spine.png");
    private static final ResourceLocation ANIMATION =
            SaintsDragonsCommon.rl("animations/objects/volitans/volitans_spine.animation.json");

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return ANIMATION;
    }
}
