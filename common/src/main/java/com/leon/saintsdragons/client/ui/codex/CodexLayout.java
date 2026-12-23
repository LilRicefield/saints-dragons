package com.leon.saintsdragons.client.ui.codex;

public final class CodexLayout {
    public static final int GUI_WIDTH = 393;
    public static final int GUI_HEIGHT = 214;
    public static final int TEXTURE_WIDTH = 444;
    public static final int TEXTURE_HEIGHT = 214;
    public static final int BOOK_U = 51;
    public static final int BOOK_V = 1;
    public static final int BOOKMARK_HEIGHT = 18;
    public static final int BOOKMARK_GAP = 1;
    public static final int BOOKMARK_OFFSET_Y = 41;
    public static final int BOOKMARK_OPEN_V = 0;
    public static final int BOOKMARK_CLOSED_V = 19;
    public static final int BOOKMARK_CLOSED_WIDTH = 14;
    public static final int TAMED_BOOKMARK_U = 0;
    public static final int TAMED_BOOKMARK_WIDTH = 40;
    public static final int TAMED_BOOKMARK_CLOSED_U = 0;
    public static final int UNTAMED_BOOKMARK_U = 42;
    public static final int UNTAMED_BOOKMARK_WIDTH = 47;
    public static final int UNTAMED_BOOKMARK_CLOSED_U = 16;
    public static final int BOOK_TOP_SKIP_WIDTH = UNTAMED_BOOKMARK_U + UNTAMED_BOOKMARK_WIDTH - BOOK_U;
    public static final int BOOK_TOP_SKIP_HEIGHT = BOOKMARK_HEIGHT - BOOK_V;
    public static final int TAB_HEIGHT = 22;
    public static final int TAB_WIDTH = 26;
    public static final int TAB_CLOSED_WIDTH = 10;
    public static final int TAB_CLOSED_HEIGHT = 22;
    public static final int ABILITIES_TAB_INDEX = 3;
    public static final int ABILITIES_TAB_DROP_Y = 22;
    public static final int MAX_VISIBLE_DRAGONS = 10;
    public static final int LIST_WIDTH = 120;
    public static final int LIST_NAME_WIDTH = 78;
    public static final int LIST_BUTTON_ROWS = 2;
    public static final int LIST_BUTTON_ROW_NAME_WIDTH = 60;
    public static final int TEXT_COLOR = 0x5B3A12;
    public static final int STAT_ICON_WIDTH = 8;
    public static final int STAT_ICON_HEIGHT = 9;
    public static final int HEALTH_ICON_OFFSET_X = 96;
    public static final int HEALTH_ICON_OFFSET_Y = 147;
    public static final int HUNGER_ICON_OFFSET_X = HEALTH_ICON_OFFSET_X + 67;
    public static final int HAPPINESS_ICON_OFFSET_X = HUNGER_ICON_OFFSET_X;
    public static final int VARIANT_ICON_OFFSET_X = HUNGER_ICON_OFFSET_X;
    public static final int BRUSHING_ICON_OFFSET_X = 231;
    public static final int BRUSHING_ICON_OFFSET_Y = 76;
    public static final int BRUSHING_ICON_SIZE = 16;
    public static final int TRAITS_OFFSET_X = BRUSHING_ICON_OFFSET_X;
    public static final int TRAITS_OFFSET_Y = BRUSHING_ICON_OFFSET_Y + BRUSHING_ICON_SIZE + 12;
    public static final int TRAIT_FRAME_OFFSET_X = BRUSHING_ICON_OFFSET_X - 2;
    public static final int TRAIT_FRAME_OFFSET_Y = TRAITS_OFFSET_Y + 12;
    public static final int TRAIT_FRAME_WIDTH = 130;
    public static final int TRAIT_FRAME_HEIGHT = 72;
    public static final int TRAIT_FIRST_ROW_OFFSET_Y = 25;
    public static final int TRAIT_ROW_SPACING = 15;
    public static final int TRAIT_TEXT_WIDTH = TRAIT_FRAME_WIDTH - 8;
    public static final int STAT_ICON_GAP_Y = 5;
    public static final int STAT_TEXT_OFFSET_Y = 1;
    public static final int NAME_BOX_X = 94;
    public static final int NAME_BOX_Y = 32;
    public static final int NAME_BOX_WIDTH = 120;
    public static final int NAME_BOX_HEIGHT = 14;
    public static final int DRAGON_RENDER_BOX_X = 113;
    public static final int DRAGON_RENDER_BOX_Y = 51;
    public static final int DRAGON_RENDER_BOX_SIZE = 85;
    public static final int MAX_VISIBLE_ALLIES = 10;

    private CodexLayout() {
    }

    public static int getTraitRowX(int leftPos, int textWidth) {
        return leftPos + TRAIT_FRAME_OFFSET_X + (TRAIT_FRAME_WIDTH - textWidth) / 2;
    }

    public static int getTraitRowY(int topPos, int slot) {
        return topPos + TRAITS_OFFSET_Y + TRAIT_FIRST_ROW_OFFSET_Y + slot * TRAIT_ROW_SPACING;
    }

    public static int getListLeft(int leftPos) {
        return leftPos + 7;
    }

    public static int getListNameWidth(int row) {
        return row < LIST_BUTTON_ROWS ? LIST_BUTTON_ROW_NAME_WIDTH : LIST_NAME_WIDTH;
    }

    public static int getListTop(int topPos) {
        return topPos + 47;
    }

    public static int getListBottom(int topPos) {
        return topPos + GUI_HEIGHT - 18;
    }

    public static int getDetailLeft(int leftPos) {
        return leftPos + 150;
    }

    public static int getDetailTop(int topPos) {
        return topPos + 44;
    }

    public static int getDetailRight(int leftPos) {
        return leftPos + GUI_WIDTH - 18;
    }

    public static int getDetailBottom(int topPos) {
        return topPos + GUI_HEIGHT - 18;
    }

    public static int getActiveTabX(int leftPos) {
        return leftPos + 366;
    }

    public static int getBookmarkY(int topPos, int index) {
        return topPos + BOOKMARK_OFFSET_Y + (BOOKMARK_HEIGHT + BOOKMARK_GAP) * index;
    }

    public static int getTabY(int topPos, int index) {
        return topPos + 24 + (TAB_HEIGHT + 2) * index + (index >= ABILITIES_TAB_INDEX ? ABILITIES_TAB_DROP_Y : 0);
    }
}
