package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import com.leon.saintsdragons.server.entity.trait.DragonTraitReroll;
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
    public enum SetResult {
        SUCCESS,
        LOCKED_SLOT,
        LOCKED_FAMILY,
        INVALID_SLOT,
        INVALID_TRAIT,
        DUPLICATE_FAMILY
    }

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
                ResourceLocation family = DragonTraitRegistry.family(id);
                if (updated.size() < slots && !families.contains(family)) {
                    updated.add(id);
                    if (!DragonTraitRegistry.isStackable(family)) {
                        families.add(family);
                    }
                }
            }
            updated.addAll(DragonTraitRegistry.roll(dragon.getRandom(), families, slots - updated.size(),
                    dragon.getElementalDamageProfile()));
            if (!updated.equals(rolledTraits)) {
                rolledTraits = List.copyOf(updated);
            }
            checkedVariant = variant;
            checkedRevision = revision;
        }
        return rolledTraits;
    }

    public SetResult setSlot(int slot, ResourceLocation traitId) {
        if (dragon.level().isClientSide || slot < 1 || slot > DragonTraitRegistry.MAX_TRAITS) {
            return SetResult.INVALID_SLOT;
        }
        initialize();
        DragonVariantDefinition variant = SaintsDragonVariantRegistry.get(
                dragon.getDragonSpeciesId(), dragon.getCodexTextureVariantId());
        List<DragonTraitDefinition> guaranteed = DragonTraitRegistry.resolve(variant);
        if (slot <= guaranteed.size()) {
            return SetResult.LOCKED_SLOT;
        }
        DragonTraitDefinition replacement = DragonTraitRegistry.get(traitId);
        if (replacement == null || replacement.roll() == null) {
            return SetResult.INVALID_TRAIT;
        }
        ResourceLocation family = replacement.roll().family();
        if (guaranteed.stream().anyMatch(trait -> DragonTraitRegistry.family(trait.id()).equals(family))) {
            return SetResult.LOCKED_FAMILY;
        }
        int index = slot - guaranteed.size() - 1;
        if (index > rolledTraits.size()) {
            return SetResult.INVALID_SLOT;
        }
        List<ResourceLocation> updated = new ArrayList<>(rolledTraits);
        int previous = -1;
        if (!DragonTraitRegistry.isStackable(family)) {
            for (int i = 0; i < updated.size(); i++) {
                if (DragonTraitRegistry.family(updated.get(i)).equals(family)) {
                    previous = i;
                    break;
                }
            }
        }
        if (index == updated.size()) {
            if (previous >= 0) {
                return SetResult.DUPLICATE_FAMILY;
            }
            updated.add(replacement.id());
        } else {
            if (previous >= 0 && previous != index) {
                updated.set(previous, updated.get(index));
            }
            updated.set(index, replacement.id());
        }
        if (!updated.equals(rolledTraits)) {
            rolledTraits = List.copyOf(updated);
        }
        return SetResult.SUCCESS;
    }

    public DragonTraitReroll.Options rerollOptions(int slot) {
        if (dragon.level().isClientSide || slot < 1 || slot > DragonTraitRegistry.MAX_TRAITS) {
            return new DragonTraitReroll.Options(DragonTraitReroll.Status.INVALID_SLOT, null, List.of(), -1);
        }
        initialize();
        DragonVariantDefinition variant = SaintsDragonVariantRegistry.get(
                dragon.getDragonSpeciesId(), dragon.getCodexTextureVariantId());
        List<DragonTraitDefinition> guaranteed = DragonTraitRegistry.resolve(variant);
        if (slot <= guaranteed.size()) {
            return new DragonTraitReroll.Options(DragonTraitReroll.Status.LOCKED_SLOT, guaranteed.get(slot - 1).id(), List.of(), -1);
        }
        int index = slot - guaranteed.size() - 1;
        if (index >= rolledTraits.size()) {
            return new DragonTraitReroll.Options(DragonTraitReroll.Status.INVALID_SLOT, null, List.of(), -1);
        }
        ResourceLocation currentTrait = rolledTraits.get(index);
        if (DragonTraitRegistry.tier(currentTrait) == 0) {
            return new DragonTraitReroll.Options(DragonTraitReroll.Status.INVALID_TRAIT, currentTrait, List.of(), index);
        }
        Set<ResourceLocation> excludedFamilies = new HashSet<>();
        for (DragonTraitDefinition trait : guaranteed) {
            excludedFamilies.add(DragonTraitRegistry.family(trait.id()));
        }
        for (ResourceLocation id : rolledTraits) {
            ResourceLocation family = DragonTraitRegistry.family(id);
            if (!DragonTraitRegistry.isStackable(family)) {
                excludedFamilies.add(family);
            }
        }
        List<ResourceLocation> families = DragonTraitReroll.eligibleFamilies(currentTrait, excludedFamilies,
                dragon.getElementalDamageProfile());
        return new DragonTraitReroll.Options(families.isEmpty() ? DragonTraitReroll.Status.NO_CANDIDATES
                : DragonTraitReroll.Status.SUCCESS, currentTrait, families, index);
    }

    public DragonTraitReroll.Result rerollSlot(int slot, ResourceLocation expectedTrait) {
        DragonTraitReroll.Options options = rerollOptions(slot);
        if (options.status() != DragonTraitReroll.Status.SUCCESS) {
            return DragonTraitReroll.Result.failure(options.status());
        }
        ResourceLocation currentTrait = options.currentTrait();
        if (!currentTrait.equals(DragonTraitRegistry.normalizeId(expectedTrait))) {
            return DragonTraitReroll.Result.failure(DragonTraitReroll.Status.STALE_TRAIT);
        }
        Set<ResourceLocation> excludedFamilies = new HashSet<>(DragonTraitRegistry.rollableFamilies());
        excludedFamilies.removeAll(options.families());
        DragonTraitDefinition replacement = DragonTraitReroll.roll(dragon.getRandom(), currentTrait, excludedFamilies,
                dragon.getElementalDamageProfile());
        if (replacement == null) {
            return DragonTraitReroll.Result.failure(DragonTraitReroll.Status.NO_CANDIDATES);
        }
        List<ResourceLocation> updated = new ArrayList<>(rolledTraits);
        updated.set(options.rolledIndex(), replacement.id());
        rolledTraits = List.copyOf(updated);
        return new DragonTraitReroll.Result(DragonTraitReroll.Status.SUCCESS, currentTrait, replacement.id());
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
        ListTag values = tag.getList(SAVE_KEY, Tag.TAG_STRING);
        for (int i = 0; i < values.size() && ids.size() < DragonTraitRegistry.MAX_TRAITS; i++) {
            ResourceLocation id = ResourceLocation.tryParse(values.getString(i));
            if (id != null) {
                ids.add(DragonTraitRegistry.normalizeId(id));
            }
        }
        return List.copyOf(ids);
    }

    public static void writeTraitIds(CompoundTag tag, List<ResourceLocation> ids) {
        ListTag values = new ListTag();
        for (ResourceLocation id : ids) {
            values.add(StringTag.valueOf(DragonTraitRegistry.normalizeId(id).toString()));
        }
        tag.put(SAVE_KEY, values);
    }
}
