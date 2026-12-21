package com.leon.saintsdragons.client.renderer.stegonaut;

import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.renderer.layer.NightEmissiveLayer;
import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.client.model.stegonaut.StegonautModel;
import com.leon.saintsdragons.client.renderer.layer.DragonEquipmentLayer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class StegonautRenderer extends DragonGeoEntityRenderer<Stegonaut> {
    public StegonautRenderer(EntityRendererProvider.Context context) {
        super(context, new StegonautModel());
        addRenderLayer(new NightEmissiveLayer<>(this));
        this.addRenderLayer(new DragonEquipmentLayer<>(
                this,
                Stegonaut::hasSaddle,
                SaintsDragonsCommon.rl("textures/entity/stegonaut/stegonaut_saddle_layer.png")
        ));
        this.addRenderLayer(new DragonEquipmentLayer<>(
                this,
                Stegonaut::hasStegonautChest,
                SaintsDragonsCommon.rl("textures/entity/stegonaut/stegonaut_chest_layer.png")
        ));
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    protected float getBabyShadowRadius(Stegonaut entity) {
        return 1.0F;
    }

    @Override
    protected float getAdultShadowRadius(Stegonaut entity) {
        return 2.25f;
    }
}
