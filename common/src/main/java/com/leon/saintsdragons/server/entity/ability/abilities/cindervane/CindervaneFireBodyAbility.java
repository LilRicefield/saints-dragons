package com.leon.saintsdragons.server.entity.ability.abilities.cindervane;

import com.leon.saintsdragons.common.config.dragon.profile.CindervaneStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.util.DragonDestructionManager;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonGriefingRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class CindervaneFireBodyAbility extends DragonAbility<Cindervane> {
    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, CindervaneStatProfile.FireBodyAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, CindervaneStatProfile.FireBodyAbility.ACTIVE_TICKS)
    };

    private static final double AURA_RADIUS = CindervaneStatProfile.FireBodyAbility.AURA_RADIUS;
    private static final double AURA_VERTICAL = CindervaneStatProfile.FireBodyAbility.AURA_VERTICAL;
    private static final float BASE_DAMAGE = CindervaneStatProfile.FireBodyAbility.BASE_DAMAGE;
    private static final int FIRE_SECONDS = CindervaneStatProfile.FireBodyAbility.FIRE_SECONDS;
    private static final double COOKING_RADIUS = CindervaneStatProfile.FireBodyAbility.COOKING_RADIUS;
    private static final int ALLY_FIRE_RESIST_TICKS = CindervaneStatProfile.FireBodyAbility.ALLY_FIRE_RESIST_TICKS;
    private static final int ALLY_DAMAGE_RESIST_TICKS = CindervaneStatProfile.FireBodyAbility.ALLY_DAMAGE_RESIST_TICKS;

    public CindervaneFireBodyAbility(DragonAbilityType<Cindervane, CindervaneFireBodyAbility> type,
                                     Cindervane user) {
        super(type, user, TRACK, CindervaneStatProfile.FireBodyAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean isOverlayAbility() {
        return true;
    }

    @Override
    public boolean tryAbility() {
        return !getUser().isFireBodySuppressed();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            getUser().setBreathingFire(true);
        } else if (section.sectionType == ACTIVE) {
            getUser().setBreathingFire(true);
        }
    }

    @Override
    protected void endSection(DragonAbilitySection section) {
        if (section != null && section.sectionType == ACTIVE) {
            getUser().setBreathingFire(false);
        }
    }

    @Override
    public void interrupt() {
        getUser().setBreathingFire(false);
        super.interrupt();
    }

    @Override
    protected boolean canContinueUsing() {
        Cindervane dragon = getUser();
        if (!dragon.isAlive() || dragon.isRemoved() || dragon.isFireBodySuppressed()) {
            return false;
        }
        if (dragon.isInWaterOrBubble()) {
            return false;
        }
        return true;
    }

    @Override
    public void tickUsing() {
        Cindervane dragon = getUser();
        Level level = dragon.level();
        if (!level.isClientSide) {
            applyFireAura((ServerLevel) level, dragon);
            if (dragon.isGroundedForAction() && dragon.getControllingPassenger() != null) {
                DragonDestructionManager.applyFireBodyCookingAura((ServerLevel) level, dragon, dragon.position(), COOKING_RADIUS);
            }
        }

    }

    private void applyFireAura(ServerLevel level, Cindervane dragon) {
        Vec3 center = dragon.position().add(0.0D, dragon.getBbHeight() * 0.5D, 0.0D);
        AABB area = dragon.getBoundingBox().inflate(AURA_RADIUS, AURA_VERTICAL, AURA_RADIUS);

        protectAllies(level, dragon, area);

        Set<LivingEntity> hitThisTick = new HashSet<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != dragon
                        && e.isAlive()
                        && e.attackable()
                        && !dragon.isAlly(e)
                        && !DragonElementalImmunity.isFireImmune(e))) {
            if (!hitThisTick.add(target)) {
                continue;
            }
            float damage = (float) DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.CINDERVANE_ID)
                    .abilityDamage("fire_body", BASE_DAMAGE);
            target.hurt(level.damageSources().dragonBreath(), damage);
            target.setSecondsOnFire(FIRE_SECONDS);

            Vec3 pushDir = target.position().subtract(center);
            if (pushDir.lengthSqr() > 1.0E-4) {
                pushDir = pushDir.normalize().scale(CindervaneStatProfile.FireBodyAbility.PUSH_STRENGTH);
                target.push(pushDir.x, CindervaneStatProfile.FireBodyAbility.LIFT_FORCE, pushDir.z);
            }
        }

        var rng = dragon.getRandom();
        for (int i = 0; i < CindervaneStatProfile.FireBodyAbility.IGNITION_SAMPLES_PER_TICK; i++) {
            double angle = rng.nextDouble() * (Math.PI * 2.0);
            double radius = 0.5D + rng.nextDouble() * (AURA_RADIUS - 0.5D);
            double height = rng.nextDouble() * AURA_VERTICAL;
            Vec3 sample = center.add(Math.cos(angle) * radius, -AURA_VERTICAL * 0.5D + height, Math.sin(angle) * radius);
            maybeIgnite(level, sample, dragon);
        }
    }

    private void maybeIgnite(ServerLevel level, Vec3 sample, Cindervane dragon) {
        if (!DragonGriefingRules.canSetBlocksOnFire(level)) {
            return;
        }
        if (dragon.getRandom().nextFloat() > CindervaneStatProfile.FireBodyAbility.IGNITION_CHANCE) {
            return;
        }
        BlockPos pos = BlockPos.containing(sample.x, sample.y - 0.5D, sample.z);
        if (!level.isLoaded(pos) || !level.isEmptyBlock(pos)) {
            return;
        }
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (belowState.isAir()) {
            return;
        }
        BlockState fire = Blocks.FIRE.defaultBlockState();
        if (fire.canSurvive(level, pos) && belowState.isFaceSturdy(level, below, Direction.UP)) {
            level.setBlock(pos, fire, 11);
        }
    }

    private void protectAllies(ServerLevel level, Cindervane dragon, AABB area) {
        AABB expanded = area.inflate(CindervaneStatProfile.FireBodyAbility.ALLY_HORIZONTAL_INFLATE, CindervaneStatProfile.FireBodyAbility.ALLY_VERTICAL_INFLATE, CindervaneStatProfile.FireBodyAbility.ALLY_HORIZONTAL_INFLATE);
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, expanded,
                entity -> entity != dragon && entity.isAlive() && dragon.isAlly(entity))) {
            ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ALLY_FIRE_RESIST_TICKS, 0, true, false, false));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ALLY_DAMAGE_RESIST_TICKS, CindervaneStatProfile.FireBodyAbility.ALLY_DAMAGE_RESIST_AMPLIFIER, true, false, false));
            ally.setRemainingFireTicks(0);
        }
    }
}
