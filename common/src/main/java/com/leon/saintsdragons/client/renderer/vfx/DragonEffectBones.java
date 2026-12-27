package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class DragonEffectBones {
    private final List<String> names;
    private final Map<BakedGeoModel, EffectBone[]> bonesByModel = new IdentityHashMap<>();
    private final Map<GeoBone, EffectBone> effectBones = new IdentityHashMap<>();
    private final Matrix4f inverseRoot = new Matrix4f();
    private EffectBone[] bones;
    private long pass;
    private float scale;

    public DragonEffectBones(String... names) {
        this.names = List.of(names);
        this.bones = new EffectBone[names.length];
    }

    public void begin(BakedGeoModel model, Matrix4f root, float scale) {
        pass++;
        bones = bonesByModel.computeIfAbsent(model, this::find);
        inverseRoot.set(root).invert();
        this.scale = scale;
    }

    public void capture(GeoBone bone, Matrix4f pose) {
        EffectBone effectBone = effectBones.get(bone);
        if (effectBone == null) return;
        inverseRoot.mul(pose, effectBone.transform);
        if (scale != 1.0F) effectBone.transform.scaleLocal(scale);
        effectBone.pass = pass;
    }

    int size() {
        return names.size();
    }

    @Nullable
    EffectBone posed(int index) {
        EffectBone bone = bones[index];
        return bone == null || bone.pass != pass || bone.bone.isHidden() ? null : bone;
    }

    int parent(int index) {
        return bones[index] == null ? index : bones[index].parent;
    }

    private EffectBone[] find(BakedGeoModel model) {
        EffectBone[] found = new EffectBone[names.size()];
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < found.length; i++) {
            GeoBone bone = model.getBone(names.get(i)).orElse(null);
            if (bone == null) {
                missing.add(names.get(i));
                continue;
            }
            int parent = bone.getParent() == null ? -1 : names.indexOf(bone.getParent().getName());
            found[i] = new EffectBone(bone, parent < 0 ? i : parent);
            effectBones.put(bone, found[i]);
        }
        if (!missing.isEmpty()) {
            SaintsDragonsCommon.LOGGER.warn("Dragon effect can't find these bones on its model: {}", missing);
        }
        return found;
    }

    static final class EffectBone {
        final Matrix4f transform = new Matrix4f();
        final List<DragonBoneSurfaceSampler.Face> surfaces;
        final DragonBoneSurfaceSampler.Capsule capsule;
        private final GeoBone bone;
        private final int parent;
        private long pass;

        private EffectBone(GeoBone bone, int parent) {
            this.bone = bone;
            this.parent = parent;
            this.surfaces = DragonBoneSurfaceSampler.surfaces(bone);
            this.capsule = DragonBoneSurfaceSampler.capsule(bone);
        }
    }
}
