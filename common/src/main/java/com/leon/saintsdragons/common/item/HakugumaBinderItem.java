package com.leon.saintsdragons.common.item;

import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import net.minecraft.server.level.ServerLevel;

public class HakugumaBinderItem extends AbstractDragonBinderItem<Hakuguma> {
    private static final String DRAGON_DATA_KEY = "HakugumaData";

    public HakugumaBinderItem(Properties properties) {
        super(properties);
    }

    @Override
    protected Class<Hakuguma> getDragonClass() {
        return Hakuguma.class;
    }

    @Override
    protected Hakuguma createDragon(ServerLevel level) {
        return new Hakuguma(ModEntities.HAKUGUMA.get(), level);
    }

    @Override
    protected boolean canBind(Hakuguma dragon) {
        return dragon.canBeBound();
    }

    @Override
    protected String getDragonDataKey() {
        return DRAGON_DATA_KEY;
    }

    @Override
    protected String getReleaseNotOwnerMessageKey() {
        return "saintsdragons.message.not_dragon_owner";
    }

    @Override
    protected String getTooltipDescriptionKey() {
        return "saintsdragons.tooltip.hakuguma_binder.description";
    }
}
