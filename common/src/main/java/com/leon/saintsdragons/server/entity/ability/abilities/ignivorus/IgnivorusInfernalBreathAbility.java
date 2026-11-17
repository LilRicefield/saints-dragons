package com.leon.saintsdragons.server.entity.ability.abilities.ignivorus;

import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile.InfernalBreathAbility;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.common.particle.FireBreathBurstData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.leon.saintsdragons.server.entity.ability.DragonAbility;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.ability.DragonAbilitySection;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers.IgnivorusAnimationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionDuration;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.ACTIVE;
import static com.leon.saintsdragons.server.entity.ability.DragonAbilitySection.AbilitySectionType.STARTUP;


public class IgnivorusInfernalBreathAbility extends DragonAbility<Ignivorus> {
    private static final DragonAbilitySection[] RIDER_TRACK = new DragonAbilitySection[]{
        new AbilitySectionDuration(STARTUP, InfernalBreathAbility.STARTUP_TICKS),
        new AbilitySectionDuration(ACTIVE, InfernalBreathAbility.RIDER_ACTIVE_TICKS)
    };

    private static final DragonAbilitySection[] AI_TRACK = new DragonAbilitySection[]{
        new AbilitySectionDuration(STARTUP, InfernalBreathAbility.STARTUP_TICKS),
        new AbilitySectionDuration(ACTIVE, InfernalBreathAbility.AI_ACTIVE_TICKS)
    };

    private boolean breathStartPlayed = false;
    private boolean breathLoopActive = false;
    private boolean openingBurstEmitted = false;
    private boolean aiControlled;
    private boolean aiAirCast;
    private boolean aiAirTarget;
    private int aiActiveTicks;
    private long learningTrial;
    private int learningFiringTicks;
    private DragonCombatLearning.Outcome learningOutcome = DragonCombatLearning.Outcome.CANCELLED;
    private Vec3 learnedAimOffset = Vec3.ZERO;
    private final DragonCombatAim.ShotGrace shotGrace = new DragonCombatAim.ShotGrace();

    public IgnivorusInfernalBreathAbility(DragonAbilityType<Ignivorus, IgnivorusInfernalBreathAbility> type,
                                      Ignivorus user) {
        super(type, user, user.getControllingPassenger() != null ? RIDER_TRACK : AI_TRACK, InfernalBreathAbility.COOLDOWN_TICKS);
    }

    @Override
    protected void beginSection(@Nullable DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        Ignivorus dragon = getUser();
        if (section.sectionType == STARTUP) {
            aiControlled = dragon.getControllingPassenger() == null;
            aiAirCast = aiControlled && dragon.isAerial();
            aiAirTarget = aiAirCast && dragon.getCombatFlightState().targetNeedsFlight();
            aiActiveTicks = aiControlled ? InfernalBreathAbility.AI_BURST_MIN_TICKS + dragon.getRandom().nextInt(
                    InfernalBreathAbility.AI_BURST_MAX_TICKS - InfernalBreathAbility.AI_BURST_MIN_TICKS + 1) : InfernalBreathAbility.RIDER_ACTIVE_TICKS;
            shotGrace.reset();
            learningTrial = 0;
            learningFiringTicks = 0;
            learningOutcome = DragonCombatLearning.Outcome.CANCELLED;
            learnedAimOffset = Vec3.ZERO;
            if (aiControlled) dragon.setAiFireBreathDecision("windup");
        }
        if (!dragon.level().isClientSide && aiControlled && !canContinueAiBreath(false)) {
            interrupt();
            return;
        }

        if (section.sectionType == STARTUP) {
            if (!dragon.canUseFireBreath()) {
                interrupt();
                return;
            }
            breathStartPlayed = true;
            if (aiControlled && !dragon.level().isClientSide) {
                LivingEntity target = dragon.getTarget();
                learningTrial = dragon.getCombatLearning().beginAttack(DragonCombatLearning.Attack.BREATH,
                        target, InfernalBreathAbility.STARTUP_TICKS);
                var expectation = dragon.getCombatLearning().expectation(target,
                        DragonCombatLearning.Attack.BREATH, dragon.isAerial());
                double side = switch (expectation.response()) {
                    case LEFT -> 1.0D;
                    case RIGHT -> -1.0D;
                    default -> 0.0D;
                };
                if (side != 0 && expectation.confidence() > 0 && target != null) {
                    Vec3 forward = target.position().subtract(dragon.position()).multiply(1, 0, 1).normalize();
                    learnedAimOffset = new Vec3(-forward.z, 0, forward.x).scale(side * InfernalBreathAbility.AI_LEARNED_AIM_OFFSET * expectation.confidence());
                }
            }
            breathLoopActive = false;
            dragon.setBreathingFire(false);
            dragon.setFireBreathProgress(0);
            dragon.clearFireBreathPath();
            if (!dragon.level().isClientSide) {
                float pitch = 0.92f + dragon.getRandom().nextFloat() * 0.15f;
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_FIRE_BREATH_START.get(), 2.0f, pitch, InfernalBreathAbility.START_SOUND_MAX_LIFETIME_TICKS);
                if (isDovahkiinModeEnabled()) {
                    dragon.getSoundHandler().playMovingEntitySound(
                            ModSounds.IGNIVORUS_YOL.get(), 2.0f, pitch,
                            InfernalBreathAbility.START_SOUND_MAX_LIFETIME_TICKS);
                }
            }
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "fire_breath_start");

        } else if (section.sectionType == ACTIVE) {
            dragon.getCombatLearning().releaseAttack(learningTrial);
            openingBurstEmitted = false;
            if (aiControlled) dragon.setAiFireBreathDecision("breathing");
            dragon.setBreathingFire(true);
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "fire_breathing");
            breathLoopActive = true;
            if (!dragon.level().isClientSide && isDovahkiinModeEnabled()) {
                dragon.getSoundHandler().playMovingEntitySound(
                        ModSounds.IGNIVORUS_TOOR_SHUL.get(), 2.0f, 1.0f,
                        InfernalBreathAbility.START_SOUND_MAX_LIFETIME_TICKS);
            }
        }
    }

    @Override
    protected void endSection(@Nullable DragonAbilitySection section) {
        if (section == null) {
            return;
        }

        if (section.sectionType == ACTIVE) {
            Ignivorus dragon = getUser();
            if (aiControlled) stopAiBreath("burst-complete");
            dragon.setBreathingFire(false);
            dragon.clearFireBreathPath();
            triggerBreathStop(dragon);
        }
    }

    @Override
    public void interrupt() {
        Ignivorus dragon = getUser();
        dragon.setBreathingFire(false);
        dragon.setFireBreathProgress(0);
        dragon.clearFireBreathPath();
        triggerBreathStop(dragon);
        super.interrupt();
    }

    @Override
    public void end() {
        Ignivorus dragon = getUser();
        if (learningTrial != 0) {
            if (learningFiringTicks > 0) {
                dragon.getCombatLearning().deferAttackResult(learningTrial, learningOutcome,
                        InfernalBreathAbility.STREAM_MAX_TICKS + 1);
            } else dragon.getCombatLearning().finishAttack(learningTrial, learningOutcome);
            learningTrial = 0;
        }
        learnedAimOffset = Vec3.ZERO;
        dragon.getCombatAim().clear();
        if (isUsing() && aiControlled && !dragon.level().isClientSide) {
            int minCooldown = aiAirCast ? IgnivorusStatProfile.InfernalBreathAbility.AI_AIR_TARGET_COOLDOWN_MIN_TICKS
                    : IgnivorusStatProfile.InfernalBreathAbility.AI_POST_BREATH_COOLDOWN_MIN_TICKS;
            int maxCooldown = aiAirCast ? IgnivorusStatProfile.InfernalBreathAbility.AI_AIR_TARGET_COOLDOWN_MAX_TICKS
                    : IgnivorusStatProfile.InfernalBreathAbility.AI_POST_BREATH_COOLDOWN_MAX_TICKS;
            int cooldown = learningFiringTicks == 0
                    ? IgnivorusStatProfile.InfernalBreathAbility.AI_ABORTED_START_COOLDOWN_TICKS
                    : minCooldown + dragon.getRandom().nextInt(maxCooldown - minCooldown + 1);
            dragon.getAiCombatPacing().recordUse(getAbilityType(), 10, cooldown, false, 0, 0);
        }
        super.end();
    }

    private void triggerBreathStop(Ignivorus dragon) {
        if (breathLoopActive || breathStartPlayed) {
            dragon.triggerHitboxAnimation(IgnivorusAnimationHandler.ACTION_CONTROLLER, "fire_breath_stop");
            if (!dragon.level().isClientSide) {
                float pitch = 0.92f + dragon.getRandom().nextFloat() * 0.15f;
                dragon.getSoundHandler().playMovingEntitySound(ModSounds.IGNIVORUS_FIRE_BREATH_END.get(), 2.0f, pitch, InfernalBreathAbility.STOP_SOUND_TICKS);
            }
        }
        breathStartPlayed = false;
        breathLoopActive = false;
    }

    private boolean isDovahkiinModeEnabled() {
        return DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.IGNIVORUS_ID)
                .extraBoolean("dovahkiin_ignivorus", false);
    }

    @Override
    protected boolean canContinueUsing() {
        Ignivorus dragon = getUser();
        if (!dragon.isAlive() || dragon.isRemoved()) {
            return false;
        }
        if (dragon.isInWaterOrBubble()) {
            return false;
        }
        return true;
    }

    @Override
    public void tickUsing() {
        DragonAbilitySection section = getCurrentSection();
        if (section == null) return;
        Ignivorus dragon = getUser();
        if (!dragon.level().isClientSide && aiControlled && !canContinueAiBreath(section.sectionType == ACTIVE)) {
            interrupt();
            return;
        }
        if (section.sectionType != ACTIVE) return;
        if (!dragon.level().isClientSide) {
            float drain = (float) DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.IGNIVORUS_ID)
                    .extraDouble("infernal_breath_drain_per_tick", InfernalBreathAbility.DEFAULT_FIRE_BREATH_DRAIN_PER_TICK);
            if (dragon.isFireBreathDepleted() || dragon.getFireBreathEnergy() <= 0) {
                if (aiControlled) stopAiBreath("energy-depleted");
                interrupt();
                return;
            }
            dragon.drainFireBreathEnergy(drain);
        }
        int currentProgress = dragon.getFireBreathProgress();
        if (currentProgress < InfernalBreathAbility.PROGRESS_TICKS) {
            dragon.setFireBreathProgress(currentProgress + 1);
        }

        Vec3 origin = dragon.getFireBreathStartAnchor(1.0f);
        if (origin == null) {
            dragon.clearFireBreathPath();
            return;
        }

        Vec3 aim = dragon.refreshFireAimDirection(origin, false);
        if (aim == null || aim.lengthSqr() < 1.0E-6) {
            dragon.clearFireBreathPath();
            return;
        }
        dragon.syncFireBreathPath(origin, origin.add(aim.normalize().scale(InfernalBreathAbility.RANGE)));
        dragon.emitFireBreathSection(origin, aim, getTicksInSection() >= InfernalBreathAbility.BLOCK_BREAK_START_TICKS, learningTrial);
        if (!dragon.level().isClientSide) learningFiringTicks++;
        if (!openingBurstEmitted && dragon.level() instanceof ServerLevel level) {
            openingBurstEmitted = true;
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(origin) <= 128.0 * 128.0) {
                    level.sendParticles(viewer, new FireBreathBurstData(dragon.getId()), true,
                            origin.x, origin.y, origin.z, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    public static boolean canStartAiBreath(Ignivorus dragon, LivingEntity target) {
        return isValidTarget(target) && dragon.isTargetValid(target)
                && dragon.canUseFireBreath() && dragon.getFireBreathEnergy() >= InfernalBreathAbility.AI_MIN_START_ENERGY
                && bodyGap(dragon, target) >= InfernalBreathAbility.AI_START_GAP + dragon.getAiBreathSpacingBonus(target)
                && dragon.hasAiFireBreathShot(target, InfernalBreathAbility.RANGE * InfernalBreathAbility.AI_START_RANGE_FRACTION);
    }

    private boolean canContinueAiBreath(boolean active) {
        Ignivorus dragon = getUser();
        LivingEntity target = dragon.getTarget();
        if (dragon.getControllingPassenger() != null || !isValidTarget(target)
                || !dragon.isTargetValid(target)) return stopAiBreath("target-lost");
        if (bodyGap(dragon, target) <= InfernalBreathAbility.AI_STOP_GAP) return stopAiBreath("close-melee");
        double dx = target.getX() - dragon.getX();
        double dz = target.getZ() - dragon.getZ();
        double horizontalGap = Math.sqrt(dx * dx + dz * dz)
                - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D;
        if (!dragon.isAerial() && horizontalGap <= InfernalBreathAbility.AI_UNDERNEATH_GAP) return stopAiBreath("target-underneath");
        if (active && getTicksInSection() >= aiActiveTicks) return stopAiBreath("burst-complete");
        if (active && dragon.getCombatAim().flightPassOverextended(target)) return stopAiBreath("pass-overextended");
        DragonCombatAim.Shot shot = dragon.getAiFireBreathShot(target, InfernalBreathAbility.RANGE);
        if (shot != DragonCombatAim.Shot.ALIGNED) dragon.setAiFireBreathDecision("tracking:" + shot.reason());
        return shotGrace.allows(shot, dragon.tickCount, InfernalBreathAbility.AI_SHOT_ALIGNMENT_GRACE_TICKS, InfernalBreathAbility.AI_LOST_SHOT_GRACE_TICKS)
                || stopAiBreath(shot.reason());
    }

    private boolean stopAiBreath(String reason) {
        learningOutcome = switch (reason) {
            case "blocked", "blocked-pass" -> DragonCombatLearning.Outcome.BLOCKED;
            case "close-melee", "target-underneath", "burst-complete", "passed-target", "pass-complete", "pass-overextended",
                    "energy-depleted", "aligning", "out_of_arc", "out_of_range"
                    -> learningFiringTicks >= InfernalBreathAbility.AI_COMPLETION_MIN_TICKS ? DragonCombatLearning.Outcome.COMPLETED
                    : DragonCombatLearning.Outcome.RESPONSE_ONLY;
            default -> DragonCombatLearning.Outcome.CANCELLED;
        };
        getUser().setAiFireBreathDecision(reason);
        return false;
    }

    public void finishAiPass(String reason) {
        stopAiBreath(reason);
        getUser().forceEndAbility(getAbilityType());
    }

    public Vec3 getLearnedAimOffset() { return learnedAimOffset; }

    private static double bodyGap(Ignivorus dragon, LivingEntity target) {
        return Math.max(0.0D, dragon.distanceTo(target) - (dragon.getBbWidth() + target.getBbWidth()) * 0.5D);
    }

    private static boolean isValidTarget(LivingEntity target) {
        if (target == null) return false;
        if (!target.isAlive()) return false;
        if (target.isRemoved()) return false;
        if (target instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) {
                return false;
            }
        }

        return true;
    }
}
