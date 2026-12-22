package com.leon.saintsdragons.client.network;

import com.leon.saintsdragons.client.debug.DragonDebugClient;
import com.leon.saintsdragons.client.camera.ClientCameraImpulse;
import com.leon.saintsdragons.client.camera.DragonScreenShake;
import com.leon.saintsdragons.client.camera.IgnivorusSkyfallScreenEffects;
import com.leon.saintsdragons.client.camera.BloodTempestKatanaVisuals;
import com.leon.saintsdragons.client.camera.DragonlordFlightVisuals;
import com.leon.saintsdragons.client.camera.DragonlordFlightBoostController;
import com.leon.saintsdragons.client.renderer.vfx.BloodTempestAfterimageTrail;
import com.leon.saintsdragons.client.renderer.vfx.BloodTempestSwordRing;
import com.leon.saintsdragons.client.renderer.vfx.FeatherFlareStunRenderer;
import com.leon.saintsdragons.common.network.MessageFeatherFlareStun;
import com.leon.saintsdragons.sound.client.DragonSoundRuntime;
import com.leon.saintsdragons.client.sound.SwarmBattleMusicController;
import com.leon.saintsdragons.client.ui.DragonUIRegistry;
import com.leon.saintsdragons.client.ui.DraconicCodexScreen;
import com.leon.saintsdragons.client.ui.dialogue.IvyDialogueScreen;
import com.leon.saintsdragons.client.ui.dialogue.IvyDialogueResumeQueue;
import com.leon.saintsdragons.client.ui.codex.CodexDragonEntry;
import com.leon.saintsdragons.common.network.BloodTempestAfterimageProfile;
import com.leon.saintsdragons.common.network.MessageDraconicCodexList;
import com.leon.saintsdragons.common.network.MessageDragonTraitRerollOpen;
import com.leon.saintsdragons.common.network.MessageDragonTraitRerollState;
import com.leon.saintsdragons.client.ui.codex.CodexTab;
import com.leon.saintsdragons.common.network.MessageDialogueOpen;
import com.leon.saintsdragons.common.network.MessageGlobalAllyDelta;
import com.leon.saintsdragons.common.network.MessageGlobalAllyList;
import com.leon.saintsdragons.common.network.MessageDragonAbilityDebugBox;
import com.leon.saintsdragons.common.network.MessageDragonPathDebug;
import com.leon.saintsdragons.common.network.MessageDragonBrainDebug;
import com.leon.saintsdragons.common.network.MessageDragonVisionDebug;
import com.leon.saintsdragons.client.debug.DragonVisionDebugClient;
import com.leon.saintsdragons.common.network.MessageDragonMeleeMode;
import com.leon.saintsdragons.common.network.MessageDragonlordFlightBoost;
import com.leon.saintsdragons.common.network.MessageDragonMovingSound;
import com.leon.saintsdragons.common.network.MessageBloodTempestAfterimage;
import com.leon.saintsdragons.common.network.MessageCameraImpulse;
import com.leon.saintsdragons.common.network.MessageDragonScreenShake;
import com.leon.saintsdragons.common.network.MessageIgnivorusSkyfallFlash;
import com.leon.saintsdragons.common.network.MessageMountedTeleport;
import com.leon.saintsdragons.common.network.MessageSwarmBattleMusic;
import com.leon.saintsdragons.common.network.MessageSwarmWaveBar;
import com.leon.saintsdragons.client.debug.DragonAbilityDebugClient;
import com.leon.saintsdragons.client.debug.DragonPathDebugClient;
import com.leon.saintsdragons.client.debug.DragonBrainDebugClient;
import com.leon.saintsdragons.client.ui.SwarmWaveBarOverlay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void handleFeatherFlareStun(MessageFeatherFlareStun message) {
        FeatherFlareStunRenderer.receive(message);
    }

    public static void handleDraconicCodexList(MessageDraconicCodexList message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DraconicCodexScreen codexScreen) {
            List<CodexDragonEntry> entries = new ArrayList<>();
            for (MessageDraconicCodexList.Entry entry : message.entries()) {
                entries.add(new CodexDragonEntry(
                        entry.entityId(),
                        entry.displayName(),
                        entry.currentHealth(),
                        entry.maxHealth(),
                        entry.armor(),
                        entry.hunger(),
                        entry.happiness(),
                        entry.variantId(),
                        entry.variantResourceId(),
                        entry.genderId(),
                        entry.genderKnown(),
                        entry.dragonType(),
                        entry.isBaby(),
                        entry.brushingAvailable(),
                        entry.brushingProgressPercent(),
                        entry.hornRegrowthPercent(),
                        entry.mossRegrowthPercent(),
                        entry.posX(),
                        entry.posY(),
                        entry.posZ(),
                        entry.biomeId(),
                        entry.traits()
                ));
            }
            codexScreen.updateDragonList(entries, message.habitatOnly());
        }
    }

    public static void handleTraitRerollOpen(MessageDragonTraitRerollOpen message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            minecraft.setScreen(new DraconicCodexScreen(message.dragonId(), CodexTab.PHYSIOLOGY, true));
        }
    }

    public static void handleTraitRerollState(MessageDragonTraitRerollState message) {
        if (Minecraft.getInstance().screen instanceof DraconicCodexScreen screen) {
            screen.receiveTraitReroll(message);
        }
    }

    public static void handleGlobalAllyList(MessageGlobalAllyList message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DraconicCodexScreen codexScreen) {
            codexScreen.updateAllyList(message.allyList());
        }
    }

    public static void handleGlobalAllyDelta(MessageGlobalAllyDelta message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DraconicCodexScreen codexScreen) {
            if (message.isAdd()) {
                codexScreen.addAlly(message.username());
            } else {
                codexScreen.removeAlly(message.username());
            }
        }
    }

    public static void handleMeleeMode(MessageDragonMeleeMode message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        DragonUIRegistry.getMeleeModeNotification()
                .showNotification(message.mode());
    }

    public static void handleDragonMovingSound(MessageDragonMovingSound message) {
        if (message.stopsPlayback()) {
            DragonSoundRuntime.stopMoving(message.entityUuid(), message.soundId());
            return;
        }
        DragonSoundRuntime.playMoving(
                message.playbackId(),
                message.entityId(),
                message.entityUuid(),
                message.soundId(),
                message.volume(),
                message.pitch(),
                message.durationTicks()
        );
    }

    public static void handleBloodTempestAfterimage(MessageBloodTempestAfterimage message) {
        BloodTempestAfterimageTrail.start(
                message.entityId(), message.profile(), message.origin(), message.destination());

        Minecraft minecraft = Minecraft.getInstance();
        if (message.profile() == BloodTempestAfterimageProfile.KATANA_DASH
                && message.destination() != null
                && message.origin() != null) {
            BloodTempestSwordRing.start(
                    message.entityId(), message.origin(), message.destination());
            if (minecraft.player != null && minecraft.player.getId() == message.entityId()) {
                BloodTempestKatanaVisuals.startZip();
                ClientCameraImpulse.trigger(1.0F, 7);
            }
        }
    }

    public static void handleCameraImpulse(MessageCameraImpulse message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || message.radius() <= 0.0F) {
            return;
        }

        double distance = minecraft.player.position().distanceTo(message.origin());
        if (distance > message.radius()) {
            return;
        }
        float proximity = 1.0F - Mth.clamp((float) (distance / message.radius()), 0.0F, 1.0F);
        ClientCameraImpulse.trigger(message.intensity() * (0.35F + proximity * 0.65F), message.durationTicks());
    }

    public static void handleDragonScreenShake(MessageDragonScreenShake message) {
        DragonScreenShake.receive(Minecraft.getInstance().level, message);
    }

    public static void handleIgnivorusSkyfallFlash(MessageIgnivorusSkyfallFlash message) {
        IgnivorusSkyfallScreenEffects.receiveFlash(message.distance());
    }

    public static void handleDragonlordFlightBoost(MessageDragonlordFlightBoost message) {
        DragonlordFlightBoostController.startBoost(message.durationTicks());
        DragonlordFlightVisuals.startBoost();
    }

    public static void handleMountedTeleport(MessageMountedTeleport message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        Entity vehicle = minecraft.level.getEntity(message.entityId());
        if (vehicle == null) {
            return;
        }

        RandomSource random = minecraft.level.random;
        for (int i = 0; i < 128; ++i) {
            double progress = (double) i / 127.0D;
            double x = Mth.lerp(progress, message.originX(), message.x())
                    + (random.nextDouble() - 0.5D) * vehicle.getBbWidth() * 2.0D;
            double y = Mth.lerp(progress, message.originY(), message.y())
                    + random.nextDouble() * vehicle.getBbHeight();
            double z = Mth.lerp(progress, message.originZ(), message.z())
                    + (random.nextDouble() - 0.5D) * vehicle.getBbWidth() * 2.0D;
            minecraft.level.addParticle(
                    ParticleTypes.PORTAL,
                    x,
                    y,
                    z,
                    (random.nextDouble() - 0.5D) * 0.2D,
                    (random.nextDouble() - 0.5D) * 0.2D,
                    (random.nextDouble() - 0.5D) * 0.2D
            );
        }

        vehicle.moveTo(message.x(), message.y(), message.z(), message.yRot(), message.xRot());
    }

    public static void handleSwarmBattleMusic(MessageSwarmBattleMusic message) {
        SwarmBattleMusicController.signal(message.active(), message.durationTicks());
    }

    public static void handleSwarmWaveBar(MessageSwarmWaveBar message) {
        SwarmWaveBarOverlay.signal(message.active(), message.wave(), message.progress(), message.durationTicks());
    }

    public static void handleAbilityDebugBox(MessageDragonAbilityDebugBox message) {
        if (DragonDebugClient.allowed()) DragonAbilityDebugClient.addBox(message.box(), message.colorRgb(), message.lifetimeTicks());
    }

    public static void handleDragonPathDebug(MessageDragonPathDebug message) {
        if (DragonDebugClient.allowed()) DragonPathDebugClient.apply(message);
    }

    public static void handleDragonVisionDebug(MessageDragonVisionDebug message) {
        if (DragonDebugClient.allowed()) DragonVisionDebugClient.apply(message);
    }

    public static void handleDragonBrainDebug(MessageDragonBrainDebug message) {
        if (DragonDebugClient.allowed()) DragonBrainDebugClient.apply(message);
    }

    public static void handleDialogueOpen(MessageDialogueOpen message) {
        IvyDialogueResumeQueue.openOrQueue(message);
    }

    public static void handleDialogueClose() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof IvyDialogueScreen) {
            minecraft.setScreen(null);
        }
    }
}
