package com.leon.saintsdragons.fabric.client.event;

import com.leon.saintsdragons.client.camera.ClientCameraImpulse;
import com.leon.saintsdragons.client.debug.DragonDebugClient;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import com.leon.saintsdragons.client.camera.DragonRideCameraController;
import com.leon.saintsdragons.client.camera.DragonScreenShake;
import com.leon.saintsdragons.client.camera.VolitansActionCamera;
import com.leon.saintsdragons.client.renderer.DragonSeatAnchoredCamera;
import com.leon.saintsdragons.client.renderer.vfx.water.WaterWakeRenderer;
import com.leon.saintsdragons.client.renderer.vfx.HeatHazeRenderer;
import com.leon.saintsdragons.client.camera.DragonDiveCameraWobble;
import com.leon.saintsdragons.client.init.CommonClientLifecycleEvents;
import com.leon.saintsdragons.fabric.client.accessor.CameraAccessor;
import com.leon.saintsdragons.fabric.client.camera.DragonCameraState;
import com.leon.saintsdragons.fabric.config.FabricClientConfigAccess;
import com.leon.saintsdragons.server.entity.base.RideableDragonBase;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class FabricClientEventHandler {
    // Raevyx beam camera state
    private static boolean wasBeaming = false;
    private static CameraType previousPerspective = null;
    private static float beamCameraForward = 0.0f;
    private static float beamCameraUp = 0.0f;

    /**
     * Initialize the client event handler.
     * Call this from your client mod initializer.
     */
    public static void init() {
        CommonClientLifecycleEvents.bootstrap();
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                level.isClientSide && entity instanceof DragonEntity && player.getItemInHand(hand).is(Items.DEBUG_STICK)
                        && DragonDebugClient.allowed() ? InteractionResult.SUCCESS : InteractionResult.PASS);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DragonDebugClient.clear());
        DragonDebugClient.registerKeys(KeyBindingHelper::registerKeyBinding);
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                DragonDebugClient.renderWorld(context.matrixStack(), context.camera().getPosition()));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            HeatHazeRenderer.render();
            WaterWakeRenderer.render(context.matrixStack(), context.camera(), context.frustum(), context.tickDelta());
        });
        WorldRenderEvents.LAST.register(context -> HeatHazeRenderer.renderAfterLevel());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CommonClientLifecycleEvents.onEndClientTick(client);
            DragonDebugClient.tick(client);
        });
    }

    /**
     * Applies cinematic movement and rotation after resolving the shared seat anchor.
     */
    public static void onComputeCamera(Camera camera, float partialTicks) {
        DragonCameraState.clearDiveRoll();
        Entity player = Minecraft.getInstance().getCameraEntity();
        if (player == null) return;

        Entity vehicle = player.getVehicle();
        handleRaevyxBeamCamera(camera, vehicle);

        if (camera.isDetached()) {
            if (!applyDetachedDragonCamera(camera, vehicle, partialTicks)) {
                DragonRideCameraController.reset();
            }
        } else if (!player.isPassenger() || !(vehicle instanceof RideableDragonBase)) {
            DragonRideCameraController.reset();
        }

        applyDiveCameraWobble(camera, vehicle, partialTicks);
    }

    /**
     * Applies transient offsets after the seat anchor so they are not overwritten.
     */
    public static void onComputeCameraAfterSeatAnchor(Camera camera, float partialTicks) {
        Entity player = Minecraft.getInstance().getCameraEntity();
        if (player == null) return;

        var shake = DragonScreenShake.sample(player, partialTicks);
        if (shake != Vec3.ZERO) {
            ((CameraAccessor) camera).saintsdragons$invokeMove(shake.x, shake.y, shake.z);
        }

        ClientCameraImpulse.Offset impulse = ClientCameraImpulse.sample(partialTicks);
        if (impulse.active()) {
            ((CameraAccessor) camera).saintsdragons$invokeMove(
                    impulse.forward(), impulse.vertical(), impulse.lateral());
        }
    }

    private static void applyDiveCameraWobble(Camera camera, Entity vehicle, float partialTicks) {
        if (!FabricClientConfigAccess.isDiveCameraWobbleEnabled()) {
            return;
        }
        if (vehicle instanceof Raevyx raevyx && raevyx.isBeaming()
                && FabricClientConfigAccess.isRaevyxBeamFirstPersonEnabled()) {
            return;
        }

        DragonDiveCameraWobble.Output wobble = DragonDiveCameraWobble.get(vehicle, partialTicks);
        if (!wobble.active()) {
            return;
        }

        CameraAccessor cameraAccessor = (CameraAccessor) camera;
        float yaw = cameraAccessor.saintsdragons$invokeGetYRot() + wobble.yawDegrees();
        float pitch = Mth.clamp(cameraAccessor.saintsdragons$invokeGetXRot() + wobble.pitchDegrees(), -90.0F, 90.0F);
        cameraAccessor.saintsdragons$invokeSetRotation(yaw, pitch);
        DragonCameraState.setDiveRoll(wobble.rollDegrees());
    }

    private static void handleRaevyxBeamCamera(Camera camera, Entity vehicle) {
        // Disabling the override or dismounting releases it just like ending the beam.
        boolean isBeaming = FabricClientConfigAccess.isRaevyxBeamFirstPersonEnabled()
                && vehicle instanceof Raevyx raevyx && raevyx.isBeaming();
        Minecraft mc = Minecraft.getInstance();
        if (isBeaming && !wasBeaming) {
            previousPerspective = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wasBeaming = true;
        } else if (!isBeaming && wasBeaming) {
            if (previousPerspective != null) {
                mc.options.setCameraType(previousPerspective);
                previousPerspective = null;
            }
            wasBeaming = false;
            beamCameraForward = 0.0f;
            beamCameraUp = 0.0f;
        }

        if (!isBeaming) {
            return;
        }

        float targetForward = 7.5f;
        float targetUp = -2.0f;
        float blendRate = 0.2f;
        beamCameraForward += (targetForward - beamCameraForward) * blendRate;
        beamCameraUp += (targetUp - beamCameraUp) * blendRate;

        CameraAccessor cameraAccessor = (CameraAccessor) camera;
        cameraAccessor.saintsdragons$invokeMove(beamCameraForward, 0, 0);
        cameraAccessor.saintsdragons$invokeMove(0, -beamCameraUp, 0);
    }

    private static boolean applyDetachedDragonCamera(Camera camera, Entity vehicle, float partialTicks) {
        if (!DragonRideCameraController.supports(vehicle)) {
            return false;
        }

        if (vehicle instanceof Raevyx raevyx && raevyx.isBeaming()
                && FabricClientConfigAccess.isRaevyxBeamFirstPersonEnabled()) {
            return false;
        }

        DragonRideCameraController.CameraOutput output = DragonRideCameraController.update(vehicle, partialTicks);
        CameraAccessor cameraAccessor = (CameraAccessor) camera;
        float distance = output.zoom();
        Entity rider = Minecraft.getInstance().getCameraEntity();
        if (VolitansActionCamera.isDetached(vehicle) && vehicle instanceof RideableDragonBase dragon && rider != null) {
            var seat = DragonSeatAnchoredCamera.resolve(dragon, rider, partialTicks);
            if (seat != null) {
                var pivot = seat.eyePosition(dragon, rider, partialTicks);
                cameraAccessor.saintsdragons$invokeSetPosition(pivot.x, pivot.y, pivot.z);
                distance += VolitansActionCamera.perspectiveDistance(vehicle);
            }
        }
        double maxZoom = cameraAccessor.saintsdragons$invokeGetMaxZoom(distance);
        cameraAccessor.saintsdragons$invokeMove(-maxZoom, 0, 0);
        double lateralShift = FabricClientConfigAccess.isThirdPersonBankingCameraEnabled()
                ? output.lateralShift()
                : 0.0D;
        cameraAccessor.saintsdragons$invokeMove(0, output.verticalShift(), lateralShift);

        float currentYaw = cameraAccessor.saintsdragons$invokeGetYRot();
        float currentPitch = cameraAccessor.saintsdragons$invokeGetXRot();
        float clampedPitch = Mth.clamp(currentPitch + output.pitchOffset(), -90.0f, 90.0f);
        cameraAccessor.saintsdragons$invokeSetRotation(currentYaw, clampedPitch);
        return true;
    }

}

