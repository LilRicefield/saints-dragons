package com.leon.saintsdragons.client.renderer.vfx;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.resources.ResourceLocation;

public final class CircleThinningTextures {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[11];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = SaintsDragonsCommon.rl("textures/particle/shared/rings/circle_thinning/circle_thinning" + i + ".png");
        }
    }

    private CircleThinningTextures() {
    }

    public static ResourceLocation[] frames() {
        return FRAMES.clone();
    }
}
