package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile.IceBreath;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.util.version.Ids;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public abstract class HakugumaIceChargeRenderer extends RenderType {
    private static final ResourceLocation STAR = SaintsDragonsCommon.rl("textures/particle/shared/stars/star.png");
    private static final ResourceLocation GLOW = SaintsDragonsCommon.rl("textures/particle/shared/emitters/glowing_emitter.png");
    // This sprite is part of the vanilla snowflake particle's animation.
    private static final ResourceLocation SNOW = Ids.of("minecraft", "textures/particle/generic_7.png");
    private static final int SHATTER_LAST_FRAME = 26;
    private static final ResourceLocation[] SHATTER = shatterFrames();
    private static final InwardParticle[] SNOWFLAKES = inwardParticles(128, 0x48414B55L, 0.036F, 0.076F);
    private static final InwardParticle[] EMITTERS = inwardParticles(56, 0x494345L, 0.018F, 0.030F);
    private static final float[][] CUBE_CORNERS = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
    };
    private static final int[][] CUBE_FACES = {
            {0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {3, 7, 6, 2}, {0, 1, 5, 4}
    };
    private static final float[][] ICE_COLORS = {
            {0.45F, 0.76F, 0.93F}, {0.61F, 0.86F, 0.98F}, {0.35F, 0.65F, 0.85F},
            {0.53F, 0.81F, 0.96F}, {0.84F, 0.96F, 1.0F}, {0.23F, 0.49F, 0.76F}
    };
    private static final RenderType ICE_CORE = create("saintsdragons_hakuguma_ice_core",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setCullState(CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
    private static final RenderType ICE_SHELL = create("saintsdragons_hakuguma_ice_shell",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private HakugumaIceChargeRenderer(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                                     boolean crumbling, boolean sorting, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sorting, setup, clear);
    }

    public static void render(Hakuguma dragon, Vec3 mouth, PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (mouth == null || !dragon.isAlive() || dragon.isDying() || dragon.isInvisible()) return;
        float elapsed = dragon.getIceBreathElapsedTicks(partialTick);
        if (elapsed < IceBreath.CHARGE_START_TICK || elapsed >= IceBreath.CHARGE_END_TICK) return;

        float progress = (elapsed - IceBreath.CHARGE_START_TICK)
                / (IceBreath.CHARGE_END_TICK - IceBreath.CHARGE_START_TICK);
        float grow = smoothStep(progress / 0.17F);
        // Peak once in the first half and again on the last frame of the charge.
        float wave = 0.5F - 0.5F * Mth.cos(3.0F * Mth.PI * progress);
        float pulse = wave * (0.65F + 0.35F * progress);
        float coreHalf = grow * (0.22F + 0.09F * pulse);
        float shellHalf = coreHalf * (1.25F + 0.17F * pulse);
        Vec3 anchor = mouth.subtract(dragon.position());
        renderCube(poses, buffers, anchor, progress, grow, pulse, coreHalf, shellHalf);

        Vec3 worldAnchor = dragon.getPosition(partialTick).add(anchor);
        Vec3 towardCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(worldAnchor).normalize();
        Vec3 front = anchor.add(towardCamera.scale(1.74F * shellHalf + 0.01D));
        int frame = SHATTER_LAST_FRAME - Math.min(SHATTER_LAST_FRAME, (int) (progress * SHATTER.length));
        billboard(poses, buffers, SHATTER[frame], front, Mth.lerp(progress, 2.50F, 1.20F),
                -0.32F + 0.34F * progress, 0.73F, 0.91F, 1.0F, 0.88F);
        billboard(poses, buffers, STAR, front, grow * (0.55F + 0.34F * pulse),
                0.36F + 0.55F * progress, 0.75F, 0.93F, 1.0F, grow * (0.52F + 0.42F * pulse));
        renderInwardParticles(poses, buffers, anchor, progress, SNOW, SNOWFLAKES, 2.8F);
        renderInwardParticles(poses, buffers, anchor, progress, GLOW, EMITTERS, 0.0F);
    }

    private static void renderCube(PoseStack poses, MultiBufferSource buffers, Vec3 anchor, float progress,
                                   float grow, float pulse, float core, float shell) {
        if (core <= 0.001F) return;
        poses.pushPose();
        try {
            poses.translate(anchor.x, anchor.y, anchor.z);
            poses.mulPose(Axis.YP.rotationDegrees(28.0F + 65.0F * progress));
            poses.mulPose(Axis.XP.rotationDegrees(23.0F));
            poses.mulPose(Axis.ZP.rotationDegrees(16.0F));
            Matrix4f matrix = poses.last().pose();
            cube(buffers.getBuffer(ICE_CORE), matrix, core, 0.82F + 0.18F * pulse, 1.0F);
            cube(buffers.getBuffer(ICE_SHELL), matrix, shell, 1.0F, grow * (0.16F + 0.14F * pulse));
            LevelRenderer.renderLineBox(poses, buffers.getBuffer(RenderType.lines()), -shell, -shell, -shell,
                    shell, shell, shell, 0.72F, 0.92F, 1.0F, grow * (0.22F + 0.29F * pulse));
        } finally {
            poses.popPose();
        }
    }

    private static void cube(VertexConsumer vertices, Matrix4f matrix, float halfSize, float brightness, float alpha) {
        for (int face = 0; face < CUBE_FACES.length; face++) {
            float[] color = ICE_COLORS[face];
            for (int index : CUBE_FACES[face]) {
                float[] point = CUBE_CORNERS[index];
                VertexWriter.of(vertices).vertex(matrix, point[0] * halfSize, point[1] * halfSize, point[2] * halfSize)
                        .color(color[0] * brightness, color[1] * brightness, color[2] * brightness, alpha).end();
            }
        }
    }

    private static void renderInwardParticles(PoseStack poses, MultiBufferSource buffers, Vec3 anchor, float progress,
                                              ResourceLocation texture, InwardParticle[] particles, float swirl) {
        MultiBufferSource particleBuffer = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(texture));
        for (InwardParticle particle : particles) {
            float age = (progress - particle.start()) / (particle.arrival() - particle.start());
            if (age <= 0.0F || age >= 1.0F) continue;

            float distance = Mth.lerp(age * age, particle.radius(), 0.08F);
            float angle = particle.angle() + swirl * age;
            float horizontal = distance * particle.horizontal();
            float alpha = 0.88F * smoothStep(age / 0.13F) * smoothStep((1.0F - age) / 0.30F);
            BillboardFlashRenderer.renderQuad(poses, particleBuffer, texture,
                    (float) anchor.x + horizontal * Mth.cos(angle),
                    (float) anchor.y + distance * particle.height(),
                    (float) anchor.z + horizontal * Mth.sin(angle),
                    particle.size() * (1.0F - 0.55F * age), angle, 0.76F, 0.92F, 1.0F, alpha);
        }
    }

    private static void billboard(PoseStack poses, MultiBufferSource buffers, ResourceLocation texture, Vec3 anchor,
                                  float size, float angle, float red, float green, float blue, float alpha) {
        BillboardFlashRenderer.renderQuad(poses, ignored -> buffers.getBuffer(BeamRenderTypes.translucent(texture)),
                texture, (float) anchor.x, (float) anchor.y, (float) anchor.z, size, angle, red, green, blue, alpha);
    }

    private static float smoothStep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static ResourceLocation[] shatterFrames() {
        ResourceLocation[] frames = new ResourceLocation[SHATTER_LAST_FRAME + 1];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = SaintsDragonsCommon.rl("textures/particle/shared/ice/ice_shatter/ice_shatter" + i + ".png");
        }
        return frames;
    }

    private static InwardParticle[] inwardParticles(int count, long seed, float minSize, float sizeVariation) {
        InwardParticle[] particles = new InwardParticle[count];
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < particles.length; i++) {
            float height = 2.0F * random.nextFloat() - 1.0F;
            particles[i] = new InwardParticle(-0.08F + 0.50F * random.nextFloat(), 0.62F + 0.38F * random.nextFloat(),
                    0.95F + 1.65F * random.nextFloat(), Mth.TWO_PI * random.nextFloat(),
                    height, Mth.sqrt(1.0F - height * height), minSize + sizeVariation * random.nextFloat());
        }
        return particles;
    }

    private record InwardParticle(float start, float arrival, float radius, float angle, float height,
                                  float horizontal, float size) {
    }
}
