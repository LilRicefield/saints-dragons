package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.client.particle.CindervaneFireBodyStarParticle;
import com.leon.saintsdragons.client.particle.GlowingEmitterParticle;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.IceBreath;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

public final class HakugumaIceBurstParticles {
    private static final float RELEASE_WINDOW_TICKS = 4.0F;
    private static final float SHATTER_FRAME_TICKS = 0.5F;
    private static final ResourceLocation[] SHATTER_FRAMES = frames("shared/ice/ice_shatter/ice_shatter_large", 27);
    private static final float SHATTER_DURATION = SHATTER_FRAMES.length * SHATTER_FRAME_TICKS;
    private static final float CIRCLE_FRAME_TICKS = 0.5F;
    private static final ResourceLocation[] CIRCLE_FRAMES = frames("shared/rings/circle_thinning/circle_thinning", 12);
    private static final float CIRCLE_DURATION = CIRCLE_FRAMES.length * CIRCLE_FRAME_TICKS;
    private static final Map<Hakuguma, Burst> LAST_BURST = new WeakHashMap<>();
    private static final BurstLayer SNOW = new BurstLayer(320, 0.15D, 0.24D, 0.87F, 0.95F, 1.0F);
    private static final BurstLayer STARS = new BurstLayer(96, 0.15D, 0.21D, 0.88F, 0.97F, 1.0F);
    private static final BurstLayer SPARKS = new BurstLayer(160, 0.20D, 0.25D, 0.57F, 0.83F, 1.0F);
    private static final BurstLayer OUTER_STARS = new BurstLayer(48, 0.43D, 0.09D, 0.93F, 0.98F, 1.0F);
    private static final BurstLayer OUTER_SPARKS = new BurstLayer(112, 0.49D, 0.11D, 0.70F, 0.90F, 1.0F);
    private static final float OUTER_SMOKE_CHANCE = 0.15F;
    private static final int OUTER_SMOKE_EMISSION_TICKS = 8;

    private HakugumaIceBurstParticles() {
    }

    public static void render(Hakuguma dragon, Vec3 mouth, PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (!dragon.isAlive() || dragon.isDying() || dragon.isInvisible()) return;
        long now = dragon.level().getGameTime();
        float elapsed = dragon.getIceBreathElapsedTicks(partialTick);
        float releaseAge = elapsed - IceBreath.CHARGE_END_TICK;
        if (mouth != null && releaseAge >= 0.0F && releaseAge < CIRCLE_DURATION) {
            renderReleaseCircle(poses, buffers, mouth.subtract(dragon.position()), releaseAge);
        }
        Burst burst = LAST_BURST.get(dragon);
        boolean releasing = mouth != null && releaseAge >= 0.0F && releaseAge < RELEASE_WINDOW_TICKS;
        if (!releasing && burst == null) return;

        Vec3 dragonPosition = dragon.getPosition(partialTick);
        if (releasing) {
            long castStart = now - Math.round(elapsed - partialTick);
            if (burst == null || burst.castStart() != castStart) {
                Vec3 origin = dragonPosition.add(mouth.subtract(dragon.position()));
                burst = new Burst(castStart, origin, false);
                LAST_BURST.put(dragon, burst);
                emit(dragon, origin);
            }
        }
        float age = (float) (now - burst.castStart()) + partialTick - IceBreath.CHARGE_END_TICK;
        if (age < 0.0F || age >= SHATTER_DURATION) {
            LAST_BURST.remove(dragon);
            return;
        }
        if (!burst.outerPulseEmitted() && age >= IceBreath.OUTER_PULSE_DELAY_TICKS
                && age < IceBreath.OUTER_PULSE_DELAY_TICKS + RELEASE_WINDOW_TICKS) {
            LAST_BURST.put(dragon, new Burst(burst.castStart(), burst.origin(), true));
            emitOuterPulse(dragon, burst.origin());
        }
        ResourceLocation frame = SHATTER_FRAMES[(int) (age / SHATTER_FRAME_TICKS)];
        Vec3 anchor = burst.origin().subtract(dragonPosition);
        float halfSize = Mth.lerp(age / SHATTER_DURATION, 2.50F, 3.00F);
        drawBillboard(poses, buffers, frame, anchor, halfSize, 0.85F, 0.95F, 0.90F);
    }

    private static void renderReleaseCircle(PoseStack poses, MultiBufferSource buffers, Vec3 anchor, float age) {
        ResourceLocation frame = CIRCLE_FRAMES[(int) (age / CIRCLE_FRAME_TICKS)];
        float remaining = 1.0F - age / CIRCLE_DURATION;
        float halfSize = Mth.lerp(1.0F - remaining * remaining, 0.20F, 2.60F);
        float alpha = smoothStep(age) * smoothStep((CIRCLE_DURATION - age) / 2.0F);
        drawBillboard(poses, buffers, frame, anchor, halfSize, 0.73F, 0.91F, alpha);
    }

    private static void drawBillboard(PoseStack poses, MultiBufferSource buffers, ResourceLocation frame,
                                      Vec3 anchor, float halfSize, float red, float green, float alpha) {
        BillboardFlashRenderer.renderQuad(poses, ignored -> buffers.getBuffer(BeamRenderTypes.translucent(frame)),
                frame, (float) anchor.x, (float) anchor.y, (float) anchor.z, halfSize,
                0.0F, red, green, 1.0F, alpha);
    }

    private static float smoothStep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void emit(Hakuguma dragon, Vec3 origin) {
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        RandomSource random = dragon.getRandom();

        emitLayer(engine, ParticleTypes.SNOWFLAKE, SNOW, origin, random);
        emitLayer(engine, ModParticles.CINDERVANE_FIRE_BODY_STAR.get(), STARS, origin, random);
        emitLayer(engine, ModParticles.GLOWING_EMITTER.get(), SPARKS, origin, random);
    }

    private static void emitOuterPulse(Hakuguma dragon, Vec3 origin) {
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        RandomSource random = dragon.getRandom();
        emitLayer(engine, ModParticles.CINDERVANE_FIRE_BODY_STAR.get(), OUTER_STARS, origin, random);
        emitLayer(engine, ModParticles.GLOWING_EMITTER.get(), OUTER_SPARKS, origin, random);
    }

    private static void emitLayer(ParticleEngine engine, ParticleOptions type, BurstLayer layer, Vec3 origin,
                                  RandomSource random) {
        for (int i = 0; i < layer.count(); i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float height = 2.0F * random.nextFloat() - 1.0F;
            float horizontal = Mth.sqrt(1.0F - height * height);
            Vec3 radial = new Vec3(horizontal * Mth.cos(angle), height, horizontal * Mth.sin(angle));
            Vec3 position = origin.add(radial.scale(0.08D + 0.20D * random.nextDouble()));
            Vec3 velocity = radial.scale(layer.minSpeed() + random.nextDouble() * layer.speedVariation());
            var particle = engine.createParticle(type, position.x, position.y, position.z,
                    velocity.x, velocity.y, velocity.z);
            if (particle != null) particle.setColor(layer.red(), layer.green(), layer.blue());
            if (particle instanceof CindervaneFireBodyStarParticle star) star.setSparkleStyle(2.6F, 0.40F);
            if (layer == OUTER_SPARKS && particle instanceof GlowingEmitterParticle spark
                    && random.nextFloat() < OUTER_SMOKE_CHANCE) {
                spark.enableTerrainCollision();
                spark.scheduleSmokePuff(1 + random.nextInt(OUTER_SMOKE_EMISSION_TICKS));
            }
        }
    }

    private static ResourceLocation[] frames(String prefix, int count) {
        ResourceLocation[] frames = new ResourceLocation[count];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = SaintsDragonsCommon.rl("textures/particle/" + prefix + i + ".png");
        }
        return frames;
    }

    private record Burst(long castStart, Vec3 origin, boolean outerPulseEmitted) {
    }

    private record BurstLayer(int count, double minSpeed, double speedVariation,
                              float red, float green, float blue) {
    }
}
