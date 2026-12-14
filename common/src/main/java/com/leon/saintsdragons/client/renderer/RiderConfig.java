package com.leon.saintsdragons.client.renderer;

import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class RiderConfig {

    private static final Map<Class<?>, RiderSpec> RIDER_CONFIGS = new ConcurrentHashMap<>();
    private static final Map<List<DragonSeatDefinition>, RiderSpec> MODEL_SEAT_CONFIGS = new ConcurrentHashMap<>();

    private RiderConfig() {
    }

    public static void register(Class<? extends RideableDragonBase> dragonClass, RiderSpec spec) {
        Objects.requireNonNull(dragonClass, "dragonClass");
        RiderSpec snapshot = Objects.requireNonNull(spec, "spec").snapshot();
        if (RIDER_CONFIGS.putIfAbsent(dragonClass, snapshot) != null) {
            throw new IllegalArgumentException("Rider attachments already registered for " + dragonClass.getName());
        }
    }

    @Nullable
    public static RiderSpec getSpec(Object dragon) {
        if (dragon == null) {
            return null;
        }
        if (!RIDER_CONFIGS.isEmpty()) {
            for (Class<?> type = dragon.getClass(); type != null; type = type.getSuperclass()) {
                RiderSpec spec = RIDER_CONFIGS.get(type);
                if (spec != null) {
                    return spec;
                }
            }
        }
        if (dragon instanceof RideableDragonBase rideable) {
            List<DragonSeatDefinition> seats = rideable.getRiderSeats();
            if (!seats.isEmpty()) {
                return MODEL_SEAT_CONFIGS.computeIfAbsent(List.copyOf(seats), RiderConfig::fromModelSeats);
            }
        }
        return null;
    }

    @Nullable
    private static RiderSpec fromModelSeats(List<DragonSeatDefinition> seats) {
        RiderSpec spec = null;
        for (int index = 0; index < seats.size(); index++) {
            DragonSeatDefinition seat = seats.get(index);
            DragonSeatDefinition.ModelAttachment attachment = seat.modelAttachment();
            if (attachment == null) {
                return null;
            }
            Vector3f offset = attachment.offset().toVector3f();
            if (index == 0) {
                spec = new RiderSpec(attachment.boneName(), offset, attachment.yawOffsetDegrees())
                        .withCamera(attachment.cameraEnabled());
            } else {
                spec.setSeat(index, new SeatSpec(attachment.boneName(), offset, attachment.yawOffsetDegrees()));
            }
            boolean boneLocator = attachment.boneLocatorPixels() != null;
            Vector3f pixels = boneLocator ? attachment.boneLocatorPixels().toVector3f() : new Vector3f(offset).mul(16.0F);
            spec.withLocator(index, seat.locatorName(), pixels, boneLocator);
        }
        return spec == null ? null : spec.snapshot();
    }

    public static RiderSpec getOrDefaultSpec(Object dragon) {
        RiderSpec spec = getSpec(dragon);
        if (spec != null) {
            return spec;
        }
        return new RiderSpec("passengerBone");
    }


    public static Vector3f getSeatOffset(Object dragon, int seatIndex) {
        return new Vector3f(getOrDefaultSpec(dragon).getSeatSpec(seatIndex).offset);
    }

    public static float getYawOffset(Object dragon, int seatIndex) {
        return getOrDefaultSpec(dragon).getSeatSpec(seatIndex).yawOffsetDeg;
    }

    public static String getSeatBoneName(Object dragon, int seatIndex) {
        return getOrDefaultSpec(dragon).getSeatSpec(seatIndex).boneName;
    }

    /** Legacy registration metadata; cameras now use the seated player eye position. */
    @Deprecated
    public static Vector3f getFirstPersonOffset(Object dragon, int seatIndex) {
        return new Vector3f(getOrDefaultSpec(dragon).getSeatSpec(seatIndex).firstPersonOffset);
    }

    public static final class RiderSpec {
        public final String boneName;
        private final Vector3f offset;
        private final Vector3f firstPersonOffset;
        /** Legacy metadata; visible attachments have no distance cutoff or stale-pose fallback. */
        @Deprecated public final long staleMs;
        @Deprecated public final double maxCaptureDistance;
        public final float yawOffsetDeg;
        private final Map<Integer, SeatSpec> seatSpecs = new HashMap<>();
        private Map<Integer, SeatSpec> registeredSeats;
        private boolean frozen;
        private boolean cameraEnabled = true;
        private boolean rawGroundedCameraAnchor = true;
        private double groundedCameraLift = 1.2D;

        public RiderSpec(String boneName, Vector3f offset, float yawOffsetDeg) {
            this(boneName, offset, new Vector3f(), 0, Double.MAX_VALUE, yawOffsetDeg);
        }

        /** Retained for addon registrations; first-person offsets, age and distance no longer select attachment behavior. */
        @Deprecated
        public RiderSpec(String boneName, Vector3f offset, Vector3f firstPersonOffset, long staleMs, double maxCaptureDistance, float yawOffsetDeg) {
            if (staleMs < 0L || !Double.isFinite(maxCaptureDistance) || maxCaptureDistance <= 0.0D) {
                throw new IllegalArgumentException("Invalid attachment lifetime or capture distance");
            }
            this.boneName = boneName;
            this.offset = new Vector3f(offset);
            this.firstPersonOffset = new Vector3f(firstPersonOffset);
            this.staleMs = staleMs;
            this.maxCaptureDistance = maxCaptureDistance;
            this.yawOffsetDeg = yawOffsetDeg;
            seatSpecs.put(0, new SeatSpec(boneName, new Vector3f(offset), yawOffsetDeg, new Vector3f(firstPersonOffset)));
        }

        @Deprecated
        public RiderSpec(String boneName, float x, float y, float z, float fpX, float fpY, float fpZ, long staleMs, double maxCaptureDistance, float yawOffsetDeg) {
            this(boneName, new Vector3f(x, y, z), new Vector3f(fpX, fpY, fpZ), staleMs, maxCaptureDistance, yawOffsetDeg);
        }

        public RiderSpec(String boneName) {
            this(boneName, new Vector3f(), -180.0F);
        }

        public SeatSpec getSeatSpec(int seatIndex) {
            return seatSpecs.getOrDefault(seatIndex, seatSpecs.get(0));
        }

        public RiderSpec setSeat(int seatIndex, SeatSpec spec) {
            checkMutable();
            if (seatIndex <= 0) {
                throw new IllegalArgumentException("Configure seat zero in the RiderSpec constructor");
            }
            seatSpecs.put(seatIndex, Objects.requireNonNull(spec, "spec"));
            return this;
        }

        public RiderSpec withLocator(int seatIndex, String locatorName, Vector3f modelPixelOffset) {
            return withLocator(seatIndex, locatorName, modelPixelOffset, false);
        }

        private RiderSpec withLocator(int seatIndex, String locatorName, Vector3f modelPixelOffset, boolean boneLocator) {
            checkMutable();
            SeatSpec seat = seatSpecs.get(seatIndex);
            if (seat == null) {
                throw new IllegalArgumentException("Unknown seat " + seatIndex);
            }
            seatSpecs.put(seatIndex, new SeatSpec(seat.boneName, seat.offset, seat.yawOffsetDeg,
                    seat.firstPersonOffset, locatorName, modelPixelOffset, boneLocator));
            return this;
        }

        public RiderSpec withCamera(boolean enabled) {
            checkMutable();
            cameraEnabled = enabled;
            return this;
        }

        /** Legacy camera offsets are retained as metadata; all enabled cameras share the seat pose. */
        @Deprecated
        public RiderSpec withCamera(boolean enabled, boolean rawGroundedAnchor, double groundedLift) {
            checkMutable();
            if (!Double.isFinite(groundedLift)) {
                throw new IllegalArgumentException("Camera lift must be finite");
            }
            cameraEnabled = enabled;
            rawGroundedCameraAnchor = rawGroundedAnchor;
            groundedCameraLift = groundedLift;
            return this;
        }

        public boolean cameraEnabled() {
            return cameraEnabled;
        }

        @Deprecated
        public boolean rawGroundedCameraAnchor() {
            return rawGroundedCameraAnchor;
        }

        @Deprecated
        public double groundedCameraLift() {
            return groundedCameraLift;
        }

        public Map<Integer, SeatSpec> seats() {
            return frozen ? registeredSeats : Map.copyOf(seatSpecs);
        }

        public int seatIndexForBone(String name) {
            for (Map.Entry<Integer, SeatSpec> seat : seatSpecs.entrySet()) {
                if (seat.getValue().boneName.equals(name)) {
                    return seat.getKey();
                }
            }
            return -1;
        }

        private void checkMutable() {
            if (frozen) {
                throw new IllegalStateException("Registered rider attachments are immutable");
            }
        }

        private RiderSpec snapshot() {
            RiderSpec copy = new RiderSpec(boneName, offset, firstPersonOffset,
                    staleMs, maxCaptureDistance, yawOffsetDeg);
            copy.seatSpecs.clear();
            copy.seatSpecs.putAll(seatSpecs);
            java.util.Set<String> bones = new java.util.HashSet<>();
            java.util.Set<String> locators = new java.util.HashSet<>();
            for (int index = 0; index < seatSpecs.size(); index++) {
                SeatSpec seat = seatSpecs.get(index);
                if (seat == null || !bones.add(seat.boneName)
                        || (seat.locatorName != null && !locators.add(seat.locatorName))) {
                    throw new IllegalArgumentException("Seats must be contiguous with unique bones and locators");
                }
            }
            copy.withCamera(cameraEnabled, rawGroundedCameraAnchor, groundedCameraLift);
            copy.registeredSeats = Map.copyOf(copy.seatSpecs);
            copy.frozen = true;
            return copy;
        }
    }

    public static final class SeatSpec {
        private final String boneName;
        private final Vector3f offset;
        private final float yawOffsetDeg;
        private final Vector3f firstPersonOffset;
        private final String locatorName;
        private final Vector3f locatorOffset;
        private final boolean boneLocator;

        public SeatSpec(String boneName, Vector3f offset, float yawOffsetDeg) {
            this(boneName, offset, yawOffsetDeg, new Vector3f());
        }

        public SeatSpec(String boneName, Vector3f offset, float yawOffsetDeg, Vector3f firstPersonOffset) {
            this(boneName, offset, yawOffsetDeg, firstPersonOffset, null, new Vector3f());
        }

        public SeatSpec(String boneName, Vector3f offset, float yawOffsetDeg, Vector3f firstPersonOffset,
                        @Nullable String locatorName, Vector3f modelPixelOffset) {
            this(boneName, offset, yawOffsetDeg, firstPersonOffset, locatorName, modelPixelOffset, false);
        }

        private SeatSpec(String boneName, Vector3f offset, float yawOffsetDeg, Vector3f firstPersonOffset,
                         @Nullable String locatorName, Vector3f modelPixelOffset, boolean boneLocator) {
            if (Objects.requireNonNull(boneName, "boneName").isBlank()
                    || !Float.isFinite(yawOffsetDeg) || (locatorName != null && locatorName.isBlank())) {
                throw new IllegalArgumentException("Invalid seat bone, locator, or yaw");
            }
            this.boneName = boneName;
            this.offset = finiteCopy(offset);
            this.yawOffsetDeg = yawOffsetDeg;
            this.firstPersonOffset = finiteCopy(firstPersonOffset);
            this.locatorName = locatorName;
            this.locatorOffset = finiteCopy(modelPixelOffset);
            this.boneLocator = boneLocator;
        }

        boolean usesBoneLocator() {
            return boneLocator;
        }

        public String boneName() {
            return boneName;
        }

        @Nullable
        public String locatorName() {
            return locatorName;
        }

        public Vector3f locatorOffset() {
            return new Vector3f(locatorOffset);
        }

        private static Vector3f finiteCopy(Vector3f vector) {
            Objects.requireNonNull(vector, "offset");
            if (!Float.isFinite(vector.x()) || !Float.isFinite(vector.y()) || !Float.isFinite(vector.z())) {
                throw new IllegalArgumentException("Seat offsets must be finite");
            }
            return new Vector3f(vector);
        }
    }
}
