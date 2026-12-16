package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.BufferedReader;
import java.util.Locale;

public final class CodexTextReader {
    private CodexTextReader() {
    }

    public static String read(ResourceLocation path) {
        String lang = Minecraft.getInstance().getLanguageManager().getSelected().toLowerCase(Locale.ROOT);
        String localized = read(path, lang);
        return localized.isBlank() ? read(path, "en_us") : localized;
    }

    private static String read(ResourceLocation path, String lang) {
        ResourceLocation resource = Ids.of(path.getNamespace(), "codex/" + lang + "/" + path.getPath());
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (text.length() > 0) {
                    text.append('\n');
                }
                text.append(line);
            }
            return text.toString();
        } catch (Exception ignored) {
            return "";
        }
    }
}
