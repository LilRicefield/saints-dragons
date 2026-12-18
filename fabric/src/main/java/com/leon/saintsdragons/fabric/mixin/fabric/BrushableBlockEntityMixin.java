package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.loot.DragonChestLootRegistry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin {
    @Shadow
    @Nullable
    private ResourceLocation lootTable;

    @ModifyVariable(method = "unpackLootTable", at = @At("STORE"))
    private ObjectArrayList<ItemStack> saintsdragons$rollDragonFind(ObjectArrayList<ItemStack> loot) {
        Level level = ((BrushableBlockEntity) (Object) this).getLevel();
        if (level != null && DragonChestLootRegistry.isSingleItemTable(lootTable)) {
            DragonChestLootRegistry.addRolledLoot(lootTable, level.getRandom(), loot);
        }
        return loot;
    }
}
