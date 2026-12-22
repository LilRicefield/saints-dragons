package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

public final class BodyHeatHaze extends Particle {
    private static final Map<Entity, WeakReference<BodyHeatHaze>> ACTIVE = new WeakHashMap<>();
    private static final int LIMIT = 48;
    private static final int PER_BONE = 4;
    private static final double MARGIN = 0.4;
    private static final double SPREAD = 1.7;
    private static final double SPACING = 1.3;
    private static final double RISE = 0.35;
    private static final float WEIGHT = 15.0F;
    private static final float FADE_IN = 1.0F / 6.0F;
    private static final float FADE_OUT = 1.0F / 10.0F;

    private final Entity owner;
    private final double[] offsets = new double[LIMIT * 3];
    private final float[] radii = new float[LIMIT];
    private int count;
    private long lastCapture;
    private long lastEngineTick;
    private float heat;
    private float previousHeat;

    private BodyHeatHaze(ClientLevel level, Entity owner) {
        super(level, owner.getX(), owner.getY(), owner.getZ());
        this.owner = owner;
        hasPhysics = false;
        lastCapture = lastEngineTick = level.getGameTime();
        updateBounds();
    }

    static void track(Entity owner, BakedGeoModel model, Map<String, Matrix4f> transforms, String[][] anchors) {
        if (!(owner.level() instanceof ClientLevel level)) return;
        WeakReference<BodyHeatHaze> reference = ACTIVE.get(owner);
        BodyHeatHaze haze = reference == null ? null : reference.get();
        if (haze == null || !haze.isAlive() || level.getGameTime() - haze.lastEngineTick > 2) {
            if (haze != null) haze.remove();
            haze = new BodyHeatHaze(level, owner);
            ACTIVE.put(owner, new WeakReference<>(haze));
            Minecraft.getInstance().particleEngine.add(haze);
        }
        haze.capture(model, transforms, anchors);
    }

    private void capture(BakedGeoModel model, Map<String, Matrix4f> transforms, String[][] anchors) {
        lastCapture = level.getGameTime();
        count = 0;
        for (var capsule : DragonBoneSurfaceSampler.animatedCapsules(model, transforms, anchors)) {
            double body = capsule.radius() + MARGIN;
            double radius = body * SPREAD;
            Vec3 axis = capsule.end().subtract(capsule.start());
            int patches = Mth.clamp(Mth.ceil(axis.length() / (radius * SPACING)), 1, PER_BONE);
            for (int i = 0; i < patches && count < LIMIT; i++) {
                Vec3 center = capsule.start().add(axis.scale((i + 0.5) / patches));
                offsets[count * 3] = center.x;
                offsets[count * 3 + 1] = center.y + body * RISE;
                offsets[count * 3 + 2] = center.z;
                radii[count++] = (float) radius;
            }
        }
    }

    @Override
    public void tick() {
        lastEngineTick = level.getGameTime();
        previousHeat = heat;
        boolean burning = !owner.isRemoved() && lastEngineTick - lastCapture <= 3;
        heat = burning ? Math.min(1.0F, heat + FADE_IN) : Math.max(0.0F, heat - FADE_OUT);
        if (heat <= 0.0F && !burning) {
            remove();
            return;
        }
        updateBounds();
    }

    private void updateBounds() {
        setPos(owner.getX(), owner.getY(), owner.getZ());
        AABB bounds = owner.getBoundingBox();
        for (int i = 0; i < count; i++) {
            Vec3 center = owner.position().add(offsets[i * 3], offsets[i * 3 + 1], offsets[i * 3 + 2]);
            bounds = bounds.minmax(new AABB(center, center).inflate(radii[i]));
        }
        setBoundingBox(bounds);
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
        if (count == 0 || ShaderPassCompatibility.isIrisShadowPass()) return;
        float strength = Mth.lerp(partialTick, previousHeat, heat);
        if (strength <= 0.0F) return;
        var haze = HeatHazeRenderer.beginStream(camera);
        if (haze == null) return;
        double x = Mth.lerp(partialTick, owner.xOld, owner.getX());
        double y = Mth.lerp(partialTick, owner.yOld, owner.getY());
        double z = Mth.lerp(partialTick, owner.zOld, owner.getZ());
        for (int i = 0; i < count; i++) {
            haze.sample(i, new Vec3(x + offsets[i * 3], y + offsets[i * 3 + 1], z + offsets[i * 3 + 2]),
                    radii[i], WEIGHT * strength);
            haze.finishSection();
        }
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }
}
