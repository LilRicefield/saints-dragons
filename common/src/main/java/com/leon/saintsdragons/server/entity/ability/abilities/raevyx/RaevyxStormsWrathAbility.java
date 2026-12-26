package com.leon.saintsdragons.server.entity.ability.abilities.raevyx;

import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;

import com.leon.saintsdragons.common.particle.GroundDecalParticleData;
import com.leon.saintsdragons.common.registry.ModDamageTypes;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.effect.LightningVisualEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.*;

public class RaevyxStormsWrathAbility extends DragonAbility<Raevyx> {
    private static final float LIGHTNING_DAMAGE = RaevyxStatProfile.StormsWrathAbility.LIGHTNING_DAMAGE;
    private static final int ARC_VISUAL_TICKS = 5;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(AbilitySectionType.STARTUP, RaevyxStatProfile.StormsWrathAbility.STARTUP_TICKS),
            new AbilitySectionDuration(AbilitySectionType.ACTIVE, RaevyxStatProfile.StormsWrathAbility.ACTIVE_TICKS),
            new AbilitySectionDuration(AbilitySectionType.RECOVERY, RaevyxStatProfile.StormsWrathAbility.RECOVERY_TICKS)
    };

    private int strikesLeft = 0;
    private int strikeCooldown = 0;
    private List<Integer> targetIds = Collections.emptyList();
    private final Set<Integer> struckIds = new HashSet<>();
    private int targetCursor = 0;
    private long shakeId;

    public RaevyxStormsWrathAbility(DragonAbilityType<Raevyx, RaevyxStormsWrathAbility> type, Raevyx user) {
        super(type, user, TRACK, RaevyxStatProfile.StormsWrathAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) return;
        if (section.sectionType == AbilitySectionType.STARTUP) {
            getUser().getSoundHandler().playVocal("roar");
            shakeId = getUser().startStormsWrathRoar();
            selectLightningTargets();
            int count = targetIds.size();
            boolean isSupercharged = getUser().isSupercharged();
            
            if (count > 1) {
                strikesLeft = Math.min(RaevyxStatProfile.StormsWrathAbility.MAX_STRIKES, Math.max(RaevyxStatProfile.StormsWrathAbility.MIN_MULTI_TARGET_STRIKES, count * RaevyxStatProfile.StormsWrathAbility.STRIKES_PER_TARGET));
            } else {
                strikesLeft = RaevyxStatProfile.StormsWrathAbility.SINGLE_TARGET_MIN_STRIKES + getUser().getRandom().nextInt(RaevyxStatProfile.StormsWrathAbility.SINGLE_TARGET_RANDOM_STRIKES);
            }
            if (isSupercharged) {
                strikesLeft *= RaevyxStatProfile.StormsWrathAbility.SUPERCHARGED_STRIKE_MULTIPLIER;
            }
            strikeCooldown = 0;
            struckIds.clear();
        }
    }

    @Override
    public void tickUsing() {
        var section = getCurrentSection();
        if (section == null) return;

        if (section.sectionType == AbilitySectionType.ACTIVE && strikesLeft > 0 && !getUser().level().isClientSide) {
            if (strikeCooldown > 0) {
                strikeCooldown--;
            } else {
                spawnLightningStrike();
                strikesLeft--;
                if (strikesLeft > 0) {
                    int ticksRemaining = RaevyxStatProfile.StormsWrathAbility.ACTIVE_TICKS - 1 - getTicksInSection();
                    strikeCooldown = ticksRemaining / strikesLeft - 1;
                }
            }
        }
    }

    @Override
    public void end() {
        getUser().endStormsWrathRoar(shakeId);
        shakeId = 0L;
        super.end();
    }

    private void selectLightningTargets() {
        Raevyx dragon = getUser();
        LivingEntity rider = dragon.getControllingPassenger();

        Set<Integer> ids = new LinkedHashSet<>();
        if (dragon.level() instanceof ServerLevel server) {
            var box = dragon.getBoundingBox().inflate(RaevyxStatProfile.StormsWrathAbility.TARGET_SEARCH_RADIUS);
            var chasers = server.getEntitiesOfClass(Mob.class, box, m -> {
                var t = m.getTarget();
                return m.isAlive() && (t == dragon || (rider != null && t == rider));
            });
            chasers.sort(Comparator.comparingDouble(m -> m.distanceToSqr(dragon)));
            for (var m : chasers) ids.add(m.getId());
        }

        if (dragon.level() instanceof ServerLevel) {
            List<LivingEntity> recent = dragon.getRecentAggro();
            recent.sort(Comparator.comparingDouble(e -> e.distanceToSqr(dragon)));
            for (var le : recent) if (le != null && le.isAlive()) ids.add(le.getId());
            var ct = dragon.getTarget();
            if (ct != null && ct.isAlive()) ids.add(ct.getId());
        }

        this.targetIds = new ArrayList<>();
        int added = 0;
        for (Integer id : ids) {
            this.targetIds.add(id);
            if (++added >= RaevyxStatProfile.StormsWrathAbility.MAX_TARGETS) break;
        }
        this.targetCursor = 0;
    }

    private void spawnLightningStrike() {
        Raevyx dragon = getUser();
        if (!(dragon.level() instanceof ServerLevel server)) return;
        LivingEntity target = nextValidTarget(server);
        if (target == null) return;

        double ox = (dragon.getRandom().nextDouble() - 0.5) * 2.0;
        double oz = (dragon.getRandom().nextDouble() - 0.5) * 2.0;
        Vec3 impact = target.position().add(ox, 0.0D, oz);
        dragon.spawnSkyLightningVisual(impact, true);
        spawnGroundImpact(server, target, impact);
        damageTarget(target);
        spawnElectrocuteArcs(server, target);
        applyStun(target);
    }

    private static void spawnGroundImpact(ServerLevel server, LivingEntity target, Vec3 impact) {
        var hit = LightningVisualEntity.findWrathImpactSurface(target, impact);
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 surface = hit.getLocation();
            GroundDecalParticleData crack = new GroundDecalParticleData(false, server.random.nextFloat() * 360.0F,
                    4.0F, 22);
            server.sendParticles(crack, surface.x, surface.y + GroundDecalParticleData.GROUND_OFFSET, surface.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        if (!target.onGround()) return;

        BlockState ground = server.getBlockState(target.getOnPos());
        if (ground.isAir() || ground.liquid() || ground.getRenderShape() == RenderShape.INVISIBLE) return;

        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                impact.x, impact.y + 0.18D, impact.z, 60, 0.6D, 0.18D, 0.6D, 0.26D);
    }

    private void damageTarget(LivingEntity target) {
        Raevyx dragon = getUser();
        if (!dragon.canTarget(target)) {
            return;
        }

        DamageSource source = struckIds.add(target.getId())
                ? ModDamageTypes.raevyxLightning(dragon) : ModDamageTypes.lightningFollowup(dragon);
        attack().hurt(dragon, target, source, dragon.scaleAbilityDamage("storms_wrath", LIGHTNING_DAMAGE) * dragon.getDamageMultiplier());
    }


    private void spawnElectrocuteArcs(ServerLevel server, LivingEntity target) {
        Raevyx dragon = getUser();
        Random rnd = new Random(dragon.getRandom().nextLong());
        Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
        double radius = Math.max(target.getBoundingBox().getXsize(), target.getBoundingBox().getZsize()) * 0.6;
        int count = 6 + dragon.getRandom().nextInt(5);
        for (int i = 0; i < count; i++) {
            Vec3 a = randomUnit(rnd).scale(radius * (0.4 + rnd.nextDouble() * 0.6));
            Vec3 b = randomUnit(rnd).scale(radius * (0.4 + rnd.nextDouble() * 0.6));
            Vec3 from = center.add(a);
            Vec3 to = center.add(b);
            server.addFreshEntity(new LightningVisualEntity(server, from, to,
                    0.8F, ARC_VISUAL_TICKS, server.random.nextLong(),
                    LightningVisualEntity.VisualStyle.RAEVYX_BEAM_BOLT, dragon.getVfxColor()));
        }
    }

    private static Vec3 randomUnit(Random rnd) {
        double u = rnd.nextDouble();
        double v = rnd.nextDouble();
        double theta = 2 * Math.PI * u;
        double z = 2 * v - 1;
        double r = Math.sqrt(1 - z * z);
        return new Vec3(r * Math.cos(theta), z, r * Math.sin(theta));
    }

private static void applyStun(LivingEntity target) {
    final int durationTicks = RaevyxStatProfile.StormsWrathAbility.DEBUFF_TICKS;

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, RaevyxStatProfile.StormsWrathAbility.SLOWNESS_AMPLIFIER, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Math.min(durationTicks, RaevyxStatProfile.StormsWrathAbility.MAX_BLINDNESS_TICKS), 0, false, true));
    }

    private LivingEntity nextValidTarget(ServerLevel server) {
        int n = targetIds != null ? targetIds.size() : 0;
        for (int i = 0; i < n; i++) {
            int idx = (targetCursor + i) % n;
            Entity e = server.getEntity(targetIds.get(idx));
            if (e instanceof LivingEntity le && le.isAlive() && getUser().canTarget(le)) {
                targetCursor = (idx + 1) % n;
                return le;
            }
        }
        return null;
    }
}
