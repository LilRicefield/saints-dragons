package com.leon.saintsdragons.fabric.mixin.fabric;

import com.leon.saintsdragons.util.animation.chimera.ChimeraLocomotionController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.keyframe.BoneAnimation;

@Mixin(value = AnimationController.class, remap = false)
public abstract class ChimeraBaseTracksMixin {
    @Unique
    private static final BoneAnimation[] saintsdragons$NO_TRACKS = new BoneAnimation[0];

    @Redirect(method = "processCurrentAnimation(DDZ)V", at = @At(value = "INVOKE",
            target = "Lsoftware/bernie/geckolib/core/animation/Animation;boneAnimations()[Lsoftware/bernie/geckolib/core/keyframe/BoneAnimation;"))
    private BoneAnimation[] saintsdragons$skipReplacedTracks(Animation clip) {
        return (Object) this instanceof ChimeraLocomotionController<?> chimera && chimera.replacesTracks(clip)
                ? saintsdragons$NO_TRACKS : clip.boneAnimations();
    }
}
