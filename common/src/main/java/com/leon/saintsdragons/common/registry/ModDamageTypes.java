package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public final class ModDamageTypes {
    public static final ResourceKey<DamageType> DRAGON_ATTACK = ResourceKey.create(
            Registries.DAMAGE_TYPE, SaintsDragonsCommon.rl("dragon_attack"));
    public static final ResourceKey<DamageType> RAEVYX_LIGHTNING = ResourceKey.create(
            Registries.DAMAGE_TYPE, SaintsDragonsCommon.rl("raevyx_lightning"));
    public static final ResourceKey<DamageType> DRAGON_LIGHTNING_FOLLOWUP = ResourceKey.create(
            Registries.DAMAGE_TYPE, SaintsDragonsCommon.rl("dragon_lightning_followup"));

    private ModDamageTypes() {
    }

    public static DamageSource against(LivingEntity target, LivingEntity attacker, DamageSource source) {
        if (!(target instanceof EnderDragon) || source.is(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS)) {
            return source;
        }
        return new DamageSource(attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DRAGON_ATTACK),
                source.getDirectEntity() == null ? attacker : source.getDirectEntity(), attacker);
    }

    public static DamageSource raevyxLightning(LivingEntity attacker) {
        return new DamageSource(attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(RAEVYX_LIGHTNING), attacker);
    }

    public static DamageSource lightningFollowup(LivingEntity attacker) {
        return new DamageSource(attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DRAGON_LIGHTNING_FOLLOWUP), attacker);
    }
}
