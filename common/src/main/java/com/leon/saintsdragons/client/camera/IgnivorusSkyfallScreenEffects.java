package com.leon.saintsdragons.client.camera;

import com.leon.saintsdragons.server.entity.ability.abilities.ignivorus.IgnivorusSkyfallAbility;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class IgnivorusSkyfallScreenEffects {
    private static final int FLASH_DURATION_TICKS = 5;
    private static final int AFTERGLOW_DURATION_TICKS = 20;
    private static final float DISTANCE_FALLOFF = 80.0F;
    private static final List<Flash> flashes = new ArrayList<>();
    private static ClientLevel flashLevel;
    private static final List<Ignivorus> dragons = new ArrayList<>();
    private static ClientLevel dragonLevel;
    private static long dragonScanTick;

    private IgnivorusSkyfallScreenEffects() {}

    public static void receiveFlash(float distance) {
        ClientLevel level = Minecraft.getInstance().level;
        updateFlashLevel(level);
        if (level != null) {
            flashes.add(new Flash(level.getGameTime(), 1.0F - smooth(distance / DISTANCE_FALLOFF)));
        }
    }

    public static double fovMultiplier(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) return 1.0D;

        float fov = 0.0F;
        for (Ignivorus dragon : dragons(mc.level)) {
            if (!dragon.isAlive()) continue;
            float elapsed = dragon.getSkyfallElapsedTicks(partialTick);
            if (elapsed < 0.0F) continue;
            float time = elapsed - IgnivorusSkyfallAbility.SKYFALL_EXPLOSION_TICK;
            float strength = mc.player.getVehicle() == dragon ? 1.0F
                    : 1.0F - smooth((float) (mc.gameRenderer.getMainCamera().getPosition().distanceTo(dragon.position()) / DISTANCE_FALLOFF));
            if (time < 0.0F) {
                float build = smooth((time + 60.0F) / 52.0F);
                float reset = smooth((-time - 2.0F) / 6.0F);
                fov = Math.max(fov, 0.18F * build * reset * strength);
            } else {
                fov = Math.max(fov, 0.50F * smooth(time / 2.0F) * (1.0F - smooth((time - 2.0F) / 22.0F)) * strength);
            }
        }
        return 1.0D + fov;
    }

    public static void renderFlash(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        updateFlashLevel(mc.level);
        if (mc.level == null || mc.player == null || mc.screen != null || flashes.isEmpty()) return;

        long now = mc.level.getGameTime();
        flashes.removeIf(flash -> now - flash.startTick() >= AFTERGLOW_DURATION_TICKS);
        float white = 0.0F;
        float afterglow = 0.0F;
        for (Flash flash : flashes) {
            float age = (float) (now - flash.startTick()) + partialTick;
            white = Math.max(white, 0.9F * (1.0F - smooth(age / FLASH_DURATION_TICKS)) * flash.strength());
            float settle = smooth(age / 4.0F) * (1.0F - smooth((age - 4.0F) / (AFTERGLOW_DURATION_TICKS - 4.0F)));
            afterglow = Math.max(afterglow, settle * flash.strength());
        }
        int alpha = (int) (white * 255.0F);
        if (alpha <= 0 && afterglow <= 0.001F) return;
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        graphics.pose().translate(0.0D, 0.0D, 1000.0D);
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        if (afterglow > 0.001F) {
            int glowAlpha = (int) (afterglow * 0.08F * 255.0F);
            graphics.fill(0, 0, width, height, (glowAlpha << 24) | 0xFFFFFF);
            int bands = 48;
            for (int band = 0; band < bands; band++) {
                float outer = band / (float) bands;
                float inner = (band + 1) / (float) bands;
                int x0 = (int) (width * 0.25F * outer);
                int y0 = (int) (height * 0.25F * outer);
                int x1 = (int) (width * 0.25F * inner);
                int y1 = (int) (height * 0.25F * inner);
                int shade = (int) (afterglow * 0.38F * (1.0F - smooth((outer + inner) * 0.5F)) * 255.0F) << 24;
                graphics.fill(x0, y0, width - x0, y1, shade);
                graphics.fill(x0, height - y1, width - x0, height - y0, shade);
                graphics.fill(x0, y1, x1, height - y1, shade);
                graphics.fill(width - x1, y1, width - x0, height - y1, shade);
            }
        }
        if (alpha > 0) graphics.fill(0, 0, width, height, (alpha << 24) | 0xFFFFFF);
        graphics.flush();
    }

    private static List<Ignivorus> dragons(ClientLevel level) {
        long now = level.getGameTime();
        if (dragonLevel != level || dragonScanTick != now) {
            dragonLevel = level;
            dragonScanTick = now;
            dragons.clear();
            for (var entity : level.entitiesForRendering()) {
                if (entity instanceof Ignivorus dragon) dragons.add(dragon);
            }
        }
        return dragons;
    }

    private static void updateFlashLevel(ClientLevel level) {
        if (flashLevel != level) {
            flashLevel = level;
            flashes.clear();
        }
    }

    private static float smooth(float value) {
        value = Mth.clamp(value, 0.0F, 1.0F);
        return value * value * (3.0F - 2.0F * value);
    }

    private record Flash(long startTick, float strength) {}
}
