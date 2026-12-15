package com.leon.saintsdragons.fabric.mixin;

import com.leon.saintsdragons.fabric.entity.part.FabricDragonPart;
import com.leon.saintsdragons.fabric.entity.part.FabricDragonPartManager;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.part.DragonPartProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Ignivorus.class, Raevyx.class, Cindervane.class, Volitans.class, Varasuchus.class, Atroxiia.class,
        Stegonaut.class, Hakuguma.class, Sylvestria.class})
public abstract class DragonPartLifecycleMixin implements DragonPartProvider {

    @Unique
    private FabricDragonPartManager saintsdragons$fabricPartManager;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onConstruct(EntityType<?> type, Level level, CallbackInfo ci) {
        this.saintsdragons$fabricPartManager = new FabricDragonPartManager((DragonEntity) (Object) this);
    }

    @Override
    public void updateDragonParts() {
        if (this.saintsdragons$fabricPartManager != null) {
            this.saintsdragons$fabricPartManager.updatePartPositions();
        }
    }

    @Override
    public void removeDragonParts() {
        if (this.saintsdragons$fabricPartManager != null) {
            this.saintsdragons$fabricPartManager.removeAllParts();
        }
    }

    @Override
    public Entity[] dragonParts() {
        if (this.saintsdragons$fabricPartManager == null) {
            return new FabricDragonPart[0];
        }
        if (((DragonEntity) (Object) this).isBaby()) {
            return new FabricDragonPart[0];
        }
        return this.saintsdragons$fabricPartManager.getParts();
    }

}
