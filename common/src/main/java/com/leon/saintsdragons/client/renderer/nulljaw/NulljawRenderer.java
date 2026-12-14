package com.leon.saintsdragons.client.renderer.nulljaw;

import com.leon.saintsdragons.client.renderer.layer.NightEmissiveLayer;
import com.leon.saintsdragons.client.model.nulljaw.NulljawModel;
import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.server.entity.dragons.nulljaw.Nulljaw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

@Environment(EnvType.CLIENT)
public final class NulljawRenderer extends DragonGeoEntityRenderer<Nulljaw> {
    public NulljawRenderer(EntityRendererProvider.Context context) {
        super(context, new NulljawModel());
        addRenderLayer(new NightEmissiveLayer<>(this));
        this.shadowRadius = 1.3F;
    }

    @Override
    protected float getBabyShadowRadius(Nulljaw entity) {
        return 0.75F;
    }

    @Override
    protected float getAdultShadowRadius(Nulljaw entity) {
        return 1.3F;
    }
}
