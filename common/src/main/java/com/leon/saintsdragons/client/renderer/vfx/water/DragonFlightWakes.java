package com.leon.saintsdragons.client.renderer.vfx.water;

import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Local pressure sources only. The surface keeps evolving when the dragon flies away. */
public final class DragonFlightWakes {
    static final int RANGE = 80;
    static final WakeSurface SURFACE = new WakeSurface();
    static final List<Drop> SPRAY = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final int MAX_FLIERS = 5;
    private static final int MAX_DROPS = 144;
    private static final double FULL_WAKE_SPEED = 2.8D;
    private static ClientLevel world;

    private DragonFlightWakes() {}

    public static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (world != level) {
            WaterWakeRenderer.clear(minecraft);
            world = level;
            SURFACE.clear();
            SPRAY.clear();
        }
        if (level == null || minecraft.isPaused()) return;

        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        AABB range = new AABB(camera, camera).inflate(RANGE);
        var dragons = level.getEntitiesOfClass(RideableFlyingDragon.class, range,
                dragon -> dragon.getFlightWakeProfile() != null && dragon.distanceToSqr(camera) < RANGE * RANGE
                        && dragon.isAlive() && !dragon.isBaby() && dragon.isAerial()
                        && !dragon.isLanding() && !dragon.isTakeoff() && !dragon.isInWaterOrBubble()
                        && !dragon.isInLava());
        if (dragons.isEmpty() && SURFACE.tiles().isEmpty() && SPRAY.isEmpty()) return;

        Water water = new Water(level);
        SURFACE.advance(water);
        SPRAY.removeIf(drop -> ++drop.age >= drop.duration);
        WakeParticles particles = new WakeParticles(minecraft.particleEngine, level, camera, minecraft.options.particles().get());
        particles.spray(SPRAY);
        // Prioritize the rider and nearby dragons in crowded scenes.
        if (dragons.size() > MAX_FLIERS) dragons.sort(Comparator.comparingDouble(d -> d.distanceToSqr(camera)));
        for (int i = 0; i < Math.min(MAX_FLIERS, dragons.size()); i++) {
            RideableFlyingDragon dragon = dragons.get(i);
            emit(dragon, dragon.getFlightWakeProfile(), water, particles);
        }
        SURFACE.finishTick();
    }

    static boolean active(ClientLevel level) {
        return level != null && level == world && !SURFACE.tiles().isEmpty();
    }

    static void emit(RideableFlyingDragon dragon, DragonFlightWakeProfile profile, Water water, WakeParticles particles) {
        double dx = dragon.getX() - dragon.xo;
        double dy = dragon.getY() - dragon.yo;
        double dz = dragon.getZ() - dragon.zo;
        double speed = Math.sqrt(dx * dx + dz * dz);
        if (dragon.tickCount < 2 || speed > 8 || Math.abs(dy) > 8) return;

        var blend = dragon.getFlightBlend();
        // Chimera aligns the lowest wing pose to half a cycle in all three powered loops.
        boolean stroke = Math.floor(blend.phase(1) + 0.5D) > Math.floor(blend.phase(0) + 0.5D);
        boolean blending = dragon.isFlightBlendActive();
        float power = blending ? 1 - blend.glide(1) : 0;
        float sprint = blending && dragon.getFlightMode() == DragonFlightStateEvaluator.MODE_SPRINT_FLAP
                ? blend.sprint(1) * (1 - blend.idle(1)) : 0;
        float pulse = stroke ? power : 0;
        float dive = (float) Mth.clamp(-dy, 0, 1.5D);
        float travel = (float) Math.min(speed, FULL_WAKE_SPEED) * (0.050F + 0.040F * power) + 0.07F * dive;
        if (travel < 0.003F && pulse == 0) return;

        // Sweep between ticks so fast passes form continuous wakes and banking affects each wing.
        int samples = Math.max(1, Mth.ceil(speed / 0.7D));
        double bottom = dragon.getBoundingBox().minY;
        double scale = dragon.getModelScale();
        double wingOffset = profile.wingOffset() * scale;
        double maxHeight = profile.maxHeight() * scale;
        // Preserve Raevyx's width-to-spacing ratio on larger and smaller wings.
        double wingRadius = wingOffset * (1.45D / 3.5D);
        for (int i = 1; i <= samples; i++) {
            float t = (float) i / samples;
            float yaw = Mth.rotLerp(t, dragon.yBodyRotO, dragon.yBodyRot) * Mth.DEG_TO_RAD;
            float bank = dragon.getBankAngleDegrees(t) * Mth.DEG_TO_RAD - dragon.getSmoothedRoll(t);
            float tuck = dragon.getFlightAnimationDivePose(t);
            double reach = wingOffset * (1 - 0.55D * tuck);
            double offset = reach * Math.cos(bank);
            double x = dragon.xo + t * dx;
            double z = dragon.zo + t * dz;
            double y = bottom - (1 - t) * dy;
            // A broad, weaker push joins the wakes in forward flight. A dive concentrates it
            // under the torso. Only the wings pulse on a downstroke or throw spray.
            double cos = Math.cos(yaw);
            double sin = Math.sin(yaw);
            float forward = (float) Mth.clamp((dz * cos - dx * sin) / FULL_WAKE_SPEED, 0, 1);
            float focus = Math.max(tuck, dive / 1.5F);
            float torso = travel / samples * Mth.lerp(focus, profile.torsoShare() * forward, 0.80F);
            float wing = travel / samples + (i == samples ? 0.26F * pulse : 0);
            for (int side = -1; side <= 1; side++) {
                boolean center = side == 0;
                float force = center ? torso : wing;
                if (force <= 0) continue;
                double rightX = -cos * side;
                double rightZ = -sin * side;
                double wx = x + rightX * offset;
                double wz = z + rightZ * offset;
                double surface = water.below(wx, y, wz, maxHeight);
                if (Double.isNaN(surface)) continue;
                double bankDrop = side * Math.sin(bank) * reach;
                double clearance = Math.max(0, y - surface - bankDrop);
                float fade = (float) Mth.clamp(1 - clearance / maxHeight, 0, 1);
                float pressure = profile.strength() * fade * fade * force;
                if (pressure < 0.001F) continue;
                double radius = center ? wingOffset * (0.90D - 0.45D * focus) : wingRadius;
                SURFACE.push(water, wx, Mth.floor(surface), wz, radius + 0.09D * clearance, pressure);
                if (center || particles.camera.distanceToSqr(wx, surface, wz) >= 40 * 40) continue;
                if (sprint > 0) {
                    particles.sprintImpact(wx, surface, wz, rightX, rightZ, pressure * sprint);
                }
                if (pressure > 0.045F) {
                    spray(wx, surface, wz, rightX, rightZ, pressure);
                }
            }
        }
    }

    private static void spray(double x, double y, double z, double rightX, double rightZ, float pressure) {
        int count = Math.min(10, (int) (pressure * 40));
        for (int i = 0; i < count && SPRAY.size() < MAX_DROPS; i++) {
            double speed = 0.06 + RANDOM.nextDouble() * 0.18;
            double spread = RANDOM.nextDouble() * 0.24 - 0.12;
            SPRAY.add(new Drop(x, y, z, rightX * speed - rightZ * spread,
                    rightZ * speed + rightX * spread, 5 + RANDOM.nextInt(4) + (int) (pressure * 20)));
        }
    }

    static final class Drop {
        final double x, y, z, vx, vz;
        final int duration;
        int age;

        Drop(double x, double y, double z, double vx, double vz, int duration) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vz = vz;
            this.duration = duration;
        }

        double heightAt(float t) {
            return y + 0.02F * t * (duration - t);
        }

        boolean sparklesAt(ParticleStatus setting) {
            return switch (setting) {
                case ALL -> age == duration / 4 || age == duration / 2 || age == 3 * duration / 4;
                case DECREASED -> age == duration / 2;
                case MINIMAL -> false;
            };
        }
    }

    static final class Water implements WakeSurface.Water {
        private final Level level;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Water(Level level) {
            this.level = level;
        }

        double below(double x, double bottom, double z, double maxHeight) {
            int low = Math.max(level.getMinBuildHeight(), Mth.floor(bottom - maxHeight));
            pos.set(x, bottom, z);
            if (!level.hasChunkAt(pos)) return Double.NaN;
            for (int y = pos.getY(); y >= low; y--) {
                pos.setY(y);
                var state = level.getBlockState(pos);
                if (state.isAir()) continue;
                if (state.getFluidState().is(FluidTags.WATER)) {
                    float top = height(pos.getX(), y, pos.getZ());
                    return top > 0 && y + top <= bottom + 0.25 ? y + top : Double.NaN;
                }
                if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty()) break;
            }
            return Double.NaN;
        }

        @Override
        public float height(int x, int y, int z) {
            pos.set(x, y, z);
            if (!level.hasChunkAt(pos)) return 0;
            var state = level.getBlockState(pos);
            var fluid = state.getFluidState();
            if (!fluid.is(FluidTags.WATER) || !state.getCollisionShape(level, pos).isEmpty()
                    || !level.getBlockState(pos.above()).isAir()) return 0;
            return fluid.getHeight(level, pos);
        }
    }
}
