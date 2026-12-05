package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import net.minecraft.sounds.SoundEvent;

public class HakugumaSoundProfile implements DragonSoundProfile {
    public static final HakugumaSoundProfile INSTANCE = new HakugumaSoundProfile();

    private HakugumaSoundProfile() {
    }

    @Override
    public double getMovingSoundBroadcastRange(DragonEntity dragon, SoundEvent sound) {
        var id = sound.getLocation();
        return SaintsDragonsCommon.MOD_ID.equals(id.getNamespace())
                && (id.getPath().startsWith("hakuguma_claw_") || id.getPath().equals("hakuguma_ice_breath"))
                ? HakugumaStatProfile.ATTACK_SOUND_BROADCAST_RADIUS : 0.0D;
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        if ("step".equals(key) || "hakuguma_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.HAKUGUMA_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        if (dragon.isBaby() && key.startsWith("hakuguma_")) {
            return false;
        }
        return key.startsWith("hakuguma_");
    }
}
