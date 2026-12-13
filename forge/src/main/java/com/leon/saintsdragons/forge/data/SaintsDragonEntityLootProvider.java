package com.leon.saintsdragons.forge.data;

import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import net.minecraft.advancements.critereon.EntityFlagsPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.data.loot.EntityLootSubProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LootingEnchantFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.stream.Stream;

public final class SaintsDragonEntityLootProvider extends EntityLootSubProvider {
    public SaintsDragonEntityLootProvider() {
        super(FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    public void generate() {
        add(ModEntities.ATROXIIA.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_ATROXIIA_FLESH.get(), 3, 6, true)));
        add(ModEntities.CINDERVANE.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_CINDERVANE_MEAT.get(), 2, 5, true)));
        add(ModEntities.HAKUGUMA.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_HAKUGUMA_MEAT.get(), 4, 8, true)));
        add(ModEntities.NULLJAW.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_NULLJAW_MEAT.get(), 1, 3, true)));
        add(ModEntities.RAEVYX.get(), LootTable.lootTable()
                .withPool(fixedCountPool(ModItems.RAEVYX_WINGTALON.get(), 2))
                .withPool(uniformCountPool(ModItems.RAEVYX_WING_HIDE.get(), 1, 4))
                .withPool(meatPool(ModItems.RAW_RAEVYX_MEAT.get(), 4, 8, true)));
        add(ModEntities.STEGONAUT.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_STEGONAUT_MEAT.get(), 4, 8, true)));
        add(ModEntities.SYLVESTRIA.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_SYLVESTRIA_MEAT.get(), 3, 6, true)));
        add(ModEntities.VARASUCHUS.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_VARASUCHUS_RIBS.get(), 5, 10, true)));
        add(ModEntities.IGNIVORUS.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_IGNIVORUS_MEAT.get(), 8, 16, false))
                .withPool(uniformCountPool(ModItems.IGNIVORUS_WING_HIDE.get(), 1, 4))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .setBonusRolls(ConstantValue.exactly(0))
                        .when(LootItemRandomChanceCondition.randomChance(0.35F))
                        .add(LootItem.lootTableItem(ModItems.IGNIVORUS_TOOTH.get())
                                .apply(LootingEnchantFunction.lootingMultiplier(
                                        UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .setBonusRolls(ConstantValue.exactly(0))
                        .when(LootItemRandomChanceCondition.randomChance(0.90F))
                        .add(LootItem.lootTableItem(ModItems.IGNIVORUS_HEART.get())
                                .apply(LootingEnchantFunction.lootingMultiplier(
                                        UniformGenerator.between(0.0F, 1.0F))))));

        add(ModEntities.VOLITANS.get(), LootTable.lootTable()
                .withPool(meatPool(ModItems.RAW_VOLITANS_MEAT.get(), 4, 8, true))
                .withPool(fishPool(Items.SALMON))
                .withPool(fishPool(Items.COD))
                .withPool(fishPool(Items.TROPICAL_FISH))
                .withPool(fishPool(Items.PUFFERFISH)));
    }

    private static LootPool.Builder meatPool(ItemLike item, int min, int max, boolean cooksOnFire) {
        var entry = LootItem.lootTableItem(item)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
                .apply(LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F)));
        if (cooksOnFire) {
            entry.apply(SmeltItemFunction.smelted()
                    .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                            EntityPredicate.Builder.entity().flags(
                                    EntityFlagsPredicate.Builder.flags().setOnFire(true).build()))));
        }
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .setBonusRolls(ConstantValue.exactly(0))
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().flags(
                                EntityFlagsPredicate.Builder.flags().setIsBaby(false).build())))
                .add(entry);
    }

    private static LootPool.Builder fixedCountPool(ItemLike item, int count) {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .setBonusRolls(ConstantValue.exactly(0))
                .add(LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(count)))
                        .apply(LootingEnchantFunction.lootingMultiplier(
                                UniformGenerator.between(0.0F, 1.0F))));
    }

    private static LootPool.Builder uniformCountPool(ItemLike item, int min, int max) {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .setBonusRolls(ConstantValue.exactly(0))
                .add(LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
                        .apply(LootingEnchantFunction.lootingMultiplier(
                                UniformGenerator.between(0.0F, 1.0F))));
    }

    private static LootPool.Builder fishPool(ItemLike item) {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .setBonusRolls(ConstantValue.exactly(0))
                .when(LootItemRandomChanceCondition.randomChance(0.40F))
                .add(LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                        .apply(LootingEnchantFunction.lootingMultiplier(
                                UniformGenerator.between(0.0F, 1.0F))));
    }

    @Override
    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return Stream.of(
                ModEntities.ATROXIIA.get(),
                ModEntities.CINDERVANE.get(),
                ModEntities.HAKUGUMA.get(),
                ModEntities.IGNIVORUS.get(),
                ModEntities.NULLJAW.get(),
                ModEntities.RAEVYX.get(),
                ModEntities.STEGONAUT.get(),
                ModEntities.SYLVESTRIA.get(),
                ModEntities.VARASUCHUS.get(),
                ModEntities.VOLITANS.get()
        );
    }
}
