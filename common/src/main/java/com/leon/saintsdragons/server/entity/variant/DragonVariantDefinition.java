package com.leon.saintsdragons.server.entity.variant;

import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public record DragonVariantDefinition(
        ResourceLocation id,
        ResourceLocation dragon,
        String name,
        int weight,
        int legacyId,
        @Nullable BiomeRestrictions allowedBiomes,
        @Nullable BiomeRestrictions bannedBiomes,
        AltitudeRestriction altitudeRestriction,
        StatMultipliers multipliers,
        boolean breedable,
        @Nullable StructureSpawn structureSpawn,
        @Nullable Double armor,
        double breedingChance,
        List<ResourceLocation> traits,
        int vfxColor
) {
    public static final int NO_LEGACY_ID = -1;
    public static final int NO_VFX_COLOR = -1;

    public DragonVariantDefinition(ResourceLocation id, ResourceLocation dragon, String name, int weight,
                                   int legacyId, @Nullable BiomeRestrictions allowedBiomes,
                                   @Nullable BiomeRestrictions bannedBiomes, AltitudeRestriction altitudeRestriction,
                                   StatMultipliers multipliers, boolean breedable, @Nullable StructureSpawn structureSpawn,
                                   @Nullable Double armor) {
        this(id, dragon, name, weight, legacyId, allowedBiomes, bannedBiomes, altitudeRestriction,
                multipliers, breedable, structureSpawn, armor, 0.0D);
    }

    public DragonVariantDefinition(ResourceLocation id, ResourceLocation dragon, String name, int weight,
                                   int legacyId, @Nullable BiomeRestrictions allowedBiomes,
                                   @Nullable BiomeRestrictions bannedBiomes, AltitudeRestriction altitudeRestriction,
                                   StatMultipliers multipliers, boolean breedable, @Nullable StructureSpawn structureSpawn) {
        this(id, dragon, name, weight, legacyId, allowedBiomes, bannedBiomes, altitudeRestriction,
                multipliers, breedable, structureSpawn, null);
    }

    public DragonVariantDefinition(ResourceLocation id, ResourceLocation dragon, String name, int weight,
                                   int legacyId, @Nullable BiomeRestrictions allowedBiomes,
                                   @Nullable BiomeRestrictions bannedBiomes, AltitudeRestriction altitudeRestriction) {
        this(id, dragon, name, weight, legacyId, allowedBiomes, bannedBiomes, altitudeRestriction,
                StatMultipliers.DEFAULT, true, null);
    }

    public DragonVariantDefinition(ResourceLocation id, ResourceLocation dragon, String name, int weight,
                                   int legacyId, @Nullable BiomeRestrictions allowedBiomes,
                                   @Nullable BiomeRestrictions bannedBiomes, AltitudeRestriction altitudeRestriction,
                                   StatMultipliers multipliers, boolean breedable, @Nullable StructureSpawn structureSpawn,
                                   @Nullable Double armor, double breedingChance) {
        this(id, dragon, name, weight, legacyId, allowedBiomes, bannedBiomes, altitudeRestriction,
                multipliers, breedable, structureSpawn, armor, breedingChance, List.of());
    }

    public DragonVariantDefinition(ResourceLocation id, ResourceLocation dragon, String name, int weight,
                                   int legacyId, @Nullable BiomeRestrictions allowedBiomes,
                                   @Nullable BiomeRestrictions bannedBiomes, AltitudeRestriction altitudeRestriction,
                                   StatMultipliers multipliers, boolean breedable, @Nullable StructureSpawn structureSpawn,
                                   @Nullable Double armor, double breedingChance, List<ResourceLocation> traits) {
        this(id, dragon, name, weight, legacyId, allowedBiomes, bannedBiomes, altitudeRestriction,
                multipliers, breedable, structureSpawn, armor, breedingChance, traits, NO_VFX_COLOR);
    }

    public DragonVariantDefinition {
        if (vfxColor < NO_VFX_COLOR || vfxColor > 0xFFFFFF) {
            throw new IllegalArgumentException("Invalid variant VFX color: " + vfxColor);
        }
        traits = List.copyOf(traits);
        if (traits.size() > DragonTraitRegistry.MAX_TRAITS || traits.stream().distinct().count() != traits.size()) {
            throw new IllegalArgumentException("Dragon variants must have at most three unique traits");
        }
        if (id == null) {
            throw new IllegalArgumentException("Dragon variant id must not be null");
        }
        if (dragon == null) {
            throw new IllegalArgumentException("Dragon variant dragon id must not be null");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Dragon variant name must not be blank");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("Dragon variant weight must be >= 0");
        }
        if (armor != null && (!Double.isFinite(armor) || armor < 0.0D)) {
            throw new IllegalArgumentException("Dragon variant armor must be finite and >= 0");
        }
        if (!Double.isFinite(breedingChance) || breedingChance < 0.0D || breedingChance > 1.0D) {
            throw new IllegalArgumentException("Dragon variant breeding chance must be between 0 and 1");
        }
        if (altitudeRestriction == null) {
            altitudeRestriction = AltitudeRestriction.ANY;
        }
        if (multipliers == null) {
            multipliers = StatMultipliers.DEFAULT;
        }
    }

    public boolean hasLegacyId() {
        return legacyId >= 0;
    }

    public boolean hasAllowedBiomes() {
        return allowedBiomes != null && allowedBiomes.hasAny();
    }

    public boolean hasBannedBiomes() {
        return bannedBiomes != null && bannedBiomes.hasAny();
    }

    public String translationKey() {
        if (SaintsDragonVariantRegistry.SAINTS_DRAGONS.equals(id.getNamespace())) {
            return "saintsdragons.variant." + id.getPath().replace('/', '.');
        }
        return "saintsdragons.variant." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public record BiomeRestrictions(List<ResourceLocation> biomesById, List<ResourceLocation> biomesByTag) {
        public boolean hasBiomesByIdList() {
            return biomesById != null && !biomesById.isEmpty();
        }

        public boolean hasBiomesByTagList() {
            return biomesByTag != null && !biomesByTag.isEmpty();
        }

        public boolean hasAny() {
            return hasBiomesByIdList() || hasBiomesByTagList();
        }
    }

    public record AltitudeRestriction(int min, int max) {
        public static final AltitudeRestriction ANY = new AltitudeRestriction(Integer.MIN_VALUE, Integer.MAX_VALUE);

        public boolean allows(int y) {
            return y >= min && y <= max;
        }
    }

    public record StatMultipliers(double maxHealth, double attackDamage, Map<String, Double> abilityDamage) {
        public static final StatMultipliers DEFAULT = new StatMultipliers(1.0D, 1.0D, Map.of());

        public StatMultipliers {
            abilityDamage = Map.copyOf(abilityDamage);
            if (!Double.isFinite(maxHealth) || maxHealth <= 0.0D
                    || !Double.isFinite(attackDamage) || attackDamage < 0.0D
                    || abilityDamage.values().stream().anyMatch(value -> !Double.isFinite(value) || value < 0.0D)) {
                throw new IllegalArgumentException("Invalid dragon variant stat multiplier");
            }
        }

        public double damage(String ability) {
            return abilityDamage.getOrDefault(ability, attackDamage);
        }
    }

    public record StructureSpawn(ResourceLocation structure, double chance) {
        public StructureSpawn {
            if (structure == null || !Double.isFinite(chance) || chance < 0.0D || chance > 1.0D) {
                throw new IllegalArgumentException("Invalid dragon variant structure spawn");
            }
        }
    }
}
