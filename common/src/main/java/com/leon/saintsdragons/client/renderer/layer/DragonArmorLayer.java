package com.leon.saintsdragons.client.renderer.layer;

import com.leon.saintsdragons.client.renderer.PaintedFaces;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.interfaces.DragonArmorCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSaddleCarrier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

import java.util.Set;

public final class DragonArmorLayer<T extends DragonEntity & DragonArmorCarrier & DragonSaddleCarrier>
        extends DragonRepaintLayer<T> {
    private enum Pass { BODY, SADDLE, ARMOR }

    private final ResourceLocation saddle;
    private final DragonArmorTextures textures;
    private final DragonArmorPalette palette;
    private final Set<String> saddleBones;
    private final Set<String> armorBones;
    private final Set<String> armorOverlayBones;
    private Pass pass = Pass.BODY;

    public DragonArmorLayer(GeoRenderer<T> renderer, String species, DragonArmorPalette palette,
                            Set<String> saddleBones, Set<String> armorBones) {
        this(renderer, species, palette, saddleBones, armorBones, Set.of());
    }

    public DragonArmorLayer(GeoRenderer<T> renderer, String species, DragonArmorPalette palette,
                            Set<String> saddleBones, Set<String> armorBones, Set<String> armorOverlayBones) {
        super(renderer);
        this.saddle = SaintsDragonsCommon.rl("textures/entity/" + species + "/" + species + "_saddle.png");
        this.textures = new DragonArmorTextures(species, palette);
        this.palette = palette;
        this.saddleBones = saddleBones;
        this.armorBones = armorBones;
        this.armorOverlayBones = armorOverlayBones;
    }

    // Filter cubes only. Equipment bones can have children belonging to another pass.
    @Override
    public boolean drawsBone(String bone) {
        return switch (pass) {
            case BODY -> !saddleBones.contains(bone) && !armorBones.contains(bone);
            case SADDLE -> saddleBones.contains(bone);
            // Painted details reuse existing geometry without changing its body or saddle visibility.
            case ARMOR -> armorBones.contains(bone) || armorOverlayBones.contains(bone);
        };
    }

    @Override
    public void render(PoseStack poses, T dragon, BakedGeoModel model, RenderType type,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (dragon.isBaby()) return;
        Pass previous = pass;
        try {
            if (dragon.hasSaddle()) {
                pass = Pass.SADDLE;
                repaint(paintedFaces(model, saddle), RenderType.entityCutoutNoCull(saddle), poses, dragon, model,
                        buffers, partialTick, light, 0xffffff, 1.0F);
            }
            var armor = dragon.getDragonArmor();
            if (armor.isEmpty()) return;
            pass = Pass.ARMOR;
            PaintedFaces faces = paintedFaces(model, textures.original);
            int dye = DragonArmorPalette.dyeColor(armor);
            if (palette.usesPaintedColors(dye)) {
                repaint(faces, RenderType.entityCutoutNoCull(textures.original), poses, dragon, model,
                        buffers, partialTick, light, 0xffffff, 1.0F);
                return;
            }
            textures.ensureLoaded();
            repaint(faces, RenderType.entityCutoutNoCull(textures.fixedColors), poses, dragon, model,
                    buffers, partialTick, light, 0xffffff, 1.0F);
            for (int shade = 0; shade < palette.shadeCount(); shade++) {
                repaint(faces, RenderType.entityCutoutNoCull(textures.shadeMasks.get(shade)), poses, dragon, model,
                        buffers, partialTick, light, palette.color(shade, dye), 1.0F);
            }
        } finally {
            pass = previous;
        }
    }
}
