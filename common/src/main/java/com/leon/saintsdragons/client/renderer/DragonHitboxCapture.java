package com.leon.saintsdragons.client.renderer;

import com.leon.saintsdragons.client.renderer.vfx.DragonBoneSurfaceSampler;
import com.leon.saintsdragons.server.entity.part.DragonCollisionState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.HashMap;
import java.util.Map;

final class DragonHitboxCapture implements DragonCollisionState.ClientBounds {
    private static final double PADDING = 0.12D;
    private final Map<String, BonePose> poses = new HashMap<>();
    private final Matrix4f inverseRoot = new Matrix4f();
    private final Vector3f point = new Vector3f();
    private BakedGeoModel model;
    private long pass;
    private long finishedPass;
    private float scale;
    private boolean captured;

    void begin(BakedGeoModel model, Matrix4f root, float scale) {
        if (this.model != model) {
            poses.clear();
            this.model = model;
        }
        // A hidden subtree may never be visited on this pass. Ignore its previous transforms
        pass++;
        captured = false;
        inverseRoot.set(root).invert();
        this.scale = scale;
    }

    void capture(GeoBone bone, Matrix4f pose) {
        BonePose entry = poses.get(bone.getName());
        if (entry == null || entry.bone != bone) {
            entry = new BonePose(bone);
            poses.put(bone.getName(), entry);
        }
        inverseRoot.mul(pose, entry.transform);
        if (scale != 1.0F) entry.transform.scaleLocal(scale);
        entry.visible = !bone.isHidden();
        entry.pass = pass;
        captured = true;
    }

    boolean finish() {
        if (captured) finishedPass = pass;
        return captured;
    }

    @Override
    public @Nullable AABB bounds(String[] names) {
        float minX = Float.POSITIVE_INFINITY, minY = minX, minZ = minX;
        float maxX = Float.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
        for (String name : names) {
            BonePose entry = poses.get(name);
            if (entry == null || entry.pass != finishedPass || !entry.visible) continue;
            for (Vector3f corner : entry.corners) {
                entry.transform.transformPosition(corner, point);
                minX = Math.min(minX, point.x);
                minY = Math.min(minY, point.y);
                minZ = Math.min(minZ, point.z);
                maxX = Math.max(maxX, point.x);
                maxY = Math.max(maxY, point.y);
                maxZ = Math.max(maxZ, point.z);
            }
        }
        if (minX == Float.POSITIVE_INFINITY) return null;
        return new AABB(minX - PADDING, minY - PADDING, minZ - PADDING,
                maxX + PADDING, maxY + PADDING, maxZ + PADDING);
    }

    private static final class BonePose {
        final GeoBone bone;
        final Vector3f[] corners;
        final Matrix4f transform = new Matrix4f();
        boolean visible;
        long pass;

        BonePose(GeoBone bone) {
            this.bone = bone;
            this.corners = DragonBoneSurfaceSampler.hitboxCorners(bone);
        }
    }
}
