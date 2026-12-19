package com.leon.saintsdragons.server.entity.dragons.ignivorus.handlers;

import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.config.dragon.profile.IgnivorusStatProfile;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.handler.DragonSoundHandler;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.sound.api.DragonSoundSpec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.Map;
import java.util.function.Supplier;

public final class IgnivorusSoundProfile implements DragonSoundProfile {

    public static final IgnivorusSoundProfile INSTANCE = new IgnivorusSoundProfile();

    private record IdleSound(Supplier<SoundEvent> sound, int clipTicks, float volume) {}

    private static final Map<String, IdleSound> IDLE_SOUNDS = Map.of(
            "ignivorus_idle1", new IdleSound(ModSounds.IGNIVORUS_IDLE_1, 41, 1.1F),
            "ignivorus_idle2", new IdleSound(ModSounds.IGNIVORUS_IDLE_2, 81, 1.15F),
            "ignivorus_idle3", new IdleSound(ModSounds.IGNIVORUS_IDLE_3, 61, 1.2F),
            "ignivorus_idle4", new IdleSound(ModSounds.IGNIVORUS_IDLE_4, 59, 1.1F),
            "ignivorus_idle5", new IdleSound(ModSounds.IGNIVORUS_IDLE_5, 59, 1.15F),
            "ignivorus_idle6", new IdleSound(ModSounds.IGNIVORUS_IDLE_6, 59, 1.2F)
    );

    private static final Map<String, Supplier<SoundEvent>> ZERO_SOUND_OVERRIDES = Map.ofEntries(
            Map.entry("ignivorus_roar", ModSounds.IGNIVORUS_ZERO_ROAR),
            Map.entry("ignivorus_flex", ModSounds.IGNIVORUS_ZERO_FLEX),
            Map.entry("ignivorus_flex2", ModSounds.IGNIVORUS_ZERO_FLEX2),
            Map.entry("ignivorus_fire_breath_start", ModSounds.IGNIVORUS_ZERO_FIRE_BREATH_START),
            Map.entry("ignivorus_fire_breathing", ModSounds.IGNIVORUS_ZERO_FIRE_BREATHING),
            Map.entry("ignivorus_skyfall", ModSounds.IGNIVORUS_ZERO_SKYFALL),
            Map.entry("ignivorus_skyfall_air", ModSounds.IGNIVORUS_ZERO_SKYFALL_AIR),
            Map.entry("ignivorus_skyfall_phase2", ModSounds.IGNIVORUS_ZERO_SKYFALL_PHASE2),
            Map.entry("ignivorus_grumble1", ModSounds.IGNIVORUS_ZERO_GRUMBLE_1),
            Map.entry("ignivorus_grumble2", ModSounds.IGNIVORUS_ZERO_GRUMBLE_2),
            Map.entry("ignivorus_grumble3", ModSounds.IGNIVORUS_ZERO_GRUMBLE_3)
    );

    private static final Map<String, Boolean> BABY_ALLOWED_KEYS = Map.ofEntries(
            Map.entry("ignivorus_eat", true),
            Map.entry("ignivorus_hurt", true),
            Map.entry("ignivorus_die", true)
    );

    private IgnivorusSoundProfile() {
    }

    @Override
    public int getRestClipTicks(String clip, int transitionTicks) {
        // Full Ogg durations rounded up to ticks, including the release after the pose settles.
        return switch (clip) {
            case "down" -> 91;
            case "fall_asleep" -> 64;
            case "wake_up" -> 79;
            case "up" -> 76;
            default -> transitionTicks;
        };
    }

    @Override
    public SoundEvent resolveSound(DragonEntity dragon, SoundEvent sound) {
        if (dragon.getTextureVariant() != Ignivorus.VARIANT_ZERO
                || !SaintsDragonsCommon.MOD_ID.equals(sound.getLocation().getNamespace())) {
            return sound;
        }
        Supplier<SoundEvent> replacement = ZERO_SOUND_OVERRIDES.get(sound.getLocation().getPath());
        return replacement != null ? replacement.get() : sound;
    }

    @Override
    public boolean handleAnimationSound(DragonSoundHandler handler, DragonEntity dragon, String key, String locator) {
        if ("step".equals(key) || "ignivorus_step".equals(key)) {
            handler.playClientSound(dragon, dragon.position(), ModSounds.IGNIVORUS_STEP.get(), 1.0F, 1.0F);
            return true;
        }
        if (dragon.isBaby() && key.startsWith("ignivorus_") && !BABY_ALLOWED_KEYS.containsKey(key)) {
            return true;
        }
        if (key.startsWith("ignivorus_flap") || key.startsWith("flap")) {
            playWingFlap(handler, dragon);
            return true;
        }
        return key.startsWith("ignivorus_");
    }

    @Override
    public boolean canPlayMovingSound(DragonEntity dragon, SoundEvent sound) {
        if (sound == ModSounds.IGNIVORUS_SIT_CALLING.get() || sound == ModSounds.IGNIVORUS_SIT_YAWNING.get()
                || sound == ModSounds.IGNIVORUS_SELF_GROOM.get()) {
            return dragon.canPlaySeatedIdle();
        }
        return true;
    }

    @Override
    public DragonEntity.VocalEntry getFallbackVocalEntry(String key) {
        IdleSound idle = IDLE_SOUNDS.get(key);
        if (idle != null) {
            return new DragonEntity.VocalEntry(null, null, idle.sound(),
                    idle.volume(), 0.96F, 0.08F, true, false, true);
        }
        return "eat".equals(key)
                ? new DragonEntity.VocalEntry(null, null, ModSounds.IGNIVORUS_EAT,
                        1.0F, 1.0F, 0.0F, true, false, true)
                : null;
    }

    @Override
    public DragonSoundSpec getVocalSpec(DragonSoundHandler handler, DragonEntity dragon, String key, DragonEntity.VocalEntry entry) {
        if (entry == null || entry.soundSupplier() == null) {
            return null;
        }
        if ("eat".equals(key)) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), dragon.isBaby() ? 1.6F : entry.basePitch(), 75);
        }
        if (dragon.isBaby()) {
            return null;
        }
        float pitch = entry.basePitch();
        if (entry.pitchVariance() != 0f) {
            pitch += dragon.getRandom().nextFloat() * entry.pitchVariance();
        }
        IdleSound idle = IDLE_SOUNDS.get(key);
        if (idle != null) {
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), pitch, idle.clipTicks());
        }
        if ("ignivorus_flex".equals(key) || "flex".equals(key)
                || "ignivorus_flex2".equals(key) || "flex2".equals(key)) {
            int ticks = "ignivorus_flex2".equals(key) || "flex2".equals(key)
                    ? IgnivorusStatProfile.Entity.FLEX2_SOUND_TICKS : IgnivorusStatProfile.Entity.FLEX_SOUND_TICKS;
            return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                    entry.volume(), pitch, ticks);
        }
        if (dragon.getTextureVariant() == Ignivorus.VARIANT_ZERO) {
            int clipTicks = switch (key) {
                case "ignivorus_grumble1", "grumble1" -> 55;
                case "ignivorus_grumble2", "grumble2" -> 49;
                case "ignivorus_grumble3", "grumble3" -> 69;
                default -> -1;
            };
            if (clipTicks > 0) {
                return DragonSoundSpec.movingClip(entry.soundSupplier().get(), SoundSource.NEUTRAL,
                        entry.volume(), pitch, clipTicks);
            }
        }
        int duration = switch (key) {
            case "ignivorus_grumble1", "grumble1" -> 56;
            case "ignivorus_grumble2", "grumble2" -> 61;
            case "ignivorus_grumble3", "grumble3" -> 55;
            default -> -1;
        };
        if (duration < 0) {
            return null;
        }
        return DragonSoundSpec.moving(entry.soundSupplier().get(), SoundSource.NEUTRAL, entry.volume(), pitch, duration);
    }

    private void playWingFlap(DragonSoundHandler handler, DragonEntity dragon) {
        float pitch = 0.95f + (dragon.getRandom().nextFloat() - 0.5f) * 0.1f;
        handler.playClientSound(dragon, dragon.position(), ModSounds.IGNIVORUS_FLAP.get(), 1.2f, pitch);
    }
}
