package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.particle.raevyx.RaevyxVfxColor;
import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import java.util.Map;
import java.util.WeakHashMap;

public final class RaevyxStormAuraParticles {
    private static final String[][] ANCHORS = {
            {"headController"}, {"neck1Controller"}, {"neck2Controller"}, {"neck3Controller"}, {"bodyBone"},
            {"tail1"}, {"tail2"}, {"tail3"}, {"tail4"}, {"tail5"},
            {"leftwing"}, {"leftwingarm"}, {"rightwing"}, {"rightwingarm"},
            {"leftlegpart"}, {"leftanklepart"}, {"leftfemurpart"},
            {"rightlegpart"}, {"rightanklepart"}, {"rightfemurpart"}, {"leftouterphalanges"},
            {"justleft"}, {"justleft2"}, {"justleft3"}, {"justleft4"} ,{"leftmostmiddlephalanges"}, {"leftmiddlephalanges"}, {"leftinnerphalanges"},
            {"rightouterphalanges"}, {"justright"}, {"justright2"}, {"justright3"}, {"justright4"} ,{"rightmostmiddlephalanges"}, {"rightmiddlephalanges"},
            {"rightinnerphalanges"}, {"thagomizer"}, {"spine1"}, {"spine2"}, {"spine3"}, {"spine4"}, {"spine5"}, {"spine6"}, {"spine7"}, {"spine8"}, {"spine9"}, {"spine10"}, {"spine11"},
            {"leftwingwebbing"}, {"leftwingarmwebbing"}, {"leftinnerphalangeswebbing"}, {"leftmiddlephalangeswebbing"}, {"leftmostmiddlephalangeswebbing"}, {"leftouterphalangeswebbing"},
            {"rightwingwebbing"}, {"rightwingarmwebbing"}, {"rightinnerphalangeswebbing"}, {"rightmiddlephalangeswebbing"}, {"rightmostmiddlephalangeswebbing"}, {"rightouterphalangeswebbing"}
    };
    private static final Map<Raevyx, Integer> LAST_TICK = new WeakHashMap<>();

    public static boolean samplesBone(String name) {
        for (String[] anchor : ANCHORS) if (anchor[0].equals(name)) return true;
        return false;
    }

    public static void emit(Raevyx dragon, BakedGeoModel model, Map<String, Matrix4f> transforms, float partialTick) {
        if (model == null || !dragon.isAlive() || !dragon.isStormAuraActive()
                || ShaderPassCompatibility.isIrisShadowPass()) return;
        Integer previous = LAST_TICK.get(dragon);
        if (previous != null && previous == dragon.tickCount) return;
        var faces = DragonBoneSurfaceSampler.animatedSurfaces(model, transforms, ANCHORS);
        if (faces.isEmpty()) return;
        LAST_TICK.put(dragon, dragon.tickCount);
        double totalArea = faces.get(faces.size() - 1).cumulativeArea();
        Vec3 origin = new Vec3(Mth.lerp(partialTick, dragon.xOld, dragon.getX()),
                Mth.lerp(partialTick, dragon.yOld, dragon.getY()),
                Mth.lerp(partialTick, dragon.zOld, dragon.getZ()));
        var random = dragon.getRandom();
        RaevyxVfxColor color = RaevyxVfxColor.fromRgb(dragon.getVfxColor());
        for (int layer = 0; layer < 6; layer++) {
            int count = layer < 2 ? 3 : layer == 2 ? 30 : layer == 3 ? 12 : layer == 4 ? 12 : 8;
            var type = switch (layer) {
                case 0 -> ModParticles.RAEVYX_STORM_AURA.get();
                case 1 -> ModParticles.RAEVYX_STORM_ZAP.get();
                case 2, 4 -> ModParticles.RAEVYX_STORM_EMITTER.get();
                case 5 -> ModParticles.RAEVYX_STORM_FIRE_SPEC.get();
                default -> ModParticles.RAEVYX_STORM_STAR.get();
            };
            for (int i = 0; i < count; i++) {
                Vec3 point = DragonBoneSurfaceSampler.sample(faces,
                        (i + random.nextDouble()) * totalArea / count, random).add(origin);
                Vec3 drift = dragon.getDeltaMovement().scale(0.7).add(
                        (random.nextDouble() - 0.5) * 0.16, random.nextDouble() * 0.08,
                        (random.nextDouble() - 0.5) * 0.16);
                var particle = Minecraft.getInstance().particleEngine.createParticle(type,
                        point.x, point.y, point.z, drift.x, drift.y, drift.z);
                if (particle != null) {
                    if (layer == 4) particle.setColor(0.0F, 0.0F, 0.0F);
                    else particle.setColor(color.red(), color.green(), color.blue());
                }
            }
        }
    }
}
