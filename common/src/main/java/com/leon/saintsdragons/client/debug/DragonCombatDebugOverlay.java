package com.leon.saintsdragons.client.debug;

import com.leon.saintsdragons.common.network.MessageDragonCombatDebug;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DragonCombatDebugOverlay {
    private static MessageDragonCombatDebug snapshot;
    private static ClientLevel level;

    private DragonCombatDebugOverlay() {}

    public static void apply(MessageDragonCombatDebug message) {
        if (message.entityId() < 0 || !DragonDebugClient.allowed()) {
            clear();
            return;
        }
        snapshot = message;
        level = Minecraft.getInstance().level;
    }

    public static void clear() {
        snapshot = null;
        level = null;
    }

    public static void renderHud(GuiGraphics graphics, int screenWidth) {
        var mc = Minecraft.getInstance();
        if (snapshot == null || mc.level != level || mc.options.hideGui) return;
        var lines = new String[]{"Dragon #" + snapshot.entityId() + " combat", "Target: " + snapshot.target(),
                "Intent: " + snapshot.intent(), "Ability: " + snapshot.ability(), "Last result: " + snapshot.result()};
        int width = Math.min(screenWidth - 12, 310);
        graphics.fill(6, 6, 6 + width, 14 + 10 * lines.length, 0xB0101218);
        for (int i = 0; i < lines.length; i++) {
            graphics.drawString(mc.font, mc.font.plainSubstrByWidth(lines[i], Math.max(1, width - 8)),
                    10, 10 + 10 * i, 0xFFFFFFFF, true);
        }
    }

    public static void renderMarkers(PoseStack stack, Vec3 camera) {
        if (snapshot == null || level != Minecraft.getInstance().level || snapshot.preferred() == null && snapshot.accepted() == null) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        stack.pushPose();
        stack.translate(-camera.x, -camera.y, -camera.z);
        marker(stack, lines, snapshot.preferred(), 0.55, 1.0F, 0.65F, 0.1F);
        marker(stack, lines, snapshot.accepted(), 0.35, 0.15F, 1.0F, 0.3F);
        stack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void marker(PoseStack stack, VertexConsumer lines, Vec3 point, double radius,
                               float red, float green, float blue) {
        if (point != null) LevelRenderer.renderLineBox(stack, lines, new AABB(point, point).inflate(radius),
                red, green, blue, 1.0F);
    }
}
