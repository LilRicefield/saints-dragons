package com.leon.saintsdragons.client.renderer;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class PaintedFaces {
    private static final float PIXEL_EDGE = 0.001F;
    private final Set<GeoBone> bones = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<GeoCube, GeoCube> cubes = new IdentityHashMap<>();

    private PaintedFaces(BakedGeoModel model, Predicate<String> drawnBones, Predicate<GeoQuad> painted) {
        for (GeoBone bone : model.topLevelBones()) {
            collect(bone, drawnBones, painted);
        }
    }

    public static PaintedFaces of(BakedGeoModel model, Predicate<String> drawnBones,
                                  ResourceProvider resources, ResourceLocation texture) {
        try {
            Resource resource = resources.getResourceOrThrow(texture);
            if (resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).isEmpty()) {
                try (InputStream stream = resource.open(); NativeImage image = NativeImage.read(stream)) {
                    return new PaintedFaces(model, drawnBones, quad -> isPainted(quad, image));
                }
            }
        } catch (IOException | RuntimeException exception) {
            SaintsDragonsCommon.LOGGER.warn("Unable to read {}; drawing every face", texture, exception);
        }
        return new PaintedFaces(model, drawnBones, quad -> true);
    }

    public boolean isEmpty() {
        return cubes.isEmpty();
    }

    public boolean contains(GeoCube cube) {
        return cubes.containsKey(cube);
    }

    boolean reaches(GeoBone bone) {
        return bones.contains(bone);
    }

    @Nullable
    GeoCube trim(GeoCube cube) {
        return cubes.get(cube);
    }

    private boolean collect(GeoBone bone, Predicate<String> drawnBones, Predicate<GeoQuad> painted) {
        boolean reached = false;
        if (drawnBones.test(bone.getName())) {
            for (GeoCube cube : bone.getCubes()) {
                GeoQuad[] quads = Arrays.stream(cube.quads())
                        .filter(quad -> quad != null && painted.test(quad))
                        .toArray(GeoQuad[]::new);
                if (quads.length > 0) {
                    cubes.put(cube, new GeoCube(quads, cube.pivot(), cube.rotation(), cube.size(), cube.inflate(), cube.mirror()));
                    reached = true;
                }
            }
        }
        for (GeoBone child : bone.getChildBones()) {
            reached |= collect(child, drawnBones, painted);
        }
        if (reached) {
            bones.add(bone);
        }
        return reached;
    }

    private static boolean isPainted(GeoQuad quad, NativeImage texture) {
        float minU = Float.POSITIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY;
        float maxU = Float.NEGATIVE_INFINITY;
        float maxV = Float.NEGATIVE_INFINITY;
        for (GeoVertex vertex : quad.vertices()) {
            minU = Math.min(minU, vertex.texU());
            minV = Math.min(minV, vertex.texV());
            maxU = Math.max(maxU, vertex.texU());
            maxV = Math.max(maxV, vertex.texV());
        }
        int width = texture.getWidth();
        int height = texture.getHeight();
        int left = Mth.floor(minU * width + PIXEL_EDGE);
        int top = Mth.floor(minV * height + PIXEL_EDGE);
        int right = Math.max(left + 1, Mth.ceil(maxU * width - PIXEL_EDGE));
        int bottom = Math.max(top + 1, Mth.ceil(maxV * height - PIXEL_EDGE));
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (texture.getPixelRGBA(Math.floorMod(x, width), Math.floorMod(y, height)) >>> 24 != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
