package com.leon.saintsdragons.server.entity.dragons.hakuguma.handlers;

import com.leon.saintsdragons.server.entity.component.DragonTamingStunComponent;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;

public final class HakugumaTamingHandler extends DragonTamingStunComponent<Hakuguma> {
    public HakugumaTamingHandler(Hakuguma dragon) {
        super(dragon);
    }

    @Override
    protected boolean isTamingStunned() {
        return dragon.getEntityData().get(Hakuguma.DATA_TAMING_STUNNED);
    }

    @Override
    protected void setTamingStunned(boolean stunned) {
        dragon.getEntityData().set(Hakuguma.DATA_TAMING_STUNNED, stunned);
    }

    @Override
    protected boolean isBelowTamingThreshold() {
        return dragon.isBelowTamingThreshold();
    }

    @Override
    protected float getTamingThreshold() {
        return dragon.getTamingThreshold();
    }

    @Override
    protected String getTamingTimeoutTranslationKey() {
        return "entity.saintsdragons.hakuguma.taming_timeout";
    }

    @Override
    protected void stopActiveAbilitiesForStun() {
        dragon.forceEndActiveAbility();
    }
}
