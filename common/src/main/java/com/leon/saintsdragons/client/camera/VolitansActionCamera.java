package com.leon.saintsdragons.client.camera;

import com.leon.saintsdragons.client.renderer.DragonRiderAttachments;
import com.leon.saintsdragons.client.renderer.DragonSeatAnchoredCamera;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class VolitansActionCamera {
    public static final float EXTRA_DISTANCE = 4.0F;
    public static final float THIRD_PERSON_DISTANCE = 4.0F;
    private static final long DETACH_DURATION_MS = 250L;
    private static final long REATTACH_DURATION_MS = 250L;
    private static UUID vehicleId;
    private static Object activeLevel;
    private static boolean detached;
    private static long detachStartedAt = -1L;
    private static float detachStartWeight;
    private static long reattachStartedAt = -1L;
    private static float reattachStartWeight;
    private static CameraType previousPerspective;
    private static UUID poseVehicleId;
    private static DragonRiderAttachments.SeatPose lastCameraPose;
    private static DragonRiderAttachments.SeatPose entryPose;
    private static DragonRiderAttachments.SeatPose reattachPose;

    private VolitansActionCamera() {
    }

    public static void update(Minecraft minecraft) {
        Entity cameraEntity = minecraft.getCameraEntity();
        Volitans dragon = minecraft.level != null && minecraft.player != null && cameraEntity == minecraft.player
                && cameraEntity.getVehicle() instanceof Volitans volitans && volitans.isAlive()
                && !volitans.isDying() && !volitans.isRemoved() && DragonSeatAnchoredCamera.supports(volitans)
                ? volitans : null;
        if (vehicleId != null && (activeLevel != minecraft.level || dragon == null || !vehicleId.equals(dragon.getUUID()))) {
            reset(minecraft);
        }
        if (dragon != null && dragon.shouldDetachRiderCamera()) {
            if (vehicleId == null) {
                vehicleId = dragon.getUUID();
                activeLevel = minecraft.level;
                if (minecraft.options.getCameraType() == CameraType.FIRST_PERSON) {
                    previousPerspective = CameraType.FIRST_PERSON;
                    minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }
            }
            if (!detached) {
                detachStartWeight = detachedWeight(dragon);
                detachStartedAt = Util.getMillis();
                entryPose = dragon.getUUID().equals(poseVehicleId) ? lastCameraPose : null;
                detached = true;
            }
            reattachStartedAt = -1L;
        } else if (vehicleId != null) {
            if (detached) {
                reattachStartWeight = detachedWeight(dragon);
                reattachPose = dragon.getUUID().equals(poseVehicleId) ? lastCameraPose : null;
                detached = false;
                reattachStartedAt = Util.getMillis();
            }
            if (Util.getMillis() - reattachStartedAt >= REATTACH_DURATION_MS) {
                reset(minecraft);
            }
        }
    }

    public static float detachedWeight(Entity vehicle) {
        if (!(vehicle instanceof Volitans dragon) || !dragon.isAlive() || dragon.isDying() || dragon.isRemoved()) return 0.0F;
        if (!dragon.getUUID().equals(vehicleId)) return 0.0F;
        if (detached) {
            return Mth.lerp(progress(detachStartedAt, DETACH_DURATION_MS), detachStartWeight, 1.0F);
        }
        return reattachStartedAt < 0L ? 0.0F
                : reattachStartWeight * (1.0F - progress(reattachStartedAt, REATTACH_DURATION_MS));
    }

    public static boolean isDetached(Entity vehicle) {
        return vehicle instanceof Volitans && vehicle.getUUID().equals(vehicleId)
                && (detached || detachedWeight(vehicle) > 0.0F);
    }

    public static float poseWeight(Entity vehicle) {
        if (!vehicle.getUUID().equals(vehicleId)) return 0.0F;
        if (detached) return progress(detachStartedAt, DETACH_DURATION_MS);
        return reattachStartedAt < 0L ? 0.0F : 1.0F - progress(reattachStartedAt, REATTACH_DURATION_MS);
    }

    public static boolean startedInFirstPerson(Entity vehicle) {
        return vehicle instanceof Volitans && vehicle.getUUID().equals(vehicleId)
                && previousPerspective == CameraType.FIRST_PERSON;
    }

    public static float perspectiveDistance(Entity vehicle) {
        return startedInFirstPerson(vehicle) ? 0.0F : THIRD_PERSON_DISTANCE;
    }

    @Nullable
    public static DragonRiderAttachments.SeatPose entryPose(Entity vehicle) {
        return detached && vehicle.getUUID().equals(vehicleId) ? entryPose : null;
    }

    @Nullable
    public static DragonRiderAttachments.SeatPose reattachPose(Entity vehicle) {
        return !detached && vehicle.getUUID().equals(vehicleId) ? reattachPose : null;
    }

    public static void rememberPose(Entity vehicle, @Nullable DragonRiderAttachments.SeatPose pose) {
        if (vehicle instanceof Volitans && pose != null) {
            poseVehicleId = vehicle.getUUID();
            lastCameraPose = pose;
        }
    }

    private static float progress(long startedAt, long duration) {
        float progress = Mth.clamp((Util.getMillis() - startedAt) / (float) duration, 0.0F, 1.0F);
        return progress * progress * (3.0F - 2.0F * progress);
    }

    private static void reset(Minecraft minecraft) {
        if (previousPerspective != null && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            minecraft.options.setCameraType(previousPerspective);
        }
        previousPerspective = null;
        vehicleId = null;
        activeLevel = null;
        detached = false;
        detachStartedAt = -1L;
        detachStartWeight = 0.0F;
        reattachStartedAt = -1L;
        reattachStartWeight = 0.0F;
        poseVehicleId = null;
        lastCameraPose = null;
        entryPose = null;
        reattachPose = null;
    }
}
