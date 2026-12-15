package com.leon.saintsdragons.server.entity.part;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonPartEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

public final class DragonPartManager<P extends Entity & DragonPartEntity> {
    private final DragonEntity dragon;
    private final MultipartDragon multipart;
    private final IntFunction<P> factory;
    private final List<P> parts = new ArrayList<>();

    public DragonPartManager(DragonEntity dragon, IntFunction<P> factory) {
        this.dragon = dragon;
        this.multipart = (MultipartDragon) dragon;
        this.factory = factory;
    }

    public List<P> parts() { return parts; }

    // allocate the stable part list without sampling a pose or querying the world
    public void initializeParts() {
        if (!parts.isEmpty() || dragon.isRemoved()) return;
        // structure templates can construct dragons on a worldgen worker
        // pose selection checks terrain so defer it until update()
        AABB initialBounds = new AABB(dragon.position(), dragon.position());
        for (int i = 0; i < multipart.getCollisionState().regions().size(); i++) {
            P part = factory.apply(i);
            part.updateBounds(initialBounds);
            parts.add(part);
        }
    }

    public void update() {
        if (dragon.isRemoved()) {
            remove();
            return;
        }
        initializeParts();
        // Abilities may have sampled a pose before this tick's movement and flight updates finished.
        multipart.getCollisionState().invalidate();
        for (int i = 0; i < parts.size(); i++) parts.get(i).updateBounds(dragon.isBaby()
                ? new AABB(dragon.position(), dragon.position())
                : multipart.getCollisionState().bounds(i));
    }

    public void remove() {
        for (P part : parts) part.remove(Entity.RemovalReason.DISCARDED);
        parts.clear();
    }
}
