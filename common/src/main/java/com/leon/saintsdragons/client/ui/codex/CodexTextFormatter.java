package com.leon.saintsdragons.client.ui.codex;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CodexTextFormatter {
    private static final String HEADER_PREFIX = "# ";
    private static final Pattern EMPHASIS = Pattern.compile(
            "\\*\\*(?!\\s)(.+?)(?<!\\s)\\*\\*(?!\\*)|\\*(?![\\s*])(.+?)(?<![\\s*])\\*");
    private static final String ELLIPSIS = "...";
    private static final Pattern DUPLICATE_NUMBER = Pattern.compile(" \\(\\d+\\)$");

    private CodexTextFormatter() {
    }

    public static List<FormattedCharSequence> wrap(Font font, String text, int width) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String raw : text.split("\\R", -1)) {
            if (raw.isBlank()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(font.split(formatLine(raw.stripTrailing()), width));
            }
        }
        return lines;
    }

    public static String shorten(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        Matcher number = DUPLICATE_NUMBER.matcher(text);
        boolean numbered = number.find();
        String start = numbered ? text.substring(0, number.start()) : text;
        String end = ELLIPSIS + (numbered ? number.group() : "");
        return font.plainSubstrByWidth(start, Math.max(0, width - font.width(end))).stripTrailing() + end;
    }

    private static Component formatLine(String line) {
        MutableComponent formatted = Component.empty();
        if (!line.startsWith(HEADER_PREFIX)) {
            appendEmphasis(formatted, line, Style.EMPTY);
            return formatted;
        }
        String header = line.substring(HEADER_PREFIX.length());
        int tagStart = header.endsWith(")") ? header.lastIndexOf(" (") : -1;
        int titleEnd = tagStart > 0 ? tagStart : header.length();
        appendEmphasis(formatted, header.substring(0, titleEnd), Style.EMPTY.applyFormat(ChatFormatting.BOLD));
        appendEmphasis(formatted, header.substring(titleEnd), Style.EMPTY);
        return formatted;
    }

    private static void appendEmphasis(MutableComponent target, String text, Style style) {
        Matcher matcher = EMPHASIS.matcher(text);
        int plainStart = 0;
        while (matcher.find()) {
            appendPlain(target, text.substring(plainStart, matcher.start()), style);
            if (matcher.group(1) != null) {
                appendEmphasis(target, matcher.group(1), style.applyFormat(ChatFormatting.BOLD));
            } else {
                appendEmphasis(target, matcher.group(2), style.applyFormat(ChatFormatting.ITALIC));
            }
            plainStart = matcher.end();
        }
        appendPlain(target, text.substring(plainStart), style);
    }

    private static void appendPlain(MutableComponent target, String text, Style style) {
        if (!text.isEmpty()) {
            target.append(Component.literal(text).setStyle(style));
        }
    }
}
