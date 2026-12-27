package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.common.block.DragonFeedingBowlBlock;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = BlockCollisions.class, priority = 1100)
public abstract class BlockCollisionsMixin {
    // The bowl's shape extends into diagonal neighbors, which vanilla only checks for moving pistons.
    @Redirect(method = "computeNext", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean saintsdragons$checkFeedingBowlCorners(BlockState state, Block movingPiston) {
        return state.is(movingPiston) || state.getBlock() instanceof DragonFeedingBowlBlock;
    }
}
