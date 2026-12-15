package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import net.minecraft.util.Mth;

public final class IgnivorusCollisionState extends DragonCollisionState<Ignivorus> {
    public IgnivorusCollisionState(Ignivorus dragon) {
        super(dragon, IgnivorusHitboxes.REGIONS, "movement", "flight", "ignivorusAction", "ignivorusFastAction", "interaction");
    }

    @Override
    protected CollisionRig rig() {
        return IgnivorusHitboxes.rig();
    }

    @Override
    protected String animationName(String animation) {
        return switch (animation) {
            case "takeoff", "rider_takeoff" -> "take_off";
            case "sit_down" -> "down";
            case "sit_up" -> "up";
            case "fire_breath_stop" -> "fire_breath_end";
            case "stomp_left" -> "ignivorus_stomp_left";
            case "stomp_right" -> "ignivorus_stomp_right";
            case "leap_impact" -> "ignivorus_impact";
            case "ignivorus_flex" -> "flex";
            case "ignivorus_hurt" -> "hurt";
            default -> animation.replace("_shoot", "_shoots");
        };
    }

    @Override
    protected boolean expired(String clip, double age) {
        if (clip.contains("_charge") && dragon.getFireballChargeLevel() == 0 && age > 0.15) return true;
        return clip.equals("fire_breathing") && !dragon.isBreathingFire();
    }

    @Override
    protected boolean steers(String clip) {
        return !clip.startsWith("skyfall");
    }

    @Override
    protected String locatorBone(String name) {
        return name.equals("fireBoneOrigin") ? "fireBone" : name;
    }

    @Override
    protected String selectBase() {
        if (dragon.isDeadOrDying()) return "die";
        if (dragon.isTamingStunned()) return "stunned";
        if (dragon.isSkyfallIdlePause()) return "idle";
        if (dragon.isSleeping()) return "sleep";
        if (dragon.isInSittingPose()) return "sit";
        if (dragon.isLeaping()) return "ignivorus_leap";
        if (dragon.isTakeoff()) return dragon.isPhase2Active() ? "phase2_takeoff" : "take_off";
        if (dragon.isFlying() || dragon.isLanding() || dragon.isHovering()) {
            return switch (dragon.getVisualFlightState(1.0F)) {
                case SPRINT_FLAP -> "sprint_flap";
                case FLAP -> "flap";
                case FLY_IDLE -> "fly_idle";
                default -> "glide";
            };
        }
        if (dragon.isInWaterOrBubble()) return "swim";
        int movement = dragon.getEntityData().get(Ignivorus.DATA_GROUND_MOVE_STATE);
        if (dragon.isVehicle()) {
            boolean moving = Math.abs(dragon.getEntityData().get(Ignivorus.DATA_RIDER_FORWARD)) > 0.01F
                    || Math.abs(dragon.getEntityData().get(Ignivorus.DATA_RIDER_STRAFE)) > 0.01F;
            movement = !moving ? 0 : dragon.getEntityData().get(Ignivorus.DATA_ACCELERATING) ? 2 : 1;
        }
        if (dragon.isBulldozing()) {
            if (!dragon.isVehicle() && dragon.getCataclysmicCharge().isActive()) {
                return dragon.getCataclysmicCharge().isCharging() ? "bulldozing" : "bulldozer_idle";
            }
            return movement == 0 ? "bulldozer_idle" : "bulldozing";
        }
        return (dragon.isPhase2Active() ? "phase2_" : "") + (movement == 2 ? "run" : movement == 1 ? "walk" : "idle");
    }

    @Override
    protected void applySteering(DragonBreathPose.Editor editor) {
        IgnivorusPoseOffsets.apply(dragon, 1.0F, -dragon.getXRot(),
                -Mth.wrapDegrees(dragon.yHeadRot - dragon.yBodyRot), editor);
    }
}
