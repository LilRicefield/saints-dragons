package com.leon.saintsdragons.server.entity.ability;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class DragonFrostEffects {
    private DragonFrostEffects() {
    }

    public static void freeze(LivingEntity target, int fullyFrozenTicks) {
        if (!target.canFreeze()) {
            return;
        }
        int frozenTicks = target.getTicksRequiredToFreeze() + Math.max(0, fullyFrozenTicks) * 2;
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), frozenTicks));
    }

    public static void snowBurst(LivingEntity target, RandomSource random, int particles) {
        if (!(target.level() instanceof ServerLevel server)) {
            return;
        }

        double surfaceRadius = Math.max(0.25D, target.getBbWidth() * 0.3D);
        for (int i = 0; i < particles; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double vertical = random.nextDouble() * Math.PI * 0.25D;
            Vec3 direction = new Vec3(Math.cos(angle), vertical, Math.sin(angle)).normalize();
            double speed = 0.12D + random.nextDouble() * 0.28D;
            double particleY = target.getY()
                    + target.getBbHeight() * (0.25D + random.nextDouble() * 0.5D);

            server.sendParticles(
                    ParticleTypes.SNOWFLAKE,
                    target.getX() + direction.x * surfaceRadius,
                    particleY,
                    target.getZ() + direction.z * surfaceRadius,
                    0,
                    direction.x,
                    direction.y,
                    direction.z,
                    speed
            );
        }
    }
}
