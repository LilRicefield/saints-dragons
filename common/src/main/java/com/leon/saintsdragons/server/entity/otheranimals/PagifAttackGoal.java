package com.leon.saintsdragons.server.entity.otheranimals;

import com.leon.saintsdragons.common.registry.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

final class PagifAttackGoal extends Goal {
    private final BarbedPagif fish;
    private LivingEntity victim;
    private int nextPath;
    private int nextAttack;
    private int elapsed;
    private Attack attack;

    PagifAttackGoal(BarbedPagif fish) {
        this.fish = fish;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = fish.getTarget();
        return fish.isInWater() && target != null && target.isAlive() && target.isInWaterOrBubble()
                && fish.canAttack(target);
    }

    @Override
    public void start() {
        victim = fish.getTarget();
        nextPath = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return fish.getTarget() == victim && canUse();
    }

    @Override
    public void stop() {
        fish.getNavigation().stop();
        attack = null;
        victim = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    boolean attacking() {
        return attack != null;
    }

    @Override
    public void tick() {
        if (!canContinueToUse()) return;
        fish.getLookControl().setLookAt(victim, 30, 30);
        if (attack != null) {
            elapsed++;
            if (elapsed == attack.hitTick && withinReach(attack)) strike();
            if (elapsed >= attack.duration) attack = null;
            return;
        }

        Attack move = !BarbedPagif.isPrey(victim)
                && (victim.getBbHeight() > fish.getBbHeight() || victim.getBbWidth() > fish.getBbWidth())
                ? Attack.WRANGLE : Attack.BITE;
        if (withinReach(move)) {
            fish.getNavigation().stop();
            if (fish.tickCount < nextAttack) return;
            attack = move;
            elapsed = 0;
            nextAttack = fish.tickCount + move.cooldown;
            fish.triggerAnim("action", move == Attack.WRANGLE ? "wrangle" : "bite");
            fish.playSound(move == Attack.WRANGLE ? ModSounds.BARBED_PAGIF_WATER_ATTACK.get()
                    : ModSounds.BARBED_PAGIF_BITE.get(), 1, 1);
        } else if (fish.tickCount >= nextPath) {
            nextPath = fish.tickCount + 8;
            fish.getNavigation().moveTo(victim, 1.65);
        }
    }

    private boolean withinReach(Attack move) {
        return victim.getBoundingBox().distanceToSqr(fish.getEyePosition()) <= move.reach * move.reach
                && fish.getSensing().hasLineOfSight(victim);
    }

    private void strike() {
        if (fish.doHurtTarget(victim) && attack == Attack.WRANGLE) {
            victim.knockback(0.9, fish.getX() - victim.getX(), fish.getZ() - victim.getZ());
        }
    }

    // The jaws extend almost three blocks ahead of the pivot. Wrangle coils around it.
    private enum Attack {
        BITE(2.75, 3, 5, 22),
        WRANGLE(1.5, 12, 15, 40);

        final double reach;
        final int hitTick, duration, cooldown;

        Attack(double reach, int hitTick, int duration, int cooldown) {
            this.reach = reach;
            this.hitTick = hitTick;
            this.duration = duration;
            this.cooldown = cooldown;
        }
    }
}
