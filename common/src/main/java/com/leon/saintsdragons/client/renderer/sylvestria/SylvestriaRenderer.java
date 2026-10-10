package com.leon.saintsdragons.client.renderer.sylvestria;

import com.leon.saintsdragons.client.model.sylvestria.SylvestriaModel;
import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

@Environment(EnvType.CLIENT)
public final class SylvestriaRenderer extends DragonGeoEntityRenderer<Sylvestria> {
    public SylvestriaRenderer(EntityRendererProvider.Context context) {
        super(context, new SylvestriaModel());
        shadowRadius = 1.5F;
    }

    @Override
    protected float getBabyShadowRadius(Sylvestria entity) {
        return 1.5F * entity.getModelScale();
    }

    @Override
    protected float getAdultShadowRadius(Sylvestria entity) {
        return 1.5F * entity.getModelScale();
    }
}
