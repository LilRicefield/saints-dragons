package com.leon.saintsdragons.client.renderer.varasuchus;

import com.leon.saintsdragons.client.renderer.layer.DragonBannerLayer;
import com.leon.saintsdragons.client.model.varasuchus.VarasuchusModel;
import com.leon.saintsdragons.client.renderer.layer.varasuchus.VarasuchusNightEmissiveLayer;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorLayer;
import com.leon.saintsdragons.client.renderer.layer.DragonArmorPalette;
import com.leon.saintsdragons.client.renderer.membrane.MembraneGeoEntityRenderer;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Set;

public class VarasuchusRenderer extends MembraneGeoEntityRenderer<Varasuchus> {
    private static final ResourceLocation MEMBRANE = SaintsDragonsCommon.rl("membranes/entity/varasuchus.json");
    private final DragonArmorLayer<Varasuchus> equipment = new DragonArmorLayer<>(this, "varasuchus",
            DragonArmorPalette.VARASUCHUS, Set.of("saddle", "saddle2"),
            Set.of("rightfrontthighArmor", "rightfrontlegArmor", "leftfrontlegArmor", "leftfrontthighArmor",
                    "headControllerArmor", "neck3ControllerArmor", "neck1ControllerArmor", "bodypartArmor", "body1Armor"));

    public VarasuchusRenderer(EntityRendererProvider.Context context) {
        super(context, new VarasuchusModel());
        addRenderLayer(equipment);
        this.addRenderLayer(new VarasuchusNightEmissiveLayer(this));
        addRenderLayer(new DragonBannerLayer<>(this, context));
    }

    @Override
    public void renderCubesOfBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, int packedLight,
                                  int packedOverlay, float red, float green, float blue, float alpha) {
        if (equipment.drawsBone(bone.getName())) {
            super.renderCubesOfBone(poses, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }

    @Override
    protected ResourceLocation getMembraneResource(Varasuchus entity) {
        return entity.isBaby() ? null : MEMBRANE;
    }

    @Override
    protected boolean drawsMembraneInLayers() {
        return false;
    }

    @Override
    protected float getBabyShadowRadius(Varasuchus entity) {
        return 1.5F;
    }

    @Override
    protected float getAdultShadowRadius(Varasuchus entity) {
        return 2.5f;
    }
}
