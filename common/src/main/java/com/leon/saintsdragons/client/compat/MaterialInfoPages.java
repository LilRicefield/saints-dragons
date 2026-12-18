package com.leon.saintsdragons.client.compat;

import com.leon.saintsdragons.common.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public final class MaterialInfoPages {
    private static final int SCALE_LINES = 3;

    private MaterialInfoPages() {
    }

    public record Page(String id, List<ItemStack> stacks, List<Component> lines) {
    }

    public static List<Page> pages() {
        return List.of(
                page("ancient_dragonite_fragment", 8, ModItems.ANCIENT_DRAGONITE_FRAGMENT),
                page("dragon_seal_stone", 8, ModItems.DRAGON_SEAL_STONE),
                page("dragonheart_chunk", 4, ModItems.DRAGONHEART_CHUNK, ModItems.DRAGONHEART_ORE),
                page("raw_worldroot", 4, ModItems.RAW_WORLDROOT, ModItems.DEEPSLATE_WORLDROOT_ORE),
                page("dragonbloom", 4, ModItems.RAW_DRAGONBLOOM, ModItems.DRAGONBLOOM_SEED, ModItems.DRAGONBLOOM),
                scalePage("raevyx", ModItems.RAEVYX_SCALE),
                scalePage("cindervane", ModItems.CINDERVANE_SCALE),
                scalePage("ignivorus", ModItems.IGNIVORUS_SCALE),
                scalePage("varasuchus", ModItems.VARASUCHUS_SCALE),
                scalePage("volitans", ModItems.VOLITANS_SCALE),
                scalePage("stegonaut", ModItems.STEGONAUT_SCALE),
                scalePage("atroxiia", ModItems.ATROXIIA_SCALE),
                scalePage("hakuguma", ModItems.HAKUGUMA_SCALE));
    }

    @SafeVarargs
    private static Page page(String id, int lineCount, Supplier<Item>... items) {
        List<ItemStack> stacks = Arrays.stream(items).map(item -> new ItemStack(item.get())).toList();
        return new Page(id, stacks, lines(id, lineCount));
    }

    private static Page scalePage(String species, Supplier<Item> scale) {
        Component name = Component.translatable("entity.saintsdragons." + species);
        return new Page(species + "_scale", List.of(new ItemStack(scale.get())),
                lines("dragon_scale", SCALE_LINES, name));
    }

    private static List<Component> lines(String key, int lineCount, Object... args) {
        List<Component> lines = new ArrayList<>(lineCount);
        for (int line = 1; line <= lineCount; line++) {
            lines.add(Component.translatable("info.saintsdragons." + key + "." + line, args));
        }
        return List.copyOf(lines);
    }
}
