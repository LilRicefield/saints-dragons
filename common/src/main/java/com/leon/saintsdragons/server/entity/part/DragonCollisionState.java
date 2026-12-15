package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class DragonCollisionState<T extends DragonEntity> {
    private record Trigger(String name, int start) {}
    protected final T dragon;
    private final List<DragonHitboxRegion> regions;
    private final Set<String> regionBones;
    private final String[] controllers;
    private final Map<String, Trigger> triggers = new HashMap<>();
    private AABB[] bounds;
    private Map<String, Vec3> locators = Map.of();
    private int poseTick = Integer.MIN_VALUE;
    private String baseAnimation = "";
    private int baseStart;
    private AABB[] clientBounds;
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

    public void captureClientBounds(AABB[] snapshot) {
        clientBounds = snapshot.clone();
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
        rig.animate(pose, base, (dragon.tickCount - baseStart) / 20.0);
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
        Map<String, Matrix4f> transforms = rig.matrices(pose, dragon.yBodyRot, modelScale());
        bounds = new AABB[regions.size()];
        for (int i = 0; i < bounds.length; i++) bounds[i] = rig.bounds(regions.get(i).bones(), transforms);
        Map<String, Vec3> points = new HashMap<>();
        for (CollisionRig.Bone bone : rig.bones()) {
            var point = transforms.get(bone.name()).transformPosition(bone.pivot().toVector3f());
            points.put(bone.name(), new Vec3(point.x, point.y, point.z));
        }
        locators = Map.copyOf(points);
    }

    public AABB bounds(int index) {
        update();
        AABB box = dragon.level().isClientSide && clientBounds != null && dragon.tickCount - clientTick <= 2
                ? clientBounds[index] : bounds[index];
        if (box == null) box = bounds[index];
        return box.move(dragon.position());
    }

    public Vec3 locator(String name) {
        update();
        Vec3 point = locators.get(locatorBone(name));
        return point == null ? null : dragon.position().add(point);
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
