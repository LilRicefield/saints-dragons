package com.leon.saintsdragons.forge.mixin;

import com.leon.saintsdragons.forge.entity.part.ForgeDragonPartManager;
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
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Ignivorus.class, Raevyx.class, Cindervane.class, Volitans.class, Varasuchus.class, Atroxiia.class,
        Stegonaut.class, Hakuguma.class, Sylvestria.class})
public abstract class DragonMultipartMixin implements IForgeEntity, DragonPartProvider {

    @Unique
    private ForgeDragonPartManager saintsdragons$forgePartManager;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onConstruct(EntityType<?> type, Level level, CallbackInfo ci) {
        this.saintsdragons$forgePartManager = new ForgeDragonPartManager((DragonEntity) (Object) this);
    }

    @Override
    public void updateDragonParts() {
        if (this.saintsdragons$forgePartManager != null) {
            this.saintsdragons$forgePartManager.updatePartPositions();
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return this.saintsdragons$forgePartManager != null;
    }

    @Override
    public PartEntity<?>[] getParts() {
        if (this.saintsdragons$forgePartManager == null) {
            return null;
        }
        return this.saintsdragons$forgePartManager.getParts();
    }

    @Override
    public Entity[] dragonParts() {
        return getParts() == null ? new Entity[0] : getParts();
    }
}
