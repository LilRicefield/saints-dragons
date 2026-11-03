package com.leon.saintsdragons.client.renderer;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class FastVertexWriter {
    private static final int STRIDE = 36;
    private static final int CAPACITY = 1024;
    private static final MethodHandle TRY_OF;
    private static final MethodHandle PUSH;
    private static final Object FORMAT;
    private static final long START;
    private static boolean disabled;
    private static Object writer;
    private static long cursor;
    private static int count;

    static {
        MethodHandle tryOf = null;
        MethodHandle push = null;
        Object format = null;
        long start = 0;
        try {
            ClassLoader loader = FastVertexWriter.class.getClassLoader();
            Class<?> writerClass = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter", true, loader);
            Class<?> formatClass = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription", true, loader);
            Class<?> vertexClass = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.common.ModelVertex", true, loader);
            if (vertexClass.getField("STRIDE").getInt(null) == STRIDE) {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                MethodHandle findTryOf = lookup.findStatic(writerClass, "tryOf", MethodType.methodType(writerClass, VertexConsumer.class))
                        .asType(MethodType.methodType(Object.class, VertexConsumer.class));
                MethodHandle findPush = lookup.findVirtual(writerClass, "push", MethodType.methodType(void.class, MemoryStack.class, long.class, int.class, formatClass))
                        .asType(MethodType.methodType(void.class, Object.class, MemoryStack.class, long.class, int.class, Object.class));
                format = vertexClass.getField("FORMAT").get(null);
                start = MemoryUtil.nmemAllocChecked(CAPACITY * STRIDE);
                tryOf = findTryOf;
                push = findPush;
            }
        } catch (Throwable ignored) {
            tryOf = null;
            push = null;
        }
        TRY_OF = tryOf;
        PUSH = push;
        FORMAT = format;
        START = start;
    }

    private FastVertexWriter() {
    }

    public static boolean begin(VertexConsumer buffer) {
        if (TRY_OF == null || disabled) {
            return false;
        }
        try {
            writer = (Object) TRY_OF.invokeExact(buffer);
        } catch (Throwable error) {
            disable(error);
            return false;
        }
        cursor = START;
        count = 0;
        return writer != null;
    }

    public static void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, int normal) {
        long address = cursor;
        MemoryUtil.memPutFloat(address, x);
        MemoryUtil.memPutFloat(address + 4, y);
        MemoryUtil.memPutFloat(address + 8, z);
        MemoryUtil.memPutInt(address + 12, color);
        MemoryUtil.memPutFloat(address + 16, u);
        MemoryUtil.memPutFloat(address + 20, v);
        MemoryUtil.memPutInt(address + 24, overlay);
        MemoryUtil.memPutInt(address + 28, light);
        MemoryUtil.memPutInt(address + 32, normal);
        cursor = address + STRIDE;
        if (++count == CAPACITY) {
            flush();
        }
    }

    public static void end() {
        flush();
        writer = null;
    }

    public static int packColor(float red, float green, float blue, float alpha) {
        return ((int) (alpha * 255) & 255) << 24 | ((int) (blue * 255) & 255) << 16
                | ((int) (green * 255) & 255) << 8 | (int) (red * 255) & 255;
    }

    public static int packNormal(float x, float y, float z) {
        return ((int) (z * 127) & 255) << 16 | ((int) (y * 127) & 255) << 8 | (int) (x * 127) & 255;
    }

    private static void flush() {
        if (count == 0 || disabled) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PUSH.invokeExact(writer, stack, START, count, FORMAT);
        } catch (Throwable error) {
            disable(error);
        }
        cursor = START;
        count = 0;
    }

    private static void disable(Throwable error) {
        disabled = true;
        SaintsDragonsCommon.LOGGER.warn("Fast vertex writing failed; using the standard path", error);
    }
}
