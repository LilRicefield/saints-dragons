package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.client.renderer.EntityPreviewRenderContext;
import com.leon.saintsdragons.client.renderer.ShaderPassCompatibility;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.FeatherFlareStunVisuals;
import com.leon.saintsdragons.common.network.MessageFeatherFlareStun;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FeatherFlareStunRenderer {
    private static final ResourceLocation[] STARS = new ResourceLocation[4];
    private static final Map<UUID, Long> STUN_ENDS = new HashMap<>();
    private static ClientLevel currentLevel;

    static {
        for (int i = 0; i < STARS.length; i++) {
            STARS[i] = SaintsDragonsCommon.rl("textures/particle/shared/stars/animated_star" + i + ".png");
        }
    }

    private FeatherFlareStunRenderer() {
    }

    public static void tick(Minecraft minecraft) {
        if (currentLevel != minecraft.level) {
            STUN_ENDS.clear();
            currentLevel = minecraft.level;
        }
        if (currentLevel != null) {
            long now = currentLevel.getGameTime();
            STUN_ENDS.values().removeIf(end -> end <= now);
        }
    }

    public static void receive(MessageFeatherFlareStun message) {
        Minecraft minecraft = Minecraft.getInstance();
        tick(minecraft);
        if (currentLevel == null || !currentLevel.dimension().location().equals(message.dimension())) return;
        if (message.endTick() > currentLevel.getGameTime()) {
            STUN_ENDS.merge(message.entityUuid(), message.endTick(), Math::max);
        }
    }

    public static void render(Entity entity, double x, double y, double z, float partialTick,
                              PoseStack poses, MultiBufferSource buffers) {
        if (STUN_ENDS.isEmpty() || !(entity instanceof Mob mob) || !mob.isAlive() || mob.isInvisible()
                || mob.level() != currentLevel || EntityPreviewRenderContext.isRendering()
                || ShaderPassCompatibility.isIrisShadowPass()) return;
        Long end = STUN_ENDS.get(mob.getUUID());
        if (end == null) return;
        float remaining = (float) (end - currentLevel.getGameTime()) - partialTick;
        if (remaining <= 0) return;
        float age = mob.tickCount + partialTick;
        float radius = Mth.clamp(mob.getBbWidth() * FeatherFlareStunVisuals.RADIUS_MULTIPLIER, 0.35F, 3.5F);
        float size = Mth.clamp(mob.getBbWidth() * FeatherFlareStunVisuals.SIZE_MULTIPLIER, 0.14F, 0.7F);
        float height = Math.max(mob.getBbHeight(), mob.getEyeHeight()) + size * 1.5F;
        float alpha = Mth.clamp(remaining / 4.0F, 0.0F, 1.0F);
        poses.pushPose();
        try {
            poses.translate(x, y, z);
            for (int i = 0; i < FeatherFlareStunVisuals.STAR_COUNT; i++) {
                float phase = i * Mth.TWO_PI / FeatherFlareStunVisuals.STAR_COUNT;
                float orbit = age * FeatherFlareStunVisuals.ORBIT_RADIANS_PER_TICK + phase;
                ResourceLocation texture = STARS[Math.floorMod(
                        Mth.floor(age / FeatherFlareStunVisuals.FRAME_TICKS) + i, STARS.length)];
                MultiBufferSource starBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(texture));
                BillboardFlashRenderer.renderQuad(poses, starBuffers, texture,
                        Mth.cos(orbit) * radius, height + Mth.sin(orbit * 2.0F) * size * 0.35F,
                        Mth.sin(orbit) * radius, size,
                        age * FeatherFlareStunVisuals.SPIN_RADIANS_PER_TICK + phase,
                        1.0F, 1.0F, 1.0F, alpha);
            }
        } finally {
            poses.popPose();
        }
    }
}
