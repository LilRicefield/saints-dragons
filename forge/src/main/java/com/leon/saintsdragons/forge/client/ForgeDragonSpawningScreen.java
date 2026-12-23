package com.leon.saintsdragons.forge.client;

import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig.Option;
import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.platform.ConfigHelper;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class ForgeDragonSpawningScreen extends ForgePagedConfigScreen {
    private enum Section {
        RAEVYX,
        STEGONAUT,
        CINDERVANE,
        IGNIVORUS,
        VARASUCHUS,
        NULLJAW,
        VOLITANS,
        ATROXIIA,
        SYLVESTRIA,
        HAKUGUMA,
        OTHER
    }

    private Section section = Section.CINDERVANE;

    public ForgeDragonSpawningScreen(Screen parent) {
        super(parent, Component.translatable("saintsdragons.config_screen.spawning"));
    }

    @Override
    protected void buildEntries(List<ConfigEntry> entries) {
        SaintsDragonsConfig.bootstrap();
        switch (section) {
            case RAEVYX -> addBiomeEntries(entries, BiomeSpawnConfig.RAEVYX);
            case STEGONAUT -> addBiomeEntries(entries, BiomeSpawnConfig.STEGONAUT);
            case CINDERVANE -> addBiomeEntries(entries, BiomeSpawnConfig.CINDERVANE);
            case IGNIVORUS -> addIgnivorusEntries(entries);
            case VARASUCHUS -> addVarasuchusEntries(entries);
            case NULLJAW -> addNulljawEntries(entries);
            case VOLITANS -> addBiomeEntries(entries, BiomeSpawnConfig.VOLITANS);
            case ATROXIIA -> addBiomeEntries(entries, BiomeSpawnConfig.ATROXIIA);
            case SYLVESTRIA -> addBiomeEntries(entries, BiomeSpawnConfig.SYLVESTRIA);
            case HAKUGUMA -> addBiomeEntries(entries, BiomeSpawnConfig.HAKUGUMA);
            case OTHER -> addOtherEntries(entries);
        }
    }

    @Override
    protected void addHeaderButtons() {
        int buttonWidth = Math.min(80, (width - 84) / 8);
        int spacing = 6;
        int totalWidth = buttonWidth * 8 + spacing * 7;
        int startX = (width - totalWidth) / 2;
        int y = 32;

        addSectionButton("cindervane", Section.CINDERVANE, startX, y, buttonWidth);
        addSectionButton("stegonaut", Section.STEGONAUT, startX + (buttonWidth + spacing), y, buttonWidth);
        addSectionButton("raevyx", Section.RAEVYX, startX + (buttonWidth + spacing) * 2, y, buttonWidth);
        addSectionButton("varasuchus", Section.VARASUCHUS, startX + (buttonWidth + spacing) * 3, y, buttonWidth);
        addSectionButton("ignivorus", Section.IGNIVORUS, startX + (buttonWidth + spacing) * 4, y, buttonWidth);
        addSectionButton("volitans", Section.VOLITANS, startX + (buttonWidth + spacing) * 5, y, buttonWidth);
        addSectionButton("nulljaw", Section.NULLJAW, startX + (buttonWidth + spacing) * 6, y, buttonWidth);
        addSectionButton("other", Section.OTHER, startX + (buttonWidth + spacing) * 7, y, buttonWidth);
        addSectionButton("atroxiia", Section.ATROXIIA, width / 2 - 126, y + 22, 80);
        addSectionButton("sylvestria", Section.SYLVESTRIA, width / 2 - 40, y + 22, 80);
        addSectionButton("hakuguma", Section.HAKUGUMA, width / 2 + 46, y + 22, 80);

        addRenderableWidget(Button.builder(Component.translatable("saintsdragons.config_screen.reset"), button -> {
            resetSection();
            rebuildWidgets();
        }).bounds(width / 2 - 150, height - 28, 60, 20).build());
    }

    private void addSectionButton(String id, Section target, int x, int y, int buttonWidth) {
        addRenderableWidget(Button.builder(Component.translatable("config.saintsdragons.spawn." + id), button -> {
            if (section != target) {
                section = target;
                rebuildWidgets();
            }
        }).bounds(x, y, buttonWidth, 20).build());
    }

    @Override
    protected int getPanelTop() {
        return 82;
    }

    @Override
    protected void onSave() {
        // Spawn config values are read directly from config values; saving is handled per entry.
    }

    private void addBiomeEntries(List<ConfigEntry> entries, BiomeSpawnConfig species) {
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn." + species.id)));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.note." + species.id)));
        var enabled = species.spawningEnabled();
        entries.add(new BooleanEntry(Component.translatable(species == BiomeSpawnConfig.HAKUGUMA
                ? "config.saintsdragons.spawn.males" : "config.saintsdragons.spawn.enabled"),
                enabled::get, enabled::set, enabled::save));
        if (species == BiomeSpawnConfig.HAKUGUMA) {
            var roost = BiomeSpawnConfig.hakugumaRoost();
            entries.add(new BooleanEntry(Component.translatable("config.saintsdragons.spawn.hakuguma_roost"),
                    roost::get, roost::set, roost::save));
            entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.enabled.restart")));
        }
        if (species.habitat != null) {
            var habitat = species.habitatOnly();
            entries.add(new BooleanEntry(Component.translatable(species.habitat.label),
                    habitat::get, habitat::set, habitat::save));
        }
        var night = species.allowNightSpawning();
        entries.add(new BooleanEntry(Component.translatable("config.saintsdragons.spawn.allow_night"),
                night::get, night::set, night::save));
        for (Option option : Option.values()) {
            entries.add(new IntEntry(Component.translatable(option.label),
                    () -> species.get(option), value -> species.set(option, value), enabled::save,
                    () -> species.defaultValue(option)));
        }
    }

    private void addIgnivorusEntries(List<ConfigEntry> entries) {
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.ignivorus")));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.note.structure")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.IGNIVORUS_SPAWNING_ENABLED);
    }

    private void addVarasuchusEntries(List<ConfigEntry> entries) {
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.varasuchus")));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.note.structure")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.VARASUCHUS_SPAWNING_ENABLED);
    }

    private void addNulljawEntries(List<ConfigEntry> entries) {
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.nulljaw")));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.note.common")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.NULLJAW_SPAWNING_ENABLED);
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.weight"),
                SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT::get,
                SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT::set,
                SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.min_group"),
                SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE::get,
                SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE::set,
                SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.max_group"),
                SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE::get,
                SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE::set,
                SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE::save));
    }

    private void addOtherEntries(List<ConfigEntry> entries) {
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.other")));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.moop")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.MOOP_SPAWNING_ENABLED);
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.weight"),
                SaintsDragonsConfig.MOOP_SPAWN_WEIGHT::get,
                SaintsDragonsConfig.MOOP_SPAWN_WEIGHT::set,
                SaintsDragonsConfig.MOOP_SPAWN_WEIGHT::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.min_group"),
                SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE::get,
                SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE::set,
                SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.max_group"),
                SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE::get,
                SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE::set,
                SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE::save));

        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.barbed_pagif")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.BARBED_PAGIF_SPAWNING_ENABLED);
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.weight"),
                SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT::get,
                SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT::set,
                SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.min_group"),
                SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE::get,
                SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE::set,
                SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.max_group"),
                SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE::get,
                SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE::set,
                SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE::save));

        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.mossback")));
        addSpawnEnabledEntry(entries,
                SaintsDragonsConfig.MOSSBACK_SPAWNING_ENABLED);
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.weight"),
                SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT::get,
                SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT::set,
                SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.min_group"),
                SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE::get,
                SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE::set,
                SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE::save));
        entries.add(new IntEntry(Component.translatable("config.saintsdragons.spawn.max_group"),
                SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE::get,
                SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE::set,
                SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE::save));
    }

    private void addSpawnEnabledEntry(List<ConfigEntry> entries,
                                      ConfigHelper.BooleanValue value) {
        entries.add(new BooleanEntry(
                Component.translatable("config.saintsdragons.spawn.enabled"),
                value::get,
                value::set,
                value::save));
        entries.add(new SectionEntry(Component.translatable("config.saintsdragons.spawn.enabled.restart")));
    }

    private void resetSection() {
        switch (section) {
            case RAEVYX -> BiomeSpawnConfig.RAEVYX.reset();
            case STEGONAUT -> BiomeSpawnConfig.STEGONAUT.reset();
            case CINDERVANE -> BiomeSpawnConfig.CINDERVANE.reset();
            case IGNIVORUS -> {
                SaintsDragonsConfig.IGNIVORUS_SPAWNING_ENABLED.set(SaintsDragonsConfig.IGNIVORUS_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.IGNIVORUS_SPAWNING_ENABLED.save();
            }
            case VARASUCHUS -> {
                SaintsDragonsConfig.VARASUCHUS_SPAWNING_ENABLED.set(SaintsDragonsConfig.VARASUCHUS_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.VARASUCHUS_SPAWNING_ENABLED.save();
            }
            case NULLJAW -> {
                SaintsDragonsConfig.NULLJAW_SPAWNING_ENABLED.set(SaintsDragonsConfig.NULLJAW_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT.set(SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT_DEFAULT);
                SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE.set(SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE.set(SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.NULLJAW_SPAWNING_ENABLED.save();
                SaintsDragonsConfig.NULLJAW_SPAWN_WEIGHT.save();
                SaintsDragonsConfig.NULLJAW_MIN_GROUP_SIZE.save();
                SaintsDragonsConfig.NULLJAW_MAX_GROUP_SIZE.save();
            }
            case VOLITANS -> BiomeSpawnConfig.VOLITANS.reset();
            case ATROXIIA -> BiomeSpawnConfig.ATROXIIA.reset();
            case SYLVESTRIA -> BiomeSpawnConfig.SYLVESTRIA.reset();
            case HAKUGUMA -> BiomeSpawnConfig.HAKUGUMA.reset();
            case OTHER -> {
                SaintsDragonsConfig.MOOP_SPAWNING_ENABLED.set(SaintsDragonsConfig.MOOP_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.MOOP_SPAWN_WEIGHT.set(SaintsDragonsConfig.MOOP_SPAWN_WEIGHT_DEFAULT);
                SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE.set(SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE.set(SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.BARBED_PAGIF_SPAWNING_ENABLED.set(SaintsDragonsConfig.BARBED_PAGIF_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT.set(SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT_DEFAULT);
                SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE.set(SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE.set(SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.MOSSBACK_SPAWNING_ENABLED.set(SaintsDragonsConfig.MOSSBACK_SPAWNING_ENABLED_DEFAULT);
                SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT.set(SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT_DEFAULT);
                SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE.set(SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE.set(SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE_DEFAULT);
                SaintsDragonsConfig.MOOP_SPAWNING_ENABLED.save();
                SaintsDragonsConfig.MOOP_SPAWN_WEIGHT.save();
                SaintsDragonsConfig.MOOP_MIN_GROUP_SIZE.save();
                SaintsDragonsConfig.MOOP_MAX_GROUP_SIZE.save();
                SaintsDragonsConfig.BARBED_PAGIF_SPAWNING_ENABLED.save();
                SaintsDragonsConfig.BARBED_PAGIF_SPAWN_WEIGHT.save();
                SaintsDragonsConfig.BARBED_PAGIF_MIN_GROUP_SIZE.save();
                SaintsDragonsConfig.BARBED_PAGIF_MAX_GROUP_SIZE.save();
                SaintsDragonsConfig.MOSSBACK_SPAWNING_ENABLED.save();
                SaintsDragonsConfig.MOSSBACK_SPAWN_WEIGHT.save();
                SaintsDragonsConfig.MOSSBACK_MIN_GROUP_SIZE.save();
                SaintsDragonsConfig.MOSSBACK_MAX_GROUP_SIZE.save();
            }
        }
    }
}
