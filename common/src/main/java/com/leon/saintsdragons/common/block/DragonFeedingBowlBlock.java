package com.leon.saintsdragons.common.block;

import com.leon.saintsdragons.common.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class DragonFeedingBowlBlock extends BaseEntityBlock {
    public static final int MEALS_PER_PIXEL = 4;
    public static final int MAX_MEALS = 6 * MEALS_PER_PIXEL;
    public static final IntegerProperty MEALS = IntegerProperty.create("meals", 0, MAX_MEALS);
    private static final VoxelShape TRAY_SHAPE = box(-8, 0, -8, 24, 10, 24);

    public DragonFeedingBowlBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MEALS, 0));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.saintsdragons.dragon_feeding_bowl", MAX_MEALS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MEALS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TRAY_SHAPE;
    }

    @Override
    public DragonFeedingBowlBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DragonFeedingBowlBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        Item meal = ModItems.HEARTY_DRAGON_MEAL.get();
        ItemStack held = player.getItemInHand(hand);
        int stored = state.getValue(MEALS);
        if (held.is(meal)) {
            if (!level.isClientSide && stored < MAX_MEALS
                    && level.setBlockAndUpdate(pos, state.setValue(MEALS, stored + 1))) {
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Let a meal in the off hand insert before treating an empty main hand as a withdrawal.
        if (stored == 0 || hand != InteractionHand.MAIN_HAND || !held.isEmpty() || player.getOffhandItem().is(meal)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.setBlockAndUpdate(pos, state.setValue(MEALS, stored - 1))) {
            ItemStack recovered = new ItemStack(meal);
            if (!player.addItem(recovered)) {
                player.drop(recovered, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock())) {
            int stored = state.getValue(MEALS);
            ItemStack meal = new ItemStack(ModItems.HEARTY_DRAGON_MEAL.get());
            while (stored > 0) {
                int count = Math.min(stored, meal.getMaxStackSize());
                popResource(level, pos, meal.copyWithCount(count));
                stored -= count;
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
