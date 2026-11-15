package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.variant.DragonVariantDefinition;
import com.leon.saintsdragons.server.entity.variant.SaintsDragonVariantRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DragonTraitComponent {
    private static final String SAVE_KEY = "DragonTraits";
    private final DragonEntity dragon;
    private List<ResourceLocation> rolledTraits = List.of();
    private long checkedRevision = -1L;
    private DragonVariantDefinition checkedVariant;
    private boolean ready;

    public DragonTraitComponent(DragonEntity dragon) {
        this.dragon = dragon;
    }

    public void initialize() {
        if (!dragon.level().isClientSide) {
            ready = true;
            rolledTraits();
        }
    }

    public List<ResourceLocation> rolledTraits() {
        if (!ready || dragon.level().isClientSide) {
            return rolledTraits;
        }
        long revision = DragonTraitRegistry.revision();
        DragonVariantDefinition variant = SaintsDragonVariantRegistry.get(
                dragon.getDragonSpeciesId(), dragon.getCodexTextureVariantId());
        if (checkedRevision != revision || checkedVariant != variant) {
            List<DragonTraitDefinition> guaranteed = DragonTraitRegistry.resolve(variant);
            int slots = DragonTraitRegistry.MAX_TRAITS - guaranteed.size();
            Set<ResourceLocation> families = new HashSet<>();
            for (DragonTraitDefinition trait : guaranteed) {
                families.add(DragonTraitRegistry.family(trait.id()));
            }
            List<ResourceLocation> updated = new ArrayList<>();
            for (ResourceLocation id : rolledTraits) {
                if (updated.size() < slots && families.add(DragonTraitRegistry.family(id))) {
                    updated.add(id);
                }
            }
            updated.addAll(DragonTraitRegistry.roll(dragon.getRandom(), families, slots - updated.size()));
            if (!updated.equals(rolledTraits)) {
                rolledTraits = List.copyOf(updated);
            }
            checkedVariant = variant;
            checkedRevision = revision;
        }
        return rolledTraits;
    }

    public void save(CompoundTag tag) {
        initialize();
        writeTraitIds(tag, rolledTraits());
    }

    public void load(CompoundTag tag) {
        rolledTraits = readTraitIds(tag);
        ready = false;
        checkedRevision = -1L;
        checkedVariant = null;
    }

    public static List<ResourceLocation> readTraitIds(CompoundTag tag) {
        List<ResourceLocation> ids = new ArrayList<>();
        Set<ResourceLocation> families = new HashSet<>();
        ListTag values = tag.getList(SAVE_KEY, Tag.TAG_STRING);
        for (int i = 0; i < values.size() && ids.size() < DragonTraitRegistry.MAX_TRAITS; i++) {
            ResourceLocation id = ResourceLocation.tryParse(values.getString(i));
            if (id != null && families.add(DragonTraitRegistry.family(id))) {
                ids.add(id);
            }
        }
        return List.copyOf(ids);
    }

    public static void writeTraitIds(CompoundTag tag, List<ResourceLocation> ids) {
        ListTag values = new ListTag();
        for (ResourceLocation id : ids) {
            values.add(StringTag.valueOf(id.toString()));
        }
        tag.put(SAVE_KEY, values);
    }
}
