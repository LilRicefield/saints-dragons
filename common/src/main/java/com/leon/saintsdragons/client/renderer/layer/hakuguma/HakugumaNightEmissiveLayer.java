package com.leon.saintsdragons.client.renderer.layer.hakuguma;

import com.leon.saintsdragons.client.renderer.layer.NightEmissiveLayer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoRenderer;

public class HakugumaNightEmissiveLayer extends NightEmissiveLayer<Hakuguma> {
    private static final ResourceLocation EMISSIVE_TEXTURE =
            SaintsDragonsCommon.rl("textures/entity/hakuguma/hakuguma_emissive.png");

    public HakugumaNightEmissiveLayer(GeoRenderer<Hakuguma> renderer) {
        super(renderer);
    }

    @Override
    protected ResourceLocation getEmissiveTexture(Hakuguma animatable) {
        return EMISSIVE_TEXTURE;
    }
}
