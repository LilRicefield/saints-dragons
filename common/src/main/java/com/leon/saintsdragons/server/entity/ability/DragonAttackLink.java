package com.leon.saintsdragons.server.entity.ability;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/** Carries the activation ID when damage can arrive after the ability has ended. */
public final class DragonAttackLink {
    private static final String SAVE_KEY = "DragonAttack";
    private UUID id;

    public void clear() {
        id = null;
    }

    public void link(DragonEntity dragon, DragonAttack attack, DragonAttackLink effect) {
        if (attack == DragonAttack.NONE || !(dragon.level() instanceof ServerLevel level)) return;
        if (id == null) id = UUID.randomUUID();
        DragonAttackSavedData.get(level).retain(level, id, dragon.getUUID(), attack);
        effect.id = id;
    }

    public DragonAttack resolve(DragonEntity dragon) {
        if (id == null || !(dragon.level() instanceof ServerLevel level)) return DragonAttack.NONE;
        return DragonAttackSavedData.get(level).resolve(level, id, dragon.getUUID());
    }

    public boolean hurt(Entity owner, LivingEntity target, DamageSource source, float damage) {
        return owner instanceof DragonEntity dragon ? resolve(dragon).hurt(dragon, target, source, damage)
                : target.hurt(source, damage);
    }

    public void read(CompoundTag tag) {
        id = tag.hasUUID(SAVE_KEY) ? tag.getUUID(SAVE_KEY) : null;
    }

    public void write(CompoundTag tag) {
        if (id != null) tag.putUUID(SAVE_KEY, id);
    }
}
