package com.leon.saintsdragons.common.item;

import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SylvestriaBinderItem extends AbstractFlyingDragonBinderItem<Sylvestria> {
    public SylvestriaBinderItem(Properties properties) {
        super(properties);
    }

    @Override
    protected Class<Sylvestria> getDragonClass() {
        return Sylvestria.class;
    }

    @Override
    protected Sylvestria createDragon(ServerLevel level) {
        return new Sylvestria(ModEntities.SYLVESTRIA.get(), level);
    }

    @Override
    protected boolean canBind(Sylvestria dragon) {
        return dragon.isAlive() && !dragon.isDying() && !dragon.isSleepLocked()
                && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isTakeoff() && !dragon.isLanding()
                && !dragon.areRiderControlsLocked() && dragon.getActiveAbility() == null;
    }

    @Override
    protected void prepareDragonForCapture(Sylvestria dragon, Player player) {
        clearMovement(dragon);
        if (dragon.level() instanceof ServerLevel level) {
            DragonCodexSavedData.get(level).updateDragonStats(player.getUUID(), dragon);
        }
    }

    @Override
    protected void prepareDragonForRelease(Sylvestria dragon, Player player) {
        clearMovement(dragon);
    }

    @Override
    protected void prepareDragonForAirRelease(Sylvestria dragon, Player player) {
        if (!dragon.isBaby()) super.prepareDragonForAirRelease(dragon, player);
    }

    private static void clearMovement(Sylvestria dragon) {
        dragon.getAIMovement().stopAndClearAllMovement();
        dragon.clearAerialState();
        dragon.setTarget(null);
        dragon.setAggressive(false);
        dragon.setLastHurtByMob(null);
        dragon.setLastHurtByPlayer(null);
        dragon.setGoingUp(false);
        dragon.setGoingDown(false);
        dragon.setAccelerating(false);
        dragon.setRunning(false);
        dragon.setProwling(false);
        dragon.setNoGravity(false);
        dragon.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected String getDragonDataKey() {
        return "SylvestriaData";
    }

    @Override
    protected String getTooltipDescriptionKey() {
        return "saintsdragons.tooltip.sylvestria_binder.description";
    }
}
