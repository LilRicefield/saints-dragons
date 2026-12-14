package com.leon.saintsdragons.client.renderer.membrane;

import com.leon.saintsdragons.client.renderer.FastVertexWriter;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class MembraneMesh {
    private static final float SHARP_FOLD = 0.966f;
    private final BakedGeoModel model;
    private final Map<String, GeoBone> bones = new HashMap<>();
    private final Map<GeoBone, Matrix4f> current = new IdentityHashMap<>();
    private final Set<GeoBone> poseBones = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Wing> wings = new ArrayList<>();
    private final Set<GeoCube> replacedCubes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Vector3f point = new Vector3f();
    private final Vector3f sum = new Vector3f();
    private final Vector3f creasePoint = new Vector3f();
    private final Vector3f firstNormal = new Vector3f();
    private final Vector3f secondNormal = new Vector3f();
    private final PoseStack boneStack = new PoseStack();
    private final Matrix3f normalRoot = new Matrix3f();
    private boolean fast;
    private int fastColor;
    private int fastNormal;

    MembraneMesh(BakedGeoModel model, MembraneDefinition definition) {
        this.model = model;
        model.topLevelBones().forEach(this::index);
        for (MembraneDefinition.Wing data : definition.wings()) {
            wings.add(new Wing(data));
        }
    }

    private void index(GeoBone bone) {
        MembraneDefinition.require(bones.put(bone.getName(), bone) == null, "Duplicate bone " + bone.getName());
        bone.getChildBones().forEach(this::index);
    }

    private GeoBone bone(String name) {
        GeoBone bone = bones.get(name);
        MembraneDefinition.require(bone != null, "Missing membrane bone " + name);
        current.computeIfAbsent(bone, ignored -> new Matrix4f());
        for (GeoBone ancestor = bone; ancestor != null; ancestor = ancestor.getParent()) {
            poseBones.add(ancestor);
        }
        return bone;
    }

    boolean replaces(GeoCube cube) {
        return replacedCubes.contains(cube);
    }

    boolean prepare(Matrix4f root, int detail) {
        for (GeoBone bone : model.topLevelBones()) {
            pose(boneStack, bone);
        }
        for (Matrix4f matrix : current.values()) {
            if (!matrix.isFinite()) {
                return false;
            }
        }
        float determinant = root.determinant();
        if (!root.isFinite() || Math.abs(determinant) < 1.0e-12f) {
            return false;
        }
        root.normal(normalRoot);
        if (determinant < 0) {
            normalRoot.scale(-1);
        }
        for (Wing wing : wings) {
            for (int i = 0; i < wing.skin.length; i++) {
                wing.skin[i].set(current.get(wing.bones[i])).mul(wing.data.inverseRest()[i]);
            }
            for (Plane plane : wing.planes) {
                plane.visible = visible(plane.owner);
                if (!plane.visible) {
                    continue;
                }
                if (!deform(wing, plane, detail)) {
                    return false;
                }
                assemble(plane, detail);
                if (!transform(plane, root, detail)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void pose(PoseStack stack, GeoBone bone) {
        if (!poseBones.contains(bone)) {
            return;
        }
        stack.pushPose();
        RenderUtils.translateMatrixToBone(stack, bone);
        RenderUtils.translateToPivotPoint(stack, bone);
        RenderUtils.rotateMatrixAroundBone(stack, bone);
        RenderUtils.scaleMatrixForBone(stack, bone);
        Matrix4f matrix = current.get(bone);
        if (matrix != null) {
            matrix.scaling(16).mul(stack.last().pose()).scale(1f / 16);
        }
        RenderUtils.translateAwayFromPivotPoint(stack, bone);
        for (GeoBone child : bone.getChildBones()) {
            pose(stack, child);
        }
        stack.popPose();
    }

    private boolean visible(GeoBone bone) {
        if (bone.isHidden()) {
            return false;
        }
        for (GeoBone parent = bone.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.isHidingChildren()) {
                return false;
            }
        }
        return true;
    }

    private boolean deform(Wing wing, Plane plane, int detail) {
        MembraneDefinition.Plane data = plane.data;
        Matrix4f correction = plane.correction.identity();
        if (data.source() != null) {
            int support = data.source().support();
            Matrix4f supportPose = current.get(wing.bones[support]);
            if (Math.abs(supportPose.determinant()) > 1.0e-8f) {
                correction.set(supportPose).invert();
                correction.mul(current.get(plane.source)).mul(data.source().inverseRest());
                correction.mulLocal(wing.data.rest()[support]);
            }
        }
        if (data.crease() != null) {
            plane.creaseTransform.set(current.get(plane.crease)).mul(data.crease().inverseRest());
        }
        for (int i = 0; i < wing.skin.length; i++) {
            plane.skin[i].set(wing.skin[i]).mul(correction);
        }
        for (int vertex : plane.vertices[detail]) {
            int offset = vertex * 3;
            sum.zero();
            for (int slot = vertex * 4; slot < vertex * 4 + 4; slot++) {
                float weight = data.skinWeights()[slot];
                if (weight == 0) {
                    continue;
                }
                float[] points = data.skinPoints() == null ? data.positions() : data.skinPoints();
                int position = data.skinPoints() == null ? offset : slot * 3;
                point.set(points[position], points[position + 1], points[position + 2]);
                plane.skin[data.skinBones()[slot]].transformPosition(point);
                sum.fma(weight, point);
            }
            if (data.crease() != null) {
                creasePoint.set(data.positions()[offset], data.positions()[offset + 1], data.positions()[offset + 2]);
                plane.creaseTransform.transformPosition(creasePoint);
                sum.lerp(creasePoint, data.crease().weights()[vertex]);
            }
            sum.mul(1f / 16);
            if (!sum.isFinite()) {
                return false;
            }
            plane.local[offset] = sum.x;
            plane.local[offset + 1] = sum.y;
            plane.local[offset + 2] = sum.z;
        }
        return true;
    }

    private void assemble(Plane plane, int detail) {
        plane.quadCount = 0;
        int[] shape = plane.shapes[detail];
        for (int offset = 0; offset < shape.length; offset += 4) {
            int a = shape[offset];
            int b = shape[offset + 1];
            int c = shape[offset + 2];
            int d = shape[offset + 3];
            boolean first = normal(plane.local, a, b, c, firstNormal);
            boolean second = c != d && normal(plane.local, c, d, a, secondNormal);
            if (first && second && firstNormal.dot(secondNormal) >= SHARP_FOLD) {
                firstNormal.add(secondNormal).normalize();
                append(plane, a, b, c, d, firstNormal);
            } else {
                if (first) {
                    append(plane, a, b, c, c, firstNormal);
                }
                if (second) {
                    append(plane, c, d, a, a, secondNormal);
                }
            }
        }
    }

    private boolean normal(float[] positions, int a, int b, int c, Vector3f result) {
        result.set(positions[b * 3] - positions[a * 3], positions[b * 3 + 1] - positions[a * 3 + 1], positions[b * 3 + 2] - positions[a * 3 + 2]);
        point.set(positions[c * 3] - positions[a * 3], positions[c * 3 + 1] - positions[a * 3 + 1], positions[c * 3 + 2] - positions[a * 3 + 2]);
        result.cross(point);
        float length = result.lengthSquared();
        if (!Float.isFinite(length) || length < 1.0e-14f) {
            return false;
        }
        result.mul(1f / (float) Math.sqrt(length));
        return true;
    }

    private void append(Plane plane, int a, int b, int c, int d, Vector3f normal) {
        int vertex = plane.quadCount * 4;
        plane.indices[vertex] = a;
        plane.indices[vertex + 1] = b;
        plane.indices[vertex + 2] = c;
        plane.indices[vertex + 3] = d;
        int offset = plane.quadCount * 3;
        plane.normals[offset] = normal.x;
        plane.normals[offset + 1] = normal.y;
        plane.normals[offset + 2] = normal.z;
        plane.quadCount++;
    }

    private boolean transform(Plane plane, Matrix4f root, int detail) {
        for (int vertex : plane.vertices[detail]) {
            int i = vertex * 3;
            point.set(plane.local[i], plane.local[i + 1], plane.local[i + 2]);
            root.transformPosition(point);
            if (!point.isFinite()) {
                return false;
            }
            plane.posed[i] = point.x;
            plane.posed[i + 1] = point.y;
            plane.posed[i + 2] = point.z;
        }
        for (int i = 0; i < plane.quadCount * 3; i += 3) {
            point.set(plane.normals[i], plane.normals[i + 1], plane.normals[i + 2]);
            normalRoot.transform(point).normalize();
            if (!point.isFinite()) {
                return false;
            }
            plane.posedNormals[i] = point.x;
            plane.posedNormals[i + 1] = point.y;
            plane.posedNormals[i + 2] = point.z;
        }
        return true;
    }

    void render(VertexConsumer buffer, boolean bothSides, int light, int overlay,
                float red, float green, float blue, float alpha) {
        fast = FastVertexWriter.begin(buffer);
        fastColor = FastVertexWriter.packColor(red, green, blue, alpha);
        for (Wing wing : wings) {
            for (Plane plane : wing.planes) {
                if (!plane.visible) {
                    continue;
                }
                for (int quad = 0; quad < plane.quadCount; quad++) {
                    int a = plane.indices[quad * 4];
                    int b = plane.indices[quad * 4 + 1];
                    int c = plane.indices[quad * 4 + 2];
                    int d = plane.indices[quad * 4 + 3];
                    point.set(plane.posedNormals[quad * 3], plane.posedNormals[quad * 3 + 1], plane.posedNormals[quad * 3 + 2]);
                    fastNormal = FastVertexWriter.packNormal(point.x, point.y, point.z);
                    emit(buffer, plane, a, light, overlay, red, green, blue, alpha, point);
                    emit(buffer, plane, b, light, overlay, red, green, blue, alpha, point);
                    emit(buffer, plane, c, light, overlay, red, green, blue, alpha, point);
                    emit(buffer, plane, d, light, overlay, red, green, blue, alpha, point);
                    if (bothSides) {
                        point.negate();
                        fastNormal = FastVertexWriter.packNormal(point.x, point.y, point.z);
                        emit(buffer, plane, a, light, overlay, red, green, blue, alpha, point);
                        if (c == d) {
                            emit(buffer, plane, c, light, overlay, red, green, blue, alpha, point);
                            emit(buffer, plane, b, light, overlay, red, green, blue, alpha, point);
                            emit(buffer, plane, b, light, overlay, red, green, blue, alpha, point);
                        } else {
                            emit(buffer, plane, d, light, overlay, red, green, blue, alpha, point);
                            emit(buffer, plane, c, light, overlay, red, green, blue, alpha, point);
                            emit(buffer, plane, b, light, overlay, red, green, blue, alpha, point);
                        }
                    }
                }
            }
        }
        if (fast) {
            FastVertexWriter.end();
        }
    }

    private void emit(VertexConsumer buffer, Plane plane, int vertex, int light, int overlay,
                      float red, float green, float blue, float alpha, Vector3f normal) {
        int offset = vertex * 3;
        float[] uvs = plane.data.uvs();
        if (fast) {
            FastVertexWriter.vertex(plane.posed[offset], plane.posed[offset + 1], plane.posed[offset + 2], fastColor,
                    uvs[vertex * 2], uvs[vertex * 2 + 1], overlay, light, fastNormal);
            return;
        }
        VertexWriter.writeVertex(buffer, plane.posed[offset], plane.posed[offset + 1], plane.posed[offset + 2],
                red, green, blue, alpha,
                uvs[vertex * 2], uvs[vertex * 2 + 1], overlay, light, normal.x, normal.y, normal.z);
    }

    private final class Wing {
        final MembraneDefinition.Wing data;
        final GeoBone[] bones;
        final Matrix4f[] skin;
        final List<Plane> planes = new ArrayList<>();

        Wing(MembraneDefinition.Wing data) {
            this.data = data;
            bones = new GeoBone[data.bones().length];
            skin = new Matrix4f[bones.length];
            for (int i = 0; i < bones.length; i++) {
                bones[i] = bone(data.bones()[i]);
                skin[i] = new Matrix4f();
            }
            for (MembraneDefinition.Plane plane : data.planes()) {
                planes.add(new Plane(plane, bones.length));
            }
        }
    }

    private final class Plane {
        final MembraneDefinition.Plane data;
        final GeoBone owner;
        final GeoBone source;
        final GeoBone crease;
        final Matrix4f correction = new Matrix4f();
        final Matrix4f creaseTransform = new Matrix4f();
        final Matrix4f[] skin;
        final int[][] shapes;
        final int[][] vertices;
        final int[] indices;
        final float[] local;
        final float[] normals;
        final float[] posed;
        final float[] posedNormals;
        int quadCount;
        boolean visible;

        Plane(MembraneDefinition.Plane data, int boneCount) {
            this.data = data;
            owner = bone(data.bone());
            source = data.source() == null ? null : bone(data.source().bone());
            crease = data.crease() == null ? null : bone(data.crease().bone());
            posed = new float[data.positions().length];
            local = new float[posed.length];
            int[] topology = topology(data.triangles());
            if (data.lodTriangles() != null) {
                shapes = new int[MembraneDetail.LEVELS][];
                for (int level = 0; level < shapes.length; level++) {
                    shapes[level] = pair(data.lodTriangles()[level]);
                }
            } else {
                shapes = crease == null ? MembraneDetail.shapes(topology, data.positions()) : new int[][]{topology, topology, topology};
            }
            vertices = new int[shapes.length][];
            for (int level = 0; level < shapes.length; level++) {
                vertices[level] = MembraneDetail.vertices(shapes[level], posed.length / 3);
            }
            int triangles = data.triangles().length;
            if (data.lodTriangles() != null) {
                for (int[] level : data.lodTriangles()) {
                    triangles = Math.max(triangles, level.length);
                }
            }
            indices = new int[triangles / 3 * 4];
            normals = new float[triangles];
            posedNormals = new float[normals.length];
            skin = new Matrix4f[boneCount];
            for (int i = 0; i < skin.length; i++) {
                skin[i] = new Matrix4f();
            }
            List<GeoCube> cubes = owner.getCubes();
            GeoCube cube;
            if (data.cubeIndex() >= 0) {
                MembraneDefinition.require(data.cubeIndex() < cubes.size(), "Missing source cube in " + data.bone());
                cube = cubes.get(data.cubeIndex());
            } else {
                List<GeoCube> candidates = cubes.stream().filter(MembraneMesh::flat).toList();
                MembraneDefinition.require(candidates.size() == 1, "Ambiguous source plane in " + data.bone());
                cube = candidates.get(0);
            }
            MembraneDefinition.require(flat(cube), "Source cube is not a plane in " + data.bone());
            if (data.cubeSize() != null) {
                MembraneDefinition.require(Math.abs(cube.size().x - data.cubeSize()[0]) < 0.01
                        && Math.abs(cube.size().y - data.cubeSize()[1]) < 0.01
                        && Math.abs(cube.size().z - data.cubeSize()[2]) < 0.01, "Source plane size changed in " + data.bone());
            }
            MembraneDefinition.require(replacedCubes.add(cube), "Source plane is bound more than once in " + data.bone());
        }
    }

    private static boolean flat(GeoCube cube) {
        return cube.size().x == 0 || cube.size().y == 0 || cube.size().z == 0;
    }

    private static long edge(int from, int to) {
        return ((long) from << 32) | (to & 0xFFFFFFFFL);
    }

    private static int[] pair(int[] triangles) {
        int count = triangles.length / 3;
        Map<Long, Integer> edges = new HashMap<>();
        for (int slot = 0; slot < count * 3; slot++) {
            edges.putIfAbsent(edge(triangles[slot], triangles[slot - slot % 3 + (slot % 3 + 1) % 3]), slot);
        }
        int[] across = new int[count * 3];
        int[] open = new int[count];
        for (int slot = 0; slot < count * 3; slot++) {
            int from = triangles[slot];
            int to = triangles[slot - slot % 3 + (slot % 3 + 1) % 3];
            across[slot] = -1;
            if (from == to || edges.get(edge(from, to)) != slot) {
                continue;
            }
            Integer other = edges.get(edge(to, from));
            if (other == null || other / 3 == slot / 3) {
                continue;
            }
            across[slot] = other;
            open[slot / 3]++;
        }
        boolean[] used = new boolean[count];
        int[] stack = new int[count * 3 + 1];
        int top = 0;
        for (int triangle = 0; triangle < count; triangle++) {
            if (open[triangle] == 1) {
                stack[top++] = triangle;
            }
        }
        int[] result = new int[count * 4];
        int length = 0;
        int scan = 0;
        while (true) {
            int triangle;
            if (top > 0) {
                triangle = stack[--top];
            } else {
                while (scan < count && (used[scan] || open[scan] == 0)) {
                    scan++;
                }
                if (scan == count) {
                    break;
                }
                triangle = scan;
            }
            if (used[triangle] || open[triangle] == 0) {
                continue;
            }
            int best = -1;
            for (int slot = triangle * 3; slot < triangle * 3 + 3; slot++) {
                int other = across[slot];
                if (other < 0 || used[other / 3]) {
                    continue;
                }
                if (best < 0 || open[other / 3] < open[across[best] / 3]) {
                    best = slot;
                }
            }
            if (best < 0) {
                open[triangle] = 0;
                continue;
            }
            int other = across[best];
            int neighbour = other / 3;
            int side = best % 3;
            result[length++] = triangles[triangle * 3 + (side + 1) % 3];
            result[length++] = triangles[triangle * 3 + (side + 2) % 3];
            result[length++] = triangles[triangle * 3 + side];
            result[length++] = triangles[neighbour * 3 + (other % 3 + 2) % 3];
            used[triangle] = true;
            used[neighbour] = true;
            for (int done : new int[]{triangle, neighbour}) {
                for (int slot = done * 3; slot < done * 3 + 3; slot++) {
                    int next = across[slot];
                    if (next < 0 || used[next / 3]) {
                        continue;
                    }
                    if (--open[next / 3] == 1) {
                        stack[top++] = next / 3;
                    }
                }
            }
        }
        for (int triangle = 0; triangle < count; triangle++) {
            if (!used[triangle]) {
                result[length++] = triangles[triangle * 3];
                result[length++] = triangles[triangle * 3 + 1];
                result[length++] = triangles[triangle * 3 + 2];
                result[length++] = triangles[triangle * 3 + 2];
            }
        }
        return java.util.Arrays.copyOf(result, length);
    }

    private static int[] topology(int[] triangles) {
        int[] result = new int[triangles.length / 3 * 4];
        int length = 0;
        for (int i = 0; i < triangles.length; i += 3) {
            int a = triangles[i];
            int b = triangles[i + 1];
            int c = triangles[i + 2];
            if (i + 5 < triangles.length && b == triangles[i + 3] && c == triangles[i + 5]
                    && a != b && b != c && c != a && triangles[i + 4] != a
                    && triangles[i + 4] != b && triangles[i + 4] != c) {
                result[length++] = b;
                result[length++] = triangles[i + 4];
                result[length++] = c;
                result[length++] = a;
                i += 3;
            } else {
                result[length++] = a;
                result[length++] = b;
                result[length++] = c;
                result[length++] = c;
            }
        }
        return java.util.Arrays.copyOf(result, length);
    }
}
