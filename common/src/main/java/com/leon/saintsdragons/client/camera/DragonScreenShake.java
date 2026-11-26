package com.leon.saintsdragons.client.camera;

import com.leon.saintsdragons.server.entity.interfaces.ShakesScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class DragonScreenShake {
    private static final double SEARCH_RADIUS = 64.0D;
    private static final float MAX_INTENSITY = 2.0F;
    private static final double CAMERA_STRENGTH = 0.5D;

    private static ClientLevel activeLevel;
    private static Entity activeViewer;
    private static float previousTarget;
    private static float previousIntensity;
    private static float intensity;

    private DragonScreenShake() {
    }

    public static void tick(Minecraft minecraft) {
        var level = minecraft.level;
        Entity viewer = minecraft.getCameraEntity();
        if (level != activeLevel || viewer != activeViewer) {
            activeLevel = level;
            activeViewer = viewer;
            clear();
        }
        if (level == null || viewer == null || minecraft.options.screenEffectScale().get() <= 0.0D) {
            clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        float target = findIntensity(level, viewer);
        previousIntensity = intensity;
        // Average two ticks and interpolate between them on render frames.
        intensity = (previousTarget + target) * 0.5F;
        previousTarget = target;
    }

    public static Vec3 sample(Entity viewer, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (viewer != activeViewer || minecraft.level != activeLevel || activeLevel == null) {
            return Vec3.ZERO;
        }
        float blend = Mth.clamp(partialTick, 0.0F, 1.0F);
        double scale = Mth.lerp(blend, previousIntensity, intensity)
                * CAMERA_STRENGTH * minecraft.options.screenEffectScale().get();
        if (scale <= 0.0D) {
            return Vec3.ZERO;
        }

        double time = viewer.tickCount + (double) blend;
        return new Vec3(
                Math.sin(time * 1.2D + 0.4D) * 0.2D * scale,
                Math.sin(time * 1.8D + 0.9D) * 0.2D * scale,
                Math.sin(time * 1.5D + 1.6D) * 0.5D * scale
        );
    }

    private static float findIntensity(ClientLevel level, Entity viewer) {
        float strongest = 0.0F;
        var searchBox = viewer.getBoundingBox().inflate(SEARCH_RADIUS);
        Vec3 viewerPosition = viewer.position();
        for (Mob source : level.getEntitiesOfClass(Mob.class, searchBox, mob -> mob instanceof ShakesScreen)) {
            ShakesScreen shake = (ShakesScreen) source;
            float amount = shake.getScreenShakeAmount(1.0F);
            double radius = shake.getShakeDistance();
            if (amount <= 0.0F || radius <= 0.0D || !shake.canFeelShake(viewer)) {
                continue;
            }
            double distanceSquared = source.getBoundingBox().distanceToSqr(viewerPosition);
            double falloff = Math.max(0.0D, 1.0D - distanceSquared / (radius * radius));
            strongest = Math.max(strongest, (float) (amount * falloff));
        }
        return Math.min(strongest, MAX_INTENSITY);
    }

    private static void clear() {
        previousTarget = 0.0F;
        previousIntensity = 0.0F;
        intensity = 0.0F;
    }
}
