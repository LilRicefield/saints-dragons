package com.leon.saintsdragons.client.input;

import com.leon.saintsdragons.client.ui.DragonUIRegistry;
import com.leon.saintsdragons.common.item.DragonlordArmorSetBonus;
import com.leon.saintsdragons.common.network.MessageDragonlordDoubleJump;
import com.leon.saintsdragons.common.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class DragonlordDoubleJumpInput {
    private static boolean wasJumpDown;
    private static boolean wasOnGround = true;
    private static boolean wasToggleDown;
    private static boolean doubleJumpEnabled = true;

    private DragonlordDoubleJumpInput() {
    }

    public static void clientTick(Minecraft minecraft) {
        if (minecraft == null || minecraft.options == null) {
            return;
        }

        LocalPlayer player = minecraft.player;
        boolean jumpDown = minecraft.options.keyJump.isDown();
        boolean toggleDown = DragonRideInputHandler.DRAGON_TOGGLE_MELEE.isDown();
        boolean togglePressed = toggleDown && !wasToggleDown;
        wasToggleDown = toggleDown;
        if (player == null) {
            wasJumpDown = jumpDown;
            wasOnGround = true;
            return;
        }

        if (togglePressed && minecraft.screen == null && !player.isPassenger()
                && DragonlordArmorSetBonus.isWearingFullSet(player)) {
            doubleJumpEnabled = !doubleJumpEnabled;
            DragonUIRegistry.getMeleeModeNotification().showNotification(Component.translatable(
                    doubleJumpEnabled ? "ui.saintsdragons.double_jump.on" : "ui.saintsdragons.double_jump.off"));
        }

        boolean onGround = player.onGround();
        if (jumpDown && !wasJumpDown && !onGround && !wasOnGround && !player.isPassenger()
                && !player.getAbilities().flying && (doubleJumpEnabled || player.isFallFlying())) {
            NetworkHandler.sendToServer(MessageDragonlordDoubleJump.INSTANCE);
        }
        wasJumpDown = jumpDown;
        wasOnGround = onGround;
    }
}
