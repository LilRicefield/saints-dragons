package com.leon.saintsdragons.forge.mixin;

import com.leon.saintsdragons.forge.entity.part.ForgePartIndex;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

@Mixin(Level.class)
public abstract class LevelPartQueryMixin implements ForgePartIndex.Holder {
    @Unique private ForgePartIndex saintsdragons$partIndex;

    @Override
    public void saintsdragons$invalidatePartIndex() {
        saintsdragons$partIndex = null;
    }

    @Unique
    private Iterator<?> saintsdragons$nearbyParts(Collection<?> parts, AABB box, @Nullable EntityTypeTest<?, ?> type) {
        if (parts.isEmpty() || !(parts instanceof ObjectCollection<?>)) return parts.iterator();
        ForgePartIndex index = saintsdragons$partIndex;
        if (index == null || !index.matches(parts)) {
            index = new ForgePartIndex(parts);
            saintsdragons$partIndex = index;
        }
        return type == null ? index.candidates(box) : index.candidates(box, type);
    }

    // Restrict the redirect to Forge's loop. Leave getPartEntities() itself and ID lookup untouched.
    @Redirect(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
            slice = @Slice(from = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;")),
            at = @At(value = "INVOKE", remap = false, target = "Ljava/util/Collection;iterator()Ljava/util/Iterator;"),
            require = 0)
    private Iterator<?> saintsdragons$partsForBox(Collection<?> parts, Entity except, AABB box, Predicate<?> predicate) {
        return saintsdragons$nearbyParts(parts, box, null);
    }

    @Redirect(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
            slice = @Slice(from = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;")),
            at = @At(value = "INVOKE", remap = false, target = "Ljava/util/Collection;iterator()Ljava/util/Iterator;"),
            require = 0)
    private Iterator<?> saintsdragons$partsForType(Collection<?> parts, EntityTypeTest<?, ?> type, AABB box,
                                                  Predicate<?> predicate, List<?> result, int limit) {
        return saintsdragons$nearbyParts(parts, box, type);
    }
}
