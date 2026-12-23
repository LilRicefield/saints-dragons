package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.behaviour.AutonomousFlightBehaviour;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.world.phys.Vec3;

abstract class SylvestriaFlightBehaviour extends AutonomousFlightBehaviour<Sylvestria> {
    protected SylvestriaFlightBehaviour() {
        super(SylvestriaStatProfile.AutonomousFlightBehaviour.PROFILE,
                SylvestriaStatProfile.AutonomousFlightBehaviour.CRUISE_SPEED,
                SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS);
    }

    @Override
    protected boolean canUseAutonomousFlight(Sylvestria dragon) {
        return super.canUseAutonomousFlight(dragon) && !dragon.isInWaterOrBubble() && !dragon.isInLava();
    }

    @Override
    protected int getCruiseTargetAttempts(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.TARGET_ATTEMPTS;
    }

    @Override
    protected double getCruiseMinRange(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.MIN_RANGE;
    }

    @Override
    protected double getCruiseExtraRange(Sylvestria dragon) {
        return SylvestriaStatProfile.AutonomousFlightBehaviour.EXTRA_RANGE;
    }

    @Override
    protected double getMaxHeightAboveGround(Sylvestria dragon) {
        return dragon.getPreferredFlightAltitude();
    }

    @Override
    protected boolean shouldUseAutonomousDiveTarget(Sylvestria dragon, Vec3 target) {
        return false;
    }

    @Override
    protected double getLandingSpeed(Sylvestria dragon) {
        return SylvestriaStatProfile.Landing.APPROACH_SPEED;
    }
}
