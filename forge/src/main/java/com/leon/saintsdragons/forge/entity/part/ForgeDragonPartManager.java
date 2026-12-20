package com.leon.saintsdragons.forge.entity.part;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.part.DragonPartManager;
import net.minecraft.world.phys.AABB;

public final class ForgeDragonPartManager {
    private final DragonPartManager<ForgeDragonPart> manager;
    private final ForgeDragonPart[] parts;
    private AABB envelope;

    public ForgeDragonPartManager(DragonEntity dragon) {
        manager = new DragonPartManager<>(dragon, index -> new ForgeDragonPart(dragon, index, this));
        manager.initializeParts();
        parts = manager.parts().toArray(ForgeDragonPart[]::new);
    }

    public void updatePartPositions() {
        manager.update();
    }

    public ForgeDragonPart[] getParts() { return parts; }

    void invalidateEnvelope() {
        envelope = null;
    }

    // Compute lazily so all the box writes during one pose normally cost one union.
    boolean intersects(AABB query) {
        if (envelope == null) {
            AABB first = parts[0].getBoundingBox();
            double x0 = first.minX, y0 = first.minY, z0 = first.minZ;
            double x1 = first.maxX, y1 = first.maxY, z1 = first.maxZ;
            for (int i = 1; i < parts.length; i++) {
                AABB box = parts[i].getBoundingBox();
                x0 = Math.min(x0, box.minX);
                y0 = Math.min(y0, box.minY);
                z0 = Math.min(z0, box.minZ);
                x1 = Math.max(x1, box.maxX);
                y1 = Math.max(y1, box.maxY);
                z1 = Math.max(z1, box.maxZ);
            }
            envelope = new AABB(x0, y0, z0, x1, y1, z1);
        }
        return envelope.intersects(query);
    }

    public void removeAllParts() {
        manager.remove();
    }
}
