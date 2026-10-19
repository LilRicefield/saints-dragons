package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.client.renderer.vfx.FeatherFlareStunRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class FeatherFlareStunRenderMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void saintsdragons$renderStunStars(Entity entity, double x, double y, double z,
                                             float yaw, float partialTick, PoseStack poses,
                                             MultiBufferSource buffers, int light, CallbackInfo callback) {
        FeatherFlareStunRenderer.render(entity, x, y, z, partialTick, poses, buffers);
    }
}
