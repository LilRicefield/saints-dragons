package com.leon.saintsdragons.server.entity.trait;

import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public record DragonTraitDefinition(ResourceLocation id, DragonStatModifiers modifiers, @Nullable Roll roll) {
    public DragonTraitDefinition(ResourceLocation id, DragonStatModifiers modifiers) {
        this(id, modifiers, null);
    }

    public record Roll(ResourceLocation family, int weight, boolean stackable) {
        public Roll(ResourceLocation family, int weight) {
            this(family, weight, false);
        }

        public Roll {
            Objects.requireNonNull(family, "family");
            if (weight <= 0) {
                throw new IllegalArgumentException("Dragon trait roll weight must be positive");
            }
        }
    }

    public DragonTraitDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(modifiers, "modifiers");
    }

    public String translationKey() {
        return "trait." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }
}
