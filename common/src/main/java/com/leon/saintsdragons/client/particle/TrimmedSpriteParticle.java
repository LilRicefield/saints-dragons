package com.leon.saintsdragons.client.particle;

import com.google.common.collect.MapMaker;
import com.leon.saintsdragons.util.version.VertexWriter;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

abstract class TrimmedSpriteParticle extends TextureSheetParticle {
    private static final Map<TextureAtlasSprite, Art> ART = new MapMaker().weakKeys().makeMap();

    private record Art(float left, float top, float right, float bottom) {}

    TrimmedSpriteParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        Art art = ART.computeIfAbsent(sprite, TrimmedSpriteParticle::measure);
        if (art.right <= art.left) return;
        Quaternionf rotation = new Quaternionf(camera.rotation()).rotateZ(Mth.lerp(partialTicks, oRoll, roll));
        float size = getQuadSize(partialTicks);
        Vector3f across = new Vector3f(-2 * size, 0, 0).rotate(rotation);
        Vector3f down = new Vector3f(0, -2 * size, 0).rotate(rotation);
        Vec3 eye = camera.getPosition();
        Vector3f corner = new Vector3f((float) (Mth.lerp(partialTicks, xo, x) - eye.x),
                (float) (Mth.lerp(partialTicks, yo, y) - eye.y), (float) (Mth.lerp(partialTicks, zo, z) - eye.z))
                .fma(-0.5F, across).fma(-0.5F, down);
        VertexWriter vertices = VertexWriter.of(buffer);
        int light = getLightColor(partialTicks);
        vertex(vertices, corner, across, down, art.right, art.bottom, light);
        vertex(vertices, corner, across, down, art.right, art.top, light);
        vertex(vertices, corner, across, down, art.left, art.top, light);
        vertex(vertices, corner, across, down, art.left, art.bottom, light);
    }

    private void vertex(VertexWriter vertices, Vector3f corner, Vector3f across, Vector3f down,
                        float u, float v, int light) {
        vertices.vertex(corner.x + across.x * u + down.x * v, corner.y + across.y * u + down.y * v,
                        corner.z + across.z * u + down.z * v)
                .uv(Mth.lerp(u, getU0(), getU1()), Mth.lerp(v, getV0(), getV1()))
                .color(rCol, gCol, bCol, alpha).light(light).end();
    }

    private static Art measure(TextureAtlasSprite sprite) {
        SpriteContents contents = sprite.contents();
        int width = contents.width();
        int height = contents.height();
        int left = width;
        int top = height;
        int right = 0;
        int bottom = 0;
        for (int frame : contents.getUniqueFrames().toArray()) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (contents.isTransparent(frame, x, y)) continue;
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x + 1);
                    bottom = Math.max(bottom, y + 1);
                }
            }
        }
        return new Art((float) left / width, (float) top / height, (float) right / width, (float) bottom / height);
    }
}
