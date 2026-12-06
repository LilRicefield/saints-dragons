package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.particle.raevyx.RaevyxVfxColor;
import com.leon.saintsdragons.client.particle.RaevyxStormAuraParticle;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class RaevyxThunderlanceLightningRenderer {
    // Each full texture spans half the current beam, with overlapping edges for scrolling.
    private static final float RIBBON_TEXTURE_CYCLES = 2.0F;
    private static final float OBSERVER_RIBBON_WIDTH_SCALE = 1.5F;
    private static final ResourceLocation LIGHTNING_BEAM_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/raevyx/beam/lightning_beam.png");
    private static final ResourceLocation LIGHTNING_BEAM_AURA_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/raevyx/beam/lightning_beam_aura.png");
    private static final ResourceLocation LIGHTNING_BEAM_SWIRL_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/raevyx/beam/lightning_beam_swirl.png");
    private static final ResourceLocation LIGHTNING_BEAM_SECOND_SWIRL_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/raevyx/beam/lightning_beam_second_swirl.png");
    private static final BeamRibbonRenderer.Style LIGHTNING_BEAM_STYLE =
            new BeamRibbonRenderer.Style(
                    0.75F,
                    RIBBON_TEXTURE_CYCLES,
                    0.075F,
                    0.12F,
                    0.28F,
                    1.0F,
                    true);
    private static final BeamRibbonRenderer.Style LIGHTNING_BEAM_AURA_STYLE =
            new BeamRibbonRenderer.Style(
                    0.92F,
                    RIBBON_TEXTURE_CYCLES,
                    0.11F,
                    0.12F,
                    0.28F,
                    0.72F,
                    true);
    private static final BeamRibbonRenderer.Style LIGHTNING_BEAM_FAINT_AURA_STYLE =
            new BeamRibbonRenderer.Style(
                    1.16F,
                    RIBBON_TEXTURE_CYCLES,
                    0.14F,
                    0.12F,
                    0.28F,
                    0.05F,
                    true);
    private static final BeamRibbonRenderer.Style LIGHTNING_BEAM_SWIRL_STYLE =
            new BeamRibbonRenderer.Style(
                    0.88F,
                    RIBBON_TEXTURE_CYCLES,
                    0.09F,
                    0.5F,
                    0.28F,
                    0.85F,
                    true);
    private static final BeamRibbonRenderer.Style LIGHTNING_BEAM_SECOND_SWIRL_STYLE =
            new BeamRibbonRenderer.Style(
                    0.62F,
                    RIBBON_TEXTURE_CYCLES,
                    0.10F,
                    0.5F,
                    0.28F,
                    0.60F,
                    true);
    private static final ResourceLocation[] FAST_LINE_TEXTURES = new ResourceLocation[16];
    private static final BeamGrainRenderer.RibbonEmitterStyle FAST_LINE_EMITTER_STYLE =
            new BeamGrainRenderer.RibbonEmitterStyle(
                    32, 8.0F, 16.0F,
                    3.0F, 3.0F,
                    0.5F, 0.5F, 3.0F,
                    0.5F, 0.25F, 0.75F, 0.85F,
                    0.75F, 0.25F);
    private static final long FAST_LINE_SEED_SALT = 0xD1B54A32D192ED03L;
    private static final ResourceLocation STAR_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/shared/stars/star.png");
    private static final BeamStarFlashRenderer.Style STAR_STYLE =
            new BeamStarFlashRenderer.Style(
                    72,
                    4.0F, 8.0F,
                    1.0F, 4.0F,
                    1.25F, 0.8F, 0.25F,
                    0.5F, 0.75F,
                    0.15F, 0.45F,
                    0.95F, 1.0F,
                    0.3F, 0.6F);
    private static final long STAR_SEED_SALT = 0x6A09E667F3BCC909L;
    private static final ResourceLocation GLOW_TEXTURE =
            SaintsDragonsCommon.rl("textures/particle/shared/emitters/glowing_emitter.png");
    private static final BeamStarFlashRenderer.Style GLOW_STYLE =
            new BeamStarFlashRenderer.Style(
                    96,
                    5.0F, 10.0F,
                    0.5F, 2.0F,
                    0.13F, 0.60F, 0.45F,
                    0.45F, 1.20F,
                    0.0F, 0.0F,
                    0.98F, 0.85F,
                    0.45F, 0.85F);
    private static final long GLOW_SEED_SALT = 0xBB67AE8584CAA73BL;
    private static final int MOUTH_BURST_STARS = 16;
    private static final int MOUTH_BURST_GLOWS = 32;
    private static final int MAX_SPRAY_ORIGINS = 14;
    private static final double SPRAY_SPACING = 2.5D;
    private static final ResourceLocation[] LIGHTNING_ZAP_TEXTURES = new ResourceLocation[16];
    private static final float LIGHTNING_ZAP_FRAME_TICKS = 0.5F;
    private static final BeamStarFlashRenderer.Style LIGHTNING_ZAP_STYLE =
            new BeamStarFlashRenderer.Style(
                    8,
                    4.0F, 6.0F,
                    2.0F, 6.0F,
                    1.0F, 0.15F, 0.15F,
                    0.9F, 1.15F,
                    0.0F, 0.0F,
                    0.95F, 0.85F,
                    0.3F, 0.6F);
    private static final long LIGHTNING_ZAP_SEED_SALT = 0xBB67AE8584CAA73BL;

    static {
        for (int frame = 0; frame < FAST_LINE_TEXTURES.length; frame++) {
            FAST_LINE_TEXTURES[frame] = SaintsDragonsCommon.rl(
                    "textures/particle/raevyx/beam/fast_lines/fast_lines" + frame + ".png");
        }
        for (int frame = 0; frame < LIGHTNING_ZAP_TEXTURES.length; frame++) {
            LIGHTNING_ZAP_TEXTURES[frame] = SaintsDragonsCommon.rl(
                    "textures/particle/shared/lightning/lightning_zap/lightning_zap" + frame + ".png");
        }
    }

    private RaevyxThunderlanceLightningRenderer() {
    }

    public static void render(Raevyx raevyx, PoseStack poseStack, MultiBufferSource bufferSource,
                              float beamLength, float visibility, float ageInTicks,
                              Vec3 beamStartWorld, Vec3 beamEndWorld,
                              boolean firstPersonView) {
        if (raevyx == null || beamLength <= 0.05F || visibility <= 0.01F) {
            return;
        }

        long entitySeed = raevyx.getUUID().getMostSignificantBits()
                ^ raevyx.getUUID().getLeastSignificantBits();
        RaevyxVfxColor color = RaevyxVfxColor.fromRgb(raevyx.getVfxColor());
        float ribbonWidthScale = firstPersonView ? 1.0F : OBSERVER_RIBBON_WIDTH_SCALE;
        BeamRibbonRenderer.render(poseStack, bufferSource, LIGHTNING_BEAM_TEXTURE,
                beamLength, visibility, ageInTicks, beamStartWorld, beamEndWorld,
                LIGHTNING_BEAM_STYLE,
                color.red(), color.green(), color.blue(), ribbonWidthScale, firstPersonView);
        BeamRibbonRenderer.render(poseStack, bufferSource, LIGHTNING_BEAM_AURA_TEXTURE,
                beamLength, visibility, ageInTicks, beamStartWorld, beamEndWorld,
                LIGHTNING_BEAM_AURA_STYLE,
                color.red(), color.green(), color.blue(), ribbonWidthScale, firstPersonView);
        BeamRibbonRenderer.render(poseStack, bufferSource, LIGHTNING_BEAM_AURA_TEXTURE,
                beamLength, visibility, ageInTicks, beamStartWorld, beamEndWorld,
                LIGHTNING_BEAM_FAINT_AURA_STYLE,
                color.red() * 0.05F, color.green() * 0.05F, color.blue() * 0.05F, ribbonWidthScale, firstPersonView);
        BeamRibbonRenderer.render(poseStack, bufferSource, LIGHTNING_BEAM_SWIRL_TEXTURE,
                beamLength, visibility, ageInTicks, beamStartWorld, beamEndWorld,
                LIGHTNING_BEAM_SWIRL_STYLE,
                color.red(), color.green(), color.blue(), ribbonWidthScale, firstPersonView);
        BeamRibbonRenderer.render(poseStack, bufferSource, LIGHTNING_BEAM_SECOND_SWIRL_TEXTURE,
                beamLength, visibility, ageInTicks, beamStartWorld, beamEndWorld,
                LIGHTNING_BEAM_SECOND_SWIRL_STYLE,
                0.0F, 0.0F, 0.0F, ribbonWidthScale, firstPersonView);
        BeamGrainRenderer.renderEmitter(poseStack, bufferSource, FAST_LINE_TEXTURES,
                beamLength, visibility, ageInTicks, entitySeed ^ FAST_LINE_SEED_SALT,
                FAST_LINE_EMITTER_STYLE, beamStartWorld, beamEndWorld,
                0.0F, 0.0F, 0.0F, firstPersonView);
        BeamStarFlashRenderer.renderAnimated(poseStack, bufferSource,
                LIGHTNING_ZAP_TEXTURES, LIGHTNING_ZAP_FRAME_TICKS,
                beamLength, visibility, ageInTicks, entitySeed ^ LIGHTNING_ZAP_SEED_SALT,
                LIGHTNING_ZAP_STYLE, beamStartWorld, beamEndWorld,
                color.red(), color.green(), color.blue(), firstPersonView);
        renderLightning(poseStack, bufferSource, beamLength, visibility, ageInTicks, entitySeed, color);
    }

    public static void renderLightning(PoseStack poses, MultiBufferSource buffers, float length,
                                       float visibility, float ageInTicks, long seed, RaevyxVfxColor color) {
        ProceduralBeamLightningRenderer.render(poses, buffers, length, visibility, ageInTicks, seed,
                color.red(), color.green(), color.blue());
    }

    public static void emitOutwardSpray(Raevyx dragon, Vec3 start, Vec3 end) {
        Vec3 beam = end.subtract(start);
        double length = beam.length();
        if (length < 0.75D) return;

        Vec3 forward = beam.scale(1.0D / length);
        Vec3 reference = Math.abs(forward.y) > 0.99D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(reference).normalize();
        Vec3 up = right.cross(forward);
        int origins = Math.min(MAX_SPRAY_ORIGINS, Mth.ceil(length / SPRAY_SPACING));
        RandomSource random = dragon.getRandom();
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        SimpleParticleType star = ModParticles.RAEVYX_STORM_STAR.get();
        SimpleParticleType glow = ModParticles.RAEVYX_STORM_EMITTER.get();
        RaevyxVfxColor color = RaevyxVfxColor.fromRgb(dragon.getVfxColor());
        for (int i = 0; i < origins; i++) {
            Vec3 origin = start.lerp(end, (i + 0.2D + random.nextDouble() * 0.6D) / origins);
            float angle = random.nextFloat() * Mth.TWO_PI;
            Vec3 radial = right.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
            emitSprayParticle(engine, star, origin, forward, radial, random, color);
            emitSprayParticle(engine, glow, origin, forward, radial, random, color);
            emitSprayParticle(engine, glow, origin, forward, radial.scale(-1.0D), random, color);
        }
    }

    public static void emitMouthBurst(Raevyx dragon, Vec3 center, Vec3 forward) {
        RandomSource random = dragon.getRandom();
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        SimpleParticleType star = ModParticles.RAEVYX_STORM_STAR.get();
        SimpleParticleType glow = ModParticles.RAEVYX_STORM_EMITTER.get();
        RaevyxVfxColor color = RaevyxVfxColor.fromRgb(dragon.getVfxColor());
        Vec3 carry = forward.scale(0.3D).add(dragon.getDeltaMovement().scale(0.65D));
        for (int i = 0; i < MOUTH_BURST_STARS + MOUTH_BURST_GLOWS; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double vertical = random.nextDouble() * 2.0D - 1.0D;
            double horizontal = Math.sqrt(1.0D - vertical * vertical);
            Vec3 outward = new Vec3(Math.cos(angle) * horizontal, vertical, Math.sin(angle) * horizontal);
            Vec3 position = center.add(outward.scale(0.2D + random.nextDouble() * 0.6D));
            Vec3 velocity = outward.scale(0.55D + random.nextDouble() * 0.8D).add(carry);
            boolean isStar = i < MOUTH_BURST_STARS;
            var particle = engine.createParticle(isStar ? star : glow,
                    position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
            if (particle instanceof RaevyxStormAuraParticle burstParticle) {
                configureBurstParticle(burstParticle, random, isStar, color);
            }
        }
    }

    public static void emitImpactParticles(Vec3 impact, RaevyxVfxColor color, long seed, int starCount) {
        RandomSource random = RandomSource.create(seed);
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        SimpleParticleType star = ModParticles.RAEVYX_STORM_STAR.get();
        SimpleParticleType glow = ModParticles.RAEVYX_STORM_EMITTER.get();
        int glowCount = starCount * 2;
        for (int i = 0; i < starCount + glowCount; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double speed = 0.28D + random.nextDouble() * 0.55D;
            double vx = Math.cos(angle) * speed;
            double vz = Math.sin(angle) * speed;
            double vy = 0.11D + random.nextDouble() * 0.36D;
            boolean isStar = i < starCount;
            var particle = engine.createParticle(isStar ? star : glow,
                    impact.x, impact.y + 0.15D, impact.z, vx, vy, vz);
            if (particle instanceof RaevyxStormAuraParticle burstParticle) {
                configureBurstParticle(burstParticle, random, isStar, color);
                burstParticle.scaleVisualSize(isStar ? 0.4F : 0.55F);
                if (isStar) burstParticle.enableTwinkle();
            }
        }
    }

    private static void configureBurstParticle(RaevyxStormAuraParticle particle, RandomSource random,
                                               boolean isStar, RaevyxVfxColor color) {
        particle.setColor(color.red(), color.green(), color.blue());
        particle.setLifetime(isStar ? 22 + random.nextInt(5) : 28 + random.nextInt(7));
        particle.scaleVisualSize(isStar ? 1.25F : 2.5F);
    }

    private static void emitSprayParticle(ParticleEngine engine, SimpleParticleType type, Vec3 origin,
                                          Vec3 forward, Vec3 radial, RandomSource random, RaevyxVfxColor color) {
        Vec3 position = origin.add(radial.scale(0.25D));
        Vec3 velocity = radial.scale(0.32D + random.nextDouble() * 0.36D)
                .add(forward.scale(0.18D + random.nextDouble() * 0.30D));
        var particle = engine.createParticle(type, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        if (particle != null) particle.setColor(color.red(), color.green(), color.blue());
    }

    /** Draw the beam's attached effects from the restored entity pose so the sprites face the camera. */
    public static void renderAttachedEffects(Raevyx raevyx, PoseStack entityPose, MultiBufferSource bufferSource,
                                             Matrix4f beamToEntity, float beamLength, float visibility, float ageInTicks) {
        long entitySeed = raevyx.getUUID().getMostSignificantBits()
                ^ raevyx.getUUID().getLeastSignificantBits();
        RaevyxVfxColor color = RaevyxVfxColor.fromRgb(raevyx.getVfxColor());
        BeamStarFlashRenderer.renderBillboards(entityPose, bufferSource, GLOW_TEXTURE,
                beamLength, visibility, ageInTicks, entitySeed ^ GLOW_SEED_SALT, GLOW_STYLE,
                beamToEntity, Raevyx.MODEL_SCALE, color.red(), color.green(), color.blue());
        BeamStarFlashRenderer.renderBillboards(entityPose, bufferSource, STAR_TEXTURE,
                beamLength, visibility, ageInTicks, entitySeed ^ STAR_SEED_SALT, STAR_STYLE,
                beamToEntity, Raevyx.MODEL_SCALE, color.red(), color.green(), color.blue());
    }
}
