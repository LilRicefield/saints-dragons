package com.leon.saintsdragons.client.camera;

import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import net.minecraft.world.entity.Entity;

public final class DragonRideCameraController {
    private static final double BASELINE_FRAME_SECONDS = 1.0D / 60.0D;
    private static final double MAX_FRAME_SCALE = 4.0D;

    private static int activeVehicleId = Integer.MIN_VALUE;
    private static CameraState state = null;

    private DragonRideCameraController() {
    }

    public static boolean supports(Entity vehicle) {
        return DragonRideCameraTuning.supports(vehicle);
    }

    public static CameraOutput update(Entity vehicle, float partialTick) {
        DragonRideCameraTuning.CameraProfile profile = DragonRideCameraTuning.getProfile(vehicle);
        if (state == null || activeVehicleId != vehicle.getId()) {
            activeVehicleId = vehicle.getId();
            state = new CameraState(
                    profile.groundedDistance(),
                    0.0,
                    profile.groundedVerticalShift(),
                    profile.groundedPitchOffset()
            );
        }

        boolean airOrWaterMode = DragonRideCameraTuning.isAirOrWaterMode(vehicle);
        float targetZoom = airOrWaterMode ? profile.airOrWaterDistance() : profile.groundedDistance();
        if (vehicle instanceof Ignivorus ignivorus && ignivorus.getSkyfallElapsedTicks(partialTick) >= 0.0F) {
            targetZoom = Math.max(targetZoom, 40.0F);
        }
        double targetLateralShift = airOrWaterMode ? computeTargetLateralShift(vehicle, partialTick, profile) : 0.0;
        double targetVerticalShift = airOrWaterMode ? profile.airOrWaterVerticalShift() : profile.groundedVerticalShift();
        float targetPitchOffset = airOrWaterMode ? profile.airOrWaterPitchOffset() : profile.groundedPitchOffset();
        float detachedWeight = VolitansActionCamera.detachedWeight(vehicle);
        targetZoom += VolitansActionCamera.EXTRA_DISTANCE * detachedWeight;

        double frameScale = state.consumeFrameScale();
        state.zoom = (float) approach(state.zoom, targetZoom, frameAdjustedSmoothing(profile.zoomSmoothing(), frameScale));
        state.lateralShift = approach(state.lateralShift, targetLateralShift, frameAdjustedSmoothing(profile.lateralShiftSmoothing(), frameScale));
        state.verticalShift = approach(state.verticalShift, targetVerticalShift, frameAdjustedSmoothing(profile.verticalShiftSmoothing(), frameScale));
        state.pitchOffset = (float) approach(state.pitchOffset, targetPitchOffset, frameAdjustedSmoothing(profile.pitchSmoothing(), frameScale));

        if (VolitansActionCamera.startedInFirstPerson(vehicle)) {
            return new CameraOutput((state.zoom + VolitansActionCamera.THIRD_PERSON_DISTANCE) * detachedWeight,
                    0.0D, 0.0D, 0.0F);
        }
        float offsetWeight = 1.0F - detachedWeight;
        return new CameraOutput(state.zoom, state.lateralShift * offsetWeight,
                state.verticalShift * offsetWeight, state.pitchOffset * offsetWeight);
    }

    public static void reset() {
        activeVehicleId = Integer.MIN_VALUE;
        state = null;
    }

    private static double computeTargetLateralShift(Entity vehicle, float partialTick, DragonRideCameraTuning.CameraProfile profile) {
        if (profile.bankShiftMax() == 0.0f) {
            return 0.0;
        }

        float bankAngle = getBankAngleDegrees(vehicle, partialTick);
        if (Math.abs(bankAngle) <= 0.001f) {
            return 0.0;
        }

        double velocity = vehicle.getDeltaMovement().horizontalDistance();
        double velocityFactor = Math.min(velocity * 2.0, 1.5);
        return -(bankAngle / 45.0) * profile.bankShiftMax() * velocityFactor;
    }

    private static float getBankAngleDegrees(Entity vehicle, float partialTick) {
        Float registeredAngle = DragonRideCameraTuning.getRegisteredBankAngle(vehicle, partialTick);
        if (registeredAngle != null) {
            return Float.isFinite(registeredAngle) ? registeredAngle : 0.0F;
        }
        return DragonRideCameraTuning.getDefaultBankAngle(vehicle, partialTick);
    }

    private static float approach(float current, float target, float smoothing) {
        return current + (target - current) * smoothing;
    }

    private static double approach(double current, double target, double smoothing) {
        return current + (target - current) * smoothing;
    }

    private static double frameAdjustedSmoothing(double smoothing, double frameScale) {
        if (smoothing <= 0.0D) {
            return 0.0D;
        }
        if (smoothing >= 1.0D) {
            return 1.0D;
        }
        return 1.0D - Math.pow(1.0D - smoothing, frameScale);
    }

    private static final class CameraState {
        private float zoom;
        private double lateralShift;
        private double verticalShift;
        private float pitchOffset;
        private long lastUpdateNanos;

        private CameraState(float zoom, double lateralShift, double verticalShift, float pitchOffset) {
            this.zoom = zoom;
            this.lateralShift = lateralShift;
            this.verticalShift = verticalShift;
            this.pitchOffset = pitchOffset;
        }

        private double consumeFrameScale() {
            long now = System.nanoTime();
            if (this.lastUpdateNanos == 0L) {
                this.lastUpdateNanos = now;
                return 1.0D;
            }

            double elapsedSeconds = (now - this.lastUpdateNanos) / 1_000_000_000.0D;
            this.lastUpdateNanos = now;
            return Math.min(Math.max(elapsedSeconds / BASELINE_FRAME_SECONDS, 0.0D), MAX_FRAME_SCALE);
        }
    }

    public record CameraOutput(float zoom, double lateralShift, double verticalShift, float pitchOffset) {
    }
}
