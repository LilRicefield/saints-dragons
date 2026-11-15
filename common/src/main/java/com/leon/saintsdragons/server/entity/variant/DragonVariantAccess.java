package com.leon.saintsdragons.server.entity.variant;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.platform.Services;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DragonVariantAccess {
    private static final ResourceLocation IGNIVORUS = SaintsDragonsCommon.rl("ignivorus");
    private static final ResourceLocation IVORY = SaintsDragonsCommon.rl("ivory");
    private static final Set<UUID> DEVELOPERS = Set.of(
            UUID.fromString("8223eaca-1fee-4727-ac4d-cc7f175db732"),
            UUID.fromString("89469488-2559-4283-9806-6aa2b5e5bd4e")
    );

    private DragonVariantAccess() {
    }

    public static boolean canSelect(DragonEntity dragon, ResourceLocation variant, @Nullable Entity actor) {
        return !IGNIVORUS.equals(dragon.getDragonSpeciesId())
                || !IVORY.equals(variant)
                || actor instanceof Player player && DEVELOPERS.contains(player.getUUID())
                || Services.PLATFORM.isDevelopmentEnvironment();
    }

    public static Map<String, ResourceLocation> selectableVariants(DragonEntity dragon, @Nullable Entity actor) {
        Map<String, ResourceLocation> variants = dragon.getTextureVariantIdNameMap();
        variants.entrySet().removeIf(entry -> !canSelect(dragon, entry.getValue(), actor));
        return variants;
    }
}
