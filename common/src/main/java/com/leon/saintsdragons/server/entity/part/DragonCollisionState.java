package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class DragonCollisionState<T extends DragonEntity> {
    private record Trigger(String name, int start) {}
    public record Impact(String bone, Vector3f point, Vector3f direction) {}
    public interface ClientBounds {
        @Nullable AABB bounds(String[] bones);
    }
    private static final double IMPACT_BACKSTEP = 0.5D;
    private static final double IMPACT_REACH = 2.0D;
    protected final T dragon;
    private final List<DragonHitboxRegion> regions;
    private final Set<String> regionBones;
    private final String[] controllers;
    private final Map<String, Trigger> triggers = new HashMap<>();
    private AABB[] bounds;
    private Matrix4f[] transforms = new Matrix4f[0];
    private CollisionRig indexedRig;
    private int[][] regionIndices;
    private int poseTick = Integer.MIN_VALUE;
    private String baseAnimation = "";
    private int baseStart;
    private ClientBounds clientBounds;
    private int clientTick = Integer.MIN_VALUE;

    protected DragonCollisionState(T dragon, List<DragonHitboxRegion> regions, String... controllers) {
        this.dragon = dragon;
        this.regions = regions;
        this.regionBones = DragonHitboxRegion.bones(regions);
        this.controllers = controllers;
    }

    protected abstract CollisionRig rig();

    protected abstract String selectBase();

    protected abstract void applySteering(DragonBreathPose.Editor editor);

    protected String animationName(String animation) {
        return animation;
    }

    protected boolean expired(String clip, double age) {
        return false;
    }

    protected float modelScale() {
        return 1.0F;
    }

    protected int blendTicks(String base) {
        return 0;
    }

    protected boolean holds(String clip) {
        return false;
    }

    protected boolean steers(String clip) {
        return true;
    }

    protected String locatorBone(String name) {
        return name;
    }

    public List<DragonHitboxRegion> regions() { return regions; }

    public boolean capturesBone(String name) { return regionBones.contains(name); }

    public void trigger(String controller, String animation) {
        String name = animationName(animation);
        if (rig().clip(name) != null) triggers.put(controller, new Trigger(name, dragon.tickCount));
        poseTick = Integer.MIN_VALUE;
    }

    public void stop(String controller, String animation) {
        triggers.entrySet().removeIf(entry -> (controller == null || controller.equals(entry.getKey()))
                && (animation == null || animationName(animation).equals(entry.getValue().name)));
        poseTick = Integer.MIN_VALUE;
    }

    public @Nullable ClientBounds clientBounds() { return clientBounds; }

    public void captureClientBounds(ClientBounds captured) {
        clientBounds = captured;
        clientTick = dragon.tickCount;
    }

    public void invalidate() {
        poseTick = Integer.MIN_VALUE;
    }

    public void update() {
        if (poseTick == dragon.tickCount) return;
        poseTick = dragon.tickCount;
        CollisionRig rig = rig();
        String base = selectBase();
        if (!base.equals(baseAnimation)) { baseAnimation = base; baseStart = dragon.tickCount; }
        float[] pose = rig.restingPose();
        rig.animate(pose, base, (dragon.tickCount - baseStart - blendTicks(base)) / 20.0);
        boolean steering = true;
        for (String controller : controllers) {
            Trigger trigger = triggers.get(controller);
            if (trigger == null) continue;
            CollisionRig.Clip clip = rig.clip(trigger.name);
            double age = (dragon.tickCount - trigger.start) / 20.0;
            boolean expired = !clip.loop() && !clip.hold() && !holds(trigger.name) && age > clip.length();
            if (expired(trigger.name, age) || dragon.isTamingStunned() || dragon.isDeadOrDying()) expired = true;
            if (expired) { triggers.remove(controller); continue; }
            rig.animate(pose, trigger.name, age);
            steering &= steers(trigger.name);
        }
        if (steering && dragon.isAlive()) applySteering(editor(rig, pose));
        if (transforms.length != rig.bones().size()) transforms = new Matrix4f[rig.bones().size()];
        rig.transforms(pose, dragon.yBodyRot, modelScale(), transforms);
        if (indexedRig != rig) {
            indexedRig = rig;
            regionIndices = new int[regions.size()][];
            for (int i = 0; i < regionIndices.length; i++) {
                String[] names = regions.get(i).bones();
                regionIndices[i] = new int[names.length];
                for (int j = 0; j < names.length; j++) regionIndices[i][j] = rig.index(names[j]);
            }
        }
        if (bounds == null || bounds.length != regions.size()) bounds = new AABB[regions.size()];
        for (int i = 0; i < bounds.length; i++) bounds[i] = rig.bounds(regionIndices[i], transforms);
    }

    private @Nullable Matrix4f transform(int index) {
        return index < 0 || index >= transforms.length ? null : transforms[index];
    }

    public AABB bounds(int index) {
        update();
        AABB box = dragon.level().isClientSide && clientBounds != null && dragon.tickCount - clientTick <= 2
                ? clientBounds.bounds(regions.get(index).bones()) : bounds[index];
        if (box == null) box = bounds[index];
        return box.move(dragon.position());
    }

    public @Nullable Impact impact(int region, Vec3 from, Vec3 motion) {
        update();
        double length = motion.length();
        if (length < 1.0E-4D) return null;
        CollisionRig rig = rig();
        Vec3 direction = motion.scale(1.0D / length);
        Vector3f origin = from.subtract(dragon.position()).subtract(direction.scale(IMPACT_BACKSTEP)).toVector3f();
        Vector3f heading = direction.toVector3f();
        float reach = (float) (length + IMPACT_BACKSTEP + IMPACT_REACH);
        Collection<String> bones = region >= 0 && region < regions.size() ? List.of(regions.get(region).bones()) : regionBones;
        Impact hit = null, nearest = null;
        float hitDistance = Float.MAX_VALUE, nearestDistance = Float.MAX_VALUE;
        for (String name : bones) {
            int index = rig.index(name);
            Matrix4f transform = transform(index);
            if (index < 0 || transform == null || Math.abs(transform.determinant3x3()) < 1.0E-9F) continue;
            Matrix4f inverse = new Matrix4f(transform).invert();
            Vector3f localOrigin = inverse.transformPosition(origin, new Vector3f());
            Vector3f localHeading = inverse.transformDirection(heading, new Vector3f());
            for (Vector3f[] cube : rig.bones().get(index).cubes()) {
                float distance = CollisionRig.intersect(cube, localOrigin, localHeading, reach);
                if (distance >= 0.0F && distance < hitDistance) {
                    hitDistance = distance;
                    hit = new Impact(name, new Vector3f(localHeading).mul(distance).add(localOrigin),
                            new Vector3f(localHeading).normalize());
                }
                if (hit != null) continue;
                Vector3f center = new Vector3f(cube[0]).add(cube[7]).mul(0.5F);
                float along = Math.max(0.0F, Math.min(reach, new Vector3f(center).sub(localOrigin).dot(localHeading)
                        / localHeading.lengthSquared()));
                Vector3f onRay = new Vector3f(localHeading).mul(along).add(localOrigin);
                Vector3f surface = CollisionRig.closest(cube, onRay);
                float gap = transform.transformPosition(surface, new Vector3f())
                        .distance(transform.transformPosition(onRay, new Vector3f()));
                if (gap < nearestDistance) {
                    nearestDistance = gap;
                    nearest = new Impact(name, surface, new Vector3f(localHeading).normalize());
                }
            }
        }
        return hit != null ? hit : nearest;
    }

    public Vec3 locator(String name) {
        update();
        CollisionRig rig = rig();
        int index = rig.index(locatorBone(name));
        Matrix4f transform = transform(index);
        if (transform == null) return null;
        Vector3f point = transform.transformPosition(rig.bones().get(index).pivot().toVector3f());
        return dragon.position().add(point.x, point.y, point.z);
    }

    private static DragonBreathPose.Editor editor(CollisionRig rig, float[] pose) {
        return new DragonBreathPose.Editor() {
            @Override
            public String parent(String name) {
                int index = rig.index(name);
                return index < 0 ? null : rig.bones().get(index).parent();
            }

            @Override
            public float rotation(String name, int axis) {
                int index = rig.index(name);
                return index < 0 ? 0.0F : pose[index * 9 + axis] * Mth.DEG_TO_RAD * (axis < 2 ? -1 : 1);
            }

            @Override
            public void rotate(String name, int axis, float rotation, boolean fromInitial) {
                int index = rig.index(name);
                if (index < 0) return;
                Vec3 initial = rig.bones().get(index).rotation();
                float base = fromInitial ? (float) (axis == 0 ? initial.x : axis == 1 ? initial.y : initial.z)
                        : pose[index * 9 + axis];
                pose[index * 9 + axis] = base + (float) Math.toDegrees(rotation) * (axis < 2 ? -1 : 1);
            }
        };
    }
}
