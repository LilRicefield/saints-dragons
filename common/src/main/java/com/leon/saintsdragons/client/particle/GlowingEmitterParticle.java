package com.leon.saintsdragons.client.particle;

import com.leon.saintsdragons.common.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public final class GlowingEmitterParticle extends TextureSheetParticle {
    private final double swayAxisX;
    private final double swayAxisZ;
    private final double swayPhase;
    private final double swayFrequency;
    private final double swayStrength;
    private final float startSize;
    private boolean gentlyFalling;
    private int smokeEmissionAge;

    private GlowingEmitterParticle(ClientLevel level, double x, double y, double z,
                                   double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.hasPhysics = false;
        this.lifetime = 24 + this.random.nextInt(13);
        this.startSize = 0.025F + this.random.nextFloat() * 0.025F;
        this.quadSize = this.startSize;
        this.alpha = 0.92F;

        double horizontalSpeed = Math.sqrt(xSpeed * xSpeed + zSpeed * zSpeed);
        if (horizontalSpeed > 1.0E-4D) {
            this.swayAxisX = -zSpeed / horizontalSpeed;
            this.swayAxisZ = xSpeed / horizontalSpeed;
        } else {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            this.swayAxisX = Math.cos(angle);
            this.swayAxisZ = Math.sin(angle);
        }
        this.swayPhase = this.random.nextDouble() * Math.PI * 2.0D;
        this.swayFrequency = 0.42D + this.random.nextDouble() * 0.22D;
        this.swayStrength = 0.009D + this.random.nextDouble() * 0.009D;
        this.setSprite(sprites.get(this.random));
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        float progress = this.age / (float)this.lifetime;
        double wave = Math.sin(this.swayPhase + this.age * this.swayFrequency) * this.swayStrength;
        double moveX = this.xd + this.swayAxisX * wave;
        double moveY = this.yd + Math.cos(this.swayPhase + this.age * 0.37D) * this.swayStrength * 0.45D;
        double moveZ = this.zd + this.swayAxisZ * wave;
        this.move(moveX, moveY, moveZ);
        if (smokeEmissionAge > 0) emitSmokeIfReady(moveX, moveY, moveZ);
        this.xd *= 0.92D;
        this.yd = gentlyFalling ? Math.max(-0.012D, this.yd - 0.00015D) : this.yd * 0.92D;
        this.zd *= 0.92D;
        this.alpha = 0.92F * Math.max(0.0F, 1.0F - progress);
        this.quadSize = this.startSize * (0.75F + 0.25F * (1.0F - progress));
    }

    public void enableTerrainCollision() {
        this.hasPhysics = true;
    }

    public void scheduleSmokePuff(int emissionAge) {
        smokeEmissionAge = emissionAge;
    }

    private void emitSmokeIfReady(double moveX, double moveY, double moveZ) {
        boolean hitTerrain = Math.abs(x - xo - moveX) > 1.0E-6D || Math.abs(y - yo - moveY) > 1.0E-6D
                || Math.abs(z - zo - moveZ) > 1.0E-6D;
        if (age < smokeEmissionAge && !hitTerrain) return;

        smokeEmissionAge = 0;
        double alongStep = random.nextDouble();
        double drift = hitTerrain ? 0.0D : 0.2D;
        Minecraft.getInstance().particleEngine.createParticle(ModParticles.FIRE_BREATH_SMOKE.get(),
                Mth.lerp(alongStep, xo, x), Mth.lerp(alongStep, yo, y), Mth.lerp(alongStep, zo, z),
                xd * drift, yd * drift, zd * drift);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 240 | super.getLightColor(partialTick) & 0xFF0000;
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final boolean gentlyFalling;

        public Factory(SpriteSet sprites) {
            this(sprites, false);
        }

        public Factory(SpriteSet sprites, boolean gentlyFalling) {
            this.sprites = sprites;
            this.gentlyFalling = gentlyFalling;
        }

        @Override
        public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            GlowingEmitterParticle particle = new GlowingEmitterParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
            if (gentlyFalling) {
                particle.gentlyFalling = true;
                particle.hasPhysics = true;
                particle.lifetime = 60 + level.random.nextInt(41);
                particle.setColor(1.0F, 0.72F, 0.2F);
            }
            return particle;
        }
    }
}
