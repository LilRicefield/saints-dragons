package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.util.animation.EntityAnimationController;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.core.animation.AnimationController;

@Mixin(value = AnimationController.class, remap = false)
public abstract class AnimationKeyframeTimingMixin {
    @Shadow
    protected double transitionLength;

    @Redirect(method = "processCurrentAnimation(DDZ)V", at = @At(value = "FIELD",
            target = "Lsoftware/bernie/geckolib/core/animation/AnimationController;transitionLength:D",
            opcode = Opcodes.GETFIELD, ordinal = 0))
    private double saintsdragons$keyframeTransitionOffset(AnimationController<?> controller) {
        return controller instanceof EntityAnimationController<?> ? 0.0D : this.transitionLength;
    }
}
