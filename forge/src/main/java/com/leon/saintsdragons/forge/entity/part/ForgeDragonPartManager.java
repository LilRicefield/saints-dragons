package com.leon.saintsdragons.forge.entity.part;

import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.part.DragonPartManager;

public final class ForgeDragonPartManager {
    private final DragonEntity dragon;
    private final DragonPartManager<ForgeDragonPart> manager;
    private final ForgeDragonPart[] parts;

    public ForgeDragonPartManager(DragonEntity dragon) {
        this.dragon = dragon;
        manager = new DragonPartManager<>(dragon, index -> new ForgeDragonPart(dragon, index));
        manager.initializeParts();
        parts = manager.parts().toArray(ForgeDragonPart[]::new);
    }

    public void updatePartPositions() {
        manager.update();
    }

    public ForgeDragonPart[] getParts() { return parts; }

    public void removeAllParts() {
        manager.remove();
    }
}
