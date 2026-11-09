package com.leon.saintsdragons.client.renderer.membrane;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

record MembraneDefinition(List<Wing> wings) {
    record Wing(String[] bones, Matrix4f[] rest, Matrix4f[] inverseRest, List<Plane> planes) {}

    record Control(String bone, Matrix4f inverseRest, int support, float[] weights) {}

    record Plane(String bone, int cubeIndex, float[] cubeSize, float[] positions, float[] uvs,
                 int[] triangles, int[][] lodTriangles, int[] skinBones, float[] skinWeights, float[] skinPoints,
                 Control source, Control crease) {}

    static MembraneDefinition read(JsonObject json) {
        require("saints_membrane".equals(json.get("format").getAsString()), "Unknown membrane format");
        require(json.get("version").getAsInt() == 3, "Expected membrane version 3");
        require(json.get("units_per_block").getAsFloat() == 16, "Expected 16 model units per block");
        require(!json.has("panels") || json.getAsJsonArray("panels").isEmpty(),
                "This renderer requires connected-wing exports");
        require(!json.has("texture_resource") || json.get("texture_resource").getAsString().isEmpty(),
                "Connected wings must use the entity texture");
        List<Wing> wings = new ArrayList<>();
        int totalVertices = 0;
        for (JsonElement element : json.getAsJsonArray("connected_wings")) {
            JsonObject wing = element.getAsJsonObject();
            if (wing.has("visible") && !wing.get("visible").getAsBoolean()) {
                continue;
            }
            require("blockbench_model".equals(wing.get("coordinates").getAsString()), "Invalid wing coordinates");
            JsonArray names = wing.getAsJsonArray("bones");
            JsonArray matrices = wing.getAsJsonArray("rest_matrices");
            require(names.size() > 0 && names.size() <= 256 && names.size() == matrices.size(), "Invalid bone palette");
            String[] bones = new String[names.size()];
            Matrix4f[] rest = new Matrix4f[bones.length];
            Matrix4f[] inverseRest = new Matrix4f[bones.length];
            for (int i = 0; i < bones.length; i++) {
                bones[i] = names.get(i).getAsString();
                rest[i] = matrix(matrices.get(i));
                inverseRest[i] = new Matrix4f(rest[i]).invert();
            }
            List<Plane> planes = new ArrayList<>();
            for (JsonElement planeElement : wing.getAsJsonArray("planes")) {
                JsonObject plane = planeElement.getAsJsonObject();
                float[] positions = floats(plane.get("positions"), -1);
                int vertices = positions.length / 3;
                totalVertices += vertices;
                require(vertices >= 3 && positions.length % 3 == 0 && totalVertices <= 100_000, "Invalid vertex count");
                float[] uvs = floats(plane.get("uvs"), vertices * 2);
                int[] triangles = triangles(plane.getAsJsonArray("triangles"), vertices);
                int[][] lodTriangles = null;
                if (present(plane, "lod_triangles")) {
                    JsonArray levels = plane.getAsJsonArray("lod_triangles");
                    require(levels.size() == MembraneDetail.LEVELS, "Expected three membrane LOD levels");
                    lodTriangles = new int[levels.size()][];
                    for (int level = 0; level < levels.size(); level++) {
                        lodTriangles[level] = triangles(levels.get(level).getAsJsonArray(), vertices);
                    }
                    require(java.util.Arrays.equals(triangles, lodTriangles[0]), "First membrane LOD must match triangles");
                }
                int[] skinBones = integers(plane.getAsJsonArray("skin_bones"));
                require(skinBones.length == vertices * 4, "Invalid skin bone count");
                float[] weights = floats(plane.get("skin_weights"), vertices * 4);
                for (int v = 0; v < vertices; v++) {
                    float sum = 0;
                    for (int slot = v * 4; slot < v * 4 + 4; slot++) {
                        require(skinBones[slot] >= -1 && skinBones[slot] < bones.length, "Invalid skin bone index");
                        require(weights[slot] >= 0 && (skinBones[slot] >= 0 || weights[slot] == 0), "Invalid skin weight");
                        sum += weights[slot];
                    }
                    require(Math.abs(sum - 1) < 0.01f, "Skin weights must sum to one");
                    for (int slot = v * 4; slot < v * 4 + 4; slot++) {
                        weights[slot] /= sum;
                    }
                }
                float[] points = present(plane, "skin_points") ? floats(plane.get("skin_points"), vertices * 12) : null;
                Control source = control(plane, "source_motion", vertices, bones.length);
                Control crease = control(plane, "crease", vertices, bones.length);
                int cubeIndex = plane.has("cube_index") ? plane.get("cube_index").getAsInt() : -1;
                float[] cubeSize = present(plane, "cube_size") ? floats(plane.get("cube_size"), 3) : null;
                require(cubeIndex >= -1, "Invalid source cube index");
                planes.add(new Plane(plane.get("bone").getAsString(), cubeIndex, cubeSize, positions, uvs,
                        triangles, lodTriangles, skinBones, weights, points, source, crease));
            }
            wings.add(new Wing(bones, rest, inverseRest, List.copyOf(planes)));
        }
        return new MembraneDefinition(List.copyOf(wings));
    }

    private static Control control(JsonObject plane, String name, int vertices, int bones) {
        if (!present(plane, name)) {
            return null;
        }
        JsonObject control = plane.getAsJsonObject(name);
        boolean source = name.equals("source_motion");
        int support = source ? control.get("support_bone").getAsInt() : -1;
        require(!source || support >= 0 && support < bones, "Invalid source support bone");
        float[] weights = source ? null : floats(control.get("vertex_weights"), vertices);
        if (weights != null) {
            for (float weight : weights) {
                require(weight >= 0 && weight <= 1, "Invalid crease weight");
            }
        }
        return new Control(control.get("bone").getAsString(), matrix(control.get("rest_matrix")).invert(), support, weights);
    }

    private static Matrix4f matrix(JsonElement element) {
        Matrix4f matrix = new Matrix4f().set(floats(element, 16));
        require(Math.abs(matrix.determinant()) > 1.0e-8f && matrix.isAffine(), "Invalid bind matrix");
        return matrix;
    }

    private static boolean present(JsonObject object, String name) {
        return object.has(name) && !object.get(name).isJsonNull();
    }

    private static float[] floats(JsonElement element, int count) {
        JsonArray array = element.getAsJsonArray();
        require(array.size() <= 1_200_000 && (count < 0 || array.size() == count), "Invalid numeric array length");
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = array.get(i).getAsFloat();
            require(Float.isFinite(result[i]), "Non-finite membrane value");
        }
        return result;
    }

    private static int[] integers(JsonArray array) {
        require(array.size() <= 1_200_000, "Invalid index array length");
        int[] result = new int[array.size()];
        for (int i = 0; i < result.length; i++) {
            double value = array.get(i).getAsDouble();
            require(value == (int) value, "Expected integer index");
            result[i] = (int) value;
        }
        return result;
    }

    private static int[] triangles(JsonArray array, int vertices) {
        int[] result = integers(array);
        require(result.length > 0 && result.length % 3 == 0, "Invalid triangle count");
        for (int index : result) {
            require(index >= 0 && index < vertices, "Triangle index outside vertex array");
        }
        return result;
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
