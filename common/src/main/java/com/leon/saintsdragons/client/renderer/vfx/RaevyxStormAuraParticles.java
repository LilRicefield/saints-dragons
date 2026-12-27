package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.particle.raevyx.RaevyxVfxColor;
import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.Map;
import java.util.WeakHashMap;

public final class RaevyxStormAuraParticles {
    private static final Map<Raevyx, Integer> LAST_TICK = new WeakHashMap<>();

    public static void emit(Raevyx dragon, DragonEffectBones bones, float partialTick) {
        if (!dragon.isAlive() || !dragon.isStormAuraActive()
                || ShaderPassCompatibility.isIrisShadowPass()) return;
        Integer previous = LAST_TICK.get(dragon);
        if (previous != null && previous == dragon.tickCount) return;
        var faces = DragonBoneSurfaceSampler.animatedSurfaces(bones, 0, bones.size());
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
