package com.leon.saintsdragons.client.ui;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.network.MessageDraconicCodexRequest;
import com.leon.saintsdragons.common.network.MessageDraconicCodexRemoveEntry;
import com.leon.saintsdragons.common.network.MessageGlobalAllyManagement;
import com.leon.saintsdragons.common.network.MessageGlobalAllyRequest;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.client.ui.codex.CodexAbilitiesPanel;
import com.leon.saintsdragons.client.ui.codex.CodexAllyPanel;
import com.leon.saintsdragons.client.ui.codex.CodexPhysiologyPanel;
import com.leon.saintsdragons.client.ui.codex.CodexDragonEntry;
import com.leon.saintsdragons.client.ui.codex.CodexDragonListPanel;
import com.leon.saintsdragons.client.ui.codex.CodexDragonRenderer;
import com.leon.saintsdragons.client.ui.codex.CodexEcologyPanel;
import com.leon.saintsdragons.client.ui.codex.CodexLayout;
import com.leon.saintsdragons.client.ui.codex.CodexTab;
import com.leon.saintsdragons.client.ui.codex.CodexTabPanel;
import com.leon.saintsdragons.client.ui.codex.CodexBookmarkPanel;
import com.leon.saintsdragons.client.ui.codex.CodexMode;
import com.leon.saintsdragons.client.ui.codex.CodexSpeciesEntries;
import com.leon.saintsdragons.client.ui.codex.CodexTraitRerollPanel;
import com.leon.saintsdragons.common.network.MessageDragonTraitRerollState;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Environment(EnvType.CLIENT)
public class DraconicCodexScreen extends Screen {
    public static final ThreadLocal<Boolean> RENDERING_IN_GUI = ThreadLocal.withInitial(() -> false);
    private static final ResourceLocation BOOK_TEXTURE =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/draconic_codex.png");
    private static final ResourceLocation TAB_PHYSIOLOGY =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/physiology_tab.png");
    private static final ResourceLocation TAB_ECOLOGY =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/ecology_tab.png");
    private static final ResourceLocation TAB_ALLY =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/ally_tab.png");
    private static final ResourceLocation TAB_PHYSIOLOGY_CLOSED =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/physiology_tab_closed.png");
    private static final ResourceLocation TAB_ECOLOGY_CLOSED =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/ecology_tab_closed.png");
    private static final ResourceLocation TAB_ALLY_CLOSED =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/ally_tab_closed.png");
    private static final ResourceLocation TAB_ABILITIES =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/abilities_tab.png");
    private static final ResourceLocation TAB_ABILITIES_CLOSED =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/abilities_tab_closed.png");
    private static final ResourceLocation HEALTH_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/health_icon.png");
    private static final ResourceLocation ARMOR_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/armor_icon.png");
    private static final ResourceLocation GENDER_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/gender_icon.png");
    private static final ResourceLocation HUNGER_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/hunger_icon.png");
    private static final ResourceLocation HAPPINESS_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/happiness_icon.png");
    private static final ResourceLocation VARIANT_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/variant_icon.png");
    private static final ResourceLocation BRUSHING_AVAILABLE_1 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/brushing_available1.png");
    private static final ResourceLocation BRUSHING_AVAILABLE_2 =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/brushing_available2.png");
    private static final ResourceLocation BRUSHING_UNAVAILABLE =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/brushing_unavailable.png");
    private static final ResourceLocation CODEX_EDIT_BOX =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/codex_edit_box.png");
    private static final ResourceLocation ADD_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/add_icon.png");
    private static final ResourceLocation REMOVE_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/remove_icon.png");
    private static final ResourceLocation REMOVE_ENTRIES_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/remove_entries_icon.png");
    private static final ResourceLocation REFRESH_ICON =
            SaintsDragonsCommon.rl("textures/gui/draconiccodex/icons/refresh_icon.png");
    private static final ResourceLocation TRAITS_FRAME =
            SaintsDragonsCommon.rl("textures/gui/trait_frame.png");
    private static final int REFRESH_ICON_OFFSET_X = 72;
    private static final int REFRESH_ICON_OFFSET_Y = 46;
    private static final int REFRESH_ICON_WIDTH = 8;
    private static final int REFRESH_ICON_HEIGHT = 9;
    private static final int REFRESH_ICON_TEXTURE_WIDTH = 8;
    private static final int REFRESH_ICON_TEXTURE_HEIGHT = 9;
    private static final int REMOVE_ENTRY_ICON_OFFSET_X = REFRESH_ICON_OFFSET_X;
    private static final int REMOVE_ENTRY_ICON_OFFSET_Y = REFRESH_ICON_OFFSET_Y + REFRESH_ICON_HEIGHT + 2;
    private static final int REMOVE_ENTRY_ICON_WIDTH = 8;
    private static final int REMOVE_ENTRY_ICON_HEIGHT = 9;
    private static final int LIVE_REFRESH_INTERVAL_TICKS = 10;
    private final CodexTabPanel tabPanel = new CodexTabPanel();
    private final CodexBookmarkPanel bookmarkPanel = new CodexBookmarkPanel();
    private final CodexDragonListPanel dragonListPanel = new CodexDragonListPanel();
    private final CodexDragonRenderer dragonRenderer = new CodexDragonRenderer();
    private final CodexEcologyPanel ecologyPanel = new CodexEcologyPanel();
    private final CodexAllyPanel allyPanel = new CodexAllyPanel(CODEX_EDIT_BOX, ADD_ICON, REMOVE_ICON);
    private final CodexAbilitiesPanel abilitiesPanel = new CodexAbilitiesPanel();
    private final CodexPhysiologyPanel detailPanel = new CodexPhysiologyPanel(
            HEALTH_ICON, ARMOR_ICON, GENDER_ICON, HUNGER_ICON, HAPPINESS_ICON, VARIANT_ICON,
            BRUSHING_AVAILABLE_1, BRUSHING_AVAILABLE_2, BRUSHING_UNAVAILABLE, TRAITS_FRAME
    );

    private int leftPos;
    private int topPos;
    private int listScrollOffset = 0;
    private CodexTab activeTab;
    private CodexMode codexMode = CodexMode.TAMED;
    private final List<CodexDragonEntry> speciesEntries = new ArrayList<>();
    private UUID selectedSpeciesId;
    private int speciesScrollOffset = 0;
    private final List<CodexDragonEntry> dragonEntries = new ArrayList<>();
    private UUID selectedDragonId;
    private UUID pendingSelectionId;
    private List<String> allyList = new ArrayList<>();
    private int allyScrollOffset = 0;
    private int ecologyPage = 1;
    private int liveRefreshTicker = 0;
    private boolean dragonListLoaded = false;
    @Nullable
    private final UUID rerollDragonId;
    @Nullable
    private CodexTraitRerollPanel rerollPanel;
    @Nullable
    private Button refreshEntryButton;
    @Nullable
    private Button removeEntryButton;
    public DraconicCodexScreen(@Nullable UUID preselectedDragonId, CodexTab initialTab) {
        this(preselectedDragonId, initialTab, false);
    }

    public DraconicCodexScreen(@Nullable UUID preselectedDragonId, CodexTab initialTab, boolean rerollMode) {
        super(Component.translatable("saintsdragons.gui.draconic_codex.title"));
        this.pendingSelectionId = preselectedDragonId;
        this.activeTab = initialTab;
        this.rerollDragonId = rerollMode ? preselectedDragonId : null;
    }

    @Override
    protected void init() {
        super.init();
        int actualWidth = CodexLayout.GUI_WIDTH;
        int actualHeight = CodexLayout.GUI_HEIGHT;

        this.leftPos = Math.max(0, (this.width - actualWidth) / 2);
        this.topPos = Math.max(0, (this.height - actualHeight) / 2);
        speciesEntries.clear();
        speciesEntries.addAll(CodexSpeciesEntries.create());
        requestCodexRefresh(false);
        NetworkHandler.sendToServer(MessageGlobalAllyRequest.INSTANCE);

        refreshEntryButton = addRenderableWidget(new ImageButton(
                leftPos + REFRESH_ICON_OFFSET_X,
                topPos + REFRESH_ICON_OFFSET_Y,
                REFRESH_ICON_WIDTH,
                REFRESH_ICON_HEIGHT,
                0,
                0,
                0,
                REFRESH_ICON,
                REFRESH_ICON_TEXTURE_WIDTH,
                REFRESH_ICON_TEXTURE_HEIGHT,
                button -> requestCodexRefresh(true),
                Component.translatable("saintsdragons.gui.draconic_codex.refresh_entry")
        ));
        refreshEntryButton.setTooltip(Tooltip.create(Component.translatable("saintsdragons.gui.draconic_codex.refresh_entry")));
        refreshEntryButton.active = true;

        removeEntryButton = addRenderableWidget(new ImageButton(
                leftPos + REMOVE_ENTRY_ICON_OFFSET_X,
                topPos + REMOVE_ENTRY_ICON_OFFSET_Y,
                REMOVE_ENTRY_ICON_WIDTH,
                REMOVE_ENTRY_ICON_HEIGHT,
                0,
                0,
                0,
                REMOVE_ENTRIES_ICON,
                REMOVE_ENTRY_ICON_WIDTH,
                REMOVE_ENTRY_ICON_HEIGHT,
                button -> promptRemoveSelectedEntry(),
                Component.translatable("saintsdragons.gui.draconic_codex.remove_entry")
        ));
        removeEntryButton.setTooltip(Tooltip.create(Component.translatable("saintsdragons.gui.draconic_codex.remove_entry")));
        updateRemoveEntryButtonState();

        allyPanel.initWidgets(this::addRenderableWidget, this.font, leftPos, topPos,
                this::addAllyFromInput, this::removeAllyFromInput);
        ecologyPanel.initWidgets(this::addRenderableWidget, this.font, leftPos, topPos,
                () -> ecologyPage,
                page -> ecologyPage = page,
                this::getSelectedEntry,
                this::updateEcologyWidgetVisibility);

        updateModeWidgets();
        playCodexFlipSound();
    }

    @Override
    public void tick() {
        super.tick();
        if (rerollPanel != null) {
            rerollPanel.tick();
        }

        liveRefreshTicker++;
        if (liveRefreshTicker >= LIVE_REFRESH_INTERVAL_TICKS) {
            liveRefreshTicker = 0;
            requestCodexRefresh(false);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);

        guiGraphics.blit(BOOK_TEXTURE, leftPos + CodexLayout.BOOK_TOP_SKIP_WIDTH, topPos,
                CodexLayout.BOOK_U + CodexLayout.BOOK_TOP_SKIP_WIDTH, CodexLayout.BOOK_V,
                CodexLayout.GUI_WIDTH - CodexLayout.BOOK_TOP_SKIP_WIDTH, CodexLayout.BOOK_TOP_SKIP_HEIGHT,
                CodexLayout.TEXTURE_WIDTH, CodexLayout.TEXTURE_HEIGHT);
        guiGraphics.blit(BOOK_TEXTURE, leftPos, topPos + CodexLayout.BOOK_TOP_SKIP_HEIGHT,
                CodexLayout.BOOK_U, CodexLayout.BOOK_V + CodexLayout.BOOK_TOP_SKIP_HEIGHT,
                CodexLayout.GUI_WIDTH, CodexLayout.TEXTURE_HEIGHT - CodexLayout.BOOK_V - CodexLayout.BOOK_TOP_SKIP_HEIGHT,
                CodexLayout.TEXTURE_WIDTH, CodexLayout.TEXTURE_HEIGHT);
        bookmarkPanel.draw(guiGraphics, BOOK_TEXTURE, leftPos, topPos, codexMode);

        int listLeft = CodexLayout.getListLeft(leftPos);
        int listTop = CodexLayout.getListTop(topPos);
        int listRight = listLeft + CodexLayout.LIST_WIDTH;
        int listBottom = CodexLayout.getListBottom(topPos);

        dragonListPanel.draw(guiGraphics, this.font, listLeft, listTop, listRight, listBottom,
                mouseX, mouseY, listedEntries(), listedScrollOffset(), listedSelection(),
                !isUntamedMode() && !dragonListLoaded);
        if (isUntamedMode()) {
            tabPanel.drawOnlyTab(guiGraphics, leftPos, topPos, CodexTab.ECOLOGY, TAB_ECOLOGY);
        } else {
            tabPanel.drawTabs(guiGraphics, leftPos, topPos, activeTab,
                    TAB_PHYSIOLOGY, TAB_PHYSIOLOGY_CLOSED,
                    TAB_ECOLOGY, TAB_ECOLOGY_CLOSED,
                    TAB_ALLY, TAB_ALLY_CLOSED,
                    TAB_ABILITIES, TAB_ABILITIES_CLOSED);
        }
        detailPanel.draw(guiGraphics, this.font, shownTab(), getSelectedEntry(),
                leftPos, topPos, mouseX, mouseY, ecologyPage, ecologyPanel, allyPanel, abilitiesPanel,
                allyList, allyScrollOffset,
                !isUntamedMode() && rerollPanel == null && rerollDragonId != null && rerollDragonId.equals(selectedDragonId));
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        dragonRenderer.drawDragonPortrait(guiGraphics, this.minecraft, getSelectedEntry(), leftPos, topPos, mouseX, mouseY);
        if (rerollPanel != null) {
            rerollPanel.render(guiGraphics, this.font, width, height, mouseX, mouseY);
        } else {
            detailPanel.drawTraitTooltip(guiGraphics, this.font, shownTab(), getSelectedEntry(),
                    leftPos, topPos, mouseX, mouseY);
            detailPanel.drawNameTooltip(guiGraphics, this.font, shownTab(), getSelectedEntry(),
                    leftPos, topPos, mouseX, mouseY);
            dragonListPanel.drawNameTooltip(guiGraphics, this.font, listLeft, listTop, mouseX, mouseY,
                    listedEntries(), listedScrollOffset());
            if (rerollDragonId != null && rerollDragonId.equals(selectedDragonId) && shownTab() == CodexTab.PHYSIOLOGY) {
                guiGraphics.drawString(font, Component.translatable("saintsdragons.gui.trait_reroll.select_slot"),
                        leftPos + CodexLayout.TRAITS_OFFSET_X, topPos + CodexLayout.TRAITS_OFFSET_Y - 11,
                        CodexLayout.TEXT_COLOR, false);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (rerollPanel != null) {
            rerollPanel.mouseClicked(mouseX, mouseY, button);
            if (rerollPanel.closeRequested()) {
                rerollPanel = null;
            }
            return true;
        }
        if (button == 0) {
            CodexDragonEntry selected = getSelectedEntry();
            if (selected != null && selected.entityId().equals(rerollDragonId) && shownTab() == CodexTab.PHYSIOLOGY) {
                int traitX = CodexLayout.getTraitRowX(leftPos, CodexLayout.TRAIT_TEXT_WIDTH);
                for (int slot = 1; slot <= selected.traits().size(); slot++) {
                    int traitY = CodexLayout.getTraitRowY(topPos, slot - 1);
                    if (mouseX >= traitX && mouseX < traitX + CodexLayout.TRAIT_TEXT_WIDTH
                            && mouseY >= traitY && mouseY < traitY + font.lineHeight) {
                        rerollPanel = new CodexTraitRerollPanel(selected, slot);
                        return true;
                    }
                }
            }
            if (shownTab() == CodexTab.ECOLOGY && handleEcologyLinkClick(mouseX, mouseY)) {
                return true;
            }
            if (handleBookmarkClick(mouseX, mouseY)) {
                return true;
            }
            if (handleTabClick(mouseX, mouseY)) {
                return true;
            }

            int listLeft = CodexLayout.getListLeft(leftPos);
            int listTop = CodexLayout.getListTop(topPos);
            UUID clickedId = dragonListPanel.handleClick(mouseX, mouseY, this.font, listLeft, listTop,
                    listedEntries(), listedScrollOffset());
            if (clickedId != null) {
                CodexDragonEntry clickedEntry = listedEntries().stream()
                        .filter(entry -> clickedId.equals(entry.entityId()))
                        .findFirst()
                        .orElse(null);
                if (isUntamedMode()) {
                    selectedSpeciesId = clickedId;
                } else {
                    selectedDragonId = clickedId;
                    updateRemoveEntryButtonState();
                }
                ecologyPage = 1;
                ecologyPanel.resetLinkScroll();
                updateEcologyWidgetVisibility();

                if (clickedEntry != null) {
                    playDragonGrumble(clickedEntry.dragonType());
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleEcologyLinkClick(double mouseX, double mouseY) {
        boolean clicked = ecologyPanel.handleLinkClick(mouseX, mouseY,
                page -> ecologyPage = page,
                this::updateEcologyWidgetVisibility);
        if (clicked) {
            playCodexFlipSound();
        }
        return clicked;
    }

    private boolean handleBookmarkClick(double mouseX, double mouseY) {
        CodexMode clicked = bookmarkPanel.handleClick(mouseX, mouseY, leftPos, topPos, codexMode);
        if (clicked == null) {
            return false;
        }
        if (clicked != codexMode) {
            codexMode = clicked;
            ecologyPage = 1;
            ecologyPanel.resetLinkScroll();
            abilitiesPanel.resetScroll();
            updateModeWidgets();
            playCodexFlipSound();
        }
        return true;
    }

    private boolean isUntamedMode() {
        return codexMode == CodexMode.UNTAMED;
    }

    private CodexTab shownTab() {
        return isUntamedMode() ? CodexTab.ECOLOGY : activeTab;
    }

    private List<CodexDragonEntry> listedEntries() {
        return isUntamedMode() ? speciesEntries : dragonEntries;
    }

    private UUID listedSelection() {
        return isUntamedMode() ? selectedSpeciesId : selectedDragonId;
    }

    private int listedScrollOffset() {
        return isUntamedMode() ? speciesScrollOffset : listScrollOffset;
    }

    private void updateModeWidgets() {
        boolean tamed = !isUntamedMode();
        if (refreshEntryButton != null) {
            refreshEntryButton.visible = tamed;
        }
        if (removeEntryButton != null) {
            removeEntryButton.visible = tamed;
        }
        ecologyPanel.setUntamed(!tamed);
        updateRemoveEntryButtonState();
        updateAllyWidgetVisibility();
        updateEcologyWidgetVisibility();
    }

    private boolean handleTabClick(double mouseX, double mouseY) {
        CodexTab clicked = isUntamedMode() ? null : tabPanel.handleClick(mouseX, mouseY, leftPos, topPos);
        if (clicked == null) {
            return false;
        }
        activeTab = clicked;
        if (activeTab == CodexTab.ECOLOGY) {
            ecologyPage = 1;
            ecologyPanel.resetLinkScroll();
        }
        abilitiesPanel.resetScroll();
        updateAllyWidgetVisibility();
        updateEcologyWidgetVisibility();
        playCodexFlipSound();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (rerollPanel != null) {
            rerollPanel.mouseScrolled(mouseX, mouseY, delta);
            return true;
        }
        if (shownTab() == CodexTab.ECOLOGY) {
            if (ecologyPanel.handleLinkScroll(mouseX, mouseY, delta)
                    || ecologyPanel.handleItemScroll(mouseX, mouseY, delta)) {
                return true;
            }
        }
        if (shownTab() == CodexTab.ABILITIES && abilitiesPanel.handleScroll(mouseX, mouseY, delta)) {
            return true;
        }
        if (shownTab() == CodexTab.ALLY) {
            if (allyList.size() > CodexLayout.MAX_VISIBLE_ALLIES) {
                if (delta < 0 && allyScrollOffset < allyList.size() - CodexLayout.MAX_VISIBLE_ALLIES) {
                    allyScrollOffset++;
                } else if (delta > 0 && allyScrollOffset > 0) {
                    allyScrollOffset--;
                }
                return true;
            }
        }
        if (isUntamedMode()) {
            if (speciesEntries.size() > CodexLayout.MAX_VISIBLE_DRAGONS) {
                if (delta < 0 && speciesScrollOffset < speciesEntries.size() - CodexLayout.MAX_VISIBLE_DRAGONS) {
                    speciesScrollOffset++;
                } else if (delta > 0 && speciesScrollOffset > 0) {
                    speciesScrollOffset--;
                }
                return true;
            }
            return false;
        }
        if (dragonEntries.size() > CodexLayout.MAX_VISIBLE_DRAGONS) {
            if (delta < 0 && listScrollOffset < dragonEntries.size() - CodexLayout.MAX_VISIBLE_DRAGONS) {
                listScrollOffset++;
            } else if (delta > 0 && listScrollOffset > 0) {
                listScrollOffset--;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (rerollPanel != null) {
            if (keyCode == 256) {
                rerollPanel = null;
            } else if (keyCode == 257 || keyCode == 335 || keyCode == 32) {
                rerollPanel.startRoll();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void receiveTraitReroll(MessageDragonTraitRerollState message) {
        if (rerollPanel != null) {
            rerollPanel.receive(message);
        }
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return rerollPanel != null || super.charTyped(character, modifiers);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return rerollPanel != null || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return rerollPanel != null || super.mouseReleased(mouseX, mouseY, button);
    }

    public void updateDragonList(List<CodexDragonEntry> entries, Set<BiomeSpawnConfig> habitatOnly) {
        ecologyPanel.updateHabitats(habitatOnly);
        dragonListLoaded = true;
        dragonEntries.clear();
        dragonEntries.addAll(entries);
        dragonEntries.sort(Comparator.comparing(entry -> entry.displayName().toLowerCase()));

        if (pendingSelectionId != null) {
            for (CodexDragonEntry entry : dragonEntries) {
                if (Objects.equals(entry.entityId(), pendingSelectionId)) {
                    selectedDragonId = entry.entityId();
                    break;
                }
            }
            pendingSelectionId = null;
        }

        if (selectedDragonId != null && dragonEntries.stream().noneMatch(entry -> selectedDragonId.equals(entry.entityId()))) {
            selectedDragonId = null;
        }

        listScrollOffset = Math.min(listScrollOffset, Math.max(0, dragonEntries.size() - CodexLayout.MAX_VISIBLE_DRAGONS));
        if (refreshEntryButton != null) {
            refreshEntryButton.active = true;
        }
        updateRemoveEntryButtonState();
    }

    public void updateAllyList(List<String> newAllyList) {
        this.allyList = new ArrayList<>(newAllyList);
        this.allyList.sort(String.CASE_INSENSITIVE_ORDER);
        this.allyScrollOffset = Math.min(allyScrollOffset, Math.max(0, allyList.size() - CodexLayout.MAX_VISIBLE_ALLIES));
    }

    public void addAlly(String username) {
        if (!allyList.contains(username)) {
            allyList.add(username);
            allyList.sort(String.CASE_INSENSITIVE_ORDER);
            allyScrollOffset = Math.min(allyScrollOffset, Math.max(0, allyList.size() - CodexLayout.MAX_VISIBLE_ALLIES));
        }
    }

    public void removeAlly(String username) {
        allyList.removeIf(name -> name.equalsIgnoreCase(username));
        allyScrollOffset = Math.min(allyScrollOffset, Math.max(0, allyList.size() - CodexLayout.MAX_VISIBLE_ALLIES));
    }

    private CodexDragonEntry getSelectedEntry() {
        UUID selectedId = listedSelection();
        for (CodexDragonEntry entry : listedEntries()) {
            if (entry.entityId() != null && entry.entityId().equals(selectedId)) {
                return entry;
            }
        }
        return null;
    }

    private void updateRemoveEntryButtonState() {
        if (removeEntryButton != null) {
            removeEntryButton.active = !isUntamedMode() && getSelectedEntry() != null;
        }
    }

    private void promptRemoveSelectedEntry() {
        CodexDragonEntry selected = getSelectedEntry();
        if (isUntamedMode() || selected == null || selected.entityId() == null || this.minecraft == null) {
            return;
        }

        UUID dragonId = selected.entityId();
        Component title = Component.translatable(
                "saintsdragons.gui.draconic_codex.remove_entry.confirm.title",
                selected.displayName()
        );
        Component warning = Component.translatable("saintsdragons.gui.draconic_codex.remove_entry.confirm.warning");
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                NetworkHandler.sendToServer(new MessageDraconicCodexRemoveEntry(dragonId));
                dragonEntries.removeIf(entry -> dragonId.equals(entry.entityId()));
                selectedDragonId = null;
                ecologyPage = 1;
                ecologyPanel.resetLinkScroll();
            }
            this.minecraft.setScreen(this);
        }, title, warning));
    }


    private void updateAllyWidgetVisibility() {
        allyPanel.updateVisibility(shownTab() == CodexTab.ALLY);
    }

    private void updateEcologyWidgetVisibility() {
        ecologyPanel.updateWidgetVisibility(shownTab() == CodexTab.ECOLOGY, getSelectedEntry(), ecologyPage);
    }

    private void addAllyFromInput(String username) {
        NetworkHandler.sendToServer(new MessageGlobalAllyManagement(
              MessageGlobalAllyManagement.Action.ADD,
                username
        ));
    }

    private void removeAllyFromInput(String username) {
        NetworkHandler.sendToServer(new MessageGlobalAllyManagement(
                MessageGlobalAllyManagement.Action.REMOVE,
                username
        ));
    }

    private void playDragonGrumble(String dragonType) {
        if (this.minecraft == null) {
            return;
        }

        var definition = com.leon.saintsdragons.common.codex.DragonCodexRegistry.get(dragonType);
        SoundEvent grumbleSound = definition != null && definition.selectionSound() != null
                ? definition.selectionSound().get() : null;

        if (grumbleSound != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(grumbleSound, 1.0f, 0.8f));
        }
    }

    @Override
    public void onClose() {
        playCodexFlipSound();
        super.onClose();
    }

    private void playCodexFlipSound() {
        if (this.minecraft == null) {
            return;
        }
        float pitch = this.minecraft.player == null
                ? 1.0f
                : 0.95f + (this.minecraft.player.getRandom().nextFloat() * 0.1f);
        this.minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(ModSounds.DRACONIC_CODEX_FLIP.get(), pitch, 0.75f)
        );
    }

    private void requestCodexRefresh(boolean pruneMissingBoundEntries) {
        NetworkHandler.sendToServer(new MessageDraconicCodexRequest(pruneMissingBoundEntries));
    }
}
