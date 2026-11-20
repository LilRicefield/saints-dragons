package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.server.entity.variant.DragonVariantAccess;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.stream.Stream;

@Mixin({ChunkMap.class, ChunkSerializer.class})
public abstract class ChunkEntityLoadMixin {
    @Redirect(method = "*", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/EntityType;loadEntitiesRecursive(Ljava/util/List;Lnet/minecraft/world/level/Level;)Ljava/util/stream/Stream;"))
    private static Stream<Entity> saintsdragons$loadStoredVariants(List<? extends Tag> tags, Level level) {
        return DragonVariantAccess.loadSavedEntities(tags, level);
    }
}
