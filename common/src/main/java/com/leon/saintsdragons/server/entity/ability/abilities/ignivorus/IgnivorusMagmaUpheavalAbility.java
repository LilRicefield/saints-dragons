package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.MagmaUpheavalAbility;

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

public class IgnivorusMagmaUpheavalAbility extends DragonAbility<Ignivorus> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, MagmaUpheavalAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, MagmaUpheavalAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(RECOVERY, MagmaUpheavalAbility.RECOVERY_TICKS)
    };

    private boolean soundQueued;
    private int wavesSpawned;
    private boolean cosmeticMode;

    public IgnivorusMagmaUpheavalAbility(DragonAbilityType<Ignivorus, IgnivorusMagmaUpheavalAbility> type, Ignivorus user) {
        super(type, user, TRACK, MagmaUpheavalAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            Ignivorus dragon = getUser();
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "roar");
            dragon.lockAbilities(MagmaUpheavalAbility.STARTUP_TICKS + MagmaUpheavalAbility.ACTIVE_TICKS + MagmaUpheavalAbility.RECOVERY_TICKS);
            dragon.broadcastScreenShake(MagmaUpheavalAbility.SCREEN_SHAKE);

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

        if (section.sectionType == STARTUP && soundQueued && getTicksInSection() >= MagmaUpheavalAbility.SOUND_DELAY_TICKS) {
            if (!dragon.level().isClientSide) {
                float pitch = 0.94f + dragon.getRandom().nextFloat() * 0.12f;
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_ROAR.get(), 1.8f, pitch, MagmaUpheavalAbility.SOUND_TICKS);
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
        while (wavesSpawned < MagmaUpheavalAbility.WAVES &&
                totalTicks >= MagmaUpheavalAbility.FIRST_WAVE_TICK + (wavesSpawned * MagmaUpheavalAbility.WAVE_INTERVAL_TICKS)) {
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

        for (int lane = -MagmaUpheavalAbility.LANES_PER_SIDE; lane <= MagmaUpheavalAbility.LANES_PER_SIDE; lane++) {
            Vec3 base = pillarBase(dragon, horizontalForward, waveIndex, lane);
            if (!server.hasChunkAt(BlockPos.containing(base))) continue;
            Vec3 spawnPos = pillarPosition(server, base);
            IgnivorusMagmaPillarEntity pillar = new IgnivorusMagmaPillarEntity(server, spawnPos, dragon, waveIndex, pillarYaw,
                    resolveMagmaPillarDamage() + dragon.scaleAbilityDamage("magma_upheaval", waveIndex * MagmaUpheavalAbility.DAMAGE_PER_WAVE),
                    MagmaUpheavalAbility.BASE_KNOCKBACK + waveIndex * MagmaUpheavalAbility.KNOCKBACK_PER_WAVE,
                    MagmaUpheavalAbility.PILLAR_WARMUP_TICKS,
                    MagmaUpheavalAbility.PILLAR_LIFETIME_TICKS);
            linkAttack(pillar.attackLink());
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
        for (int wave = 0; wave < MagmaUpheavalAbility.WAVES; wave++) {
            float scale = IgnivorusMagmaPillarEntity.visualScaleForStage(wave);
            for (int lane = -MagmaUpheavalAbility.LANES_PER_SIDE; lane <= MagmaUpheavalAbility.LANES_PER_SIDE; lane++) {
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
        return dragon.position().add(forward.scale(MagmaUpheavalAbility.BASE_FORWARD_OFFSET + wave * MagmaUpheavalAbility.FORWARD_STEP))
                .add(right.scale(lane * MagmaUpheavalAbility.LANE_SPACING));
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
        return getUser().getConfiguredAbilityDamage("magma_upheaval", MagmaUpheavalAbility.BASE_DAMAGE);
    }
}
