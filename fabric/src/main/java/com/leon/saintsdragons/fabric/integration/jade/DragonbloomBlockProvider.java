package com.leon.saintsdragons.fabric.integration.jade;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.block.DragonbloomBlockEntity;
import com.leon.saintsdragons.common.integration.JadeDragonbloomTooltipHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum DragonbloomBlockProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        Component timerLine = JadeDragonbloomTooltipHelper.buildTimerLine(accessor.getServerData());
        if (timerLine != null) {
            tooltip.add(timerLine);
        }
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        JadeDragonbloomTooltipHelper.appendServerData(tag,
                accessor.getBlockEntity() instanceof DragonbloomBlockEntity dragonbloom ? dragonbloom : null);
    }

    @Override
    public ResourceLocation getUid() {
        return SaintsDragonsCommon.rl("dragonbloom_timer");
    }
}
