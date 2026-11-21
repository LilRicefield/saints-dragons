package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusSkyfallAbility;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

public final class IgnivorusSkyfallChargeRenderer {
    private static final float CHARGE_TICKS = 60.0F;
    private static final float FIRE_FRAME_TICKS = 0.35F;
    private static final float FIRE_TRAVEL_TICKS = 15.5F;
    private static final int ABSORB_GROUPS = 4;
    private static final int GLOWS_PER_BONE = 5;
    private static final int STARS_PER_BONE = 14;
    private static final ResourceLocation GLOW = SaintsDragonsCommon.rl(
            "textures/particle/shared/emitters/glowing_emitter.png");
    private static final ResourceLocation STAR = SaintsDragonsCommon.rl(
            "textures/particle/shared/stars/star.png");
    private static final ResourceLocation[] BREATH_FIRE = new ResourceLocation[17];

    static {
        for (int i = 0; i < BREATH_FIRE.length; i++) {
            BREATH_FIRE[i] = SaintsDragonsCommon.rl("textures/particle/shared/fire/fire/fire" + i + ".png");
        }
    }

    private IgnivorusSkyfallChargeRenderer() {
    }

    public static void render(Ignivorus dragon, String[] bones, Function<String, Vec3> bonePosition,
                              PoseStack poses, MultiBufferSource buffers, float partialTick) {
        if (!dragon.isAlive() || dragon.isInvisible()) return;
        float elapsed = dragon.getSkyfallElapsedTicks(partialTick);
        float remaining = IgnivorusSkyfallAbility.SKYFALL_EXPLOSION_TICK - elapsed;
        if (elapsed < 0.0F || remaining <= 0.0F || remaining >= CHARGE_TICKS) return;

        float age = CHARGE_TICKS - remaining;
        float progress = age / CHARGE_TICKS;
        float fade = Mth.clamp(age / 5.0F, 0.0F, 1.0F) * Mth.clamp(remaining / 3.0F, 0.0F, 1.0F);
        Vec3 origin = dragon.position();
        Vec3[] anchors = new Vec3[bones.length];
        for (int i = 0; i < bones.length; i++) {
            Vec3 worldPosition = bonePosition.apply(bones[i]);
            if (worldPosition != null) anchors[i] = worldPosition.subtract(origin);
        }

        long seed = dragon.getUUID().getLeastSignificantBits();
        renderAbsorbFire(anchors, poses, buffers, seed, age, progress, fade);
        renderGlows(anchors, poses, buffers, seed, age, progress, fade);
        renderStars(anchors, poses, buffers, seed, age, progress, fade);
    }

    private static void renderAbsorbFire(Vec3[] anchors, PoseStack poses, MultiBufferSource buffers,
                                         long seed, float age, float progress, float fade) {
        RandomSource random = RandomSource.create(seed);
        // The breath sprites animate in place. Move each flame toward the live bone to pull it in.
        for (int group = 0; group < ABSORB_GROUPS; group++) {
            float clock = (age + group * FIRE_TRAVEL_TICKS / ABSORB_GROUPS) / FIRE_TRAVEL_TICKS;
            int cycle = Mth.floor(clock);
            float travel = Mth.frac(clock);
            int frame = (int) (travel * FIRE_TRAVEL_TICKS / FIRE_FRAME_TICKS) % BREATH_FIRE.length;
            ResourceLocation texture = BREATH_FIRE[frame];
            MultiBufferSource fireBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(texture));
            float alpha = Mth.clamp(travel * 6.0F, 0.0F, 1.0F)
                    * Mth.clamp((1.0F - travel) * 4.0F, 0.0F, 1.0F)
                    * Mth.lerp(progress, 0.55F, 0.95F) * fade;
            float size = Mth.lerp(progress, 1.4F, 2.2F) * Mth.lerp(travel, 1.0F, 0.35F);
            for (int i = group; i < anchors.length; i += ABSORB_GROUPS) {
                Vec3 anchor = anchors[i];
                if (anchor == null) continue;
                random.setSeed(seed ^ 0x4FB59C19L ^ (i * 73428767L) ^ (cycle * 2097593L));
                float angle = random.nextFloat() * Mth.TWO_PI + travel * 0.85F;
                float height = random.nextFloat() * 2.0F - 1.0F;
                float radius = (5.0F + random.nextFloat() * 6.0F) * (1.0F - travel * travel);
                float horizontal = Mth.sqrt(1.0F - height * height) * radius;
                BillboardFlashRenderer.renderQuad(poses, fireBuffers, texture,
                        (float) anchor.x + Mth.cos(angle) * horizontal,
                        (float) anchor.y + height * radius, (float) anchor.z + Mth.sin(angle) * horizontal,
                        size, angle, 1.0F, Mth.lerp(travel, 0.86F, 0.42F), Mth.lerp(travel, 0.40F, 0.035F), alpha);
            }
        }
    }

    private static void renderGlows(Vec3[] anchors, PoseStack poses, MultiBufferSource buffers,
                                    long seed, float age, float progress, float fade) {
        MultiBufferSource glowBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(GLOW));
        RandomSource random = RandomSource.create(seed);
        float density = Mth.lerp(progress, 1.5F, GLOWS_PER_BONE);
        int count = Mth.ceil(density);
        for (int bone = 0; bone < anchors.length; bone++) {
            Vec3 anchor = anchors[bone];
            if (anchor == null) continue;
            for (int i = 0; i < count; i++) {
                float clock = (age + bone * 1.7F + i * 2.3F) / 11.0F;
                float travel = Mth.frac(clock);
                random.setSeed(seed ^ (bone * 73428767L) ^ (i * 912931L)
                        ^ (Mth.floor(clock) * 2097593L));
                float angle = random.nextFloat() * Mth.TWO_PI + travel * 0.7F;
                float height = random.nextFloat() * 2.0F - 1.0F;
                float radius = (3.0F + random.nextFloat() * 4.0F) * (1.0F - travel * travel);
                float horizontal = Mth.sqrt(1.0F - height * height) * radius;
                float alpha = fade * Mth.clamp(density - i, 0.0F, 1.0F)
                        * Mth.clamp(travel * 5.0F, 0.0F, 1.0F)
                        * Mth.clamp((1.0F - travel) * 4.0F, 0.0F, 1.0F);
                float size = Mth.lerp(travel, 0.30F, 0.12F);
                BillboardFlashRenderer.renderQuad(poses, glowBuffers, GLOW,
                        (float) anchor.x + Mth.cos(angle) * horizontal,
                        (float) anchor.y + height * radius, (float) anchor.z + Mth.sin(angle) * horizontal,
                        size, 0.0F, 1.0F, 0.63F, 0.20F, alpha);
            }
        }
    }

    private static void renderStars(Vec3[] anchors, PoseStack poses, MultiBufferSource buffers,
                                    long seed, float age, float progress, float fade) {
        MultiBufferSource starBuffers = ignored -> buffers.getBuffer(BeamRenderTypes.translucent(STAR));
        RandomSource random = RandomSource.create(seed);
        float density = Mth.lerp(progress, 2.0F, STARS_PER_BONE);
        int count = Mth.ceil(density);
        for (int bone = 0; bone < anchors.length; bone++) {
            Vec3 anchor = anchors[bone];
            if (anchor == null) continue;
            random.setSeed(seed ^ 0x5F356495L ^ (bone * 91815541L));
            for (int i = 0; i < count; i++) {
                float azimuth = random.nextFloat() * Mth.TWO_PI;
                float height = random.nextFloat() * 2.0F - 1.0F;
                float radius = 3.0F + random.nextFloat() * 9.0F;
                float phase = random.nextFloat() * Mth.TWO_PI;
                float pulse = 0.5F + 0.5F * Mth.sin(age * 0.46F + phase);
                float twinkle = 0.25F + 0.75F * pulse * pulse;
                float size = (0.20F + random.nextFloat() * 0.25F) * Mth.lerp(twinkle, 0.65F, 1.25F);
                float angle = azimuth + age * 0.028F;
                float horizontal = Mth.sqrt(1.0F - height * height) * radius;
                float alpha = fade * Mth.clamp(density - i, 0.0F, 1.0F) * twinkle;
                BillboardFlashRenderer.renderQuad(poses, starBuffers, STAR,
                        (float) anchor.x + Mth.cos(angle) * horizontal,
                        (float) anchor.y + height * radius + Mth.sin(angle + phase) * 0.7F,
                        (float) anchor.z + Mth.sin(angle) * horizontal,
                        size, phase + age * 0.035F, 1.0F, 0.83F, 0.42F, alpha);
            }
        }
    }
}
