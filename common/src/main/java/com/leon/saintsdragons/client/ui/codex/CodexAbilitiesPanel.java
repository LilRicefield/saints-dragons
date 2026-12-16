package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.client.input.DragonRideInputHandler;
import com.leon.saintsdragons.common.codex.DragonCodexRegistry;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CodexAbilitiesPanel {
    private static final int TEXT_BOX_WIDTH = 131;
    private static final int TEXT_BOX_HEIGHT = 170;
    private static final int TEXT_LINE_SPACING = 10;
    private static final int SCROLL_STEP = TEXT_LINE_SPACING * 2;
    private static final String HEADER_PREFIX = "# ";
    private String cachedType;
    private List<FormattedCharSequence> cachedLines = List.of();
    private int scrollOffset;
    private int maxScroll;
    private int boxX;
    private int boxY;

    public void draw(GuiGraphics graphics, Font font, CodexDragonEntry selected, int contentX, int contentY) {
        List<FormattedCharSequence> lines = getLines(font, selected.dragonType());
        int top = contentY + 16;
        boxX = contentX;
        boxY = top;
        maxScroll = Math.max(0, lines.size() * TEXT_LINE_SPACING - TEXT_BOX_HEIGHT);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

        graphics.enableScissor(contentX, top, contentX + TEXT_BOX_WIDTH, top + TEXT_BOX_HEIGHT);
        for (int i = 0; i < lines.size(); i++) {
            int y = top + i * TEXT_LINE_SPACING - scrollOffset;
            if (y + TEXT_LINE_SPACING <= top || y >= top + TEXT_BOX_HEIGHT) {
                continue;
            }
            graphics.drawString(font, lines.get(i), contentX, y, CodexLayout.TEXT_COLOR, false);
        }
        graphics.disableScissor();
    }

    public boolean handleScroll(double mouseX, double mouseY, double delta) {
        if (maxScroll <= 0 || delta == 0.0D
                || mouseX < boxX || mouseX > boxX + TEXT_BOX_WIDTH
                || mouseY < boxY || mouseY > boxY + TEXT_BOX_HEIGHT) {
            return false;
        }
        scrollOffset = Mth.clamp(scrollOffset - (delta > 0.0D ? SCROLL_STEP : -SCROLL_STEP), 0, maxScroll);
        return true;
    }

    public void resetScroll() {
        scrollOffset = 0;
    }

    private List<FormattedCharSequence> getLines(Font font, String dragonType) {
        if (Objects.equals(dragonType, cachedType)) {
            return cachedLines;
        }
        cachedType = dragonType;
        scrollOffset = 0;
        cachedLines = wrap(font, readText(dragonType));
        return cachedLines;
    }

    private String readText(String dragonType) {
        ResourceLocation species = DragonCodexRegistry.speciesId(dragonType);
        String text = CodexTextReader.read(Ids.of(species.getNamespace(), "abilities/" + species.getPath() + ".txt"));
        return text.isBlank() ? CodexTab.ABILITIES.description().getString() : text;
    }

    private List<FormattedCharSequence> wrap(Font font, String text) {
        Map<String, String> keys = keyNames();
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String raw : text.split("\\R", -1)) {
            if (raw.isBlank()) {
                lines.add(FormattedCharSequence.EMPTY);
                continue;
            }
            boolean header = raw.startsWith(HEADER_PREFIX);
            String body = fillKeys(header ? raw.substring(HEADER_PREFIX.length()) : raw, keys);
            lines.addAll(font.split(header ? headerLine(body) : Component.literal(body), TEXT_BOX_WIDTH));
        }
        return lines;
    }

    private static Component headerLine(String text) {
        int tagStart = text.lastIndexOf(" (");
        if (tagStart <= 0 || !text.endsWith(")")) {
            return Component.literal(text).withStyle(ChatFormatting.BOLD);
        }
        return Component.empty()
                .append(Component.literal(text.substring(0, tagStart)).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(text.substring(tagStart)));
    }

    private static String fillKeys(String text, Map<String, String> keys) {
        if (text.indexOf('{') < 0) {
            return text;
        }
        for (Map.Entry<String, String> key : keys.entrySet()) {
            text = text.replace("{" + key.getKey() + "}", key.getValue());
        }
        return text;
    }

    private static Map<String, String> keyNames() {
        Options options = Minecraft.getInstance().options;
        Map<String, KeyMapping> mappings = new LinkedHashMap<>();
        mappings.put("attack", options.keyAttack);
        mappings.put("use", options.keyUse);
        mappings.put("forward", options.keyUp);
        mappings.put("back", options.keyDown);
        mappings.put("left", options.keyLeft);
        mappings.put("right", options.keyRight);
        mappings.put("jump", options.keyJump);
        mappings.put("sneak", options.keyShift);
        mappings.put("sprint", options.keySprint);
        mappings.put("primary", DragonRideInputHandler.DRAGON_PRIMARY_ABILITY);
        mappings.put("secondary", DragonRideInputHandler.DRAGON_SECONDARY_ABILITY);
        mappings.put("channel", DragonRideInputHandler.DRAGON_TERTIARY_ABILITY);
        mappings.put("melee", DragonRideInputHandler.DRAGON_TOGGLE_MELEE);
        mappings.put("flex", DragonRideInputHandler.DRAGON_FLEX);
        Map<String, String> names = new LinkedHashMap<>();
        mappings.forEach((name, mapping) -> names.put(name, mapping.getTranslatedKeyMessage().getString()));
        return names;
    }
}
