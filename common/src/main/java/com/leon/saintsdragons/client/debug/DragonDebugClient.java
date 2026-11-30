package com.leon.saintsdragons.client.debug;

import com.leon.saintsdragons.server.debug.DragonDebugAccess;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public final class DragonDebugClient {
    private static KeyMapping hitboxes;

    private DragonDebugClient() {}

    public static void registerKeys(Consumer<KeyMapping> register) {
        if (DragonDebugAccess.allowsAccount(Minecraft.getInstance().getUser().getProfileId())) {
            hitboxes = new KeyMapping("key.saintsdragons.toggle_ability_debug", InputConstants.Type.KEYSYM,
                    InputConstants.KEY_F7, "key.categories.saintsdragons.debug");
            register.accept(hitboxes);
        }
    }

    public static boolean allowed() {
        var mc = Minecraft.getInstance();
        return mc.player != null && mc.gameMode != null && DragonDebugAccess.allowsAccount(mc.player.getUUID())
                && DragonDebugAccess.allowsObservation(mc.player, mc.gameMode.getPlayerMode());
    }

    public static boolean scroll(double delta) {
        var mc = Minecraft.getInstance();
        if (delta == 0 || !allowed() || !mc.player.isCreative() || mc.screen != null || !Screen.hasShiftDown()
                || !mc.player.getMainHandItem().is(Items.DEBUG_STICK) && !mc.player.getOffhandItem().is(Items.DEBUG_STICK)) {
            return false;
        }
        return DragonBrainDebugHud.cyclePage(delta < 0 ? 1 : -1);
    }

    public static void clear() {
        clearGeneral();
        DragonCombatDebugOverlay.clear();
        DragonAbilityDebugClient.clear();
    }

    private static void clearGeneral() {
        DragonPathDebugClient.clear();
        DragonBrainDebugClient.clear();
        DragonVisionDebugClient.clear();
    }

    public static void tick(Minecraft client) {
        if (hitboxes != null) {
            while (hitboxes.consumeClick()) {
                if (allowed()) client.player.connection.sendCommand("dragondebug hitboxes");
            }
        }
        if (client.level == null || !allowed()) {
            clear();
            return;
        }
        if (client.player.isCreative()) {
            DragonPathDebugClient.tick();
            DragonBrainDebugClient.tick();
            DragonVisionDebugClient.tick();
        } else {
            clearGeneral();
        }
        DragonAbilityDebugClient.tick();
    }

    public static void renderWorld(PoseStack stack, Vec3 camera) {
        if (!allowed()) return;
        if (Minecraft.getInstance().player.isCreative()) {
            DragonVisionDebugRenderer.render(stack, camera);
            DragonPathDebugRenderer.render(stack, camera);
            DragonBrainDebugRenderer.render(stack, camera);
        }
        DragonCombatDebugOverlay.renderMarkers(stack, camera);
        DragonAbilityDebugClient.render(stack, camera);
    }

    public static void renderHud(GuiGraphics graphics, int width, int height) {
        if (!allowed()) return;
        if (Minecraft.getInstance().player.isCreative()) DragonBrainDebugHud.render(graphics, width, height);
        DragonCombatDebugOverlay.renderHud(graphics, width);
    }
}
