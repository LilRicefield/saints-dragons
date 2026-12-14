package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusSkyfallAbility;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.function.Function;

public final class IgnivorusSkyfallRaysRenderer {
    private static final float CHARGE_TICKS = 40.0F;
    private static final float COLLAPSE_TICKS = 4.0F;

    private IgnivorusSkyfallRaysRenderer() {
    }

    public static void render(Ignivorus dragon, Origin[] origins, Function<String, Vec3> bonePosition,
                              PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (!dragon.isAlive() || dragon.isInvisible()) return;
        float elapsed = dragon.getSkyfallElapsedTicks(partialTick);
        float remaining = IgnivorusSkyfallAbility.SKYFALL_EXPLOSION_TICK - elapsed;
        if (elapsed < 0.0F || remaining <= 0.0F || remaining >= CHARGE_TICKS) return;

        float progress = 1.0F - remaining / CHARGE_TICKS;
        float collapse = Mth.clamp(remaining / COLLAPSE_TICKS, 0.0F, 1.0F);
        float intensity = Mth.clamp(progress * 5.0F, 0.0F, 1.0F) * collapse;
        long seed = dragon.getUUID().getLeastSignificantBits() ^ 432L;
        RandomSource random = RandomSource.create(seed);
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        // GeckoLib adds the current tick's entity position to the animated bone position.
        Vec3 dragonPosition = dragon.position();
        for (int i = 0; i < origins.length; i++) {
            Origin origin = origins[i];
            Vec3 worldPosition = bonePosition.apply(origin.bone());
            if (worldPosition == null) continue;
            random.setSeed(seed ^ (i * 73428767L));
            float delay = i == 0 ? 0.0F : 0.12F + random.nextFloat() * 0.24F;
            renderAtBone(poses, buffer, worldPosition.subtract(dragonPosition), origin,
                    random, progress, collapse, intensity, delay);
        }
    }

    private static void renderAtBone(PoseStack poses, VertexConsumer buffer, Vec3 offset, Origin origin,
                                     RandomSource random, float progress, float collapse, float intensity, float delay) {
        if (progress <= delay) return;
        float scale = origin.scale();
        poses.pushPose();
        poses.translate(offset.x, offset.y, offset.z);
        for (int i = 0; i < origin.rayCount(); i++) {
            poses.pushPose();
            poses.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poses.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poses.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F + progress * 35.0F));
            float length = (10.0F + random.nextFloat() * 18.0F) * (0.3F + progress * 0.7F) * collapse * scale;
            float width = (0.7F + random.nextFloat() * 1.1F) * (0.4F + progress * 0.6F) * scale;
            float appearAt = Mth.lerp(i / (float) origin.rayCount(), delay, 0.7F);
            float appear = Mth.clamp((progress - appearAt) * 6.0F, 0.0F, 1.0F);
            float alpha = intensity * appear * Mth.lerp(scale, 0.5F, 0.8F);
            Matrix4f matrix = poses.last().pose();
            face(buffer, matrix, length, -0.8660254F * width, -0.5F * width,
                    0.8660254F * width, -0.5F * width, alpha);
            face(buffer, matrix, length, 0.8660254F * width, -0.5F * width,
                    0.0F, width, alpha);
            face(buffer, matrix, length, 0.0F, width,
                    -0.8660254F * width, -0.5F * width, alpha);
            poses.popPose();
        }
        poses.popPose();
    }

    private static void face(VertexConsumer buffer, Matrix4f matrix, float length,
                             float x1, float z1, float x2, float z2, float alpha) {
        VertexWriter.of(buffer).vertex(matrix, 0.0F, 0.0F, 0.0F).color(1.0F, 0.88F, 0.55F, alpha).end();
        VertexWriter.of(buffer).vertex(matrix, x1, length, z1).color(1.0F, 0.32F, 0.025F, 0.0F).end();
        VertexWriter.of(buffer).vertex(matrix, x2, length, z2).color(1.0F, 0.32F, 0.025F, 0.0F).end();
        VertexWriter.of(buffer).vertex(matrix, 0.0F, 0.0F, 0.0F).color(1.0F, 0.88F, 0.55F, alpha).end();
    }

    public record Origin(String bone, int rayCount, float scale) {}
}
