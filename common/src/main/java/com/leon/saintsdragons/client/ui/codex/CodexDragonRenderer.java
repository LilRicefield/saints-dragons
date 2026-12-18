package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.client.model.sylvestria.SylvestriaModel;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonGender;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.variant.SaintsDragonVariantRegistry;
import com.leon.saintsdragons.util.version.Ids;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CodexDragonRenderer {
    private static final int IGNIVORUS_SCALE = 8;
    private static final int RAEVYX_SCALE = 13;
    private static final int ATROXIIA_SCALE = 13;
    private static final int VOLITANS_SCALE = 13;
    private static final int VARASUCHUS_SCALE = 15;
    private static final int CINDERVANE_SCALE = 12;
    private static final int STEGONAUT_SCALE = 23;
    private static final int SYLVESTRIA_SCALE = 25;
    private static final int SYLVESTRIA_OFFSET_X = 0;
    private static final int SYLVESTRIA_OFFSET_Y = -10;
    private static final int SYLVESTRIA_BABY_SCALE_ADJUSTMENT = 30;
    private static final int SYLVESTRIA_BABY_OFFSET_X = 0;
    private static final int SYLVESTRIA_BABY_OFFSET_Y = 0;
    private static final int IGNIVORUS_OFFSET_X = 0;
    private static final int IGNIVORUS_OFFSET_Y = 0;
    private static final int IGNIVORUS_BABY_SCALE_ADJUSTMENT = 30;
    private static final int IGNIVORUS_BABY_OFFSET_X = 0;
    private static final int IGNIVORUS_BABY_OFFSET_Y = -20;
    private static final int RAEVYX_OFFSET_X = 0;
    private static final int RAEVYX_OFFSET_Y = -5;
    private static final int RAEVYX_BABY_SCALE_ADJUSTMENT = 30;
    private static final int RAEVYX_BABY_OFFSET_X = 0;
    private static final int RAEVYX_BABY_OFFSET_Y = -20;
    private static final int ATROXIIA_OFFSET_X = 0;
    private static final int ATROXIIA_OFFSET_Y = 0;
    private static final int ATROXIIA_BABY_SCALE_ADJUSTMENT = 30;
    private static final int ATROXIIA_BABY_OFFSET_X = 0;
    private static final int ATROXIIA_BABY_OFFSET_Y = -30;
    private static final int VOLITANS_OFFSET_X = 0;
    private static final int VOLITANS_OFFSET_Y = -5;
    private static final int VOLITANS_BABY_SCALE_ADJUSTMENT = 30;
    private static final int VOLITANS_BABY_OFFSET_X = 0;
    private static final int VOLITANS_BABY_OFFSET_Y = -5;
    private static final int VARASUCHUS_OFFSET_X = 0;
    private static final int VARASUCHUS_OFFSET_Y = -10;
    private static final int VARASUCHUS_BABY_SCALE_ADJUSTMENT = 30;
    private static final int VARASUCHUS_BABY_OFFSET_X = 0;
    private static final int VARASUCHUS_BABY_OFFSET_Y = -10;
    private static final int CINDERVANE_OFFSET_X = 0;
    private static final int CINDERVANE_OFFSET_Y = -15;
    private static final int CINDERVANE_BABY_SCALE_ADJUSTMENT = 30;
    private static final int CINDERVANE_BABY_OFFSET_X = 0;
    private static final int CINDERVANE_BABY_OFFSET_Y = 0;
    private static final int STEGONAUT_OFFSET_X = 0;
    private static final int STEGONAUT_OFFSET_Y = -15;
    private static final int STEGONAUT_BABY_SCALE_ADJUSTMENT = 30;
    private static final int STEGONAUT_BABY_OFFSET_X = 0;
    private static final int STEGONAUT_BABY_OFFSET_Y = -10;
    private static final int HAKUGUMA_SCALE = 23;
    private static final int HAKUGUMA_OFFSET_X = 0;
    private static final int HAKUGUMA_OFFSET_Y = -15;
    private static final int NULLJAW_SCALE = 30;
    private static final int NULLJAW_OFFSET_X = 0;
    private static final int NULLJAW_OFFSET_Y = 0;
    private static final int NULLJAW_BABY_SCALE_ADJUSTMENT = 30;
    private static final int NULLJAW_BABY_OFFSET_X = 0;
    private static final int NULLJAW_BABY_OFFSET_Y = -30;
    private static final Map<String, PortraitDefinition> PORTRAIT_DEFINITIONS = Map.of(
            "ignivorus", portraitDefinition("ignivorus", IGNIVORUS_SCALE, IGNIVORUS_OFFSET_X, IGNIVORUS_OFFSET_Y,
                    IGNIVORUS_BABY_SCALE_ADJUSTMENT, IGNIVORUS_BABY_OFFSET_X, IGNIVORUS_BABY_OFFSET_Y),
            "raevyx", portraitDefinition("raevyx", RAEVYX_SCALE, RAEVYX_OFFSET_X, RAEVYX_OFFSET_Y,
                    RAEVYX_BABY_SCALE_ADJUSTMENT, RAEVYX_BABY_OFFSET_X, RAEVYX_BABY_OFFSET_Y),
            "atroxiia", portraitDefinition("atroxiia", ATROXIIA_SCALE, ATROXIIA_OFFSET_X, ATROXIIA_OFFSET_Y,
                    ATROXIIA_BABY_SCALE_ADJUSTMENT, ATROXIIA_BABY_OFFSET_X, ATROXIIA_BABY_OFFSET_Y),
            "volitans", portraitDefinition("volitans", VOLITANS_SCALE, VOLITANS_OFFSET_X, VOLITANS_OFFSET_Y,
                    VOLITANS_BABY_SCALE_ADJUSTMENT, VOLITANS_BABY_OFFSET_X, VOLITANS_BABY_OFFSET_Y),
            "varasuchus", portraitDefinition("varasuchus", VARASUCHUS_SCALE, VARASUCHUS_OFFSET_X, VARASUCHUS_OFFSET_Y,
                    VARASUCHUS_BABY_SCALE_ADJUSTMENT, VARASUCHUS_BABY_OFFSET_X, VARASUCHUS_BABY_OFFSET_Y),
            "cindervane", portraitDefinition("cindervane", CINDERVANE_SCALE, CINDERVANE_OFFSET_X, CINDERVANE_OFFSET_Y,
                    CINDERVANE_BABY_SCALE_ADJUSTMENT, CINDERVANE_BABY_OFFSET_X, CINDERVANE_BABY_OFFSET_Y),
            "stegonaut", portraitDefinition("stegonaut", STEGONAUT_SCALE, STEGONAUT_OFFSET_X, STEGONAUT_OFFSET_Y,
                    STEGONAUT_BABY_SCALE_ADJUSTMENT, STEGONAUT_BABY_OFFSET_X, STEGONAUT_BABY_OFFSET_Y),
            "nulljaw", portraitDefinition("nulljaw", NULLJAW_SCALE, NULLJAW_OFFSET_X, NULLJAW_OFFSET_Y,
                    NULLJAW_BABY_SCALE_ADJUSTMENT, NULLJAW_BABY_OFFSET_X, NULLJAW_BABY_OFFSET_Y),
            "hakuguma", portraitDefinition("hakuguma", false, HAKUGUMA_SCALE, HAKUGUMA_OFFSET_X, HAKUGUMA_OFFSET_Y,
                    0, 0, 0),
            "sylvestria", new PortraitDefinition(SaintsDragonsCommon.rl("sylvestria"),
                    SaintsDragonsCommon.rl("geo/entity/sylvestria/sylvestria_baked.geo.json"),
                    SaintsDragonsCommon.rl("geo/entity/sylvestria/baby_sylvestria.geo.json"),
                    true, SYLVESTRIA_SCALE, SYLVESTRIA_OFFSET_X,
                    SYLVESTRIA_OFFSET_Y, SYLVESTRIA_BABY_SCALE_ADJUSTMENT, SYLVESTRIA_BABY_OFFSET_X,
                    SYLVESTRIA_BABY_OFFSET_Y)
    );
    private final CodexStaticPortraitRenderer staticPortraitRenderer = new CodexStaticPortraitRenderer();
    private final Map<UUID, CodexStaticPortraitRenderer.Portrait> staticPortraits = new HashMap<>();
    private final Map<UUID, StandIn> standIns = new HashMap<>();

    public void drawDragonPortrait(GuiGraphics guiGraphics, Minecraft minecraft, CodexDragonEntry selected,
                                   int leftPos, int topPos, int mouseX, int mouseY) {
        if (minecraft == null || minecraft.level == null || selected == null || selected.entityId() == null) {
            return;
        }

        DragonEntity dragon = findDragonEntity(minecraft, selected.entityId());
        if (dragon == null) {
            dragon = standIn(minecraft, selected);
        }
        if (dragon == null) {
            drawStaticPortrait(guiGraphics, minecraft, selected, leftPos, topPos, mouseX, mouseY);
            return;
        }

        int boxX = leftPos + CodexLayout.DRAGON_RENDER_BOX_X;
        int boxY = topPos + CodexLayout.DRAGON_RENDER_BOX_Y;
        CodexPortraitRegistry.Frame frame = getFrame(dragon);
        int centerX = boxX + CodexLayout.DRAGON_RENDER_BOX_SIZE / 2 + frame.offsetX();
        int centerY = boxY + CodexLayout.DRAGON_RENDER_BOX_SIZE + frame.offsetY();

        int size = frame.scale();

        guiGraphics.enableScissor(boxX, boxY,
                boxX + CodexLayout.DRAGON_RENDER_BOX_SIZE,
                boxY + CodexLayout.DRAGON_RENDER_BOX_SIZE);

        DraconicCodexScreen.RENDERING_IN_GUI.set(true);
        try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    guiGraphics,
                    centerX,
                    centerY,
                    size,
                    (float) (centerX - mouseX),
                    (float) (centerY - CodexLayout.DRAGON_RENDER_BOX_SIZE - mouseY),
                    dragon
            );
        } finally {
            DraconicCodexScreen.RENDERING_IN_GUI.set(false);
        }

        guiGraphics.disableScissor();
    }

    private CodexPortraitRegistry.Frame getFrame(DragonEntity dragon) {
        String species = DragonCodexRegistry.speciesKey(dragon);
        var registered = CodexPortraitRegistry.get(species);
        if (registered != null) {
            return registered.frame(dragon.isBaby());
        }
        PortraitDefinition definition = PORTRAIT_DEFINITIONS.get(DragonCodexRegistry.speciesId(species).getPath());
        if (definition == null || !DragonCodexRegistry.speciesId(species).getNamespace().equals("saintsdragons")) {
            return new CodexPortraitRegistry.Frame(30, 0, 0);
        }
        return new CodexPortraitRegistry.Frame(definition.scale(dragon.isBaby()),
                definition.offsetX(dragon.isBaby()), definition.offsetY(dragon.isBaby()));
    }

    private DragonEntity findDragonEntity(Minecraft minecraft, UUID dragonId) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof DragonEntity dragon && dragon.getUUID().equals(dragonId)) {
                return dragon;
            }
        }
        return null;
    }

    private DragonEntity standIn(Minecraft minecraft, CodexDragonEntry selected) {
        ResourceLocation species = DragonCodexRegistry.speciesId(selected.dragonType());
        if (!species.getNamespace().equals("saintsdragons")) {
            return null;
        }
        String state = selected.variantResourceId() + "|" + selected.genderId() + "|" + selected.isBaby()
                + "|" + hornsGrown(selected) + "|" + mossGrown(selected);
        StandIn current = standIns.get(selected.entityId());
        if (current == null || current.dragon().level() != minecraft.level || !current.state().equals(state)) {
            DragonEntity created = createStandIn(minecraft, species, selected);
            if (created == null) {
                standIns.remove(selected.entityId());
                return null;
            }
            current = new StandIn(created, state);
            standIns.put(selected.entityId(), current);
        }
        DragonEntity dragon = current.dragon();
        if (minecraft.player != null) {
            dragon.tickCount = minecraft.player.tickCount;
        }
        return dragon;
    }

    private DragonEntity createStandIn(Minecraft minecraft, ResourceLocation species, CodexDragonEntry selected) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(species).orElse(null);
        if (type == null || !(type.create(minecraft.level) instanceof DragonEntity dragon)) {
            return null;
        }
        dragon.setPos(selected.posX(), selected.posY(), selected.posZ());
        dragon.setOnGround(true);
        dragon.setBaby(selected.isBaby());
        dragon.setGender(DragonGender.fromId(selected.genderId()));
        dragon.setTextureVariantId(parseVariantId(selected.variantResourceId()));
        if (dragon instanceof Sylvestria sylvestria) {
            sylvestria.setHasHorns(hornsGrown(selected));
            sylvestria.setHasMoss(mossGrown(selected));
        }
        return dragon;
    }

    private static boolean hornsGrown(CodexDragonEntry selected) {
        return selected.hornRegrowthPercent() >= 100;
    }

    private static boolean mossGrown(CodexDragonEntry selected) {
        return selected.mossRegrowthPercent() >= 100;
    }

    private void drawStaticPortrait(GuiGraphics guiGraphics, Minecraft minecraft, CodexDragonEntry selected,
                                    int leftPos, int topPos, int mouseX, int mouseY) {
        var registered = CodexPortraitRegistry.get(selected.dragonType());
        var species = DragonCodexRegistry.speciesId(selected.dragonType());
        PortraitDefinition definition = species.getNamespace().equals("saintsdragons")
                ? PORTRAIT_DEFINITIONS.get(species.getPath()) : null;
        if (definition == null && registered == null) {
            return;
        }

        ResourceLocation model;
        ResourceLocation texture;
        CodexPortraitRegistry.Frame frame;
        if (registered != null) {
            model = registered.model().apply(selected);
            texture = registered.texture().apply(selected);
            frame = registered.frame(selected.isBaby());
        } else {
            model = definition.model(selected.isBaby());
            texture = selected.isBaby() && definition.babyResources()
                    ? resolveBabyTexture(selected, definition)
                    : resolveAdultTexture(selected, definition);
            frame = new CodexPortraitRegistry.Frame(definition.scale(selected.isBaby()),
                    definition.offsetX(selected.isBaby()), definition.offsetY(selected.isBaby()));
        }
        if (model == null || texture == null) {
            return;
        }
        CodexStaticPortraitRenderer.Portrait portrait = staticPortraits.compute(selected.entityId(), (dragonId, current) ->
                current != null && current.matches(model, texture)
                        ? current
                        : new CodexStaticPortraitRenderer.Portrait(dragonId, model, texture));
        int boxX = leftPos + CodexLayout.DRAGON_RENDER_BOX_X;
        int boxY = topPos + CodexLayout.DRAGON_RENDER_BOX_Y;
        int centerX = boxX + CodexLayout.DRAGON_RENDER_BOX_SIZE / 2 + frame.offsetX();
        int centerY = boxY + CodexLayout.DRAGON_RENDER_BOX_SIZE + frame.offsetY();
        float yaw = (float) Math.atan((centerX - mouseX) / 40.0F);
        float pitch = (float) Math.atan((centerY - CodexLayout.DRAGON_RENDER_BOX_SIZE - mouseY) / 40.0F);
        PoseStack poseStack = guiGraphics.pose();

        guiGraphics.enableScissor(boxX, boxY,
                boxX + CodexLayout.DRAGON_RENDER_BOX_SIZE,
                boxY + CodexLayout.DRAGON_RENDER_BOX_SIZE);
        poseStack.pushPose();
        try {
            poseStack.translate(centerX, centerY, 50.0D);
            int scale = frame.scale();
            poseStack.mulPoseMatrix(new Matrix4f().scaling(scale, scale, -scale));
            poseStack.mulPose(new Quaternionf()
                    .rotateZ((float) Math.PI)
                    .rotateX(pitch * 20.0F * ((float) Math.PI / 180.0F))
                    .rotateY(-yaw * 20.0F * ((float) Math.PI / 180.0F)));

            Lighting.setupForEntityInInventory();
            MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
            RenderType renderType = RenderType.entityCutoutNoCull(texture);
            staticPortraitRenderer.render(poseStack, portrait, buffers, renderType,
                    buffers.getBuffer(renderType), LightTexture.FULL_BRIGHT);
            guiGraphics.flush();
        } finally {
            poseStack.popPose();
            Lighting.setupFor3DItems();
            guiGraphics.disableScissor();
        }
    }

    private ResourceLocation resolveBabyTexture(CodexDragonEntry selected, PortraitDefinition definition) {
        String dragonType = definition.dragonId().getPath();
        boolean female = DragonGender.fromId(selected.genderId()) == DragonGender.FEMALE;
        if ("varasuchus".equals(dragonType) && "void_kissed".equals(parseVariantId(selected.variantResourceId()).getPath())) {
            return dragonTexture(dragonType, "baby_varasuchus_void_kissed", female);
        }
        return dragonTexture(dragonType, "baby_" + dragonType, female);
    }

    private ResourceLocation resolveAdultTexture(CodexDragonEntry selected, PortraitDefinition definition) {
        String dragonType = definition.dragonId().getPath();
        ResourceLocation variantId = parseVariantId(selected.variantResourceId());
        boolean female = DragonGender.fromId(selected.genderId()) == DragonGender.FEMALE;
        if ("sylvestria".equals(dragonType)) {
            ResourceLocation harvested = SylvestriaModel.harvestTexture(female,
                    selected.hornRegrowthPercent() >= 100, selected.mossRegrowthPercent() >= 100);
            if (harvested != null) return harvested;
        }
        int legacyId = SaintsDragonVariantRegistry.variantIdToLegacy(definition.dragonId(), variantId);
        if (legacyId == 1) {
            ResourceLocation legacyTexture = resolveLegacyVariantTexture(dragonType, female);
            if (legacyTexture != null) {
                return legacyTexture;
            }
        }
        if ("varasuchus".equals(dragonType) && "void_kissed".equals(variantId.getPath())) {
            return dragonTexture("varasuchus", "varasuchus_void_kissed", female);
        }
        if (SaintsDragonVariantRegistry.isLegacyVariant(definition.dragonId(), variantId)) {
            return dragonTexture(dragonType, dragonType, female);
        }
        return SaintsDragonVariantRegistry.adultTexture(definition.dragonId(), variantId, female);
    }

    private ResourceLocation resolveLegacyVariantTexture(String dragonType, boolean female) {
        return switch (dragonType) {
            case "ignivorus" -> dragonTexture(dragonType, "crimson_ignivorus", female);
            case "raevyx" -> dragonTexture(dragonType, "raevyx_night_gold", female);
            case "volitans" -> dragonTexture(dragonType, "volitans_bloodshot", female);
            case "cindervane" -> dragonTexture(dragonType, "cindervane_albino", female);
            default -> null;
        };
    }

    private static PortraitDefinition portraitDefinition(String dragonType, int scale, int offsetX, int offsetY,
                                                         int babyScaleAdjustment, int babyOffsetX, int babyOffsetY) {
        return portraitDefinition(dragonType, true, scale, offsetX, offsetY,
                babyScaleAdjustment, babyOffsetX, babyOffsetY);
    }

    private static PortraitDefinition portraitDefinition(String dragonType, boolean babyResources, int scale,
                                                         int offsetX, int offsetY, int babyScaleAdjustment,
                                                         int babyOffsetX, int babyOffsetY) {
        ResourceLocation adultModel = SaintsDragonsCommon.rl("geo/entity/" + dragonType + "/" + dragonType + "_baked.geo.json");
        return new PortraitDefinition(
                SaintsDragonsCommon.rl(dragonType),
                adultModel,
                babyResources
                        ? SaintsDragonsCommon.rl("geo/entity/" + dragonType + "/baby_" + dragonType + "_baked.geo.json")
                        : adultModel,
                babyResources,
                scale,
                offsetX,
                offsetY,
                babyScaleAdjustment,
                babyOffsetX,
                babyOffsetY
        );
    }

    private static ResourceLocation dragonTexture(String dragonType, String textureName, boolean female) {
        return SaintsDragonsCommon.rl("textures/entity/" + dragonType + "/" + textureName
                + (female ? "_female" : "") + ".png");
    }

    private ResourceLocation parseVariantId(String id) {
        try {
            return Ids.parse(id);
        } catch (Exception ignored) {
            return SaintsDragonVariantRegistry.DEFAULT_VARIANT_ID;
        }
    }

    private record StandIn(DragonEntity dragon, String state) {
    }

    private record PortraitDefinition(ResourceLocation dragonId, ResourceLocation adultModel, ResourceLocation babyModel,
                                      boolean babyResources, int adultScale, int adultOffsetX, int adultOffsetY,
                                      int babyScaleAdjustment, int babyOffsetX, int babyOffsetY) {
        private ResourceLocation model(boolean baby) {
            return baby ? babyModel : adultModel;
        }

        private int scale(boolean baby) {
            return adultScale + (baby ? babyScaleAdjustment : 0);
        }

        private int offsetX(boolean baby) {
            return adultOffsetX + (baby ? babyOffsetX : 0);
        }

        private int offsetY(boolean baby) {
            return adultOffsetY + (baby ? babyOffsetY : 0);
        }
    }
}
