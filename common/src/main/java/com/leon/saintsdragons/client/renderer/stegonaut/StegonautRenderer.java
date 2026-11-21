package com.leon.saintsdragons.client.renderer.stegonaut;

import com.leon.saintsdragons.client.renderer.layer.NightEmissiveLayer;
import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.client.model.stegonaut.StegonautModel;
import com.leon.saintsdragons.client.renderer.layer.DragonEquipmentLayer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class StegonautRenderer extends DragonGeoEntityRenderer<Stegonaut> {
    private static final String PASSENGER_BONE = "passengerBone";
    private static final float PASSENGER_X = 0.0f;
    private static final float PASSENGER_Y = -3.0f;
    private static final float PASSENGER_Z = 0.0f;
    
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
    }

    @Override
    protected float getBabyShadowRadius(Stegonaut entity) {
        return 1.0F;
    }

    @Override
    protected float getAdultShadowRadius(Stegonaut entity) {
        return 2.25f;
    }

    @Override
    protected String[] trackedBoneNames() {
        return new String[] {PASSENGER_BONE};
    }

    @Override
    protected LocatorSpec[] locatorSpecs(Stegonaut entity) {
        return new LocatorSpec[] {
                new LocatorSpec(PASSENGER_BONE, PASSENGER_X, PASSENGER_Y, PASSENGER_Z, "passengerLocator")
        };
    }
}
