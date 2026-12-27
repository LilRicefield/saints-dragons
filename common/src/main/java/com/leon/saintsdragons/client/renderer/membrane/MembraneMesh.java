package com.leon.saintsdragons.client.renderer.membrane;

import com.leon.saintsdragons.client.renderer.FastVertexWriter;
import com.leon.saintsdragons.client.renderer.PaintedFaces;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class MembraneMesh {
    private static final float FACE_LIMIT = 0.2f;
    private final BakedGeoModel model;
    private final Map<String, GeoBone> bones = new HashMap<>();
    private final Map<GeoBone, Matrix4f> current = new IdentityHashMap<>();
    private final Set<GeoBone> poseBones = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Wing> wings = new ArrayList<>();
    private final Set<GeoCube> replacedCubes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Vector3f point = new Vector3f();
    private final Vector3f sum = new Vector3f();
    private final Vector3f creasePoint = new Vector3f();
    private final Vector3f firstFace = new Vector3f();
    private final Vector3f secondFace = new Vector3f();
    private final Vector3f face = new Vector3f();
    private final PoseStack boneStack = new PoseStack();
    private boolean fast;
    private int fastColor;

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

    boolean isPainted(PaintedFaces faces) {
        for (GeoCube cube : replacedCubes) {
            if (faces.contains(cube)) {
                return true;
            }
        }
        return false;
    }

    boolean prepare(Matrix4f root, Matrix3f normalRoot, Vector4f eye) {
        for (GeoBone bone : model.topLevelBones()) {
            pose(boneStack, bone);
        }
        for (Matrix4f matrix : current.values()) {
            if (!matrix.isFinite()) {
                return false;
            }
        }
        if (!root.isFinite() || Math.abs(root.determinant()) < 1.0e-12f) {
            return false;
        }
        for (Wing wing : wings) {
            for (int i = 0; i < wing.skin.length; i++) {
                wing.skin[i].set(current.get(wing.bones[i])).mul(wing.data.inverseRest()[i]);
            }
            Arrays.fill(wing.shades, 0);
            for (Plane plane : wing.planes) {
                plane.visible = visible(plane.owner);
                if (!plane.visible) {
                    continue;
                }
                if (!deform(wing, plane) || !transform(plane, root)) {
                    return false;
                }
                shade(wing, plane);
            }
            for (Plane plane : wing.planes) {
                if (plane.visible) {
                    assemble(wing, plane, normalRoot, eye);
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

    private boolean deform(Wing wing, Plane plane) {
        MembraneDefinition.Plane data = plane.data;
        Matrix4f[] skin = wing.skin;
        if (data.source() != null) {
            Matrix4f correction = plane.correction.identity();
            int support = data.source().support();
            Matrix4f supportPose = current.get(wing.bones[support]);
            if (Math.abs(supportPose.determinant()) > 1.0e-8f) {
                correction.set(supportPose).invert();
                correction.mul(current.get(plane.source)).mul(data.source().inverseRest());
                correction.mulLocal(wing.data.rest()[support]);
            }
            skin = plane.skin;
            for (int i = 0; i < skin.length; i++) {
                skin[i].set(wing.skin[i]).mul(correction);
            }
        }
        if (data.crease() != null) {
            plane.creaseTransform.set(current.get(plane.crease)).mul(data.crease().inverseRest());
        }
        for (int vertex : plane.vertices) {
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
                skin[data.skinBones()[slot]].transformPosition(point);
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

    private boolean transform(Plane plane, Matrix4f root) {
        for (int vertex : plane.vertices) {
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
        return true;
    }

    private void shade(Wing wing, Plane plane) {
        for (int offset = 0; offset < plane.quads.length; offset += 4) {
            int a = plane.quads[offset];
            int b = plane.quads[offset + 1];
            int c = plane.quads[offset + 2];
            int d = plane.quads[offset + 3];
            cross(plane.local, a, b, c, firstFace).mul(plane.side);
            cross(plane.local, a, c, d, secondFace).mul(plane.side);
            face.set(firstFace).add(secondFace);
            add(wing.shades, plane.shades[a], face);
            add(wing.shades, plane.shades[b], firstFace);
            add(wing.shades, plane.shades[c], face);
            add(wing.shades, plane.shades[d], secondFace);
        }
    }

    private void assemble(Wing wing, Plane plane, Matrix3f normalRoot, Vector4f eye) {
        plane.quadCount = 0;
        for (int offset = 0; offset < plane.quads.length; offset += 4) {
            int a = plane.quads[offset];
            int b = plane.quads[offset + 1];
            int c = plane.quads[offset + 2];
            int d = plane.quads[offset + 3];
            cross(plane.local, a, b, c, firstFace);
            cross(plane.local, a, c, d, secondFace);
            boolean first = facing(plane.posed, a, b, c, eye);
            boolean second = c == d ? first : facing(plane.posed, a, c, d, eye);
            if (first == second) {
                append(wing, plane, a, b, c, d, face.set(firstFace).add(secondFace), first, normalRoot);
            } else {
                append(wing, plane, a, b, c, c, face.set(firstFace), first, normalRoot);
                append(wing, plane, a, c, d, d, face.set(secondFace), second, normalRoot);
            }
        }
    }

    private void append(Wing wing, Plane plane, int a, int b, int c, int d, Vector3f normal, boolean front, Matrix3f normalRoot) {
        float length = normal.length();
        if (!Float.isFinite(length) || length < 1.0e-9f) {
            return;
        }
        normal.mul((front ? 1 : -1) / length);
        int start = plane.quadCount * 4;
        plane.drawn[start] = a;
        plane.drawn[start + 1] = front ? b : c == d ? c : d;
        plane.drawn[start + 2] = front || c != d ? c : b;
        plane.drawn[start + 3] = front ? d : b;
        for (int corner = start; corner < start + 4; corner++) {
            int shade = plane.shades[plane.drawn[corner]];
            sum.set(wing.shades[shade], wing.shades[shade + 1], wing.shades[shade + 2]).mul(front ? plane.side : -plane.side);
            float size = sum.length();
            if (!(sum.dot(normal) > size * FACE_LIMIT)) {
                sum.set(normal);
            }
            normalRoot.transform(sum).normalize();
            plane.normals[corner * 3] = sum.x;
            plane.normals[corner * 3 + 1] = sum.y;
            plane.normals[corner * 3 + 2] = sum.z;
        }
        plane.quadCount++;
    }

    private static void add(float[] totals, int offset, Vector3f value) {
        totals[offset] += value.x;
        totals[offset + 1] += value.y;
        totals[offset + 2] += value.z;
    }

    private static Vector3f cross(float[] positions, int a, int b, int c, Vector3f result) {
        a *= 3;
        b *= 3;
        c *= 3;
        float abX = positions[b] - positions[a];
        float abY = positions[b + 1] - positions[a + 1];
        float abZ = positions[b + 2] - positions[a + 2];
        float acX = positions[c] - positions[a];
        float acY = positions[c + 1] - positions[a + 1];
        float acZ = positions[c + 2] - positions[a + 2];
        return result.set(abY * acZ - abZ * acY, abZ * acX - abX * acZ, abX * acY - abY * acX);
    }

    private boolean facing(float[] positions, int a, int b, int c, Vector4f eye) {
        cross(positions, a, b, c, point);
        float distance = point.x * positions[a * 3] + point.y * positions[a * 3 + 1] + point.z * positions[a * 3 + 2];
        return point.x * eye.x + point.y * eye.y + point.z * eye.z + distance * eye.w > 0;
    }

    static Vector4f eye(Matrix4f projection, Matrix4f modelView) {
        Matrix4f view = new Matrix4f(projection).mul(modelView);
        return new Vector4f(
                minor(view.m10(), view.m20(), view.m30(), view.m11(), view.m21(), view.m31(), view.m13(), view.m23(), view.m33()),
                -minor(view.m00(), view.m20(), view.m30(), view.m01(), view.m21(), view.m31(), view.m03(), view.m23(), view.m33()),
                minor(view.m00(), view.m10(), view.m30(), view.m01(), view.m11(), view.m31(), view.m03(), view.m13(), view.m33()),
                minor(view.m00(), view.m10(), view.m20(), view.m01(), view.m11(), view.m21(), view.m03(), view.m13(), view.m23()));
    }

    private static float minor(float a, float b, float c, float d, float e, float f, float g, float h, float i) {
        return a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
    }

    void render(VertexConsumer buffer, int light, int overlay,
                float red, float green, float blue, float alpha) {
        fast = FastVertexWriter.begin(buffer);
        fastColor = FastVertexWriter.packColor(red, green, blue, alpha);
        for (Wing wing : wings) {
            for (Plane plane : wing.planes) {
                if (!plane.visible) {
                    continue;
                }
                for (int corner = 0; corner < plane.quadCount * 4; corner++) {
                    emit(buffer, plane, corner, light, overlay, red, green, blue, alpha);
                }
            }
        }
        if (fast) {
            FastVertexWriter.end();
        }
    }

    private void emit(VertexConsumer buffer, Plane plane, int corner, int light, int overlay,
                      float red, float green, float blue, float alpha) {
        int vertex = plane.drawn[corner];
        int offset = vertex * 3;
        float[] uvs = plane.data.uvs();
        float normalX = plane.normals[corner * 3];
        float normalY = plane.normals[corner * 3 + 1];
        float normalZ = plane.normals[corner * 3 + 2];
        if (fast) {
            FastVertexWriter.vertex(plane.posed[offset], plane.posed[offset + 1], plane.posed[offset + 2], fastColor,
                    uvs[vertex * 2], uvs[vertex * 2 + 1], overlay, light, FastVertexWriter.packNormal(normalX, normalY, normalZ));
            return;
        }
        VertexWriter.writeVertex(buffer, plane.posed[offset], plane.posed[offset + 1], plane.posed[offset + 2],
                red, green, blue, alpha,
                uvs[vertex * 2], uvs[vertex * 2 + 1], overlay, light, normalX, normalY, normalZ);
    }

    private final class Wing {
        final MembraneDefinition.Wing data;
        final GeoBone[] bones;
        final Matrix4f[] skin;
        final List<Plane> planes = new ArrayList<>();
        final float[] shades;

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
            int count = 0;
            Vector3f upper = null;
            for (Plane plane : planes) {
                Vector3f facing = restFacing(plane);
                upper = upper == null ? facing : upper;
                plane.side = upper.dot(facing) < 0 ? -1 : 1;
                for (int vertex : plane.vertices) {
                    int shared = shared(plane, vertex);
                    plane.shades[vertex] = shared >= 0 ? shared : count++ * 3;
                }
            }
            shades = new float[count * 3];
        }

        private int shared(Plane plane, int vertex) {
            if (doubled(plane.data, vertex)) {
                return -1;
            }
            for (Plane other : planes) {
                if (other == plane) {
                    break;
                }
                for (int candidate : other.vertices) {
                    if (gap(plane.data, vertex, other.data, candidate) < 1 && samePull(plane.data, vertex, other.data, candidate) && !doubled(other.data, candidate)) {
                        return other.shades[candidate];
                    }
                }
            }
            return -1;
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
        final int[] quads;
        final int[] vertices;
        final int[] shades;
        final int[] drawn;
        final float[] local;
        final float[] posed;
        final float[] normals;
        float side;
        int quadCount;
        boolean visible;

        Plane(MembraneDefinition.Plane data, int boneCount) {
            this.data = data;
            owner = bone(data.bone());
            source = data.source() == null ? null : bone(data.source().bone());
            crease = data.crease() == null ? null : bone(data.crease().bone());
            quads = pair(data.triangles());
            vertices = Arrays.stream(quads).distinct().sorted().toArray();
            shades = new int[data.positions().length / 3];
            drawn = new int[quads.length * 2];
            local = new float[data.positions().length];
            posed = new float[local.length];
            normals = new float[drawn.length * 3];
            skin = new Matrix4f[data.source() == null ? 0 : boneCount];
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

    private static Vector3f restFacing(Plane plane) {
        Vector3f total = new Vector3f();
        Vector3f triangle = new Vector3f();
        float[] positions = plane.data.positions();
        for (int i = 0; i < plane.quads.length; i += 4) {
            total.add(cross(positions, plane.quads[i], plane.quads[i + 1], plane.quads[i + 2], triangle));
            total.add(cross(positions, plane.quads[i], plane.quads[i + 2], plane.quads[i + 3], triangle));
        }
        return total;
    }

    private static boolean doubled(MembraneDefinition.Plane plane, int vertex) {
        for (int other = 0; other < plane.positions().length / 3; other++) {
            if (other != vertex && gap(plane, vertex, plane, other) < 1.0e-4f) {
                return true;
            }
        }
        return false;
    }

    private static float gap(MembraneDefinition.Plane plane, int vertex, MembraneDefinition.Plane other, int candidate) {
        float x = plane.positions()[vertex * 3] - other.positions()[candidate * 3];
        float y = plane.positions()[vertex * 3 + 1] - other.positions()[candidate * 3 + 1];
        float z = plane.positions()[vertex * 3 + 2] - other.positions()[candidate * 3 + 2];
        return x * x + y * y + z * z;
    }

    private static boolean samePull(MembraneDefinition.Plane plane, int vertex, MembraneDefinition.Plane other, int candidate) {
        for (int slot = vertex * 4; slot < vertex * 4 + 4; slot++) {
            float rest = plane.skinWeights()[slot];
            for (int match = candidate * 4; match < candidate * 4 + 4; match++) {
                if (other.skinBones()[match] == plane.skinBones()[slot]) {
                    rest -= other.skinWeights()[match];
                }
            }
            if (Math.abs(rest) > 0.01f) {
                return false;
            }
        }
        return true;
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
        return Arrays.copyOf(result, length);
    }
}
