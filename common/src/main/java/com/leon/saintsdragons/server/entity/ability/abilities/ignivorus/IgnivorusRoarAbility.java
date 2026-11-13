package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers.IgnivorusAnimationHandler;
import com.leon.saintsdragons.server.entity.effect.ignivorus.IgnivorusMagmaPillarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class IgnivorusRoarAbility extends DragonAbility<Ignivorus> {
    private static final int STARTUP_TICKS = 8;
    private static final int ACTIVE_TICKS = 36;
    private static final int RECOVERY_TICKS = 16;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, RECOVERY_TICKS)
    };

    private static final int SOUND_DELAY_TICKS = 4;
    private static final int WAVES = 3;
    private static final int FIRST_WAVE_TICK = STARTUP_TICKS + 2;
    private static final int WAVE_INTERVAL_TICKS = 6;
    private static final double LANE_SPACING = 5.0D;
    private static final double BASE_FORWARD_OFFSET = 20.0D;
    private static final double FORWARD_STEP = 6.0D;
    private static final float BASE_DAMAGE = IgnivorusStatProfile.RoarAbility.BASE_DAMAGE;
    private static final float DAMAGE_PER_WAVE = IgnivorusStatProfile.RoarAbility.DAMAGE_PER_WAVE;
    private static final double BASE_KNOCKBACK = IgnivorusStatProfile.RoarAbility.BASE_KNOCKBACK;
    private static final double KNOCKBACK_PER_WAVE = IgnivorusStatProfile.RoarAbility.KNOCKBACK_PER_WAVE;
    private static final int PILLAR_WARMUP_TICKS = 5;
    private static final int PILLAR_LIFETIME_TICKS = 34;
    private boolean soundQueued;
    private int wavesSpawned;
    private boolean cosmeticMode;

    public IgnivorusRoarAbility(DragonAbilityType<Ignivorus, IgnivorusRoarAbility> type, Ignivorus user) {
        super(type, user, TRACK, 50);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            Ignivorus dragon = getUser();
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "roar");
            dragon.lockAbilities(STARTUP_TICKS + ACTIVE_TICKS + RECOVERY_TICKS);
            dragon.triggerScreenShake(1.8F);

            soundQueued = true;
            wavesSpawned = 0;
        }
    }

    @Override
    protected void endSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == STARTUP) {
            soundQueued = false;
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null) {
            return;
        }

        Ignivorus dragon = getUser();

        if (section.sectionType == STARTUP && soundQueued && getTicksInSection() >= SOUND_DELAY_TICKS) {
            if (!dragon.level().isClientSide) {
                float pitch = 0.94f + dragon.getRandom().nextFloat() * 0.12f;
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_ROAR.get(), 1.8f, pitch, 89);
            }
            soundQueued = false;
        }

        if (section.sectionType != ACTIVE || dragon.level().isClientSide) {
            return;
        }

        if (cosmeticMode) {
            return;
        }

        int totalTicks = getTicksInUse();
        while (wavesSpawned < WAVES &&
                totalTicks >= FIRST_WAVE_TICK + (wavesSpawned * WAVE_INTERVAL_TICKS)) {
            spawnWave(dragon, wavesSpawned);
            wavesSpawned++;
        }
    }

    private void spawnWave(Ignivorus dragon, int waveIndex) {
        if (!(dragon.level() instanceof ServerLevel server)) {
            return;
        }

        Vec3 horizontalForward = horizontalForward(dragon);
        float pillarYaw = (float) Math.toDegrees(Math.atan2(horizontalForward.z, horizontalForward.x)) - 90.0F;

        for (int lane = -1; lane <= 1; lane++) {
            Vec3 base = pillarBase(dragon, horizontalForward, waveIndex, lane);
            if (!server.hasChunkAt(BlockPos.containing(base))) continue;
            Vec3 spawnPos = pillarPosition(server, base);
            IgnivorusMagmaPillarEntity pillar = new IgnivorusMagmaPillarEntity(server, spawnPos, dragon, waveIndex, pillarYaw,
                    resolveMagmaPillarDamage() + (float) (waveIndex * DAMAGE_PER_WAVE * dragon.getVariantDamageMultiplier("magma_pillar")),
                    BASE_KNOCKBACK + waveIndex * KNOCKBACK_PER_WAVE,
                    PILLAR_WARMUP_TICKS,
                    PILLAR_LIFETIME_TICKS);
            server.addFreshEntity(pillar);
            server.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z,
                    ModSounds.IGNIVORUS_MAGMA_PILLAR.get(), SoundSource.HOSTILE,
                    1.2F, 0.9F + server.random.nextFloat() * 0.2F);
        }
    }

    public static boolean canReachTarget(Ignivorus dragon, LivingEntity target) {
        if (target == null || !target.isAlive() || target.level() != dragon.level()
                || !(dragon.level() instanceof ServerLevel server)) return false;
        Vec3 forward = horizontalForward(dragon);
        AABB targetBounds = target.getBoundingBox();
        for (int wave = 0; wave < WAVES; wave++) {
            float scale = IgnivorusMagmaPillarEntity.visualScaleForStage(wave);
            for (int lane = -1; lane <= 1; lane++) {
                Vec3 base = pillarBase(dragon, forward, wave, lane);
                AABB footprint = IgnivorusMagmaPillarEntity.impactBounds(base, scale);
                if (targetBounds.maxX <= footprint.minX || targetBounds.minX >= footprint.maxX
                        || targetBounds.maxZ <= footprint.minZ || targetBounds.minZ >= footprint.maxZ
                        || !server.hasChunkAt(BlockPos.containing(base))) continue;
                Vec3 spawn = pillarPosition(server, base);
                if (IgnivorusMagmaPillarEntity.impactBounds(spawn, scale).intersects(targetBounds)) return true;
            }
        }
        return false;
    }

    private static Vec3 horizontalForward(Ignivorus dragon) {
        Vec3 forward = dragon.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = dragon.getForward().multiply(1.0D, 0.0D, 1.0D);
        }
        return forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
    }

    private static Vec3 pillarBase(Ignivorus dragon, Vec3 forward, int wave, int lane) {
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return dragon.position().add(forward.scale(BASE_FORWARD_OFFSET + wave * FORWARD_STEP))
                .add(right.scale(lane * LANE_SPACING));
    }

    private static Vec3 pillarPosition(ServerLevel level, Vec3 base) {
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(base));
        return new Vec3(base.x, ground.getY(), base.z);
    }

    @Override
    public boolean tryAbility() {
        Ignivorus dragon = getUser();
        if (dragon == null || dragon.isBaby()) {
            return false;
        }

        boolean allowCosmetic = dragon.isFlying();
        boolean grounded = dragon.isGroundedForAction();

        if (!allowCosmetic && !grounded) {
            return false;
        }

        cosmeticMode = allowCosmetic;
        boolean success = super.tryAbility();
        if (!success) {
            cosmeticMode = false;
        }
        return success;
    }

    private float resolveMagmaPillarDamage() {
        return getUser().getConfiguredAbilityDamage("magma_pillar", BASE_DAMAGE);
    }
}
