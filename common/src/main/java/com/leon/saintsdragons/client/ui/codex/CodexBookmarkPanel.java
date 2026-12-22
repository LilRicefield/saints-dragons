package com.leon.saintsdragons.client.ui.codex;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class CodexBookmarkPanel {
    public void draw(GuiGraphics guiGraphics, ResourceLocation texture, int leftPos, int topPos, CodexMode activeMode) {
        for (CodexMode mode : CodexMode.values()) {
            boolean open = mode == activeMode;
            int width = width(mode, open);
            guiGraphics.blit(texture, leftPos - width, CodexLayout.getBookmarkY(topPos, mode.ordinal()),
                    u(mode, open), open ? CodexLayout.BOOKMARK_OPEN_V : CodexLayout.BOOKMARK_CLOSED_V,
                    width, CodexLayout.BOOKMARK_HEIGHT,
                    CodexLayout.TEXTURE_WIDTH, CodexLayout.TEXTURE_HEIGHT);
        }
    }

    public @Nullable CodexMode handleClick(double mouseX, double mouseY, int leftPos, int topPos, CodexMode activeMode) {
        for (CodexMode mode : CodexMode.values()) {
            int width = width(mode, mode == activeMode);
            int y = CodexLayout.getBookmarkY(topPos, mode.ordinal());
            if (mouseX >= leftPos - width && mouseX < leftPos
                    && mouseY >= y && mouseY < y + CodexLayout.BOOKMARK_HEIGHT) {
                return mode;
            }
        }
        return null;
    }

    private static int width(CodexMode mode, boolean open) {
        if (!open) return CodexLayout.BOOKMARK_CLOSED_WIDTH;
        return mode == CodexMode.TAMED ? CodexLayout.TAMED_BOOKMARK_WIDTH : CodexLayout.UNTAMED_BOOKMARK_WIDTH;
    }

    private static int u(CodexMode mode, boolean open) {
        if (mode == CodexMode.TAMED) return open ? CodexLayout.TAMED_BOOKMARK_U : CodexLayout.TAMED_BOOKMARK_CLOSED_U;
        return open ? CodexLayout.UNTAMED_BOOKMARK_U : CodexLayout.UNTAMED_BOOKMARK_CLOSED_U;
    }
}
