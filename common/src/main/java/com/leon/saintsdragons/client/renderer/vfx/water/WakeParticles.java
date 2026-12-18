package com.leon.saintsdragons.client.renderer.vfx.water;

import com.leon.saintsdragons.client.particle.RaevyxStormAuraParticle;
import com.leon.saintsdragons.common.registry.ModParticles;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** One tick's particle budget, shared by all visible wakes. */
final class WakeParticles {
    private static final RandomSource RANDOM = RandomSource.create();
    final Vec3 camera;
    private final ParticleEngine engine;
    private final ClientLevel level;
    private final ParticleStatus setting;
    private int sprintRemaining;

    WakeParticles(ParticleEngine engine, ClientLevel level, Vec3 camera, ParticleStatus setting) {
        this.engine = engine;
        this.level = level;
        this.camera = camera;
        this.setting = setting;
        this.sprintRemaining = switch (setting) {
            case ALL -> 14;
            case DECREASED -> 4;
            case MINIMAL -> 0;
        };
    }

    /** Start at the water sample that received the pressure. The downstroke produces the biggest burst. */
    void sprintImpact(double x, double surface, double z, double outwardX, double outwardZ, float pressure) {
        int count = Math.min(sprintRemaining, Math.min(4, Math.round(pressure * 21)));
        if (count == 0 || !lit(x, surface, z)) return;
        sprintRemaining -= count;
        Vec3 point = new Vec3(x, surface + 0.08D, z);
        for (int i = 0; i < count; i++) {
            double speed = 0.06D + RANDOM.nextDouble() * 0.18D;
            double rise = 0.05D + RANDOM.nextDouble() * 0.13D;
            sparkle(point, new Vec3(outwardX * speed, rise, outwardZ * speed), 1.25F);
        }
    }

    /** Catch the light on the rise, at the apex and as the spray falls back to the surface. */
    void spray(List<DragonFlightWakes.Drop> drops) {
        if (setting == ParticleStatus.MINIMAL) return;
        int remaining = setting == ParticleStatus.DECREASED ? 4 : 16;
        for (var drop : drops) {
            if (!drop.sparklesAt(setting)) continue;
            double x = drop.x + drop.vx * drop.age;
            double y = drop.heightAt(drop.age);
            double z = drop.z + drop.vz * drop.age;
            if (!lit(x, y, z)) continue;
            Vec3 drift = new Vec3(drop.vx * 0.45D, 0.009D * (drop.duration - 2 * drop.age), drop.vz * 0.45D);
            sparkle(new Vec3(x, y, z), drift, 1.0F);
            if (--remaining == 0) break;
        }
    }

    private boolean lit(double x, double y, double z) {
        if (camera.distanceToSqr(x, y, z) > 32 * 32) return false;
        BlockPos pos = BlockPos.containing(x, y, z);
        return level.hasChunkAt(pos) && level.getMaxLocalRawBrightness(pos) >= 7;
    }

    /** One twinkling star and two smaller glows spreading from the same point. */
    void sparkle(Vec3 point, Vec3 drift, float scale) {
        for (int i = 0; i < 3; i++) {
            boolean star = i == 0;
            Vec3 velocity = drift.offsetRandom(RANDOM, 0.085F);
            var particle = engine.createParticle(star
                            ? ModParticles.RAEVYX_STORM_STAR.get() : ModParticles.RAEVYX_STORM_EMITTER.get(),
                    point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
            if (particle instanceof RaevyxStormAuraParticle glint) {
                glint.setColor(0.80F, 0.95F, 1.0F);
                glint.setLifetime(6 + RANDOM.nextInt(5));
                glint.scaleVisualSize(scale * (star ? 0.65F : 1.1F) * (0.8F + RANDOM.nextFloat() * 0.4F));
                if (star) glint.enableTwinkle();
            }
        }
    }
}
