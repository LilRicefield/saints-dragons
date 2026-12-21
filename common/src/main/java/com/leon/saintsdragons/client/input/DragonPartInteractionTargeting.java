package com.leon.saintsdragons.client.input;

import com.leon.saintsdragons.client.debug.DragonDebugClient;
import com.leon.saintsdragons.server.entity.base.DragonPartEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public final class DragonPartInteractionTargeting {
    private static boolean pickingInteraction;
    private static @Nullable BlockHitResult partMiss;

    private DragonPartInteractionTargeting() {
    }

    // Vanilla can replace an entity hit beyond melee reach with a MISS.
    // Match only that exact pick, without retaining the entity or its level.
    public static void rememberMiss(BlockHitResult miss, EntityHitResult entityHit) {
        partMiss = entityHit.getEntity() instanceof DragonPartEntity ? miss : null;
    }

    static boolean needsRepick(@Nullable HitResult hit) {
        return hit != null && (hit == partMiss
                || hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof DragonPartEntity);
    }

    public static @Nullable HitResult pick(Minecraft minecraft) {
        HitResult originalHit = minecraft.hitResult;
        if (!needsRepick(originalHit)
                || minecraft.level == null || minecraft.player == null || minecraft.gameMode == null
                || minecraft.getCameraEntity() == null || pickingInteraction) {
            return originalHit;
        }

        if (originalHit instanceof EntityHitResult entityHit && DragonDebugClient.allowed()
                && (minecraft.player.getMainHandItem().is(Items.DEBUG_STICK) || minecraft.player.getOffhandItem().is(Items.DEBUG_STICK))) {
            Entity parent = ((DragonPartEntity) entityHit.getEntity()).getDragonParent();
            if (parent != null) return new EntityHitResult(parent, entityHit.getLocation());
        }
        Entity originalCrosshairEntity = minecraft.crosshairPickEntity;
        try {
            pickingInteraction = true;
            minecraft.gameRenderer.pick(1.0F);
            return minecraft.hitResult;
        } finally {
            pickingInteraction = false;
            minecraft.hitResult = originalHit;
            minecraft.crosshairPickEntity = originalCrosshairEntity;
        }
    }

    public static Predicate<Entity> filter(Predicate<Entity> predicate) {
        return filter(predicate, Minecraft.getInstance().getCameraEntity(), pickingInteraction);
    }

    public static Predicate<Entity> filter(Predicate<Entity> predicate, @Nullable Entity viewer, boolean interaction) {
        return predicate.and(entity -> !(entity instanceof DragonPartEntity part)
                || !interaction && !part.ridesWith(viewer));
    }
}
