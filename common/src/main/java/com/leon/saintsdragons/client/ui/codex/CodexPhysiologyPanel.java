package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class CodexPhysiologyPanel {
    private static final ResourceLocation AXING_AVAILABLE_ICON_1 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/axing_available1.png");
    private static final ResourceLocation AXING_AVAILABLE_ICON_2 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/axing_available2.png");
    private static final ResourceLocation AXING_UNAVAILABLE_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/axing_unavailable.png");
    private static final ResourceLocation SHEARING_AVAILABLE_ICON_1 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/shearing_available1.png");
    private static final ResourceLocation SHEARING_AVAILABLE_ICON_2 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/shearing_available2.png");
    private static final ResourceLocation SHEARING_UNAVAILABLE_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/shearing_unavailable.png");
    private static final int SECOND_HARVEST_ICON_OFFSET_X = 58;
    private final ResourceLocation healthIcon;
    private final ResourceLocation armorIcon;
    private final ResourceLocation genderIcon;
    private final ResourceLocation hungerIcon;
    private final ResourceLocation happinessIcon;
    private final ResourceLocation variantIcon;
    private final ResourceLocation brushingAvailableIcon1;
    private final ResourceLocation brushingAvailableIcon2;
    private final ResourceLocation brushingUnavailableIcon;
    private final ResourceLocation traitsFrame;

    public CodexPhysiologyPanel(ResourceLocation healthIcon, ResourceLocation armorIcon, ResourceLocation genderIcon,
                                ResourceLocation hungerIcon, ResourceLocation happinessIcon, ResourceLocation variantIcon,
                                ResourceLocation brushingAvailableIcon1, ResourceLocation brushingAvailableIcon2,
                                ResourceLocation brushingUnavailableIcon, ResourceLocation traitsFrame) {
        this.healthIcon = healthIcon;
        this.armorIcon = armorIcon;
        this.genderIcon = genderIcon;
        this.hungerIcon = hungerIcon;
        this.happinessIcon = happinessIcon;
        this.variantIcon = variantIcon;
        this.brushingAvailableIcon1 = brushingAvailableIcon1;
        this.brushingAvailableIcon2 = brushingAvailableIcon2;
        this.brushingUnavailableIcon = brushingUnavailableIcon;
        this.traitsFrame = traitsFrame;
    }

    public void draw(GuiGraphics guiGraphics, Font font, CodexTab activeTab, CodexDragonEntry selected,
                     int leftPos, int topPos, int mouseX, int mouseY, int ecologyPage,
                     CodexEcologyPanel ecologyPanel, CodexAllyPanel allyPanel, CodexAbilitiesPanel abilitiesPanel,
                     List<String> allyList, int allyScrollOffset, boolean rerollSelectionActive) {
        int left = CodexLayout.getDetailLeft(leftPos);
        int top = CodexLayout.getDetailTop(topPos);
        int right = CodexLayout.getDetailRight(leftPos);
        int bottom = CodexLayout.getDetailBottom(topPos);
        int contentX = leftPos + 232;
        int contentY = topPos - 2;

        if (activeTab == CodexTab.ALLY) {
            allyPanel.draw(guiGraphics, font, left, top, bottom, allyList, allyScrollOffset);
            return;
        }

        if (selected == null) {
            return;
        }

        int boxX = leftPos + CodexLayout.NAME_BOX_X;
        int boxY = topPos + CodexLayout.NAME_BOX_Y;
        String name = CodexTextFormatter.shorten(font, selected.displayName(), CodexLayout.NAME_BOX_WIDTH);
        int textWidth = font.width(name);
        int textX = boxX + Math.max(0, (CodexLayout.NAME_BOX_WIDTH - textWidth) / 2);
        int textY = boxY + Math.max(0, (CodexLayout.NAME_BOX_HEIGHT - font.lineHeight) / 2);
        guiGraphics.drawString(font, name, textX, textY, CodexLayout.TEXT_COLOR, false);

        if (activeTab == CodexTab.PHYSIOLOGY) {
            drawHealthStat(guiGraphics, font, selected, leftPos, topPos);
            if (selected.care().hunger()) {
                drawHungerStat(guiGraphics, font, selected, leftPos, topPos);
            }
            if (selected.care().happiness()) {
                drawHappinessStat(guiGraphics, font, selected, leftPos, topPos);
            }
            drawVariantStat(guiGraphics, font, selected, leftPos, topPos);
            drawArmorStat(guiGraphics, font, selected, leftPos, topPos);
            drawGenderStat(guiGraphics, font, selected, leftPos, topPos);
            drawPositionStat(guiGraphics, font, selected, leftPos, topPos);
            drawBiomeStat(guiGraphics, font, selected, leftPos, topPos);
            ResourceLocation species = DragonCodexRegistry.speciesId(selected.dragonType());
            if (species.equals(SaintsDragonsCommon.rl("sylvestria"))) {
                drawHarvestIndicators(guiGraphics, font, selected, leftPos, topPos);
            } else if (species.equals(SaintsDragonsCommon.rl("hakuguma"))) {
                drawBrushingIndicator(guiGraphics, font, selected, leftPos, topPos);
                drawShearingIndicator(guiGraphics, font, selected, leftPos, topPos);
            } else if (selected.supportsBrushing()) {
                drawBrushingIndicator(guiGraphics, font, selected, leftPos, topPos);
            }
            drawTraitsFrame(guiGraphics, leftPos, topPos);
            drawTraits(guiGraphics, font, selected, leftPos, topPos, mouseX, mouseY, rerollSelectionActive);
        } else if (activeTab == CodexTab.ECOLOGY) {
            ecologyPanel.draw(guiGraphics, font, selected, ecologyPage, contentX, contentY, mouseX, mouseY);
        } else if (activeTab == CodexTab.ABILITIES) {
            abilitiesPanel.draw(guiGraphics, font, selected, contentX, contentY);
        } else {
            guiGraphics.drawString(font, activeTab.description(), contentX, contentY + 16, CodexLayout.TEXT_COLOR, false);
        }
    }

    private void drawTraits(GuiGraphics graphics, Font font, CodexDragonEntry selected, int leftPos, int topPos,
                            int mouseX, int mouseY, boolean rerollSelectionActive) {
        int x = leftPos + CodexLayout.TRAITS_OFFSET_X;
        int y = topPos + CodexLayout.TRAITS_OFFSET_Y;
        graphics.drawString(font, Component.translatable("saintsdragons.gui.draconic_codex.physiology.traits"),
                x, y, CodexLayout.TEXT_COLOR, false);
        int rowLeft = CodexLayout.getTraitRowX(leftPos, CodexLayout.TRAIT_TEXT_WIDTH);
        for (int slot = 0; slot < DragonTraitRegistry.MAX_TRAITS; slot++) {
            String text = slot < selected.traits().size()
                    ? Component.translatable(selected.traits().get(slot).translationKey()).getString()
                    : Component.translatable("saintsdragons.gui.draconic_codex.physiology.trait_empty").getString();
            text = font.plainSubstrByWidth(text, CodexLayout.TRAIT_TEXT_WIDTH);
            int rowX = CodexLayout.getTraitRowX(leftPos, font.width(text));
            int color = slot < selected.traits().size()
                    ? CodexTraitRarity.from(selected.traits().get(slot)).color() : CodexLayout.TEXT_COLOR;
            int rowY = CodexLayout.getTraitRowY(topPos, slot);
            boolean hovered = rerollSelectionActive && slot < selected.traits().size()
                    && mouseX >= rowLeft && mouseX < rowLeft + CodexLayout.TRAIT_TEXT_WIDTH
                    && mouseY >= rowY && mouseY < rowY + font.lineHeight;
            if (hovered) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx != 0 || dy != 0) {
                            graphics.drawString(font, text, rowX + dx, rowY + dy, 0xFFFFFF, false);
                        }
                    }
                }
            }
            int tierStart = text.lastIndexOf(' ') + 1;
            String tierText = text.substring(tierStart);
            if (slot < selected.traits().size() && selected.traits().get(slot).roll() != null
                    && tierText.matches("I|II|III|IV|V|VI")) {
                String nameText = text.substring(0, tierStart);
                graphics.drawString(font, nameText, rowX, rowY, CodexLayout.TEXT_COLOR, false);
                graphics.drawString(font, tierText, rowX + font.width(nameText), rowY, color, false);
            } else {
                graphics.drawString(font, text, rowX, rowY, CodexLayout.TEXT_COLOR, false);
            }
        }
    }

    private void drawTraitsFrame(GuiGraphics graphics, int leftPos, int topPos) {
        int frameX = leftPos + CodexLayout.TRAIT_FRAME_OFFSET_X;
        int frameY = topPos + CodexLayout.TRAIT_FRAME_OFFSET_Y;
        graphics.blit(traitsFrame, frameX, frameY, 0, 0,
                CodexLayout.TRAIT_FRAME_WIDTH, CodexLayout.TRAIT_FRAME_HEIGHT,
                CodexLayout.TRAIT_FRAME_WIDTH, CodexLayout.TRAIT_FRAME_HEIGHT);
    }

    public void drawTraitTooltip(GuiGraphics graphics, Font font, CodexTab activeTab, CodexDragonEntry selected,
                                 int leftPos, int topPos, int mouseX, int mouseY) {
        if (activeTab != CodexTab.PHYSIOLOGY || selected == null) {
            return;
        }
        for (int slot = 0; slot < selected.traits().size(); slot++) {
            DragonTraitDefinition trait = selected.traits().get(slot);
            Component name = Component.translatable(trait.translationKey());
            int y = CodexLayout.getTraitRowY(topPos, slot);
            int width = font.width(font.plainSubstrByWidth(name.getString(), CodexLayout.TRAIT_TEXT_WIDTH));
            int x = CodexLayout.getTraitRowX(leftPos, width);
            if (mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + font.lineHeight) {
                graphics.renderComponentTooltip(font, CodexTraitTooltip.build(trait), mouseX, mouseY);
                return;
            }
        }
    }

    public void drawNameTooltip(GuiGraphics graphics, Font font, CodexTab activeTab, CodexDragonEntry selected,
                                int leftPos, int topPos, int mouseX, int mouseY) {
        if (activeTab == CodexTab.ALLY || selected == null
                || font.width(selected.displayName()) <= CodexLayout.NAME_BOX_WIDTH) {
            return;
        }
        int x = leftPos + CodexLayout.NAME_BOX_X;
        int y = topPos + CodexLayout.NAME_BOX_Y;
        if (mouseX >= x && mouseX < x + CodexLayout.NAME_BOX_WIDTH
                && mouseY >= y && mouseY < y + CodexLayout.NAME_BOX_HEIGHT) {
            graphics.renderTooltip(font, Component.literal(selected.displayName()), mouseX, mouseY);
        }
    }

    private void drawHealthStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.HEALTH_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y;
        guiGraphics.blit(healthIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String healthValue = String.format("%.0f/%.0f", Math.ceil(selected.currentHealth()), Math.ceil(selected.maxHealth()));
        guiGraphics.drawString(font, healthValue, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private void drawArmorStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.HEALTH_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y + CodexLayout.STAT_ICON_HEIGHT + CodexLayout.STAT_ICON_GAP_Y;
        guiGraphics.blit(armorIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String armorValue = formatStat(selected.armor());
        guiGraphics.drawString(font, armorValue, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private void drawHungerStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.HUNGER_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y;
        guiGraphics.blit(hungerIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String hungerValue = formatStat(selected.hunger()) + "/100";
        guiGraphics.drawString(font, hungerValue, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private void drawHappinessStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.HAPPINESS_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y + CodexLayout.STAT_ICON_HEIGHT + CodexLayout.STAT_ICON_GAP_Y;
        guiGraphics.blit(happinessIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String happinessValue = formatStat(selected.happiness()) + "/100";
        guiGraphics.drawString(font, happinessValue, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private void drawVariantStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.VARIANT_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y + (CodexLayout.STAT_ICON_HEIGHT + CodexLayout.STAT_ICON_GAP_Y) * 2;
        guiGraphics.blit(variantIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String key = resolveVariantTranslationKey(selected);
        String value = Component.translatable(key).getString();
        guiGraphics.drawString(font, value, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private String resolveVariantTranslationKey(CodexDragonEntry selected) {
        String id = selected.variantResourceId();
        if (id == null || id.isBlank() || "saintsdragons:default".equals(id)) {
            return "saintsdragons.variant.default";
        }
        int separator = id.indexOf(':');
        String namespace = separator >= 0 ? id.substring(0, separator) : "saintsdragons";
        String path = separator >= 0 ? id.substring(separator + 1) : id;
        if ("saintsdragons".equals(namespace)) {
            return "saintsdragons.variant." + path.replace('/', '.');
        }
        return "saintsdragons.variant." + namespace + "." + path.replace('/', '.');
    }

    private void drawGenderStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.HEALTH_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.HEALTH_ICON_OFFSET_Y + (CodexLayout.STAT_ICON_HEIGHT + CodexLayout.STAT_ICON_GAP_Y) * 2;
        guiGraphics.blit(genderIcon, iconX, iconY, 0, 0,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT,
                CodexLayout.STAT_ICON_WIDTH, CodexLayout.STAT_ICON_HEIGHT);
        String genderKey = selected.genderKnown()
                ? (selected.genderId() == 1 ? "saintsdragons.gender.female" : "saintsdragons.gender.male")
                : "saintsdragons.gui.draconic_codex.physiology.gender_unknown";
        String genderValue = Component.translatable(genderKey).getString();
        guiGraphics.drawString(font, genderValue, iconX + CodexLayout.STAT_ICON_WIDTH + 2,
                iconY + CodexLayout.STAT_TEXT_OFFSET_Y, CodexLayout.TEXT_COLOR, false);
    }

    private String formatStat(double value) {
        if (Math.abs(value - Math.round(value)) < 0.01) {
            return String.format("%.0f", value);
        }
        return String.format("%.1f", value);
    }

    private void drawPositionStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int textX = leftPos + 231;
        int textY = topPos + 15;
        Component line = Component.translatable("saintsdragons.gui.draconic_codex.physiology.position",
                formatCoordinate(selected.posX()),
                formatCoordinate(selected.posY()),
                formatCoordinate(selected.posZ()));
        drawWrappedLine(guiGraphics, font, line, textX, textY, 90, 5);
    }

    private void drawBiomeStat(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected, int leftPos, int topPos) {
        int textX = leftPos + 231;
        int textY = topPos + 50;
        Component line = Component.translatable("saintsdragons.gui.draconic_codex.physiology.biome", selected.biomeId());
        drawWrappedLine(guiGraphics, font, line, textX, textY, 140, 10);
    }

    private void drawHarvestIndicators(GuiGraphics graphics, Font font, CodexDragonEntry selected,
                                       int leftPos, int topPos) {
        int x = leftPos + CodexLayout.BRUSHING_ICON_OFFSET_X;
        int y = topPos + CodexLayout.BRUSHING_ICON_OFFSET_Y;
        boolean adult = !selected.isBaby();
        drawAvailabilityIndicator(graphics, font, x, y,
                adult && selected.hornRegrowthPercent() >= 100,
                adult ? selected.hornRegrowthPercent() + "%" : "-",
                AXING_AVAILABLE_ICON_1, AXING_AVAILABLE_ICON_2, AXING_UNAVAILABLE_ICON);
        drawShearingIndicator(graphics, font, selected, leftPos, topPos);
    }

    private void drawShearingIndicator(GuiGraphics graphics, Font font, CodexDragonEntry selected,
                                       int leftPos, int topPos) {
        int x = leftPos + CodexLayout.BRUSHING_ICON_OFFSET_X + SECOND_HARVEST_ICON_OFFSET_X;
        int y = topPos + CodexLayout.BRUSHING_ICON_OFFSET_Y;
        boolean adult = !selected.isBaby();
        drawAvailabilityIndicator(graphics, font, x, y,
                adult && selected.mossRegrowthPercent() >= 100,
                adult ? selected.mossRegrowthPercent() + "%" : "-",
                SHEARING_AVAILABLE_ICON_1, SHEARING_AVAILABLE_ICON_2, SHEARING_UNAVAILABLE_ICON);
    }

    private void drawBrushingIndicator(GuiGraphics guiGraphics, Font font, CodexDragonEntry selected,
                                       int leftPos, int topPos) {
        int iconX = leftPos + CodexLayout.BRUSHING_ICON_OFFSET_X;
        int iconY = topPos + CodexLayout.BRUSHING_ICON_OFFSET_Y;
        drawAvailabilityIndicator(guiGraphics, font, iconX, iconY, !selected.isBaby() && selected.brushingAvailable(),
                selected.isBaby() ? "-" : selected.brushingProgressPercent() + "%",
                brushingAvailableIcon1, brushingAvailableIcon2, brushingUnavailableIcon);
    }

    private void drawAvailabilityIndicator(GuiGraphics graphics, Font font, int x, int y,
                                           boolean available, String progress,
                                           ResourceLocation availableIcon1, ResourceLocation availableIcon2,
                                           ResourceLocation unavailableIcon) {
        int size = CodexLayout.BRUSHING_ICON_SIZE;
        ResourceLocation frame = unavailableIcon;
        if (available) {
            Minecraft minecraft = Minecraft.getInstance();
            long animationTick = minecraft.level != null
                    ? minecraft.level.getGameTime()
                    : System.currentTimeMillis() / 50L;
            frame = (animationTick / 3L) % 2L == 0L ? availableIcon1 : availableIcon2;
        }
        graphics.blit(frame, x, y, 0, 0, size, size, size, size);
        graphics.drawString(font, progress, x + size + 2, y + 4, CodexLayout.TEXT_COLOR, false);
    }

    private String formatCoordinate(double value) {
        return String.format("%.1f", value);
    }

    private void drawWrappedLine(GuiGraphics guiGraphics, Font font, Component text,
                                 int x, int y, int width, int maxLines) {
        List<FormattedCharSequence> lines = font.split(text, width);
        int count = Math.min(lines.size(), maxLines);
        for (int i = 0; i < count; i++) {
            guiGraphics.drawString(font, lines.get(i), x, y + (i * font.lineHeight), CodexLayout.TEXT_COLOR, false);
        }
    }
}
