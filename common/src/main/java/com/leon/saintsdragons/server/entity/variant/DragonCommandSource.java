package com.leon.saintsdragons.server.entity.variant;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public interface DragonCommandSource {
    @Nullable
    ServerPlayer saintsdragons$getOriginalPlayer();
}
