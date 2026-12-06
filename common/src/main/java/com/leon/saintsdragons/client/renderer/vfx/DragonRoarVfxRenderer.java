package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.RoarVfxProfile;
import com.leon.saintsdragons.common.registry.ModParticles;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class DragonRoarVfxRenderer {
    private static final float FRAME_TICKS = 0.5F;
    private static final int RING_INTERVAL_TICKS = 4;
    private static final ResourceLocation[] RING_FRAMES = new ResourceLocation[11];
    private static final Map<DragonEntity, Playback> PLAYBACK = new WeakHashMap<>();

    static {
        for (int i = 0; i < RING_FRAMES.length; i++) {
            RING_FRAMES[i] = SaintsDragonsCommon.rl("textures/particle/shared/rings/circle_thinning/circle_thinning" + i + ".png");
        }
    }

    private DragonRoarVfxRenderer() {
    }

    public static boolean needsMouthPose(DragonEntity dragon) {
        if (dragon.getRoarVisualStartTick() >= 0L) return true;
        Playback playback = PLAYBACK.get(dragon);
        return playback != null && !playback.rings.isEmpty();
    }

    public static void render(DragonEntity dragon, RoarVfxProfile profile, @Nullable Vec3 mouth, Vec3 direction,
                              PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (!dragon.isAlive() || dragon.isDying() || dragon.isInvisible()) {
            PLAYBACK.remove(dragon);
            return;
        }

        long now = dragon.level().getGameTime();
        long startTick = dragon.getRoarVisualStartTick();
        long elapsed = now - startTick;
        boolean emitting = startTick >= 0L && profile.isEmitting(elapsed);
        Playback playback = PLAYBACK.get(dragon);
        if (playback == null && (!emitting || mouth == null)) return;
        if (playback == null) {
            playback = new Playback();
            PLAYBACK.put(dragon, playback);
        }

        if (emitting && mouth != null
                && playback.startRing(profile.ring(), startTick, (int) (elapsed - profile.startTick()), now)) {
            Vec3 origin = dragon.getPosition(partialTick).add(mouth);
            Vec3 outward = direction.lengthSqr() >= 1.0E-7D ? direction.normalize()
                    : Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, dragon.yBodyRotO, dragon.yBodyRot));
            spray(dragon, profile.spray(), origin, outward);
        }

        var rings = playback.rings.iterator();
        while (rings.hasNext()) {
            RingPulse ring = rings.next();
            float age = Math.max(0.0F, (float) (now - ring.startTick()) + partialTick);
            if (age >= RING_FRAMES.length * FRAME_TICKS + ring.style().fadeOutTicks()) {
                rings.remove();
            } else if (mouth != null) {
                renderRing(ring.style(), age, mouth, poses, buffers);
            }
        }
        if (!emitting && playback.rings.isEmpty()) PLAYBACK.remove(dragon);
    }

    private static void renderRing(RoarVfxProfile.Ring style, float age, Vec3 mouth,
                                   PoseStack poses, MultiBufferSource buffers) {
        float animationTicks = RING_FRAMES.length * FRAME_TICKS;
        float expansion = smoothStep(age / animationTicks);
        float fade = smoothStep(1.0F - (age - animationTicks) / style.fadeOutTicks());
        float opacity = style.opacity() * smoothStep(age) * fade;
        float halfSize = style.halfSize() * Mth.lerp(expansion, 0.45F, 1.0F);
        ResourceLocation texture = RING_FRAMES[Math.min(RING_FRAMES.length - 1, (int) (age / FRAME_TICKS))];
        BillboardFlashRenderer.renderQuad(poses, ignored -> buffers.getBuffer(BeamRenderTypes.translucent(texture)),
                texture, (float) mouth.x, (float) mouth.y, (float) mouth.z, halfSize,
                0.0F, 1.0F, 1.0F, 1.0F, opacity);
    }

    private static void spray(DragonEntity dragon, RoarVfxProfile.Spray style, Vec3 origin, Vec3 direction) {
        var engine = Minecraft.getInstance().particleEngine;
        var random = dragon.getRandom();
        float red = ((style.color() >> 16) & 255) / 255.0F;
        float green = ((style.color() >> 8) & 255) / 255.0F;
        float blue = (style.color() & 255) / 255.0F;
        for (int i = 0; i < style.particlesPerBurst(); i++) {
            Vec3 spread = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(style.spread());
            double speed = Mth.lerp(random.nextDouble(), style.minSpeed(), style.maxSpeed());
            Vec3 velocity = direction.add(spread).normalize().scale(speed);
            var particle = engine.createParticle(ModParticles.GLOWING_EMITTER.get(),
                    origin.x, origin.y, origin.z, velocity.x, velocity.y, velocity.z);
            if (particle != null) particle.setColor(red, green, blue);
        }
    }

    private static float smoothStep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static final class Playback {
        private long startTick = -1L;
        private int lastRingIndex = -1;
        private final List<RingPulse> rings = new ArrayList<>();

        /** Returns true when the opening ring starts. */
        private boolean startRing(RoarVfxProfile.Ring style, long castStart, int cueTick, long now) {
            if (startTick != castStart) {
                startTick = castStart;
                lastRingIndex = -1;
            }
            int ringIndex = cueTick / RING_INTERVAL_TICKS;
            if (ringIndex <= lastRingIndex) return false;
            rings.add(new RingPulse(now, style));
            lastRingIndex = ringIndex;
            return ringIndex == 0;
        }
    }

    private record RingPulse(long startTick, RoarVfxProfile.Ring style) {
    }
}
