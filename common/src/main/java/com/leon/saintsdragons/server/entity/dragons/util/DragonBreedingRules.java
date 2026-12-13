package com.leon.saintsdragons.server.entity.dragons.util;

import com.leon.saintsdragons.common.config.SaintsDragonsConfig;
import com.leon.saintsdragons.common.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class DragonBreedingRules {
    private DragonBreedingRules() {
    }

    public static boolean isEnabled() {
        return SaintsDragonsConfig.isDragonBreedingEnabled();
    }

    public static boolean isColdOverworld(Level level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD
                && level.getBiome(pos).is(ModTags.Biomes.COLD_DRAGON_BREEDING_BIOMES);
    }

    public static boolean checkEnabled(Player player) {
        if (isEnabled()) {
            return true;
        }
        if (player != null && !player.level().isClientSide) {
            player.displayClientMessage(Component.translatable("entity.saintsdragons.dragon.breeding_disabled"), true);
        }
        return false;
    }
}
