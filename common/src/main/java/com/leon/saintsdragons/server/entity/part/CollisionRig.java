package com.leon.saintsdragons.server.entity.part;

import com.google.gson.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.DoubleUnaryOperator;

public final class CollisionRig {
    public record Bone(String name, String parent, Vec3 pivot, Vec3 rotation, List<Vector3f[]> cubes) {}
    public record Clip(double length, boolean loop, boolean hold, List<Channel> channels) {}
    public record Channel(int bone, int component, Track track) {}
    private record Key(double time, DoubleUnaryOperator[] pre, DoubleUnaryOperator[] post, boolean smooth) {}

    public static final class Track {
        private final Key[] keys;
        private final float[] samples;
        private final double duration;
        private static final int SAMPLE_RATE = 40;
        private Track(Key[] keys) { this.keys = keys; this.samples = null; this.duration = keys[keys.length - 1].time; }
        private Track(float[] samples, double duration) { this.keys = null; this.samples = samples; this.duration = duration; }

        Track bake() {
            if (duration <= 0 || keys.length == 1) return this;
            float[] baked = new float[((int) Math.ceil(duration * SAMPLE_RATE) + 1) * 3];
            for (int i = 0; i < baked.length / 3; i++) {
                for (int axis = 0; axis < 3; axis++) baked[i * 3 + axis] = sample(Math.min(duration, i / (double) SAMPLE_RATE), axis);
            }
            return new Track(baked, duration);
        }

        float sample(double time, int axis) {
            if (samples != null) {
                double frame = Math.max(0, Math.min(time, duration)) * SAMPLE_RATE;
                int last = samples.length / 3 - 1, left = Math.min(last, (int) frame), right = Math.min(last, left + 1);
                return samples[left * 3 + axis] + (samples[right * 3 + axis] - samples[left * 3 + axis]) * (float) (frame - left);
            }
            if (keys.length == 1) return value(keys[0].post, time, axis);
            int low = 0, high = keys.length;
            while (low < high) {
                int middle = (low + high) >>> 1;
                if (keys[middle].time <= time) low = middle + 1; else high = middle;
            }
            int upper = low;
            if (upper == 0) return value(keys[0].pre, time, axis);
            if (upper == keys.length) return value(keys[upper - 1].post, time, axis);
            Key a = keys[upper - 1], b = keys[upper];
            float t = (float) ((time - a.time) / (b.time - a.time));
            float p1 = value(a.post, time, axis), p2 = value(b.pre, time, axis);
            if (!b.smooth && !a.smooth) return p1 + (p2 - p1) * t;
            float p0 = value(keys[Math.max(0, upper - 2)].post, time, axis);
            float p3 = value(keys[Math.min(keys.length - 1, upper + 1)].pre, time, axis);
            return 0.5F * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
                    + (-p0 + 3 * p1 - 3 * p2 + p3) * t * t * t);
        }

        private static float value(DoubleUnaryOperator[] expression, double time, int axis) {
            double result = expression[axis].applyAsDouble(time);
            if (!Double.isFinite(result)) throw new IllegalStateException("Non-finite collision animation value");
            return (float) result;
        }
    }

    private final List<Bone> bones;
    private final Map<String, Integer> indices;
    private final Map<String, Clip> clips;
    private final int[] parents;
    private final Vector3f[] pivots;

    private CollisionRig(List<Bone> bones, Map<String, Integer> indices, Map<String, Clip> clips) {
        this.bones = List.copyOf(bones);
        this.indices = Map.copyOf(indices);
        this.clips = Map.copyOf(clips);
        this.parents = new int[this.bones.size()];
        this.pivots = new Vector3f[this.bones.size()];
        for (int i = 0; i < parents.length; i++) {
            parents[i] = index(this.bones.get(i).parent);
            pivots[i] = this.bones.get(i).pivot.toVector3f();
        }
    }

    public List<Bone> bones() { return bones; }
    public Clip clip(String name) { return clips.get(name); }
    public int index(String name) { return indices.getOrDefault(name, -1); }

    public float[] restingPose() {
        float[] result = new float[bones.size() * 9];
        for (int i = 0; i < bones.size(); i++) {
            Vec3 rotation = bones.get(i).rotation;
            result[i * 9] = (float) rotation.x;
            result[i * 9 + 1] = (float) rotation.y;
            result[i * 9 + 2] = (float) rotation.z;
            Arrays.fill(result, i * 9 + 6, i * 9 + 9, 1.0F);
        }
        return result;
    }

    public void animate(float[] pose, String name, double seconds) {
        Clip clip = clips.get(name);
        if (clip == null) return;
        double time = Math.max(0, seconds);
        if (clip.length > 0) time = clip.loop ? time % clip.length : Math.min(time, clip.length);
        for (Channel channel : clip.channels) {
            Vec3 initial = bones.get(channel.bone).rotation;
            for (int axis = 0; axis < 3; axis++) {
                float value = channel.track.sample(time, axis);
                if (channel.component == 0) value += (float) (axis == 0 ? initial.x : axis == 1 ? initial.y : initial.z);
                pose[channel.bone * 9 + channel.component + axis] = value;
            }
        }
    }

    public void transforms(float[] pose, float bodyYaw, float scale, Matrix4f[] into) {
        boolean[] done = new boolean[bones.size()];
        Matrix4f root = new Matrix4f().scale(scale).rotateY((float) Math.toRadians(180.0F - bodyYaw));
        for (int i = 0; i < done.length; i++) transform(i, pose, root, into, done);
    }

    private Matrix4f transform(int i, float[] pose, Matrix4f root, Matrix4f[] into, boolean[] done) {
        if (done[i]) return into[i];
        int parent = parents[i];
        Matrix4f base = parent < 0 ? root : transform(parent, pose, root, into, done);
        Matrix4f transform = into[i] == null ? (into[i] = new Matrix4f(base)) : into[i].set(base);
        int o = i * 9;
        Vector3f pivot = pivots[i];
        transform.translate(-pose[o + 3] / 16, pose[o + 4] / 16, pose[o + 5] / 16)
                .translate(pivot).rotateZ(radians(pose[o + 2])).rotateY(radians(-pose[o + 1])).rotateX(radians(-pose[o]))
                .scale(pose[o + 6], pose[o + 7], pose[o + 8]).translate(-pivot.x, -pivot.y, -pivot.z);
        done[i] = true;
        return transform;
    }

    public AABB bounds(int[] boneIndices, Matrix4f[] transforms) {
        Vector3f p = new Vector3f();
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
        boolean found = false;
        for (int index : boneIndices) {
            if (index < 0 || index >= transforms.length) continue;
            Matrix4f transform = transforms[index];
            if (transform == null) continue;
            for (Vector3f[] cube : bones.get(index).cubes) {
                for (Vector3f corner : cube) {
                    transform.transformPosition(corner, p);
                    minX = Math.min(minX, p.x);
                    minY = Math.min(minY, p.y);
                    minZ = Math.min(minZ, p.z);
                    maxX = Math.max(maxX, p.x);
                    maxY = Math.max(maxY, p.y);
                    maxZ = Math.max(maxZ, p.z);
                    found = true;
                }
            }
        }
        return found ? new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(0.12D) : null;
    }

    public static CollisionRig load(String species, Set<String> requiredBones) {
        JsonArray sourceBones = read("geo/entity/" + species + "/" + species + ".geo.json")
                .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
        Map<String, JsonObject> definitions = new LinkedHashMap<>();
        for (JsonElement element : sourceBones) {
            JsonObject bone = element.getAsJsonObject();
            definitions.put(bone.get("name").getAsString(), bone);
        }
        Set<String> included = new HashSet<>();
        for (String name : requiredBones) {
            for (String cursor = name; cursor != null && included.add(cursor);) {
                JsonObject bone = definitions.get(cursor);
                if (bone == null) throw new IllegalStateException("Missing collision bone: " + cursor);
                cursor = bone.has("parent") ? bone.get("parent").getAsString() : null;
            }
        }
        List<Bone> bones = new ArrayList<>();
        Map<String, Integer> indices = new HashMap<>();
        for (var entry : definitions.entrySet()) {
            if (!included.contains(entry.getKey())) continue;
            JsonObject bone = entry.getValue();
            List<Vector3f[]> cubes = new ArrayList<>();
            if (requiredBones.contains(entry.getKey()) && bone.has("cubes")) {
                for (JsonElement element : bone.getAsJsonArray("cubes")) {
                    JsonObject cube = element.getAsJsonObject();
                    Vec3 size = vector(cube.get("size"), Vec3.ZERO);
                    if (size.x <= 0 || size.y <= 0 || size.z <= 0) continue;
                    Vec3 origin = vector(cube.get("origin"), Vec3.ZERO);
                    Vec3 pivot = vector(cube.get("pivot"), Vec3.ZERO).multiply(-1.0 / 16, 1.0 / 16, 1.0 / 16);
                    Vec3 rotation = vector(cube.get("rotation"), Vec3.ZERO);
                    double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() / 16
                            : bone.has("inflate") ? bone.get("inflate").getAsDouble() / 16 : 0;
                    Matrix4f transform = new Matrix4f().translate(pivot.toVector3f()).rotateZ(radians(rotation.z))
                            .rotateY(radians(-rotation.y)).rotateX(radians(-rotation.x)).translate(pivot.scale(-1).toVector3f());
                    Vector3f[] corners = new Vector3f[8];
                    for (int c = 0; c < 8; c++) {
                        float x = (float) (-(origin.x + size.x) / 16 + ((c & 1) == 0 ? -inflate : size.x / 16 + inflate));
                        float y = (float) (origin.y / 16 + ((c & 2) == 0 ? -inflate : size.y / 16 + inflate));
                        float z = (float) (origin.z / 16 + ((c & 4) == 0 ? -inflate : size.z / 16 + inflate));
                        corners[c] = transform.transformPosition(new Vector3f(x, y, z));
                    }
                    cubes.add(corners);
                }
            }
            indices.put(entry.getKey(), bones.size());
            bones.add(new Bone(entry.getKey(), bone.has("parent") ? bone.get("parent").getAsString() : "",
                    vector(bone.get("pivot"), Vec3.ZERO).multiply(-1.0 / 16, 1.0 / 16, 1.0 / 16),
                    vector(bone.get("rotation"), Vec3.ZERO), List.copyOf(cubes)));
        }
        Map<String, Clip> clips = new HashMap<>();
        for (var entry : read("animations/entity/" + species + "/" + species + ".animation.json").getAsJsonObject("animations").entrySet()) {
            JsonObject animation = entry.getValue().getAsJsonObject();
            List<Channel> channels = new ArrayList<>();
            double length = animation.has("animation_length") ? animation.get("animation_length").getAsDouble() : 0;
            if (animation.has("bones")) for (var bone : animation.getAsJsonObject("bones").entrySet()) {
                Integer index = indices.get(bone.getKey());
                if (index == null) continue;
                JsonObject values = bone.getValue().getAsJsonObject();
                String[] components = {"rotation", "position", "scale"};
                for (int c = 0; c < 3; c++) if (values.has(components[c])) {
                    Track track = track(values.get(components[c]));
                    length = Math.max(length, track.duration);
                    channels.add(new Channel(index, c * 3, track.bake()));
                }
            }
            String loop = animation.has("loop") ? animation.get("loop").getAsString() : "false";
            clips.put(entry.getKey().replace("animation." + species + ".", ""), new Clip(length,
                    loop.equals("true"), loop.equals("hold_on_last_frame"), List.copyOf(channels)));
        }
        return new CollisionRig(bones, indices, clips);
    }

    private static Track track(JsonElement value) {
        if (!value.isJsonObject() || value.getAsJsonObject().has("vector")) return new Track(new Key[]{key(0, value)});
        List<Key> keys = new ArrayList<>();
        for (var entry : value.getAsJsonObject().entrySet()) keys.add(key(Double.parseDouble(entry.getKey()), entry.getValue()));
        keys.sort(Comparator.comparingDouble(Key::time));
        if (keys.isEmpty()) throw new IllegalArgumentException("Empty collision animation track");
        return new Track(keys.toArray(Key[]::new));
    }

    private static Key key(double time, JsonElement value) {
        JsonObject object = value.isJsonObject() ? value.getAsJsonObject() : null;
        JsonElement pre = object != null && object.has("pre") ? object.get("pre")
                : object != null && object.has("post") ? object.get("post") : value;
        JsonElement post = object != null && object.has("post") ? object.get("post") : pre;
        return new Key(time, expressions(pre), expressions(post), object != null && object.has("lerp_mode")
                && object.get("lerp_mode").getAsString().equals("catmullrom"));
    }

    private static DoubleUnaryOperator[] expressions(JsonElement element) {
        if (element.isJsonObject()) element = element.getAsJsonObject().get("vector");
        DoubleUnaryOperator[] result = new DoubleUnaryOperator[3];
        for (int i = 0; i < 3; i++) result[i] = CollisionExpression.compile(
                (element.isJsonArray() ? element.getAsJsonArray().get(i) : element).getAsString());
        return result;
    }

    private static Vec3 vector(JsonElement element, Vec3 fallback) {
        if (element == null) return fallback;
        JsonArray array = element.getAsJsonArray();
        return new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }

    public static float intersect(Vector3f[] cube, Vector3f origin, Vector3f direction, float limit) {
        float near = 0.0F, far = limit;
        for (int axis = 0; axis < 3; axis++) {
            Vector3f edge = new Vector3f(cube[1 << axis]).sub(cube[0]);
            float length = edge.lengthSquared();
            if (length < 1.0E-8F) return -1.0F;
            float start = new Vector3f(origin).sub(cube[0]).dot(edge) / length;
            float speed = direction.dot(edge) / length;
            if (Math.abs(speed) < 1.0E-8F) {
                if (start < 0.0F || start > 1.0F) return -1.0F;
                continue;
            }
            float enter = -start / speed, exit = (1.0F - start) / speed;
            near = Math.max(near, Math.min(enter, exit));
            far = Math.min(far, Math.max(enter, exit));
            if (near > far) return -1.0F;
        }
        return near;
    }

    public static Vector3f closest(Vector3f[] cube, Vector3f point) {
        Vector3f result = new Vector3f(cube[0]);
        for (int axis = 0; axis < 3; axis++) {
            Vector3f edge = new Vector3f(cube[1 << axis]).sub(cube[0]);
            float length = edge.lengthSquared();
            if (length < 1.0E-8F) continue;
            float along = new Vector3f(point).sub(cube[0]).dot(edge) / length;
            result.add(edge.mul(Math.max(0.0F, Math.min(1.0F, along))));
        }
        return result;
    }

    private static float radians(double degrees) { return (float) Math.toRadians(degrees); }

    private static JsonObject read(String path) {
        String resource = "/assets/saintsdragons/" + path;
        try (var stream = CollisionRig.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IllegalStateException("Missing collision resource " + resource);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read collision resource " + resource, exception);
        }
    }
}
