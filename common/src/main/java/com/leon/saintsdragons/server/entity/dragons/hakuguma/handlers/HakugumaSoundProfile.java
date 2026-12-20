package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class HakugumaSoundProfile implements DragonSoundProfile {
    public static final HakugumaSoundProfile INSTANCE = new HakugumaSoundProfile();

    private HakugumaSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks.
        return switch (clip) {
            case "down" -> 40;
            case "fall_asleep" -> 44;
            case "wake_up" -> 27;
            case "up" -> 39;
            default -> transitionTicks;
        };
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

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, () -> ModSounds.HAKUGUMA_EAT.get(),
                        1.0F, 1.0F, 0.0F, true, false, true)
                : null;
    }

    @Override
    public DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon,
                                        String key, DragonEntity.VocalEntry entry) {
        if (entry == null || entry.soundSupplier() == null) {
            return null;
        }
        if ("grumble1".equals(key)) {
            float pitch = entry.basePitch() + dragon.getRandom().nextFloat() * entry.pitchVariance();
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), pitch, HakugumaStatProfile.Animation.GRUMBLE_SOUND_TICKS);
        }
        if (!"eat".equals(key)) {
            return null;
        }
        return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                entry.volume(), entry.basePitch(), HakugumaStatProfile.Animation.EAT_SOUND_TICKS);
    }
}
