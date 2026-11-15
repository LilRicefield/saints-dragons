package com.leon.saintsdragons.server.entity.ability.abilities.cindervane;

import com.leon.saintsdragons.common.config.dragon.profile.CindervaneStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.cindervane.handlers.CindervaneAnimationHandler;
import com.leon.saintsdragons.server.entity.effect.cindervane.CindervaneFireballEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;


import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public class CindervaneFireballVolleyAbility extends DragonAbility<Cindervane> {
    private static final int MAX_VOLLEYS = CindervaneStatProfile.FireballVolleyAbility.MAX_VOLLEYS;
    private static final int BLOCKS_PER_VOLLEY = CindervaneStatProfile.FireballVolleyAbility.BLOCKS_PER_VOLLEY;
    private static final int VOLLEY_INTERVAL_TICKS = CindervaneStatProfile.FireballVolleyAbility.VOLLEY_INTERVAL_TICKS;
    private static final int ACTIVE_DURATION_TICKS = CindervaneStatProfile.FireballVolleyAbility.ACTIVE_DURATION_TICKS;
    private static final double DEFAULT_COOLDOWN_SECONDS = CindervaneStatProfile.FireballVolleyAbility.DEFAULT_COOLDOWN_SECONDS;
    private static final double TICKS_PER_SECOND = 20.0D;
    private static final int MAGMA_BLOCK_LIFETIME = CindervaneStatProfile.FireballVolleyAbility.MAGMA_BLOCK_LIFETIME;

    private static final DragonAbilitySection[] TRACK = new DragonAbilitySection[] {
            new AbilitySectionDuration(STARTUP, CindervaneStatProfile.FireballVolleyAbility.STARTUP_TICKS),
            new AbilitySectionDuration(ACTIVE, ACTIVE_DURATION_TICKS),
            new AbilitySectionDuration(RECOVERY, CindervaneStatProfile.FireballVolleyAbility.RECOVERY_TICKS)
    };

    private static final double SPAWN_FORWARD_OFFSET = CindervaneStatProfile.FireballVolleyAbility.SPAWN_FORWARD_OFFSET;
    private static final double SPAWN_VERTICAL_OFFSET = CindervaneStatProfile.FireballVolleyAbility.SPAWN_VERTICAL_OFFSET;
    private static final double VELOCITY_DOWN = CindervaneStatProfile.FireballVolleyAbility.VELOCITY_DOWN;
    private static final double VELOCITY_FORWARD = CindervaneStatProfile.FireballVolleyAbility.VELOCITY_FORWARD;
    private static final double MAGMA_IMPACT_RADIUS = CindervaneStatProfile.FireballVolleyAbility.MAGMA_IMPACT_RADIUS;
    private static final float DEFAULT_IMPACT_DAMAGE = CindervaneStatProfile.FireballVolleyAbility.DEFAULT_IMPACT_DAMAGE;

    private int ticksSinceVolley;
    private int volleysFired;

    public CindervaneFireballVolleyAbility(DragonAbilityType<Cindervane, CindervaneFireballVolleyAbility> type,
                                           Cindervane user) {
        super(type, user, TRACK, CindervaneStatProfile.FireballVolleyAbility.COOLDOWN_TICKS);
    }

    @Override
    public int getMaxCooldown() {
        double seconds = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.CINDERVANE_ID)
                .extraDouble("magma_volley_cooldown_seconds", DEFAULT_COOLDOWN_SECONDS);
        long ticks = Math.round(seconds * TICKS_PER_SECOND);
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, ticks));
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null) {
            return;
        }
        if (section.sectionType == STARTUP) {
            ticksSinceVolley = VOLLEY_INTERVAL_TICKS;
            volleysFired = 0;
            getUser().triggerAnim(CindervaneAnimationHandler.ACTION_CONTROLLER, "magma_volley");
            if (!getUser().level().isClientSide) {
                getUser().getSoundHandler().playMovingEntitySound(ModSounds.CINDERVANE_MAGMA_VOLLEY.get(), 2.0f, 1.0f, CindervaneStatProfile.FireballVolleyAbility.SOUND_TICKS);
            }
        }
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null || section.sectionType != ACTIVE) {
            return;
        }

        ticksSinceVolley++;
        if (ticksSinceVolley >= VOLLEY_INTERVAL_TICKS && volleysFired < MAX_VOLLEYS) {
            ticksSinceVolley = 0;
            fireMagmaVolley();
            volleysFired++;
        }

        if (volleysFired >= MAX_VOLLEYS && ticksSinceVolley >= VOLLEY_INTERVAL_TICKS) {
            nextSection();
        }
    }

    private void fireMagmaVolley() {
        Cindervane dragon = getUser();
        if (!(dragon.level() instanceof ServerLevel server)) {
            return;
        }

        server.broadcastEntityEvent(dragon, Cindervane.FIREBALL_MOUTH_EVENT);
        Vec3 origin = getMagmaVolleyOrigin(dragon);
        float baseYaw = dragon.yHeadRot;
        float basePitch = dragon.getXRot();

        for (int i = 0; i < BLOCKS_PER_VOLLEY; i++) {
            float yawOffset = (i - 1) * 9.5F + (dragon.getRandom().nextFloat() - 0.5F) * 6.0F;
            float pitchOffset = (dragon.getRandom().nextFloat() - 0.5F) * 4.0F;
            Vec3 direction = Vec3.directionFromRotation(basePitch + pitchOffset, baseYaw + yawOffset).normalize();
            Vec3 spawnPos = origin.add(direction.scale(SPAWN_FORWARD_OFFSET));

            CindervaneFireballEntity block = new CindervaneFireballEntity(server, spawnPos,
                    dragon, MAGMA_IMPACT_RADIUS, resolveImpactDamage(), MAGMA_BLOCK_LIFETIME);
            block.setDeltaMovement(direction.scale(VELOCITY_FORWARD).add(0.0D, VELOCITY_DOWN, 0.0D));
            server.addFreshEntity(block);
        }
    }

    private float resolveImpactDamage() {
        return (float) DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.CINDERVANE_ID)
                .abilityDamage("magma_volley", DEFAULT_IMPACT_DAMAGE);
    }

    private Vec3 getMagmaVolleyOrigin(Cindervane dragon) {
        Vec3 forward = dragon.getLookAngle();
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return dragon.getBoundingBox().getCenter()
                .add(forward.normalize().scale(dragon.getBbWidth() * 0.75D))
                .add(0.0D, SPAWN_VERTICAL_OFFSET, 0.0D);
    }

}
