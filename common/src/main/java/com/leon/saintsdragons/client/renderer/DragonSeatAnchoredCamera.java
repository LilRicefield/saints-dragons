package com.leon.saintsdragons.client.renderer;

import com.leon.saintsdragons.client.camera.VolitansActionCamera;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class DragonSeatAnchoredCamera {
    private DragonSeatAnchoredCamera() {}

    public static int getSeatIndex(RideableDragonBase dragon, Entity rider) {
        return dragon.getRiderSeatIndex(rider);
    }

    public static boolean supports(RideableDragonBase dragon) {
        RiderConfig.RiderSpec spec = RiderConfig.getSpec(dragon);
        return spec != null && spec.cameraEnabled();
    }

    @Nullable
    public static DragonRiderAttachments.SeatPose resolve(RideableDragonBase dragon, Entity rider, float partialTick) {
        if (!supports(dragon)) return null;
        float detachedWeight = VolitansActionCamera.poseWeight(dragon);
        DragonRiderAttachments.SeatPose stable = VolitansActionCamera.reattachPose(dragon);
        if (stable == null && detachedWeight > 0.0F) {
            var seats = dragon.getRiderSeats();
            if (!seats.isEmpty()) {
                Vec3 anchor = seats.get(0).scaledOffset(dragon.getModelScale());
                stable = DragonRiderAttachments.SeatPose.stable(anchor, Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot()));
            }
        }
        DragonRiderAttachments.SeatPose pose;
        if (detachedWeight >= 1.0F) {
            pose = stable;
        } else {
            DragonRiderAttachments.SeatPose animated = VolitansActionCamera.entryPose(dragon);
            if (animated == null) {
                animated = DragonRiderAttachments.resolve(dragon, getSeatIndex(dragon, rider), partialTick);
            }
            pose = stable == null ? animated : animated == null ? stable : animated.blendCameraPose(stable, detachedWeight);
        }
        VolitansActionCamera.rememberPose(dragon, pose);
        return pose;
    }

    public static Vec3 computePivot(RideableDragonBase dragon, Entity rider,
                                    DragonRiderAttachments.SeatPose seat, Vector3f up,
                                    Vector3f forwards, Vector3f left, float partialTick,
                                    double leanX, double leanY, double leanZ) {
        // The eye offset belongs to the seated player, never to the direction the camera is looking
        return seat.eyePosition(dragon, rider, partialTick).add(
                forwards.x() * leanZ + up.x() * leanY + left.x() * leanX,
                forwards.y() * leanZ + up.y() * leanY + left.y() * leanX,
                forwards.z() * leanZ + up.z() * leanY + left.z() * leanX);
    }
}
