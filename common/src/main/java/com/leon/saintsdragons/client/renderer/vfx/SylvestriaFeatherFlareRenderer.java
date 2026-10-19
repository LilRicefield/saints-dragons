package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareVisuals;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

public final class SylvestriaFeatherFlareRenderer {
    private static final ResourceLocation STAR = SaintsDragonsCommon.rl("textures/particle/shared/stars/star.png");
    private static final ResourceLocation[] CIRCLE = new ResourceLocation[12];
    private static final ResourceLocation[] IMPACT = new ResourceLocation[8];
    private static final Map<Sylvestria, Burst> BURSTS = new WeakHashMap<>();

    static {
        for (int i = 0; i < CIRCLE.length; i++) {
            CIRCLE[i] = SaintsDragonsCommon.rl("textures/particle/shared/rings/circle_thinning/circle_thinning" + i + ".png");
        }
        for (int i = 0; i < IMPACT.length; i++) {
            IMPACT[i] = SaintsDragonsCommon.rl("textures/particle/shared/impact/toon_impact_green" + i + ".png");
        }
    }

    private record Burst(int startTick, int emittedEyespots) {}

    private SylvestriaFeatherFlareRenderer() {
    }

    public static void renderEyespot(Sylvestria dragon, Vec3 anchor, int index,
                                     PoseStack poses, MultiBufferSource buffers, float partialTick) {
        float age = dragon.getFeatherFlareVisualAge(partialTick);
        float fadeIn = FeatherFlareVisuals.STAR_FADE_IN_TICKS;
        float fadeOut = FeatherFlareVisuals.STAR_FADE_OUT_TICKS;
        if (age < 0 || age >= fadeIn + fadeOut) return;
        float envelope = age < fadeIn ? age / fadeIn : 1.0F - (age - fadeIn) / fadeOut;
        envelope = Mth.clamp(envelope, 0, 1);
        float alpha = envelope * envelope * (3.0F - 2.0F * envelope);
        float progress = age / (fadeIn + fadeOut);
        ResourceLocation circle = CIRCLE[Math.min(CIRCLE.length - 1, Mth.floor(progress * CIRCLE.length))];
        float circleSize = FeatherFlareVisuals.CIRCLE_HALF_SIZE * dragon.getModelScale()
                * Mth.lerp(1.0F - (1.0F - progress) * (1.0F - progress), 0.5F, 1.0F);
        MultiBufferSource circleBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(circle));
        BillboardFlashRenderer.renderQuad(poses, circleBuffers, circle,
                (float) anchor.x, (float) anchor.y, (float) anchor.z,
                circleSize, 0.0F, 0.4F, 1.0F, 0.5F, alpha);
        int impactFrame = Mth.floor(age / FeatherFlareVisuals.IMPACT_FRAME_TICKS);
        if (impactFrame < IMPACT.length) {
            ResourceLocation impact = IMPACT[impactFrame];
            float impactProgress = age / (IMPACT.length * FeatherFlareVisuals.IMPACT_FRAME_TICKS);
            float impactAlpha = 1.0F - impactProgress * impactProgress * impactProgress;
            MultiBufferSource impactBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(impact));
            BillboardFlashRenderer.renderQuad(poses, impactBuffers, impact,
                    (float) anchor.x, (float) anchor.y, (float) anchor.z,
                    FeatherFlareVisuals.IMPACT_HALF_SIZE * dragon.getModelScale(),
                    0.0F, 1.0F, 1.0F, 1.0F, impactAlpha);
        }
        float size = FeatherFlareVisuals.STAR_HALF_SIZE * dragon.getModelScale() * (0.7F + 0.3F * alpha);
        MultiBufferSource compatible = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(STAR));
        BillboardFlashRenderer.renderQuad(poses, compatible, STAR,
                (float) anchor.x, (float) anchor.y, (float) anchor.z,
                size, 0.0F, 0.85F, 1.0F, 0.75F, alpha);

        int start = dragon.getFeatherFlareVisualStartTick();
        Burst previous = BURSTS.get(dragon);
        int emitted = previous != null && previous.startTick() == start ? previous.emittedEyespots() : 0;
        int mask = 1 << index;
        if ((emitted & mask) != 0) return;
        BURSTS.put(dragon, new Burst(start, emitted | mask));
        Vec3 origin = anchor.add(Mth.lerp(partialTick, dragon.xOld, dragon.getX()),
                Mth.lerp(partialTick, dragon.yOld, dragon.getY()),
                Mth.lerp(partialTick, dragon.zOld, dragon.getZ()));
        Vec3 forward = Vec3.directionFromRotation(0,
                Mth.rotLerp(partialTick, dragon.yBodyRotO, dragon.yBodyRot));
        Vec3 outward = anchor.subtract(0, dragon.getBbHeight() * 0.65D, 0).normalize()
                .add(forward.scale(0.4D)).normalize();
        var random = dragon.getRandom();
        for (int i = 0; i < FeatherFlareVisuals.EMITTERS_PER_EYESPOT; i++) {
            Vec3 spread = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
                    .scale(FeatherFlareVisuals.EMITTER_SPREAD);
            double speed = Mth.lerp(random.nextDouble(), FeatherFlareVisuals.EMITTER_MIN_SPEED,
                    FeatherFlareVisuals.EMITTER_MAX_SPEED);
            Vec3 velocity = outward.add(spread).normalize().scale(speed).add(dragon.getDeltaMovement().scale(0.35D));
            var particle = Minecraft.getInstance().particleEngine.createParticle(ModParticles.GLOWING_EMITTER.get(),
                    origin.x, origin.y, origin.z, velocity.x, velocity.y, velocity.z);
            if (particle != null) particle.setColor(FeatherFlareVisuals.EMITTER_RED,
                    FeatherFlareVisuals.EMITTER_GREEN, FeatherFlareVisuals.EMITTER_BLUE);
        }
    }
}
