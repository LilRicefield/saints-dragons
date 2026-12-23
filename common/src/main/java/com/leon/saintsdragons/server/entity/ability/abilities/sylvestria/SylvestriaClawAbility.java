package com.leon.saintsdragons.server.entity.ability.abilities.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.ClawAbility;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.ability.DragonMeleeGeometry;
import com.leon.saintsdragons.server.entity.ability.debug.DragonAbilityDebug;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaAnimationHandler;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashSet;
import java.util.Set;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.RECOVERY;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;

public final class SylvestriaClawAbility extends DragonAbility<Sylvestria> {
    private static final int[] HIT_TICKS = {ClawAbility.FIRST_HIT_TICK, ClawAbility.SECOND_HIT_TICK};
    private static final int[] AIR_HIT_TICKS = {ClawAbility.AIR_FIRST_HIT_TICK, ClawAbility.AIR_SECOND_HIT_TICK};
    private static final DragonAbilitySection[] TRACK = {
            new AbilitySectionDuration(STARTUP, ClawAbility.ANIMATION_TICKS),
            new AbilitySectionDuration(RECOVERY, ClawAbility.RECOVERY_TICKS)
    };

    private final Set<Integer> firstHitTargets = new HashSet<>();
    private boolean aerial;
    private int nextHit;

    public SylvestriaClawAbility(DragonAbilityType<Sylvestria, SylvestriaClawAbility> type, Sylvestria dragon) {
        super(type, dragon, TRACK, ClawAbility.COOLDOWN_TICKS);
    }

    @Override
    public boolean tryAbility() {
        Sylvestria dragon = getUser();
        return dragon.isAlive() && !dragon.isDying() && !dragon.isBaby()
                && !dragon.isOrderedToSit() && !dragon.isInSitTransition() && !dragon.isSleeping()
                && !dragon.isTakeoff() && !dragon.isLanding();
    }

    @Override
    protected void beginSection(DragonAbilitySection section) {
        if (section == null || section.sectionType != STARTUP) {
            return;
        }
        aerial = getUser().isAerial();
        if (!getUser().level().isClientSide()) {
            getUser().getSoundHandler().playMovingEntitySound(
                    (aerial ? ModSounds.SYLVESTRIA_CLAWING_AIR : ModSounds.SYLVESTRIA_CLAWING).get(),
                    ClawAbility.SOUND_VOLUME, 1.0f,
                    (aerial ? ClawAbility.AIR_SOUND_TICKS : ClawAbility.SOUND_TICKS) + ClawAbility.SOUND_TAIL_TICKS);

        }
        nextHit = 0;
        firstHitTargets.clear();
        getUser().triggerHitboxAnimation(controller(), animation());
    }

    @Override
    protected boolean canContinueUsing() {
        return tryAbility() && getUser().isAerial() == aerial;
    }

    @Override
    public void tickUsing() {
        if (getUser().level().isClientSide || getCurrentSection() == null
                || getCurrentSection().sectionType != STARTUP) {
            return;
        }
        int[] hitTicks = aerial ? AIR_HIT_TICKS : HIT_TICKS;
        while (nextHit < hitTicks.length && getTicksInUse() >= hitTicks[nextHit]) {
            applyHit(nextHit++);
        }
    }

    private void applyHit(int hitIndex) {
        Sylvestria dragon = getUser();
        float damage = dragon.getConfiguredAbilityDamage("claw", ClawAbility.BASE_DAMAGE_PER_HIT)
                * dragon.getHungerMeleeDamageMultiplier();
        if (!dragon.hasAssignedCombatTarget()
                && (!dragon.isTame() || DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, dragon.getTarget()))) {
            LivingEntity prey = dragon.isTame() ? dragon.getTarget() : dragon.getWildHandler().huntedPrey();
            if (prey != null && reachesPrey(dragon, prey, aerial, ClawAbility.WILD_REACH_SLACK)
                    && dragon.getVision().canSee(prey)) {
                strike(prey, hitIndex, damage);
            }
            return;
        }
        double range = ClawAbility.RANGE + (aerial ? ClawAbility.AIR_RANGE_BONUS : 0.0D);
        if (DragonAbilityDebug.watching(dragon)) {
            DragonMeleeGeometry.ForwardAttack attack = DragonMeleeGeometry.bodyForwardAttack(dragon)
                    .offset(ClawAbility.HITBOX_FORWARD_OFFSET);
            DragonAbilityDebug.sendBox(dragon,
                    attack.sweep(range, ClawAbility.HITBOX_HORIZONTAL_INFLATE, ClawAbility.HITBOX_VERTICAL_INFLATE),
                    ClawAbility.DEBUG_COLOR, ClawAbility.DEBUG_TICKS);
        }
        for (LivingEntity target : DragonMeleeGeometry.findBodySweepTargets(dragon, range,
                ClawAbility.HITBOX_HORIZONTAL_INFLATE, ClawAbility.HITBOX_VERTICAL_INFLATE,
                ClawAbility.HITBOX_FORWARD_OFFSET, entity -> !dragon.isAlly(entity) && !dragon.hasPassenger(entity))) {
            strike(target, hitIndex, damage);
        }
    }

    private void strike(LivingEntity target, int hitIndex, float damage) {
        Sylvestria dragon = getUser();
        if (hitIndex > 0 && firstHitTargets.contains(target.getId())) {
            target.invulnerableTime = 0;
        }
        boolean hurt = attack().hurtPhysical(dragon, target, dragon.damageSources().mobAttack(dragon), damage);
        if (hitIndex == 0 && hurt) {
            firstHitTargets.add(target.getId());
        }
    }

    public static boolean reachesPrey(Sylvestria dragon, LivingEntity prey, boolean aerial, double slack) {
        if (!prey.isAlive() || !prey.attackable() || prey.level() != dragon.level()
                || !dragon.canTarget(prey) || dragon.hasPassenger(prey)) return false;
        double reach = ClawAbility.RANGE + (aerial ? ClawAbility.AIR_RANGE_BONUS : 0.0D) + slack;
        double dx = prey.getX() - dragon.getX();
        double dz = prey.getZ() - dragon.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz) - prey.getBbWidth() * 0.5D;
        double below = dragon.getY() - prey.getBoundingBox().maxY;
        double above = prey.getY() - (dragon.getY() + dragon.getBbHeight());
        return horizontal <= reach && below <= ClawAbility.WILD_VERTICAL_REACH
                && above <= ClawAbility.WILD_VERTICAL_REACH;
    }

    @Override
    public void end() {
        getUser().stopHitboxAnimation(controller(), animation());
        firstHitTargets.clear();
        super.end();
    }

    private String controller() {
        return aerial ? AnimationHelper.FLIGHT_CONTROLLER : AnimationHelper.MOVEMENT_CONTROLLER;
    }

    private String animation() {
        return aerial ? SylvestriaAnimationHandler.AIR_CLAW_TRIGGER : SylvestriaAnimationHandler.CLAW_TRIGGER;
    }
}
