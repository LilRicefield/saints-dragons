package com.leon.saintsdragons.client.ui.codex;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;

public class CodexDragonListPanel {
    public void draw(GuiGraphics guiGraphics, Font font, int left, int top, int right, int bottom,
                     int mouseX, int mouseY, List<CodexDragonEntry> dragonEntries, int listScrollOffset,
                     UUID selectedDragonId, boolean loading) {
        int visibleCount = Math.min(CodexLayout.MAX_VISIBLE_DRAGONS, dragonEntries.size() - listScrollOffset);
        if (visibleCount < 0) {
            visibleCount = 0;
        }

        for (int i = 0; i < visibleCount; i++) {
            int index = i + listScrollOffset;
            if (index >= dragonEntries.size()) {
                break;
            }
            CodexDragonEntry entry = dragonEntries.get(index);
            int y = top + (i * 13);
            boolean isSelected = entry.entityId() != null && entry.entityId().equals(selectedDragonId);
            int nameColor = isSelected ? 0xFF8B0000 : CodexLayout.TEXT_COLOR;
            guiGraphics.drawString(font, listedName(font, entry, i), left, y, nameColor, false);
        }

        if (dragonEntries.isEmpty()) {
            guiGraphics.drawWordWrap(font, Component.translatable(loading
                    ? "saintsdragons.gui.draconic_codex.loading"
                    : "saintsdragons.gui.draconic_codex.empty"),
                    left, top, CodexLayout.LIST_BUTTON_ROW_NAME_WIDTH, CodexLayout.TEXT_COLOR);
        }

        if (dragonEntries.size() > CodexLayout.MAX_VISIBLE_DRAGONS) {
            if (listScrollOffset > 0) {
                guiGraphics.drawString(font, "↑", right - 60, top, CodexLayout.TEXT_COLOR, false);
            }
            if (listScrollOffset + CodexLayout.MAX_VISIBLE_DRAGONS < dragonEntries.size()) {
                guiGraphics.drawString(font, "↓", right - 60, bottom - 15, CodexLayout.TEXT_COLOR, false);
            }
        }
    }

    public UUID handleClick(double mouseX, double mouseY, Font font, int left, int top,
                            List<CodexDragonEntry> dragonEntries, int listScrollOffset) {
        int row = rowAt(mouseX, mouseY, font, left, top, dragonEntries, listScrollOffset);
        return row < 0 ? null : dragonEntries.get(row + listScrollOffset).entityId();
    }

    public void drawNameTooltip(GuiGraphics guiGraphics, Font font, int left, int top, int mouseX, int mouseY,
                                List<CodexDragonEntry> dragonEntries, int listScrollOffset) {
        int row = rowAt(mouseX, mouseY, font, left, top, dragonEntries, listScrollOffset);
        if (row < 0) {
            return;
        }
        String name = dragonEntries.get(row + listScrollOffset).displayName();
        if (font.width(name) > CodexLayout.getListNameWidth(row)) {
            guiGraphics.renderTooltip(font, Component.literal(name), mouseX, mouseY);
        }
    }

    private static String listedName(Font font, CodexDragonEntry entry, int row) {
        return CodexTextFormatter.shorten(font, entry.displayName(), CodexLayout.getListNameWidth(row));
    }

    private static int rowAt(double mouseX, double mouseY, Font font, int left, int top,
                             List<CodexDragonEntry> dragonEntries, int listScrollOffset) {
        int visibleCount = Math.min(CodexLayout.MAX_VISIBLE_DRAGONS, dragonEntries.size() - listScrollOffset);
        for (int i = 0; i < visibleCount; i++) {
            int index = i + listScrollOffset;
            if (index >= dragonEntries.size()) {
                break;
            }
            CodexDragonEntry entry = dragonEntries.get(index);
            int y = top + (i * 13);
            int clickableRight = left + font.width(listedName(font, entry, i));
            if (mouseX >= left && mouseX <= clickableRight && mouseY >= y && mouseY < y + 12) {
                return i;
            }
        }
        return -1;
    }
}
