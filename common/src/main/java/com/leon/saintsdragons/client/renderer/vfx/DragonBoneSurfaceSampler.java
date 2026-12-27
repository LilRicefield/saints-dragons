package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.util.WeakIdentityCache;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class DragonBoneSurfaceSampler {
    private static final WeakIdentityCache<GeoBone, List<Face>> SURFACES = new WeakIdentityCache<>();
    private static final WeakIdentityCache<GeoBone, Capsule> CAPSULES = new WeakIdentityCache<>();
    private static final WeakIdentityCache<GeoBone, Vector3f[]> CORNERS = new WeakIdentityCache<>();
    private static final double SURFACE_OFFSET = 0.06;
    record Face(Vec3 origin, Vec3 edgeU, Vec3 edgeV, Vec3 normal) {}
    record WeightedFace(Face face, double cumulativeArea) {}
    record Capsule(Vec3 start, Vec3 end, double radius) {}

    /** Preserve the face math for rotated and partially textured cubes, sharing identical corners. */
    public static Vector3f[] hitboxCorners(GeoBone bone) {
        return CORNERS.computeIfAbsent(bone, DragonBoneSurfaceSampler::cacheCorners);
    }

    private static Vector3f[] cacheCorners(GeoBone bone) {
        var corners = new HashSet<Vector3f>();
        for (Face face : SURFACES.computeIfAbsent(bone, DragonBoneSurfaceSampler::cacheSurfaces)) {
            Vec3 origin = face.origin();
            Vec3 endU = origin.add(face.edgeU());
            corners.add(origin.toVector3f());
            corners.add(endU.toVector3f());
            corners.add(origin.add(face.edgeV()).toVector3f());
            corners.add(endU.add(face.edgeV()).toVector3f());
        }
        return corners.toArray(Vector3f[]::new);
    }

    static List<WeightedFace> animatedSurfaces(BakedGeoModel model, Map<String, Matrix4f> transforms, String[][] anchors) {
        List<WeightedFace> result = new ArrayList<>();
        double totalArea = 0.0;
        for (String[] names : anchors) {
            GeoBone bone = anchorBone(model, names);
            if (bone == null) continue;
            Matrix4f transform = transforms.get(bone.getName());
            if (transform == null) continue;
            for (Face local : SURFACES.computeIfAbsent(bone, DragonBoneSurfaceSampler::cacheSurfaces)) {
                Vec3 origin = transformPosition(transform, local.origin());
                Vec3 edgeU = transformDirection(transform, local.edgeU());
                Vec3 edgeV = transformDirection(transform, local.edgeV());
                Vec3 cross = edgeU.cross(edgeV);
                double area = cross.length();
                if (!Double.isFinite(area) || area < 1.0E-8) continue;
                Vec3 normal = cross.scale(1.0 / area);
                if (normal.dot(transformDirection(transform, local.normal())) < 0) {
                    normal = normal.scale(-1);
                }
                totalArea += area;
                result.add(new WeightedFace(new Face(origin, edgeU, edgeV, normal), totalArea));
            }
        }
        return result;
    }

    static List<Capsule> animatedCapsules(BakedGeoModel model, Map<String, Matrix4f> transforms, String[][] anchors) {
        List<Capsule> result = new ArrayList<>();
        Vector3f scale = new Vector3f();
        for (String[] names : anchors) {
            GeoBone bone = anchorBone(model, names);
            if (bone == null) continue;
            Matrix4f transform = transforms.get(bone.getName());
            if (transform == null) continue;
            Capsule local = CAPSULES.computeIfAbsent(bone, DragonBoneSurfaceSampler::cacheCapsule);
            transform.getScale(scale);
            double radius = local.radius() * Math.max(scale.x, Math.max(scale.y, scale.z));
            if (!(radius > 1.0E-4)) continue;
            result.add(new Capsule(transformPosition(transform, local.start()),
                    transformPosition(transform, local.end()), radius));
        }
        return result;
    }

    private static GeoBone anchorBone(BakedGeoModel model, String[] names) {
        for (String name : names) {
            GeoBone bone = model.getBone(name).orElse(null);
            if (bone != null) return isVisible(bone) ? bone : null;
        }
        return null;
    }

    public static boolean isVisible(GeoBone bone) {
        if (bone.isHidden()) return false;
        for (GeoBone parent = bone.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.isHidingChildren()) return false;
        }
        return true;
    }

    private static List<Face> cacheSurfaces(GeoBone bone) {
        List<Face> faces = new ArrayList<>();
        for (GeoCube cube : bone.getCubes()) {
            Vec3 size = cube.size();
            if (size.x <= 1.0E-6 || size.y <= 1.0E-6 || size.z <= 1.0E-6 || cube.quads() == null) continue;
            PoseStack poses = new PoseStack();
            RenderUtils.translateToPivotPoint(poses, cube);
            RenderUtils.rotateMatrixAroundCube(poses, cube);
            RenderUtils.translateAwayFromPivotPoint(poses, cube);
            Matrix4f transform = poses.last().pose();
            for (GeoQuad quad : cube.quads()) {
                if (quad == null || quad.vertices().length != 4) continue;
                Vec3 origin = transformPosition(transform, vector(quad.vertices()[0].position()));
                Vec3 edgeU = transformPosition(transform, vector(quad.vertices()[1].position())).subtract(origin);
                Vec3 edgeV = transformPosition(transform, vector(quad.vertices()[3].position())).subtract(origin);
                if (edgeU.cross(edgeV).lengthSqr() < 1.0E-12) continue;
                Vec3 normal = transformDirection(transform, vector(quad.normal())).normalize();
                faces.add(new Face(origin, edgeU, edgeV, normal));
            }
        }
        return List.copyOf(faces);
    }

    private static Capsule cacheCapsule(GeoBone bone) {
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (Vector3f corner : hitboxCorners(bone)) {
            min.min(corner);
            max.max(corner);
        }
        if (min.x > max.x) return new Capsule(Vec3.ZERO, Vec3.ZERO, 0);
        Vec3 low = vector(min), high = vector(max);
        Vec3 size = high.subtract(low), center = low.add(high).scale(0.5);
        Vec3 axis = size.x >= size.y && size.x >= size.z ? new Vec3(1, 0, 0)
                : size.y >= size.z ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1);
        double length = axis.dot(size);
        double thickness = size.x + size.y + size.z - length - Math.min(size.x, Math.min(size.y, size.z));
        Vec3 half = axis.scale(Math.max(0, length - thickness) * 0.5);
        return new Capsule(center.subtract(half), center.add(half), thickness * 0.5);
    }

    static Vec3 sample(List<WeightedFace> faces, double area, RandomSource random) {
        int low = 0, high = faces.size() - 1;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (area < faces.get(middle).cumulativeArea()) high = middle;
            else low = middle + 1;
        }
        Face face = faces.get(low).face();
        return face.origin().add(face.edgeU().scale(random.nextDouble()))
                .add(face.edgeV().scale(random.nextDouble())).add(face.normal().scale(SURFACE_OFFSET));
    }

    private static Vec3 transformPosition(Matrix4fc matrix, Vec3 position) {
        return vector(matrix.transformPosition(position.toVector3f()));
    }

    private static Vec3 transformDirection(Matrix4fc matrix, Vec3 direction) {
        return vector(matrix.transformDirection(direction.toVector3f()));
    }

    private static Vec3 vector(Vector3f vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }
}
