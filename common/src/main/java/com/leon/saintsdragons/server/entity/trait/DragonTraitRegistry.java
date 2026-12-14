package com.leon.saintsdragons.server.entity.trait;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Sentinel;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Ironhide;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Renewal;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.TierRoll;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Ravager;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Predator;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Ferocity;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Sanguine;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Resonance;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Tenacious;
import com.leon.saintsdragons.common.config.dragon.profile.DragonTraitStatProfile.Fortitude;
import com.leon.saintsdragons.common.config.dragon.DragonStatModifiers;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.util.version.Ids;
import net.minecraft.util.RandomSource;
import com.leon.saintsdragons.server.entity.variant.DragonVariantDefinition;
import com.leon.saintsdragons.server.entity.variant.SaintsDragonVariantRegistry;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

public final class DragonTraitRegistry {
    public static final int MAX_TRAITS = 3;
    public static final ResourceLocation ANCIENT = SaintsDragonsCommon.rl("ancient");
    public static final ResourceLocation SENTINEL = SaintsDragonsCommon.rl("sentinel");
    public static final ResourceLocation SENTINEL_I = SaintsDragonsCommon.rl("sentinel_1");
    public static final ResourceLocation SENTINEL_II = SaintsDragonsCommon.rl("sentinel_2");
    public static final ResourceLocation SENTINEL_III = SaintsDragonsCommon.rl("sentinel_3");
    public static final ResourceLocation SENTINEL_IV = SaintsDragonsCommon.rl("sentinel_4");
    public static final ResourceLocation SENTINEL_V = SaintsDragonsCommon.rl("sentinel_5");
    public static final ResourceLocation IRONHIDE = SaintsDragonsCommon.rl("ironhide");
    public static final ResourceLocation IRONHIDE_I = SaintsDragonsCommon.rl("ironhide_1");
    public static final ResourceLocation IRONHIDE_II = SaintsDragonsCommon.rl("ironhide_2");
    public static final ResourceLocation IRONHIDE_III = SaintsDragonsCommon.rl("ironhide_3");
    public static final ResourceLocation IRONHIDE_IV = SaintsDragonsCommon.rl("ironhide_4");
    public static final ResourceLocation IRONHIDE_V = SaintsDragonsCommon.rl("ironhide_5");
    public static final ResourceLocation RENEWAL = SaintsDragonsCommon.rl("renewal");
    public static final ResourceLocation RENEWAL_I = SaintsDragonsCommon.rl("renewal_1");
    public static final ResourceLocation RENEWAL_II = SaintsDragonsCommon.rl("renewal_2");
    public static final ResourceLocation RENEWAL_III = SaintsDragonsCommon.rl("renewal_3");
    public static final ResourceLocation RENEWAL_IV = SaintsDragonsCommon.rl("renewal_4");
    public static final ResourceLocation RENEWAL_V = SaintsDragonsCommon.rl("renewal_5");
    public static final ResourceLocation RAVAGER = SaintsDragonsCommon.rl("ravager");
    public static final ResourceLocation RAVAGER_I = SaintsDragonsCommon.rl("ravager_1");
    public static final ResourceLocation RAVAGER_II = SaintsDragonsCommon.rl("ravager_2");
    public static final ResourceLocation RAVAGER_III = SaintsDragonsCommon.rl("ravager_3");
    public static final ResourceLocation RAVAGER_IV = SaintsDragonsCommon.rl("ravager_4");
    public static final ResourceLocation RAVAGER_V = SaintsDragonsCommon.rl("ravager_5");
    public static final ResourceLocation PREDATOR = SaintsDragonsCommon.rl("predator");
    public static final ResourceLocation FEROCITY = SaintsDragonsCommon.rl("ferocity");
    public static final ResourceLocation SANGUINE = SaintsDragonsCommon.rl("sanguine");
    public static final ResourceLocation PREDATOR_I = SaintsDragonsCommon.rl("predator_1");
    public static final ResourceLocation PREDATOR_II = SaintsDragonsCommon.rl("predator_2");
    public static final ResourceLocation PREDATOR_III = SaintsDragonsCommon.rl("predator_3");
    public static final ResourceLocation PREDATOR_IV = SaintsDragonsCommon.rl("predator_4");
    public static final ResourceLocation PREDATOR_V = SaintsDragonsCommon.rl("predator_5");
    public static final ResourceLocation RESONANCE = SaintsDragonsCommon.rl("resonance");
    public static final ResourceLocation RESONANCE_I = SaintsDragonsCommon.rl("resonance_1");
    public static final ResourceLocation RESONANCE_II = SaintsDragonsCommon.rl("resonance_2");
    public static final ResourceLocation RESONANCE_III = SaintsDragonsCommon.rl("resonance_3");
    public static final ResourceLocation RESONANCE_IV = SaintsDragonsCommon.rl("resonance_4");
    public static final ResourceLocation RESONANCE_V = SaintsDragonsCommon.rl("resonance_5");
    public static final ResourceLocation TENACIOUS = SaintsDragonsCommon.rl("tenacious");
    public static final ResourceLocation TENACIOUS_I = SaintsDragonsCommon.rl("tenacious_1");
    public static final ResourceLocation TENACIOUS_II = SaintsDragonsCommon.rl("tenacious_2");
    public static final ResourceLocation TENACIOUS_III = SaintsDragonsCommon.rl("tenacious_3");
    public static final ResourceLocation FORTITUDE = SaintsDragonsCommon.rl("fortitude");
    public static final ResourceLocation FORTITUDE_I = SaintsDragonsCommon.rl("fortitude_1");
    public static final ResourceLocation FORTITUDE_II = SaintsDragonsCommon.rl("fortitude_2");
    public static final ResourceLocation FORTITUDE_III = SaintsDragonsCommon.rl("fortitude_3");
    public static final ResourceLocation FORTITUDE_IV = SaintsDragonsCommon.rl("fortitude_4");
    public static final ResourceLocation FORTITUDE_V = SaintsDragonsCommon.rl("fortitude_5");
    private static final Map<ResourceLocation, DragonTraitDefinition> DEFAULTS = createDefaults();

    private static Map<ResourceLocation, DragonTraitDefinition> createDefaults() {
        Map<ResourceLocation, DragonTraitDefinition> defaults = new LinkedHashMap<>(Map.ofEntries(
            Map.entry(ANCIENT, new DragonTraitDefinition(ANCIENT, IgnivorusStatProfile.AncientTrait.MODIFIERS)),
            Map.entry(SENTINEL_I, sentinel(SENTINEL_I, Sentinel.I_HEALTH_MULTIPLIER, Sentinel.I_ROLL_WEIGHT)),
            Map.entry(SENTINEL_II, sentinel(SENTINEL_II, Sentinel.II_HEALTH_MULTIPLIER, Sentinel.II_ROLL_WEIGHT)),
            Map.entry(SENTINEL_III, sentinel(SENTINEL_III, Sentinel.III_HEALTH_MULTIPLIER, Sentinel.III_ROLL_WEIGHT)),
            Map.entry(SENTINEL_IV, sentinel(SENTINEL_IV, Sentinel.IV_HEALTH_MULTIPLIER, Sentinel.IV_ROLL_WEIGHT)),
            Map.entry(SENTINEL_V, sentinel(SENTINEL_V, Sentinel.V_HEALTH_MULTIPLIER, Sentinel.V_ROLL_WEIGHT)),
            Map.entry(IRONHIDE_I, ironhide(IRONHIDE_I, Ironhide.I_ARMOR_BONUS, Ironhide.I_ROLL_WEIGHT)),
            Map.entry(IRONHIDE_II, ironhide(IRONHIDE_II, Ironhide.II_ARMOR_BONUS, Ironhide.II_ROLL_WEIGHT)),
            Map.entry(IRONHIDE_III, ironhide(IRONHIDE_III, Ironhide.III_ARMOR_BONUS, Ironhide.III_ROLL_WEIGHT)),
            Map.entry(IRONHIDE_IV, ironhide(IRONHIDE_IV, Ironhide.IV_ARMOR_BONUS, Ironhide.IV_ROLL_WEIGHT)),
            Map.entry(IRONHIDE_V, ironhide(IRONHIDE_V, Ironhide.V_ARMOR_BONUS, Ironhide.V_ROLL_WEIGHT)),
            Map.entry(RENEWAL_I, renewal(RENEWAL_I, Renewal.I_REGENERATION_PER_SECOND, TierRoll.I_WEIGHT)),
            Map.entry(RENEWAL_II, renewal(RENEWAL_II, Renewal.II_REGENERATION_PER_SECOND, TierRoll.II_WEIGHT)),
            Map.entry(RENEWAL_III, renewal(RENEWAL_III, Renewal.III_REGENERATION_PER_SECOND, TierRoll.III_WEIGHT)),
            Map.entry(RENEWAL_IV, renewal(RENEWAL_IV, Renewal.IV_REGENERATION_PER_SECOND, TierRoll.IV_WEIGHT)),
            Map.entry(RENEWAL_V, renewal(RENEWAL_V, Renewal.V_REGENERATION_PER_SECOND, TierRoll.V_WEIGHT)),
            Map.entry(RAVAGER_I, ravager(RAVAGER_I, Ravager.I_DAMAGE_MULTIPLIER, TierRoll.I_WEIGHT)),
            Map.entry(RAVAGER_II, ravager(RAVAGER_II, Ravager.II_DAMAGE_MULTIPLIER, TierRoll.II_WEIGHT)),
            Map.entry(RAVAGER_III, ravager(RAVAGER_III, Ravager.III_DAMAGE_MULTIPLIER, TierRoll.III_WEIGHT)),
            Map.entry(RAVAGER_IV, ravager(RAVAGER_IV, Ravager.IV_DAMAGE_MULTIPLIER, TierRoll.IV_WEIGHT)),
            Map.entry(RAVAGER_V, ravager(RAVAGER_V, Ravager.V_DAMAGE_MULTIPLIER, TierRoll.V_WEIGHT)),
            Map.entry(PREDATOR_I, predator(PREDATOR_I, Predator.I_DAMAGE_BONUS, TierRoll.I_WEIGHT)),
            Map.entry(PREDATOR_II, predator(PREDATOR_II, Predator.II_DAMAGE_BONUS, TierRoll.II_WEIGHT)),
            Map.entry(PREDATOR_III, predator(PREDATOR_III, Predator.III_DAMAGE_BONUS, TierRoll.III_WEIGHT)),
            Map.entry(PREDATOR_IV, predator(PREDATOR_IV, Predator.IV_DAMAGE_BONUS, TierRoll.IV_WEIGHT)),
            Map.entry(PREDATOR_V, predator(PREDATOR_V, Predator.V_DAMAGE_BONUS, TierRoll.V_WEIGHT)),
            Map.entry(RESONANCE_I, resonance(RESONANCE_I, Resonance.I_DAMAGE_MULTIPLIER, TierRoll.I_WEIGHT)),
            Map.entry(RESONANCE_II, resonance(RESONANCE_II, Resonance.II_DAMAGE_MULTIPLIER, TierRoll.II_WEIGHT)),
            Map.entry(RESONANCE_III, resonance(RESONANCE_III, Resonance.III_DAMAGE_MULTIPLIER, TierRoll.III_WEIGHT)),
            Map.entry(RESONANCE_IV, resonance(RESONANCE_IV, Resonance.IV_DAMAGE_MULTIPLIER, TierRoll.IV_WEIGHT)),
            Map.entry(RESONANCE_V, resonance(RESONANCE_V, Resonance.V_DAMAGE_MULTIPLIER, TierRoll.V_WEIGHT)),
            Map.entry(TENACIOUS_I, tenacious(TENACIOUS_I, Tenacious.I_DAMAGE_REDUCTION, Tenacious.I_ROLL_WEIGHT)),
            Map.entry(TENACIOUS_II, tenacious(TENACIOUS_II, Tenacious.II_DAMAGE_REDUCTION, Tenacious.II_ROLL_WEIGHT)),
            Map.entry(TENACIOUS_III, tenacious(TENACIOUS_III, Tenacious.III_DAMAGE_REDUCTION, Tenacious.III_ROLL_WEIGHT)),
            Map.entry(FORTITUDE_I, fortitude(FORTITUDE_I, Fortitude.I_TOUGHNESS_BONUS, TierRoll.I_WEIGHT)),
            Map.entry(FORTITUDE_II, fortitude(FORTITUDE_II, Fortitude.II_TOUGHNESS_BONUS, TierRoll.II_WEIGHT)),
            Map.entry(FORTITUDE_III, fortitude(FORTITUDE_III, Fortitude.III_TOUGHNESS_BONUS, TierRoll.III_WEIGHT)),
            Map.entry(FORTITUDE_IV, fortitude(FORTITUDE_IV, Fortitude.IV_TOUGHNESS_BONUS, TierRoll.IV_WEIGHT)),
            Map.entry(FORTITUDE_V, fortitude(FORTITUDE_V, Fortitude.V_TOUGHNESS_BONUS, TierRoll.V_WEIGHT))));
        int[] weights = {TierRoll.I_WEIGHT, TierRoll.II_WEIGHT, TierRoll.III_WEIGHT, TierRoll.IV_WEIGHT, TierRoll.V_WEIGHT};
        for (int tier = 1; tier <= weights.length; tier++) {
            addCombatTrait(defaults, FEROCITY, tier, weights[tier - 1], tier * Ferocity.CHANCE_PER_TIER, 0.0D, true);
            addCombatTrait(defaults, SANGUINE, tier, weights[tier - 1], 0.0D, tier * Sanguine.LIFESTEAL_PER_TIER, false);
        }
        return Map.copyOf(defaults);
    }

    private static void addCombatTrait(Map<ResourceLocation, DragonTraitDefinition> defaults, ResourceLocation family,
                                       int tier, int weight, double critChance, double lifesteal, boolean stackable) {
        ResourceLocation id = family.withSuffix("_" + tier);
        DragonStatModifiers modifiers = new DragonStatModifiers(1.0D, 1.0D, Map.of(), null,
                0.0D, 0.0D, 0.0D, 0.0D, 1.0D, 0.0D, critChance, lifesteal);
        defaults.put(id, new DragonTraitDefinition(id, modifiers, new DragonTraitDefinition.Roll(family, weight, stackable)));
    }
    private static volatile Map<ResourceLocation, DragonTraitDefinition> definitions = DEFAULTS;
    private static volatile long revision;

    private DragonTraitRegistry() {
    }

    public static ResourceLocation normalizeId(ResourceLocation id) {
        if (!id.getNamespace().equals(SaintsDragonsCommon.MOD_ID)) {
            return id;
        }
        return switch (id.getPath()) {
            case "ravanger" -> RAVAGER;
            case "ravanger_1" -> RAVAGER_I;
            case "ravanger_2" -> RAVAGER_II;
            case "ravanger_3" -> RAVAGER_III;
            case "ravanger_4" -> RAVAGER_IV;
            case "ravanger_5" -> RAVAGER_V;
            default -> id;
        };
    }

    @Nullable
    public static DragonTraitDefinition get(ResourceLocation id) {
        return definitions.get(normalizeId(id));
    }

    public static List<ResourceLocation> rollableFamilies() {
        return definitions.values().stream().filter(trait -> trait.roll() != null)
                .map(trait -> trait.roll().family()).distinct()
                .sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    }

    public static List<Integer> rollableTiers(ResourceLocation family) {
        List<Integer> tiers = new ArrayList<>();
        for (int tier = 1; tier <= 5; tier++) {
            DragonTraitDefinition trait = get(Ids.of(family.getNamespace(), family.getPath() + "_" + tier));
            if (trait != null && trait.roll() != null && trait.roll().family().equals(family)) {
                tiers.add(tier);
            }
        }
        return List.copyOf(tiers);
    }

    public static List<Integer> rollableTiers(ResourceLocation family, DragonElementalDamage.Profile profile) {
        return rollableTiers(family).stream().filter(tier -> canRoll(
                get(Ids.of(family.getNamespace(), family.getPath() + "_" + tier)), profile)).toList();
    }

    private static boolean canRoll(@Nullable DragonTraitDefinition trait, DragonElementalDamage.Profile profile) {
        return trait != null && trait.roll() != null
                && (trait.modifiers().elementalDamage() == 1.0D || profile.hasElementalAttacks());
    }

    public static boolean isStackable(ResourceLocation family) {
        family = normalizeId(family);
        boolean found = false;
        for (DragonTraitDefinition trait : definitions.values()) {
            if (trait.roll() != null && trait.roll().family().equals(family)) {
                if (!trait.roll().stackable()) {
                    return false;
                }
                found = true;
            }
        }
        return found;
    }

    public static DragonStatModifiers modifiers(List<DragonTraitDefinition> traits) {
        return modifiers(traits, UnaryOperator.identity());
    }

    public static DragonStatModifiers modifiers(List<DragonTraitDefinition> traits, UnaryOperator<String> canonicalName) {
        Map<ResourceLocation, DragonStatModifiers> grouped = new LinkedHashMap<>();
        for (DragonTraitDefinition trait : traits) {
            grouped.merge(family(trait.id()), trait.modifiers().remapAbilities(canonicalName), DragonStatModifiers::stack);
        }
        DragonStatModifiers result = DragonStatModifiers.NONE;
        for (DragonStatModifiers modifiers : grouped.values()) {
            result = result.combine(modifiers);
        }
        return result;
    }

    public static int tier(ResourceLocation id) {
        id = normalizeId(id);
        DragonTraitDefinition trait = get(id);
        if (trait == null || trait.roll() == null) {
            return 0;
        }
        ResourceLocation family = trait.roll().family();
        for (int tier : rollableTiers(family)) {
            if (id.equals(Ids.of(family.getNamespace(), family.getPath() + "_" + tier))) {
                return tier;
            }
        }
        return 0;
    }

    public static long revision() {
        return revision;
    }

    private static DragonTraitDefinition sentinel(ResourceLocation id, double health, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(health, 1.0D, Map.of(), null),
                new DragonTraitDefinition.Roll(SENTINEL, weight, true));
    }

    private static DragonTraitDefinition ironhide(ResourceLocation id, double armorBonus, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null, armorBonus),
                new DragonTraitDefinition.Roll(IRONHIDE, weight, true));
    }

    private static DragonTraitDefinition renewal(ResourceLocation id, double regeneration, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null, 0.0D, regeneration),
                new DragonTraitDefinition.Roll(RENEWAL, weight));
    }

    private static DragonTraitDefinition ravager(ResourceLocation id, double damageMultiplier, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, damageMultiplier, Map.of(), null),
                new DragonTraitDefinition.Roll(RAVAGER, weight, true));
    }

    private static DragonTraitDefinition predator(ResourceLocation id, double damageBonus, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null,
                0.0D, 0.0D, 0.0D, 0.0D, 1.0D, damageBonus), new DragonTraitDefinition.Roll(PREDATOR, weight, true));
    }

    private static DragonTraitDefinition resonance(ResourceLocation id, double damageMultiplier, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null,
                0.0D, 0.0D, 0.0D, 0.0D, damageMultiplier), new DragonTraitDefinition.Roll(RESONANCE, weight, true));
    }

    private static DragonTraitDefinition tenacious(ResourceLocation id, double reduction, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null, 0.0D, 0.0D, reduction),
                new DragonTraitDefinition.Roll(TENACIOUS, weight));
    }

    private static DragonTraitDefinition fortitude(ResourceLocation id, double toughness, int weight) {
        return new DragonTraitDefinition(id, new DragonStatModifiers(1.0D, 1.0D, Map.of(), null, 0.0D, 0.0D, 0.0D, toughness),
                new DragonTraitDefinition.Roll(FORTITUDE, weight));
    }

    public static ResourceLocation family(ResourceLocation id) {
        id = normalizeId(id);
        DragonTraitDefinition definition = definitions.get(id);
        return definition != null && definition.roll() != null ? definition.roll().family() : id;
    }

    public static List<ResourceLocation> roll(RandomSource random) {
        return roll(random, Set.of(), MAX_TRAITS);
    }

    public static List<ResourceLocation> roll(RandomSource random, Set<ResourceLocation> excludedFamilies, int slots) {
        return roll(random, excludedFamilies, slots, DragonElementalDamage.Profile.NONE);
    }

    public static List<ResourceLocation> roll(RandomSource random, Set<ResourceLocation> excludedFamilies, int slots,
                                               DragonElementalDamage.Profile profile) {
        Map<ResourceLocation, List<DragonTraitDefinition>> families = new TreeMap<>(Comparator.comparing(ResourceLocation::toString));
        definitions.values().stream().filter(trait -> canRoll(trait, profile)
                        && !excludedFamilies.contains(trait.roll().family()))
                .sorted(Comparator.comparing(trait -> trait.id().toString()))
                .forEach(trait -> families.computeIfAbsent(trait.roll().family(), ignored -> new ArrayList<>()).add(trait));
        List<ResourceLocation> selected = new ArrayList<>();
        List<List<DragonTraitDefinition>> available = new ArrayList<>(families.values());
        while (selected.size() < slots && !available.isEmpty()) {
            int familyIndex = random.nextInt(available.size());
            List<DragonTraitDefinition> candidates = available.get(familyIndex);
            if (!isStackable(candidates.get(0).roll().family())) {
                available.remove(familyIndex);
            }
            long total = candidates.stream().mapToLong(trait -> trait.roll().weight()).sum();
            long draw = (long) (random.nextDouble() * total);
            for (DragonTraitDefinition candidate : candidates) {
                draw -= candidate.roll().weight();
                if (draw < 0L) {
                    selected.add(candidate.id());
                    break;
                }
            }
        }
        return List.copyOf(selected);
    }

    public static List<DragonTraitDefinition> resolve(@Nullable DragonVariantDefinition variant) {
        return resolve(variant, List.of());
    }

    public static List<DragonTraitDefinition> resolve(@Nullable DragonVariantDefinition variant, List<ResourceLocation> rolled) {
        List<ResourceLocation> ids = new ArrayList<>(variant != null ? variant.traits() : List.of());
        ids.addAll(rolled);
        List<DragonTraitDefinition> resolved = new ArrayList<>();
        Set<ResourceLocation> families = new HashSet<>();
        Set<ResourceLocation> lockedFamilies = new HashSet<>();
        int guaranteedCount = variant != null ? variant.traits().size() : 0;
        Map<ResourceLocation, DragonTraitDefinition> current = definitions;
        for (int i = 0; i < ids.size(); i++) {
            DragonTraitDefinition trait = current.get(normalizeId(ids.get(i)));
            if (trait == null) {
                continue;
            }
            ResourceLocation family = trait.roll() != null ? trait.roll().family() : trait.id();
            if (i < guaranteedCount) {
                if (!families.add(family)) {
                    continue;
                }
                lockedFamilies.add(family);
            } else if (lockedFamilies.contains(family) || !families.add(family) && !isStackable(family)) {
                continue;
            }
            resolved.add(trait);
            if (resolved.size() >= MAX_TRAITS) {
                break;
            }
        }
        return List.copyOf(resolved);
    }

    public static List<DragonTraitDefinition> resolve(ResourceLocation species, ResourceLocation variant) {
        return resolve(species, variant, List.of());
    }

    public static List<DragonTraitDefinition> resolve(ResourceLocation species, ResourceLocation variant,
                                                     List<ResourceLocation> rolled) {
        return resolve(SaintsDragonVariantRegistry.get(species, variant), rolled);
    }

    public static synchronized void replaceDatapackTraits(Map<ResourceLocation, DragonTraitDefinition> replacements) {
        Map<ResourceLocation, DragonTraitDefinition> merged = new LinkedHashMap<>(DEFAULTS);
        replacements.forEach((id, definition) -> {
            ResourceLocation normalized = normalizeId(id);
            DragonTraitDefinition.Roll roll = definition.roll();
            if (roll != null) {
                roll = new DragonTraitDefinition.Roll(normalizeId(roll.family()), roll.weight(), roll.stackable());
            }
            merged.put(normalized, new DragonTraitDefinition(normalized, definition.modifiers(), roll));
        });
        definitions = Map.copyOf(merged);
        revision++;
        SaintsDragonsCommon.LOGGER.info("Loaded {} dragon trait definition(s)", definitions.size());
    }
}
