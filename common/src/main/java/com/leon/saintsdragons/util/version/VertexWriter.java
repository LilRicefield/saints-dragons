package com.leon.saintsdragons.util.version;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class VertexWriter {
    private final VertexConsumer consumer;

    private VertexWriter(VertexConsumer consumer) {
        this.consumer = consumer;
    }

    public static VertexWriter of(VertexConsumer consumer) {
        return new VertexWriter(consumer);
    }

    /** Preserve the consumer's bulk write for already transformed mesh vertices. */
    public static void writeVertex(VertexConsumer consumer, float x, float y, float z,
                                   float red, float green, float blue, float alpha, float u, float v,
                                   int overlay, int light, float normalX, float normalY, float normalZ) {
        consumer.vertex(x, y, z, red, green, blue, alpha, u, v, overlay, light, normalX, normalY, normalZ);
    }

    public VertexWriter vertex(Matrix4f pose, float x, float y, float z) {
        consumer.vertex(pose, x, y, z);
        return this;
    }

    public VertexWriter vertex(double x, double y, double z) {
        consumer.vertex(x, y, z);
        return this;
    }

    public VertexWriter color(float red, float green, float blue, float alpha) {
        consumer.color(red, green, blue, alpha);
        return this;
    }

    public VertexWriter color(int red, int green, int blue, int alpha) {
        consumer.color(red, green, blue, alpha);
        return this;
    }

    public VertexWriter uv(float u, float v) {
        consumer.uv(u, v);
        return this;
    }

    public VertexWriter overlay(int overlay) {
        consumer.overlayCoords(overlay);
        return this;
    }

    public VertexWriter light(int light) {
        consumer.uv2(light);
        return this;
    }

    public VertexWriter normal(Matrix3f matrix, float x, float y, float z) {
        consumer.normal(matrix, x, y, z);
        return this;
    }

    public VertexWriter normal(float x, float y, float z) {
        consumer.normal(x, y, z);
        return this;
    }

    public void end() {
        consumer.endVertex();
    }
}
