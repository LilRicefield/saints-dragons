package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaClawComboAbility;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class HakugumaCollisionState extends DragonCollisionState<Hakuguma> {
    private static final Set<String> HELD_SWIPES = Arrays.stream(HakugumaClawComboAbility.Stage.values())
            .filter(HakugumaClawComboAbility.Stage::isSwipe).map(HakugumaClawComboAbility.Stage::clip)
            .collect(Collectors.toUnmodifiableSet());

    public HakugumaCollisionState(Hakuguma dragon) {
        super(dragon, HakugumaHitboxes.REGIONS, AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.INTERACTION_CONTROLLER);
    }

    @Override
    protected CollisionRig rig() {
        return HakugumaHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "hakuguma_hurt" -> "hurt";
            case "hakuguma_die" -> "die";
            default -> animation;
        };
    }

    @Override
    protected boolean holds(String clip) {
        return HELD_SWIPES.contains(clip);
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isTamingStunned()) return "stunned";
        if (dragon.areRiderControlsLocked()) return "idle";
        if (dragon.isInWater() || dragon.isInWaterOrBubble()) return "swim";
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
        int movement = dragon.getEffectiveGroundState();
        boolean moving = Math.abs(dragon.walkAnimation.speed()) >= 0.15F;
        if (dragon.isVehicle()) {
            if (movement == 2 || dragon.isRunning()) return "run";
            return movement == 1 || dragon.isWalking() ? "walk" : "idle";
        }
        if (movement == 2 || moving && dragon.shouldUseRunAnimation()) return "run";
        return movement == 1 || moving ? "walk" : "idle";
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        HakugumaPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
