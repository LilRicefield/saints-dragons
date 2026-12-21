package com.leon.saintsdragons.client.ui;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.menu.DragonInventoryMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class DragonInventoryScreen extends AbstractContainerScreen<DragonInventoryMenu> {
    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int PANEL_WIDTH = 32;
    private static final int PANEL_HEIGHT = 64;
    private static final int ARROW_X = 163;
    private static final int ARROW_Y = 5;
    private Button bannerToggle;
    private static final int CHEST_SLOTS_U = 0;
    private static final int CHEST_SLOTS_V = 166;
    private static final int CHEST_SLOT_U = 0;
    private static final int CHEST_SLOT_V = 220;
    private static final int SADDLE_SLOT_U = 18;
    private static final int SADDLE_SLOT_V = 220;
    private static final int ARMOR_SLOT_U = 36;
    private static final int ARMOR_SLOT_V = 220;
    private static final int PREVIEW_FRAME_X = 26;
    private static final int PREVIEW_FRAME_Y = 18;
    private static final int PREVIEW_FRAME_SIZE = 52;
    private static final int PREVIEW_OFFSET_X = 51;
    private static final int PREVIEW_OFFSET_Y = 60;
    private static final int PREVIEW_SCALE = 10;
    private static final int PREVIEW_MOUSE_Y_OFFSET = 24;

    private static final ResourceLocation TEXTURE =
            SaintsDragonsCommon.rl("textures/gui/dragon_inventory_gui.png");
    public DragonInventoryScreen(DragonInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        Component label = Component.translatable("container.saintsdragons.banner");
        bannerToggle = addRenderableWidget(new Button(leftPos + ARROW_X - 3, topPos + ARROW_Y - 2,
                12, 14, label, button -> toggleBanner(), narration -> narration.get()) {
            @Override
            public void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                graphics.blit(TEXTURE, getX() + 3, getY() + 2, menu.isBannerOpen() ? 106 : 96,
                        isHovered() ? 177 : 166, 6, 10,
                        DragonInventoryScreen.TEXTURE_WIDTH, DragonInventoryScreen.TEXTURE_HEIGHT);
            }
        });
        bannerToggle.setTooltip(Tooltip.create(label));
        bannerToggle.visible = menu.hasBannerSlot();
    }

    private void toggleBanner() {
        if (minecraft == null || minecraft.gameMode == null || minecraft.player == null) return;
        int button = menu.isBannerOpen() ? DragonInventoryMenu.CLOSE_BANNER : DragonInventoryMenu.OPEN_BANNER;
        if (menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        if (menu.isBannerOpen() && mouseX >= left + imageWidth && mouseX < left + imageWidth + PANEL_WIDTH
                && mouseY >= top && mouseY < top + PANEL_HEIGHT) return false;
        return super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        // Cover the baked arrow with adjacent background before drawing the active button state.
        guiGraphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y, ARROW_X - 6, ARROW_Y, 6, 10, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        if (menu.isBannerOpen()) {
            guiGraphics.blit(TEXTURE, x + imageWidth, y, 176, 0, PANEL_WIDTH, PANEL_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }

        if (menu.hasSaddleSlot()) {
            guiGraphics.blit(TEXTURE, x + 7, y + DragonInventoryMenu.SADDLE_SLOT_Y - 1,
                    SADDLE_SLOT_U, SADDLE_SLOT_V, 18, 18, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
        if (menu.hasChestSlot()) {
            guiGraphics.blit(TEXTURE, x + 7, y + DragonInventoryMenu.CHEST_SLOT_Y - 1,
                    CHEST_SLOT_U, CHEST_SLOT_V, 18, 18, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
        if (menu.hasArmorSlot()) {
            guiGraphics.blit(TEXTURE, x + 7, y + menu.getArmorSlotY() - 1,
                    ARMOR_SLOT_U, ARMOR_SLOT_V, 18, 18, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
        if (this.menu.hasChestInstalled()) {
            guiGraphics.blit(TEXTURE, x + 79, y + 17, CHEST_SLOTS_U, CHEST_SLOTS_V,
                    this.menu.getChestColumns() * 18, this.menu.getChestRows() * 18, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }

        LivingEntity dragon = menu.getDragon();
        if (dragon != null) {
            int renderX = x + PREVIEW_OFFSET_X;
            int renderY = y + PREVIEW_OFFSET_Y;
            guiGraphics.enableScissor(
                    x + PREVIEW_FRAME_X,
                    y + PREVIEW_FRAME_Y,
                    x + PREVIEW_FRAME_X + PREVIEW_FRAME_SIZE,
                    y + PREVIEW_FRAME_Y + PREVIEW_FRAME_SIZE
            );
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    guiGraphics,
                    renderX,
                    renderY,
                    PREVIEW_SCALE,
                    (float) renderX - mouseX,
                    (float) (renderY - PREVIEW_MOUSE_Y_OFFSET) - mouseY,
                    dragon
            );
            guiGraphics.disableScissor();
        }
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        bannerToggle.visible = menu.hasBannerSlot();
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
