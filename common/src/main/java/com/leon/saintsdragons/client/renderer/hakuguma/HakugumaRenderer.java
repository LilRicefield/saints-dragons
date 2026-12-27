package com.leon.saintsdragons.client.renderer.hakuguma;

import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.model.hakuguma.HakugumaModel;
import com.leon.saintsdragons.client.renderer.layer.DragonEquipmentLayer;
import com.leon.saintsdragons.client.renderer.layer.hakuguma.HakugumaNightEmissiveLayer;
import com.leon.saintsdragons.client.renderer.DragonGeoEntityRenderer;
import com.leon.saintsdragons.client.renderer.vfx.HakugumaIceBurstParticles;
import com.leon.saintsdragons.client.renderer.vfx.HakugumaIceChargeRenderer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public final class HakugumaRenderer extends DragonGeoEntityRenderer<Hakuguma> {
    private static final String BREATH_BONE = "breathBone";
    private static final String[] TRACKED_BONES = {BREATH_BONE};

    public HakugumaRenderer(EntityRendererProvider.Context context) {
        super(context, new HakugumaModel());
        addRenderLayer(new HakugumaNightEmissiveLayer(this));
        addRenderLayer(new DragonEquipmentLayer<>(this, Hakuguma::hasSaddle,
                SaintsDragonsCommon.rl("textures/entity/hakuguma/hakuguma_saddle.png")));
        addRenderLayer(new DragonEquipmentLayer<>(this, Hakuguma::hasAttachedChest,
                SaintsDragonsCommon.rl("textures/entity/hakuguma/hakuguma_chest.png")));
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    protected float getBabyShadowRadius(Hakuguma dragon) {
        return 0.75F;
    }

    @Override
    protected float getAdultShadowRadius(Hakuguma dragon) {
        return 1.5F;
    }

    @Override
    protected String[] trackedBoneNames() {
        return TRACKED_BONES;
    }

    @Override
    protected void afterDragonRender(Hakuguma dragon, PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (dragon.isBaby()) return;
        Vec3 mouth = getBoneWorldPosition(BREATH_BONE);
        HakugumaIceChargeRenderer.render(dragon, mouth, poses, buffers, partialTick);
        HakugumaIceBurstParticles.render(dragon, mouth, poses, buffers, partialTick);
    }
}
