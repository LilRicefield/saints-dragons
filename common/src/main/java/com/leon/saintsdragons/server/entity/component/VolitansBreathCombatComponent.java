package com.leon.saintsdragons.server.entity.component;

import com.leon.saintsdragons.common.config.dragon.profile.VolitansStatProfile;
import com.leon.saintsdragons.common.particle.VolitansBreathMotion;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.dragons.util.DragonElementalImmunity;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class VolitansBreathCombatComponent {
    public static final double FIRING_RANGE = VolitansStatProfile.BreathCombat.FIRING_RANGE;
    private static final double START_GAP = VolitansStatProfile.BreathCombat.START_GAP;
    private static final double STOP_GAP = VolitansStatProfile.BreathCombat.STOP_GAP;
    private final Volitans dragon;
    private final DragonCombatAim.ShotGrace shotGrace = new DragonCombatAim.ShotGrace();
    private int lastMode = -1;
    private int waterBursts;
    private int burstTicks;
    private boolean extended;
    private boolean running;
    private boolean conservingEnergy;
    private long nextDecision;
    private long recoveryUntil;
    private String decision = "idle";
    private Vec3 passDestination;
    private Vec3 passDirection;
    private boolean passInAir;
    private long passUntil;
    private int side = 1;
    private long learningTrial;
    private int firingOpportunityTicks;

    public VolitansBreathCombatComponent(Volitans dragon) {
        this.dragon = dragon;
    }

    public boolean ready(LivingEntity target) {
        return ready(target, dragon.isAerial());
    }

    public boolean readyForFlight(LivingEntity target) {
        return ready(target, true);
    }

    private boolean ready(LivingEntity target, boolean aerialPacing) {
        return resourceState() != ResourceState.CONSERVE
                && canFight(target) && !DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                && !dragon.isGroundMobilityActive() && !dragon.isBurrowing()
                && !dragon.isTakeoff() && !dragon.isLanding()
                && dragon.level().getGameTime() >= Math.max(recoveryUntil, nextDecision)
                && dragon.canUseCurrentBreathMode()
                && dragon.combatManager.getAiStartBlockReason(ModAbilities.VOLITANS_TORRENT_MIASMA, !aerialPacing) == null;
    }

    public boolean recoveringSoon(LivingEntity target, int ticks) {
        return resourceState() != ResourceState.CONSERVE
                && canFight(target) && !DragonTargetingHelper.isBiteOnlyPreyTarget(dragon, target)
                && dragon.canUseCurrentBreathMode()
                && Math.max(recoveryUntil, nextDecision) - dragon.level().getGameTime() <= ticks
                && dragon.getAiCombatPacing().getRecoveryTicks(ModAbilities.VOLITANS_TORRENT_MIASMA, false) <= ticks;
    }

    public boolean tryStart(LivingEntity target) {
        if (!ready(target) || gap(target) < START_GAP
                || dragon.getBreathOrigin().distanceToSqr(target.getBoundingBox().getCenter()) > FIRING_RANGE * FIRING_RANGE) {
            return false;
        }
        // Keep tracking between decisions so a turning target cannot permanently stall alignment.
        DragonCombatAim.Shot shot = dragon.getAiBreathShot(target);
        long now = dragon.level().getGameTime();
        if (shot != DragonCombatAim.Shot.ALIGNED || now < nextDecision) return false;
        boolean mixed = resourceState() == ResourceState.MIXED;
        nextDecision = now + (mixed ? VolitansStatProfile.BreathCombat.MIXED_DECISION_INTERVAL_TICKS
                : VolitansStatProfile.BreathCombat.DECISION_INTERVAL_TICKS);
        if (mixed && dragon.getRandom().nextFloat() >= VolitansStatProfile.BreathCombat.MIXED_BREATH_CHANCE) {
            decision = "mixed:alternate-attack";
            return false;
        }
        int mode = chooseMode(target);
        int previousMode = dragon.getBreathMode();
        dragon.setBreathMode(mode);
        boolean started = dragon.isAerial()
                ? dragon.combatManager.tryUseAiMajorFollowup(ModAbilities.VOLITANS_TORRENT_MIASMA, VolitansStatProfile.BreathCombat.START_CADENCE_TICKS, 0, VolitansStatProfile.BreathCombat.MAJOR_COOLDOWN_TICKS, 0)
                : dragon.combatManager.tryUseAiAbility(ModAbilities.VOLITANS_TORRENT_MIASMA, true, VolitansStatProfile.BreathCombat.START_CADENCE_TICKS, 0, VolitansStatProfile.BreathCombat.MAJOR_COOLDOWN_TICKS, 0);
        if (!started) {
            dragon.setBreathMode(previousMode);
            return false;
        }
        return true;
    }

    private int chooseMode(LivingEntity target) {
        MobEffectInstance poison = target.getEffect(MobEffects.POISON);
        int amplifier = dragon.getConfiguredPoisonAmplifier("miasma_poison_level", VolitansStatProfile.TorrentMiasmaAbility.POISON_LEVEL);
        int duration = Math.max(0, (int) Math.round(dragon.getConfiguredExtra("miasma_poison_duration_ticks", VolitansStatProfile.TorrentMiasmaAbility.POISON_TICKS)));
        boolean poisonUseful = !dragon.isVenomNeutralized() && !DragonElementalImmunity.isPoisonImmune(target)
                && duration > 0 && target.canBeAffected(new MobEffectInstance(MobEffects.POISON, duration, amplifier))
                && (poison == null || poison.getDuration() <= VolitansStatProfile.BreathCombat.POISON_REFRESH_TICKS || poison.getAmplifier() < amplifier);
        if (!poisonUseful || lastMode == 1) return 0;
        if (waterBursts >= VolitansStatProfile.BreathCombat.MAX_WATER_BURSTS) return 1;
        return dragon.getRandom().nextFloat() < (lastMode == 0 ? VolitansStatProfile.BreathCombat.POISON_CHANCE_AFTER_WATER : VolitansStatProfile.BreathCombat.INITIAL_POISON_CHANCE) ? 1 : 0;
    }

    public void begin() {
        running = true;
        firingOpportunityTicks = 0;
        LivingEntity target = dragon.getTarget();
        learningTrial = target != null ? dragon.getCombatLearning().beginAttack(
                DragonCombatLearning.Attack.BREATH, target, VolitansStatProfile.TorrentMiasmaAbility.STARTUP_TICKS) : 0;
        boolean mixed = resourceState() != ResourceState.PRESSURE;
        burstTicks = mixed
                ? VolitansStatProfile.BreathCombat.MIXED_BURST_MIN_TICKS + dragon.getRandom().nextInt(VolitansStatProfile.BreathCombat.MIXED_BURST_RANDOM_TICKS)
                : VolitansStatProfile.BreathCombat.BURST_MIN_TICKS + dragon.getRandom().nextInt(VolitansStatProfile.BreathCombat.BURST_RANDOM_TICKS);
        extended = false;
        shotGrace.reset();
        passDestination = null;
        passDirection = null;
        side = dragon.getRandom().nextBoolean() ? 1 : -1;
        decision = "startup:" + modeName(dragon.getBreathMode());
    }

    public void startedBreathing() {
        dragon.getCombatLearning().releaseAttack(learningTrial);
        lastMode = dragon.getBreathMode();
        waterBursts = lastMode == 0 ? Math.min(VolitansStatProfile.BreathCombat.MAX_WATER_BURSTS, waterBursts + 1) : 0;
        decision = "breathing:" + modeName(lastMode);
    }

    public boolean continueBreath(LivingEntity target, boolean active, int activeTicks) {
        if (!canFight(target) || dragon.isTakeoff() || dragon.isLanding()) return stop("combat-interrupted");
        ResourceState resources = resourceState();
        if (resources == ResourceState.CONSERVE) return stop("energy-reserve");
        if (active && resources == ResourceState.MIXED) {
            burstTicks = Math.min(burstTicks, VolitansStatProfile.BreathCombat.MIXED_BURST_MIN_TICKS
                    + VolitansStatProfile.BreathCombat.MIXED_BURST_RANDOM_TICKS - 1);
        }
        if (gap(target) < STOP_GAP) return stop("melee-range");
        if (active && dragon.getCombatAim().flightPassOverextended(target)) return stop("pass-overextended");
        // The neck can now aim vertically; let shot alignment decide whether a target
        // below us is reachable instead of cancelling every overhead breath pass.
        DragonCombatAim.Shot shot = dragon.getAiBreathShot(target);
        if (!shotGrace.allows(shot, dragon.tickCount, VolitansStatProfile.BreathCombat.ALIGNMENT_GRACE_TICKS, VolitansStatProfile.BreathCombat.OBSTRUCTION_GRACE_TICKS)) return stop("shot:" + shot.name().toLowerCase(Locale.ROOT));
        if (active && shot == DragonCombatAim.Shot.ALIGNED) firingOpportunityTicks++;
        if (active && activeTicks >= burstTicks) {
            if (!extended && shot == DragonCombatAim.Shot.ALIGNED && gap(target) >= VolitansStatProfile.BreathCombat.EXTENSION_MIN_GAP
                    && dragon.getWaterBreathEnergy() >= VolitansStatProfile.BreathCombat.EXTENSION_MIN_ENERGY
                    && dragon.getCombatFlightState().targetVelocity().lengthSqr() < VolitansStatProfile.BreathCombat.EXTENSION_MAX_TARGET_SPEED_SQR
                    && dragon.getRandom().nextFloat() < VolitansStatProfile.BreathCombat.EXTENSION_CHANCE) {
                burstTicks += VolitansStatProfile.BreathCombat.EXTENSION_TICKS;
                extended = true;
            } else {
                return stop("burst-complete");
            }
        }
        return true;
    }

    public void end() {
        if (!running) return;
        running = false;
        resourceState();
        DragonCombatLearning.Outcome outcome = switch (decision) {
            case "shot:blocked" -> DragonCombatLearning.Outcome.BLOCKED;
            case "melee-range", "target-underneath", "burst-complete", "energy-reserve", "pass-overextended", "shot:aligning", "shot:out_of_arc", "shot:out_of_range" ->
                    firingOpportunityTicks >= VolitansStatProfile.BreathCombat.MIN_COMPLETED_FIRING_TICKS ? DragonCombatLearning.Outcome.COMPLETED : DragonCombatLearning.Outcome.RESPONSE_ONLY;
            default -> DragonCombatLearning.Outcome.CANCELLED;
        };
        dragon.getCombatLearning().deferAttackResult(learningTrial, outcome, VolitansBreathMotion.LIFETIME + 2);
        learningTrial = 0;
        int recovery = VolitansStatProfile.BreathCombat.RECOVERY_MIN_TICKS + dragon.getRandom().nextInt(VolitansStatProfile.BreathCombat.RECOVERY_RANDOM_TICKS);
        recoveryUntil = dragon.level().getGameTime() + recovery;
        dragon.getAiCombatPacing().recordUse(ModAbilities.VOLITANS_TORRENT_MIASMA, VolitansStatProfile.BreathCombat.RECOVERY_CADENCE_TICKS, recovery, true, VolitansStatProfile.BreathCombat.MAJOR_COOLDOWN_TICKS, 0);
        if (decision.startsWith("breathing:") || decision.startsWith("startup:")) decision = "breath-ended";
        passDestination = null;
        passUntil = dragon.level().getGameTime() + VolitansStatProfile.BreathCombat.RECOVERY_PASS_TICKS;
    }

    public long learningTrial() { return learningTrial; }

    public boolean makingSpace() {
        return !running && passDirection != null && dragon.level().getGameTime() < passUntil;
    }

    public Vec3 movingDestination(LivingEntity target, boolean air) {
        Vec3 center = DragonTargetingHelper.movementAnchor(target).getBoundingBox().getCenter();
        Vec3 feet = center.add(0, -dragon.getBbHeight() * 0.5D, 0);
        if (passInAir != air) {
            passInAir = air;
            passDestination = null;
            passDirection = null;
        }
        if (running && air) {
            Vec3 prediction = dragon.getCombatLearning().predictCenter(target, VolitansStatProfile.BreathCombat.PREDICTION_TICKS, VolitansStatProfile.BreathCombat.MAX_PREDICTION_DISTANCE);
            Vec3 targetFeet = prediction == null ? feet : prediction.add(0, -dragon.getBbHeight() * 0.5D, 0);
            passDestination = dragon.getCombatAim().steerFlightPass(targetFeet, side * VolitansStatProfile.BreathCombat.AIR_PASS_SIDE_OFFSET);
            passDirection = horizontal(dragon.getDeltaMovement().horizontalDistanceSqr() > 0.01D
                    ? dragon.getDeltaMovement() : passDestination.subtract(dragon.position()));
            return passDestination;
        }
        if (running || makingSpace()) {
            if (passDestination == null) {
                Vec3 heading = passDirection != null ? passDirection : horizontal(center.subtract(dragon.position()));
                passDirection = heading;
                Vec3 lateral = new Vec3(-heading.z, 0, heading.x).scale(side);
                passDestination = running ? feet.add(heading.scale(VolitansStatProfile.BreathCombat.ACTIVE_PASS_FORWARD_OFFSET)).add(lateral.scale(VolitansStatProfile.BreathCombat.ACTIVE_PASS_SIDE_OFFSET))
                        : dragon.position().add(heading.scale(VolitansStatProfile.BreathCombat.RECOVERY_PASS_FORWARD_OFFSET)).add(lateral.scale(VolitansStatProfile.BreathCombat.RECOVERY_PASS_SIDE_OFFSET));
                if (!air) passDestination = passDestination.add(0, dragon.getBbHeight() * 0.5D, 0);
            }
            // Ground/water passes and the short recovery leg keep their committed course.
            return passDestination;
        }
        Vec3 lead = dragon.getCombatFlightState().targetVelocity().scale(VolitansStatProfile.BreathCombat.APPROACH_LEAD_TICKS);
        if (lead.lengthSqr() > VolitansStatProfile.BreathCombat.MAX_APPROACH_LEAD_SQR) lead = lead.normalize().scale(VolitansStatProfile.BreathCombat.MAX_PREDICTION_DISTANCE);
        Vec3 heading = horizontal(center.subtract(dragon.getBoundingBox().getCenter()));
        Vec3 lateral = new Vec3(-heading.z, 0, heading.x).scale(side * VolitansStatProfile.BreathCombat.APPROACH_SIDE_OFFSET);
        return (air ? feet : center).add(lead).subtract(heading.scale(VolitansStatProfile.BreathCombat.APPROACH_GAP)).add(lateral);
    }

    public double groundStopDistance(LivingEntity target) {
        double radii = (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
        return ready(target) && dragon.getAiBreathShot(target) == DragonCombatAim.Shot.ALIGNED
                ? VolitansStatProfile.BreathCombat.APPROACH_GAP + radii + dragon.getCombatLearning().expectation(target,
                DragonCombatLearning.Attack.BREATH, false).spacingBonus() * 0.5D : VolitansStatProfile.BreathCombat.MELEE_STOP_GAP + radii;
    }

    public String debugSummary() {
        return decision + ",resource=" + resourceState().name().toLowerCase(Locale.ROOT)
                + ",energy=" + String.format(Locale.ROOT, "%.2f", dragon.getWaterBreathEnergy())
                + ",burst=" + burstTicks + ",last=" + modeName(lastMode) + ",recovery="
                + Math.max(0, recoveryUntil - dragon.level().getGameTime());
    }

    private ResourceState resourceState() {
        float energy = dragon.getWaterBreathEnergy();
        if (energy < VolitansStatProfile.BreathCombat.MIN_START_ENERGY) {
            conservingEnergy = true;
        } else if (energy >= VolitansStatProfile.BreathCombat.RESUME_ENERGY) {
            conservingEnergy = false;
        }
        if (conservingEnergy) return ResourceState.CONSERVE;
        return energy >= VolitansStatProfile.BreathCombat.RESUME_ENERGY ? ResourceState.PRESSURE : ResourceState.MIXED;
    }

    private enum ResourceState {
        PRESSURE,
        MIXED,
        CONSERVE
    }

    private boolean canFight(LivingEntity target) {
        double range = dragon.getAttributeValue(Attributes.FOLLOW_RANGE);
        return dragon.isTargetValid(target) && target.level() == dragon.level()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.areRiderControlsLocked()
                && !dragon.isOrderedToSit() && !dragon.isBaby() && !dragon.isSleepLocked()
                && !dragon.isAiSpecialCombatActive() && !dragon.isAiSpecialCombatReserved()
                && dragon.distanceToSqr(target) <= range * range;
    }

    private double gap(LivingEntity target) {
        return Math.max(0, dragon.distanceTo(target) - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D);
    }

    private boolean stop(String reason) {
        decision = reason;
        return false;
    }

    private Vec3 horizontal(Vec3 direction) {
        Vec3 flat = direction.multiply(1, 0, 1);
        return flat.lengthSqr() < 1.0E-6D ? Vec3.directionFromRotation(0, dragon.getYRot()) : flat.normalize();
    }

    private static String modeName(int mode) {
        return mode < 0 ? "none" : mode == 0 ? "water" : "poison";
    }
}
