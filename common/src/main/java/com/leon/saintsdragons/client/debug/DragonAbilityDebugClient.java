package com.leon.saintsdragons.client.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class DragonAbilityDebugClient {
    private static final List<Entry> ACTIVE_BOXES = new ArrayList<>();

    private DragonAbilityDebugClient() {
    }

    public static void clear() { ACTIVE_BOXES.clear(); }

    public static void addBox(AABB box, int colorRgb, int lifetimeTicks) {
        if (lifetimeTicks <= 0) {
            clear();
            return;
        }
        float red = ((colorRgb >> 16) & 0xFF) / 255.0F;
        float green = ((colorRgb >> 8) & 0xFF) / 255.0F;
        float blue = (colorRgb & 0xFF) / 255.0F;
        ACTIVE_BOXES.add(new Entry(box, red, green, blue, Math.max(1, lifetimeTicks)));
    }

    public static void render(PoseStack stack, Vec3 camera) {
        if (ACTIVE_BOXES.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        stack.pushPose();
        stack.translate(-camera.x, -camera.y, -camera.z);
        for (Entry box : ACTIVE_BOXES) {
            LevelRenderer.renderLineBox(stack, lines, box.box, box.red, box.green, box.blue, 1.0F);
        }
        stack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    public static void tick() {
        if (ACTIVE_BOXES.isEmpty()) {
            return;
        }

        Iterator<Entry> iterator = ACTIVE_BOXES.iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            entry.ticksRemaining--;
            if (entry.ticksRemaining <= 0) {
                iterator.remove();
            }
        }
    }

    private static final class Entry {
        private final AABB box;
        private final float red;
        private final float green;
        private final float blue;
        private int ticksRemaining;

        private Entry(AABB box, float red, float green, float blue, int ticksRemaining) {
            this.box = box;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.ticksRemaining = ticksRemaining;
        }
    }
}
