package com.leon.saintsdragons.server.flight;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public record DragonSeatDefinition(Vec3 offset, String locatorName, @Nullable ModelAttachment modelAttachment) {
    public DragonSeatDefinition(Vec3 offset, String locatorName) {
        this(offset, locatorName, null);
    }

    public DragonSeatDefinition {
        requireFinite(offset);
        Objects.requireNonNull(locatorName, "locatorName");
        if (locatorName.isBlank()) {
            throw new IllegalArgumentException("A seat needs a locator name");
        }
    }

    public static DragonSeatDefinition fromModel(String boneName, String locatorName,
                                                 Vec3 pivotPixels, Vec3 seatOffset) {
        return fromModel(boneName, locatorName, pivotPixels, seatOffset, -180.0F);
    }

    public static DragonSeatDefinition fromModel(String boneName, String locatorName,
                                                 Vec3 pivotPixels, Vec3 seatOffset, float yawOffsetDegrees) {
        requireFinite(pivotPixels);
        ModelAttachment attachment = new ModelAttachment(boneName, seatOffset, yawOffsetDegrees);
        Vec3 anchor = new Vec3(pivotPixels.x / 16.0D - seatOffset.x,
                pivotPixels.y / 16.0D + seatOffset.y, -pivotPixels.z / 16.0D - seatOffset.z);
        return new DragonSeatDefinition(anchor, locatorName, attachment);
    }

    /** Neutral position calibration in entity-local blocks, independent of the animated rider pose. */
    public DragonSeatDefinition withAnchorAdjustment(double x, double y, double z) {
        return new DragonSeatDefinition(offset.add(x, y, z), locatorName, modelAttachment);
    }

    /** Sample the passenger entity at a separate point in the bone's local pixel coordinates. */
    public DragonSeatDefinition withBoneLocator(double x, double y, double z) {
        ModelAttachment model = Objects.requireNonNull(modelAttachment, "A bone locator needs a model attachment");
        return new DragonSeatDefinition(offset, locatorName, new ModelAttachment(model.boneName(), model.offset(),
                model.yawOffsetDegrees(), new Vec3(x, y, z), model.cameraEnabled()));
    }

    public Vec3 scaledOffset(double modelScale) {
        if (modelScale == 1.0D) {
            return offset;
        }
        if (modelAttachment == null) {
            return offset.scale(modelScale);
        }
        Vec3 adjustment = modelAttachment.offset();
        return new Vec3((offset.x + adjustment.x) * modelScale - adjustment.x,
                (offset.y - adjustment.y) * modelScale + adjustment.y,
                (offset.z + adjustment.z) * modelScale - adjustment.z);
    }

    private static void requireFinite(Vec3 vector) {
        Objects.requireNonNull(vector, "vector");
        if (!Double.isFinite(vector.x) || !Double.isFinite(vector.y) || !Double.isFinite(vector.z)) {
            throw new IllegalArgumentException("Seat coordinates must be finite");
        }
    }

    public record ModelAttachment(String boneName, Vec3 offset, float yawOffsetDegrees,
                                  @Nullable Vec3 boneLocatorPixels, boolean cameraEnabled) {
        public ModelAttachment(String boneName, Vec3 offset, float yawOffsetDegrees) {
            this(boneName, offset, yawOffsetDegrees, null, true);
        }

        public ModelAttachment {
            Objects.requireNonNull(boneName, "boneName");
            requireFinite(offset);
            if (boneLocatorPixels != null) requireFinite(boneLocatorPixels);
            if (boneName.isBlank() || !Float.isFinite(yawOffsetDegrees)) {
                throw new IllegalArgumentException("A seat needs a bone name and a finite yaw offset");
            }
        }
    }
}
