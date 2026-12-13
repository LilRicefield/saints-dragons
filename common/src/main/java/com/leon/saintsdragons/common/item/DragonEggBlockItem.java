package com.leon.saintsdragons.common.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

public final class DragonEggBlockItem extends BlockItem {
    public DragonEggBlockItem(Block block) {
        super(block, new Properties());
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.SNOW)) {
            return place(new SnowPlacementContext(context));
        }
        return super.useOn(context);
    }

    private static final class SnowPlacementContext extends BlockPlaceContext {
        SnowPlacementContext(UseOnContext context) {
            super(context);
            // Vanilla replaces only one layer. Let normal placement replace the whole stack in one step.
            replaceClicked = true;
        }
    }
}
